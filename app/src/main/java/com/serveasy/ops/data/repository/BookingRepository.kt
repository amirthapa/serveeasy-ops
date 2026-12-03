package com.serveasy.ops.data.repository

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase
import com.google.gson.Gson
import com.serveasy.ops.data.local.dao.BookingDao
import com.serveasy.ops.data.local.dao.PendingActionDao
import com.serveasy.ops.data.local.entity.PendingActionEntity
import com.serveasy.ops.data.remote.api.BookingApi
import com.serveasy.ops.data.remote.api.UpdateStatusRequest
import com.serveasy.ops.domain.model.Booking
import com.serveasy.ops.domain.model.BookingStatus
import com.serveasy.ops.domain.usecase.BookingStatusMachine
import com.serveasy.ops.worker.StatusSyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookingRepository
    @Inject
    constructor(
        private val bookingDao: BookingDao,
        private val pendingActionDao: PendingActionDao,
        private val bookingApi: BookingApi,
        private val gson: Gson,
        @ApplicationContext private val context: Context,
    ) {
        // ── Observe (Room is single source of truth) ──────────────────────────────

        fun observeBookings(): Flow<List<Booking>> =
            bookingDao.observeAll().map { entities ->
                entities.map { it.toDomain(gson) }
            }

        fun observeBookingById(id: String): Flow<Booking?> =
            bookingDao.observeById(id).map { entity ->
                entity?.toDomain(gson)
            }

        fun observeCountByStatus(status: BookingStatus): Flow<Int> = bookingDao.observeCountByStatus(status)

        // ── Network Sync ──────────────────────────────────────────────────────────

        /**
         * Fetches page 1 of bookings from the API and upserts into Room.
         * UI observes Room — it refreshes automatically after this call.
         */
        suspend fun syncFromNetwork(): Result<Unit> =
            try {
                val response = bookingApi.getBookings(page = 1)
                val entities = response.data.map { it.toEntity(gson) }
                bookingDao.upsertAll(entities)
                Result.success(Unit)
            } catch (e: HttpException) {
                runCatching { Firebase.crashlytics.recordException(e) }
                Result.failure(Exception("Server error ${e.code()}: ${e.message()}"))
            } catch (e: IOException) {
                Result.failure(Exception("No network connection"))
            }

        // ── Status Updates (offline-first) ────────────────────────────────────────

        /**
         * Updates a booking status following this strategy:
         *
         * 1. Validate the transition via BookingStatusMachine — fail fast if invalid.
         * 2. Try the API call.
         *    • 200 → upsert the server response into Room.
         *    • 409 → return failure with the conflict message (UI shows a dialog).
         *    • Other HTTP error → return failure.
         * 3. IOException (offline) → apply optimistic update in Room, enqueue
         *    PendingActionEntity, trigger StatusSyncWorker for when network returns.
         */
        suspend fun updateStatus(
            bookingId: String,
            newStatus: BookingStatus,
        ): Result<Unit> {
            // Step 1: validate transition
            val currentEntity =
                bookingDao.getById(bookingId)
                    ?: return Result.failure(Exception("Booking $bookingId not found in local cache"))

            val currentStatus = currentEntity.status
            if (!BookingStatusMachine.canTransition(currentStatus, newStatus)) {
                return Result.failure(
                    Exception(
                        "Invalid transition: ${BookingStatusMachine.label(currentStatus)} " +
                            "→ ${BookingStatusMachine.label(newStatus)}",
                    ),
                )
            }

            // Step 2: try network call
            return try {
                val updatedDto = bookingApi.updateStatus(bookingId, UpdateStatusRequest(newStatus.name))
                bookingDao.upsert(updatedDto.toEntity(gson))
                Result.success(Unit)
            } catch (e: HttpException) {
                if (e.code() == 409) {
                    // Conflict — server state diverged. Fetch the authoritative booking so
                    // Room (and all observers) immediately reflects the real current status,
                    // not the stale pre-attempt state.
                    runCatching {
                        val serverDto = bookingApi.getBookingById(bookingId)
                        bookingDao.upsert(serverDto.toEntity(gson))
                    }
                    val serverMessage =
                        e.response()?.errorBody()?.string()
                            ?: "Conflict: booking was already updated by someone else"
                    Result.failure(ConflictException(serverMessage))
                } else {
                    runCatching { Firebase.crashlytics.recordException(e) }
                    Result.failure(Exception("Server error ${e.code()}: ${e.message()}"))
                }
            } catch (e: IOException) {
                // Step 3: offline path — optimistic update in Room
                bookingDao.upsert(currentEntity.copy(status = newStatus))

                // Queue the action so StatusSyncWorker sends it when network returns
                pendingActionDao.insert(
                    PendingActionEntity(bookingId = bookingId, newStatus = newStatus.name),
                )

                // Trigger WorkManager — runs when connectivity is restored
                WorkManager.getInstance(context).enqueueUniqueWork(
                    StatusSyncWorker.WORK_NAME,
                    // don't duplicate if already queued
                    ExistingWorkPolicy.KEEP,
                    StatusSyncWorker.buildRequest(),
                )

                // Return success — UI reflects the optimistic update
                Result.success(Unit)
            }
        }

        // ── Map Data ──────────────────────────────────────────────────────────────

        /**
         * Returns all bookings in Room that have valid coordinates (lat/lng != 0.0).
         * Used by MapScreen to drop status-coloured markers.
         */
        suspend fun getTodayBookingsForMap(): List<Booking> {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val allBookings =
                bookingDao.getTodayBookings(
                    start = "${today}T00:00:00Z",
                    end = "${today}T23:59:59Z",
                )
            return allBookings
                .map { it.toDomain(gson) }
                .filter { it.lat != 0.0 && it.lng != 0.0 }
        }
    }

/** Thrown when the server returns 409 — means the booking was already updated remotely. */
class ConflictException(message: String) : Exception(message)
