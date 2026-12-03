package com.serveasy.ops

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.serveasy.ops.data.local.AppDatabase
import com.serveasy.ops.data.local.dao.BookingDao
import com.serveasy.ops.data.local.entity.BookingEntity
import com.serveasy.ops.domain.model.BookingStatus
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookingDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: BookingDao

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext(),
                AppDatabase::class.java,
            ).allowMainThreadQueries().build()
        dao = database.bookingDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndObserveBooking_returnsUpsertedData() =
        runTest {
            val booking = booking("b-1", "Alice", BookingStatus.PENDING)
            dao.upsert(booking)

            dao.observeById("b-1").test {
                val result = awaitItem()
                assertNotNull(result)
                assertEquals("Alice", result?.customerName)
                assertEquals(BookingStatus.PENDING, result?.status)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun upsert_replacesExistingRow() =
        runTest {
            dao.upsert(booking("b-1", "Alice", BookingStatus.PENDING))
            dao.upsert(booking("b-1", "Alice", BookingStatus.CONFIRMED)) // same id, new status

            dao.observeById("b-1").test {
                assertEquals(BookingStatus.CONFIRMED, awaitItem()?.status)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun statusCountFlow_returnsCorrectCountPerStatus() =
        runTest {
            dao.upsertAll(
                listOf(
                    booking("b-1", "Alice", BookingStatus.PENDING),
                    booking("b-2", "Bob", BookingStatus.PENDING),
                    booking("b-3", "Carol", BookingStatus.CONFIRMED),
                ),
            )

            dao.observeCountByStatus(BookingStatus.PENDING).test {
                assertEquals(2, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }

            dao.observeCountByStatus(BookingStatus.CONFIRMED).test {
                assertEquals(1, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }

            dao.observeCountByStatus(BookingStatus.IN_PROGRESS).test {
                assertEquals(0, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun observeAll_emitsUpdatedListAfterInsert() =
        runTest {
            dao.observeAll().test {
                assertEquals(0, awaitItem().size)

                dao.upsert(booking("b-1", "Alice", BookingStatus.PENDING))
                assertEquals(1, awaitItem().size)

                dao.upsert(booking("b-2", "Bob", BookingStatus.CONFIRMED))
                assertEquals(2, awaitItem().size)

                cancelAndIgnoreRemainingEvents()
            }
        }

    // ── Helper ────────────────────────────────────────────────────────────────

    private fun booking(
        id: String,
        name: String,
        status: BookingStatus,
    ) = BookingEntity(
        id = id,
        customerName = name,
        serviceName = "Test Service",
        serviceSlot = "2026-12-03 10:00",
        address = "123 Test St",
        status = status,
        lastUpdated = "2026-12-03T10:00:00Z",
    )
}
