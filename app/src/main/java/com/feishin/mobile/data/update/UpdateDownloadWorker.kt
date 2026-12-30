package com.feishin.mobile.data.update

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.serialization.json.Json

/** One-time background worker that downloads and verifies an approved APK update. */
@HiltWorker
class UpdateDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repo: AppUpdateRepository,
    private val json: Json,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val raw = inputData.getString(KEY_UPDATE_JSON) ?: return Result.failure()
        val update = runCatching { json.decodeFromString(AvailableUpdate.serializer(), raw) }
            .getOrNull()
            ?: return Result.failure()
        return if (repo.performDownloadInternal(update)) Result.success() else Result.failure()
    }

    companion object {
        const val KEY_UPDATE_JSON = "update_json"
    }
}
