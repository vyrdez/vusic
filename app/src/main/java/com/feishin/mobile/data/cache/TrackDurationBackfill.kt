package com.feishin.mobile.data.cache

import com.feishin.mobile.core.common.GlobalId
import com.feishin.mobile.data.db.CachedTrackDao
import com.feishin.mobile.data.db.DownloadDao
import com.feishin.mobile.data.db.DriveTrackDao
import com.feishin.mobile.data.favorites.PlaylistEvent
import com.feishin.mobile.data.favorites.PlaylistEvents
import com.feishin.mobile.data.playlist.LocalPlaylistRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Persists newly discovered track durations (> 0 s) across Room caches (`cached_tracks`,
 * `drive_tracks`, `downloads`, `local_playlist_tracks`) and broadcasts
 * [PlaylistEvent.TrackDurationUpdated] so open screens update immediately without manual refresh.
 */
@Singleton
class TrackDurationBackfill @Inject constructor(
    private val driveTrackDao: DriveTrackDao,
    private val cachedTrackDao: CachedTrackDao,
    private val downloadDao: DownloadDao,
    private val localPlaylistRepo: LocalPlaylistRepository,
    private val playlistEvents: PlaylistEvents,
) {
    suspend fun backfill(songId: String, durationSec: Int) {
        if (songId.isBlank() || durationSec <= 0) return
        withContext(Dispatchers.IO) {
            runCatching { cachedTrackDao.updateDurationIfZero(songId, durationSec) }
            if (GlobalId.profileIdOrNull(songId) != null) {
                runCatching { driveTrackDao.updateDurationIfZero(songId, durationSec) }
            }
            runCatching { downloadDao.updateDurationIfZero(songId, durationSec) }
            runCatching { localPlaylistRepo.backfillTrackDuration(songId, durationSec) }
            playlistEvents.emit(PlaylistEvent.TrackDurationUpdated(songId, durationSec))
        }
    }
}
