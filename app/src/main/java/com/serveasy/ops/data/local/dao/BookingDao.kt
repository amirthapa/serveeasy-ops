package com.serveasy.ops.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.serveasy.ops.data.local.entity.BookingEntity
import com.serveasy.ops.domain.model.BookingStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface BookingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(booking: BookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(bookings: List<BookingEntity>)

    @Query("SELECT * FROM bookings ORDER BY lastUpdated DESC")
    fun observeAll(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :id")
    fun observeById(id: String): Flow<BookingEntity?>

    // One-shot read for optimistic updates — does NOT observe changes
    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun getById(id: String): BookingEntity?

    @Query("SELECT COUNT(*) FROM bookings WHERE status = :status")
    fun observeCountByStatus(status: BookingStatus): Flow<Int>

    @Query("SELECT * FROM bookings WHERE lastUpdated >= :start AND lastUpdated <= :end")
    suspend fun getTodayBookings(
        start: String,
        end: String,
    ): List<BookingEntity>

    @Query(
        """
        SELECT * FROM bookings
        WHERE (:status IS NULL OR status = :status)
        AND (:query IS NULL OR customerName LIKE '%' || :query || '%')
        ORDER BY lastUpdated DESC
        LIMIT :limit OFFSET :offset
    """,
    )
    suspend fun getFiltered(
        status: BookingStatus?,
        query: String?,
        limit: Int,
        offset: Int,
    ): List<BookingEntity>

    @Query("DELETE FROM bookings")
    suspend fun clearAll()
}
