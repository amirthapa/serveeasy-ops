package com.serveasy.ops.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Syncs queued offline status changes to the server when the network returns.
 * Stub created in Block 9 so BookingRepository compiles.
 * Full implementation in Block 15.
 */
@HiltWorker
class StatusSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        // Full implementation in Block 15
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "serveeasy_status_sync"

        /**
         * Builds a OneTimeWorkRequest that:
         * • Only runs when the device has a network connection
         * • Uses exponential backoff starting at 30 seconds
         */
        fun buildRequest(): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<StatusSyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    30,
                    TimeUnit.SECONDS
                )
                .build()
    }
}
