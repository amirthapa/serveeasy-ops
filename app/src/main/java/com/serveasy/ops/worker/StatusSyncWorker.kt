package com.serveasy.ops.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase
import com.google.gson.Gson
import com.serveasy.ops.data.local.dao.BookingDao
import com.serveasy.ops.data.local.dao.PendingActionDao
import com.serveasy.ops.data.remote.api.BookingApi
import com.serveasy.ops.data.remote.api.UpdateStatusRequest
import com.serveasy.ops.data.repository.toEntity
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.TimeUnit

@HiltWorker
class StatusSyncWorker
    @AssistedInject
    constructor(
        @Assisted private val appContext: Context,
        @Assisted params: WorkerParameters,
        private val bookingApi: BookingApi,
        private val bookingDao: BookingDao,
        private val pendingActionDao: PendingActionDao,
        private val gson: Gson,
    ) : CoroutineWorker(appContext, params) {
        override suspend fun doWork(): Result {
            val actions = pendingActionDao.getAll()
            if (actions.isEmpty()) return Result.success()

            Log.d(TAG, "Syncing ${actions.size} pending action(s)")

            var hadFailure = false

            for (action in actions) {
                try {
                    val updatedDto =
                        bookingApi.updateStatus(
                            action.bookingId,
                            UpdateStatusRequest(action.newStatus),
                        )
                    bookingDao.upsert(updatedDto.toEntity(gson))
                    pendingActionDao.deleteById(action.id)
                    Log.d(TAG, "Synced booking ${action.bookingId} → ${action.newStatus}")
                } catch (e: HttpException) {
                    when (e.code()) {
                        409 -> {
                            // Server state diverged — fetch authoritative state and rollback
                            Log.w(TAG, "Conflict for booking ${action.bookingId} — rolling back")
                            try {
                                val serverDto = bookingApi.getBookingById(action.bookingId)
                                bookingDao.upsert(serverDto.toEntity(gson))
                            } catch (fetchError: Exception) {
                                Log.e(TAG, "Failed to fetch server state for rollback: ${fetchError.message}")
                            }
                            pendingActionDao.deleteById(action.id)
                            showConflictNotification(action.bookingId)
                        }
                        401 -> {
                            Log.e(TAG, "Unauthorized — aborting sync")
                            return Result.failure()
                        }
                        else -> {
                            runCatching { Firebase.crashlytics.recordException(e) }
                            Log.w(TAG, "Server error ${e.code()} for booking ${action.bookingId}")
                            hadFailure = true
                        }
                    }
                } catch (e: IOException) {
                    Log.w(TAG, "Network error syncing booking ${action.bookingId}: ${e.message}")
                    hadFailure = true
                }
            }

            return if (hadFailure) Result.retry() else Result.success()
        }

        private fun showConflictNotification(bookingId: String) {
            val notificationManager =
                appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Create channel on first use — no-op if it already exists
            notificationManager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Sync Conflicts", NotificationManager.IMPORTANCE_DEFAULT),
            )

            val notification =
                NotificationCompat.Builder(appContext, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .setContentTitle("Booking update conflict")
                    .setContentText("Booking #$bookingId was already updated. Local change rolled back.")
                    .setAutoCancel(true)
                    .build()

            notificationManager.notify(bookingId.hashCode(), notification)
        }

        companion object {
            private const val TAG = "StatusSyncWorker"
            private const val CHANNEL_ID = "sync_conflicts"
            const val WORK_NAME = "serveeasy_status_sync"

            fun buildRequest(): OneTimeWorkRequest =
                OneTimeWorkRequestBuilder<StatusSyncWorker>()
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build(),
                    )
                    .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        androidx.work.WorkRequest.MIN_BACKOFF_MILLIS,
                        TimeUnit.MILLISECONDS,
                    )
                    .build()
        }
    }
