package com.serveasy.ops.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.serveasy.ops.data.local.converter.Converters
import com.serveasy.ops.data.local.dao.BookingDao
import com.serveasy.ops.data.local.dao.PendingActionDao
import com.serveasy.ops.data.local.entity.BookingEntity
import com.serveasy.ops.data.local.entity.PendingActionEntity

@Database(
    entities = [BookingEntity::class, PendingActionEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookingDao(): BookingDao

    abstract fun pendingActionDao(): PendingActionDao
}
