package com.serveasy.ops.di

import com.serveasy.ops.data.repository.AuthRepository
import com.serveasy.ops.data.repository.BookingRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Both repositories are @Singleton — one instance shared across the entire app.
 * They are constructor-injected via @Inject, so Hilt can also create them
 * directly without explicit @Provides. This module exists to make the
 * dependency graph explicit and testable via module replacement in tests.
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideBookingRepository(repository: BookingRepository): BookingRepository = repository

    @Provides
    @Singleton
    fun provideAuthRepository(repository: AuthRepository): AuthRepository = repository
}
