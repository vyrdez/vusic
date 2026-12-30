package com.feishin.mobile.data.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

/** Schedules periodic update checks and optional background APK downloads via WorkManager. */
@Singleton
class UpdateScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun syncSchedule(autoCheckEnabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!autoCheckEnabled) {
            wm.cancelUniqueWork(WORK_CHECK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
            CHECK_REPEAT_HOURS,
            TimeUnit.HOURS,
            CHECK_FLEX_HOURS,
            TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_CHECK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun enqueueDownload(update: AvailableUpdate, requireUnmetered: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (requireUnmetered) NetworkType.UNMETERED else NetworkType.CONNECTED,
            )
            .build()
        val payload = payloadJson.encodeToString(AvailableUpdate.serializer(), update)
        val request = OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(UpdateDownloadWorker.KEY_UPDATE_JSON to payload))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_DOWNLOAD_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelDownload() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_DOWNLOAD_NAME)
    }

    companion object {
        const val WORK_CHECK_NAME = "vusic_update_check"
        const val WORK_DOWNLOAD_NAME = "vusic_update_download"

        private const val CHECK_REPEAT_HOURS = 24L
        private const val CHECK_FLEX_HOURS = 2L

        private val payloadJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
