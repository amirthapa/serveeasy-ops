package com.serveasy.ops.di

import android.content.Context
import androidx.room.Room
import com.serveasy.ops.data.local.AppDatabase
import com.serveasy.ops.data.local.dao.BookingDao
import com.serveasy.ops.data.local.dao.PendingActionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "serveeasy.db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideBookingDao(db: AppDatabase): BookingDao = db.bookingDao()

    @Provides
    fun providePendingActionDao(db: AppDatabase): PendingActionDao = db.pendingActionDao()
}
