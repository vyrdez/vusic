package com.feishin.mobile.data.update

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.feishin.mobile.data.settings.SettingsStore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Periodic background worker that checks GitHub Releases for a newer Vusic APK. */
@HiltWorker
class UpdateCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repo: AppUpdateRepository,
    private val settingsStore: SettingsStore,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = settingsStore.settingsNow()
        if (!settings.autoCheckUpdates || settings.offlineMode) {
            return Result.success()
        }
        repo.checkForUpdates(manual = false, allowBackgroundNotify = true)
        return Result.success()
    }
}
