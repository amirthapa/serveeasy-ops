package com.serveasy.ops

import android.content.Context
import com.google.gson.Gson
import com.serveasy.ops.data.local.dao.BookingDao
import com.serveasy.ops.data.local.dao.PendingActionDao
import com.serveasy.ops.data.local.entity.BookingEntity
import com.serveasy.ops.data.remote.api.BookingApi
import com.serveasy.ops.data.remote.api.BookingDto
import com.serveasy.ops.data.remote.api.PaginatedBookingsResponse
import com.serveasy.ops.data.repository.BookingRepository
import com.serveasy.ops.domain.model.BookingStatus
import com.serveasy.ops.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class BookingRepositoryTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val bookingDao: BookingDao = mockk(relaxed = true)
    private val pendingActionDao: PendingActionDao = mockk(relaxed = true)
    private val bookingApi: BookingApi = mockk()
    private val context: Context = mockk(relaxed = true)
    private val gson = Gson()

    private lateinit var repository: BookingRepository

    @Before
    fun setUp() {
        repository = BookingRepository(bookingDao, pendingActionDao, bookingApi, gson, context)
    }

    @Test
    fun `syncFromNetwork on success upserts bookings to Room`() =
        runTest {
            val dto =
                BookingDto(
                    id = "b-1",
                    customer_name = "Alice",
                    service_name = "Plumbing",
                    service_slot = "2026-12-03 10:00",
                    address = "123 Test St",
                    status = "PENDING",
                    last_updated = "2026-12-03T10:00:00Z",
                )
            coEvery { bookingApi.getBookings(page = 1) } returns
                PaginatedBookingsResponse(data = listOf(dto))

            val result = repository.syncFromNetwork()

            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { bookingDao.upsertAll(match { it.size == 1 && it[0].id == "b-1" }) }
        }

    @Test
    fun `syncFromNetwork on IOException returns failure`() =
        runTest {
            coEvery { bookingApi.getBookings(page = 1) } throws java.io.IOException("No network")

            val result = repository.syncFromNetwork()

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("No network") == true)
        }

    @Test
    fun `updateStatus with invalid transition returns failure`() =
        runTest {
            // COMPLETED is a terminal state — no transitions allowed
            val completedBooking =
                BookingEntity(
                    id = "b-1",
                    customerName = "Alice",
                    serviceName = "Plumbing",
                    serviceSlot = "2026-12-03 10:00",
                    address = "123 Test St",
                    status = BookingStatus.COMPLETED,
                    lastUpdated = "2026-12-03T10:00:00Z",
                )
            coEvery { bookingDao.getById("b-1") } returns completedBooking

            val result = repository.updateStatus("b-1", BookingStatus.CANCELLED)

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("Invalid transition") == true)
            // Network should never be called for an invalid transition
            coVerify(exactly = 0) { bookingApi.updateStatus(any(), any()) }
        }

    @Test
    fun `updateStatus when booking not found returns failure`() =
        runTest {
            coEvery { bookingDao.getById("unknown") } returns null

            val result = repository.updateStatus("unknown", BookingStatus.CONFIRMED)

            assertTrue(result.isFailure)
            assertFalse(result.isSuccess)
        }

    @Test
    fun `observeBookings delegates to bookingDao`() =
        runTest {
            coEvery { bookingDao.observeAll() } returns flowOf(emptyList())

            val flow = repository.observeBookings()

            // Verify the flow emits (DAO was consulted)
            coVerify { bookingDao.observeAll() }
        }
}
