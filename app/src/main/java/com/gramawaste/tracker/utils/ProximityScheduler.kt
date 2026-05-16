package com.gramawaste.tracker.utils

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.gramawaste.tracker.service.LocationWorker
import java.util.concurrent.TimeUnit

object ProximityScheduler {

    private const val UNIQUE = "proximity_check_chain"

    fun startChain(context: Context) {
        val request = OneTimeWorkRequestBuilder<LocationWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS)
            .setInputData(Data.Builder().putBoolean(LocationWorker.KEY_RESIDENT_ONLY, true).build())
            .addTag(LocationWorker.TAG)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE)
    }
}
