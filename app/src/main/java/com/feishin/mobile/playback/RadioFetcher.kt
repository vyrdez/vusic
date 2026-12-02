package com.feishin.mobile.playback

import com.feishin.mobile.core.common.GlobalId
import com.feishin.mobile.core.common.OfflineRadio
import com.feishin.mobile.core.common.RadioProgrammer
import com.feishin.mobile.core.common.Result
import com.feishin.mobile.data.auth.ProfileStore
import com.feishin.mobile.data.db.DriveTrackDao
import com.feishin.mobile.data.db.DriveTrackEntity
import com.feishin.mobile.data.db.LocalPlayHistoryDao
import com.feishin.mobile.data.db.LocalPlaylistDao
import com.feishin.mobile.data.download.DownloadRepository
import com.feishin.mobile.domain.model.BackendType
import com.feishin.mobile.domain.model.Track
import com.feishin.mobile.domain.repo.MusicDataRepository
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Builds one radio batch (up to [RadioProgrammer.BATCH_SIZE] songs) for a seed
 * track, falling through silently: similar songs for the seed artist, then
 * same-genre randoms, then plain randoms. For backends without server radio
 * mixes (such as Google Drive) or offline mode, delegates to [OfflineRadio]
 * over downloaded songs + indexed Drive tracks.
 *
 * Returns [Result.Err] only when every source failed (transient network/rate
 * limit); an empty [Result.Ok] means the library truly yielded nothing, so the
 * caller can tell "retry later" apart from "library empty".
 */
class RadioFetcher private constructor(
    private val repo: MusicDataRepository,
    private val driveTrackDao: DriveTrackDao?,
    private val profileStore: ProfileStore?,
    private val downloads: DownloadRepository?,
    private val localPlaylistDao: LocalPlaylistDao?,
    private val localPlayHistoryDao: LocalPlayHistoryDao?,
    json: Json,
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    private val safeJson = Json(json) {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Inject
    constructor(
        repo: MusicDataRepository,
        driveTrackDao: DriveTrackDao,
        profileStore: ProfileStore,
        downloads: DownloadRepository,
        localPlaylistDao: LocalPlaylistDao,
        localPlayHistoryDao: LocalPlayHistoryDao,
        json: Json,
    ) : this(
        repo = repo,
        driveTrackDao = driveTrackDao,
        profileStore = profileStore,
        downloads = downloads,
        localPlaylistDao = localPlaylistDao,
        localPlayHistoryDao = localPlayHistoryDao,
        json = json,
        marker = Unit,
    )

    constructor(repo: MusicDataRepository) : this(
        repo = repo,
        driveTrackDao = null,
        profileStore = null,
        downloads = null,
        localPlaylistDao = null,
        localPlayHistoryDao = null,
        json = DEFAULT_JSON,
        marker = Unit,
    )

    internal companion object {
        private const val MAX_FULL_DRIVE_POOL = 2_000
        private const val HISTORY_COOCCURRENCE_LIMIT = 200
        private const val COOCCURRENCE_WINDOW_MS = 1_800_000L
        private const val FALLBACK_RANDOM_LIMIT = 400
        private const val GENRE_RANDOM_LIMIT = 200
        private const val ARTIST_SEARCH_LIMIT = 100

        private val DEFAULT_JSON = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            coerceInputValues = true
        }

        fun forTest(
            repo: MusicDataRepository,
            driveTrackDao: DriveTrackDao? = null,
            profileStore: ProfileStore? = null,
            downloads: DownloadRepository? = null,
            localPlaylistDao: LocalPlaylistDao? = null,
            localPlayHistoryDao: LocalPlayHistoryDao? = null,
            json: Json = DEFAULT_JSON,
        ): RadioFetcher = RadioFetcher(
            repo = repo,
            driveTrackDao = driveTrackDao,
            profileStore = profileStore,
            downloads = downloads,
            localPlaylistDao = localPlaylistDao,
            localPlayHistoryDao = localPlayHistoryDao,
            json = json,
            marker = Unit,
        )
    }

    suspend fun fetchLocalBatch(
        seed: Track,
        excludeIds: Set<String>,
        want: Int = RadioProgrammer.BATCH_SIZE,
        includeDriveTracks: Boolean = true,
        downloadedOverride: List<Track>? = null,
        initialLastTrack: Track? = seed,
    ): List<Track> {
        val downloaded = downloadedOverride ?: downloads?.completedTracks()?.map { it.toDomainTrack() }.orEmpty()
        val similarArtistKeys = deriveSimilarArtistKeys(seed)
        if (!includeDriveTracks || driveTrackDao == null) {
            return OfflineRadio.pickScored(
                seed = seed,
                candidates = downloaded,
                similarArtistKeys = similarArtistKeys,
                excludeIds = excludeIds,
                want = want,
                initialLastTrack = initialLastTrack,
            )
        }
        val driveTracks = loadDriveTracksForRadio(seed, similarArtistKeys)
        return OfflineRadio.pickScored(
            seed = seed,
            candidates = downloaded + driveTracks,
            similarArtistKeys = similarArtistKeys,
            excludeIds = excludeIds,
            want = want,
            initialLastTrack = initialLastTrack,
        )
    }

    private suspend fun deriveSimilarArtistKeys(seed: Track): Set<String> = withContext(Dispatchers.IO) {
        if (localPlaylistDao == null && localPlayHistoryDao == null) return@withContext emptySet()
        val seedProfileId = seed.sourceProfileId?.takeIf { it.isNotBlank() }
            ?: GlobalId.profileIdOrNull(seed.id)
        val seedTokens = OfflineRadio.artistTokens(seed.artist)
        val seedArtistIds = buildSet {
            seed.artistId?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                add(raw.lowercase(Locale.ROOT))
                OfflineRadio.stripProfilePrefix(raw, seedProfileId)
                    .lowercase(Locale.ROOT)
                    .takeIf { it.isNotEmpty() }
                    ?.let(::add)
            }
        }
        if (seedTokens.isEmpty() && seedArtistIds.isEmpty()) return@withContext emptySet()

        fun Track.matchesSeedArtist(): Boolean {
            if (seedArtistIds.isNotEmpty()) {
                val candId = artistId?.trim()?.takeIf { it.isNotEmpty() }
                if (candId != null) {
                    val lower = candId.lowercase(Locale.ROOT)
                    val prof = sourceProfileId?.takeIf { it.isNotBlank() } ?: GlobalId.profileIdOrNull(id)
                    val stripped = OfflineRadio.stripProfilePrefix(candId, prof).lowercase(Locale.ROOT)
                    if (lower in seedArtistIds || stripped in seedArtistIds) return true
                }
            }
            return seedTokens.isNotEmpty() && OfflineRadio.artistTokens(artist).any { it in seedTokens }
        }

        fun matchesSeedKey(rawKey: String, profileId: String?): Boolean {
            val trimmed = rawKey.trim()
            if (trimmed.isEmpty()) return false
            val full = trimmed.lowercase(Locale.ROOT)
            val stripped = OfflineRadio.stripProfilePrefix(trimmed, profileId).lowercase(Locale.ROOT)
            return full in seedArtistIds ||
                stripped in seedArtistIds ||
                full in seedTokens ||
                stripped in seedTokens ||
                OfflineRadio.artistTokens(stripped).any { it in seedTokens }
        }

        fun addTrackArtistKeys(track: Track, out: MutableSet<String>) {
            out += OfflineRadio.artistTokens(track.artist)
            track.artistId?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                out += raw.lowercase(Locale.ROOT)
                val prof = track.sourceProfileId?.takeIf { it.isNotBlank() }
                    ?: GlobalId.profileIdOrNull(track.id)
                OfflineRadio.stripProfilePrefix(raw, prof)
                    .lowercase(Locale.ROOT)
                    .takeIf { it.isNotEmpty() }
                    ?.let { out += it }
            }
        }

        val out = HashSet<String>()

        localPlaylistDao?.let { playlistDao ->
            val entries = runCatching { playlistDao.allTracks() }.getOrDefault(emptyList())
            if (entries.isNotEmpty()) {
                for ((_, playlistEntries) in entries.groupBy { it.playlistId }) {
                    val decoded = playlistEntries.mapNotNull { entry ->
                        runCatching { safeJson.decodeFromString(Track.serializer(), entry.trackJson) }.getOrNull()
                    }
                    if (decoded.any { it.matchesSeedArtist() }) {
                        for (track in decoded) {
                            if (!track.matchesSeedArtist()) {
                                addTrackArtistKeys(track, out)
                            }
                        }
                    }
                }
            }
        }

        localPlayHistoryDao?.let { historyDao ->
            val recent = runCatching { historyDao.recent(HISTORY_COOCCURRENCE_LIMIT) }.getOrDefault(emptyList())
            if (recent.isNotEmpty()) {
                val decodedEntries = recent.map { entry ->
                    entry to runCatching { safeJson.decodeFromString(Track.serializer(), entry.trackJson) }.getOrNull()
                }
                val seedTimestamps = decodedEntries.mapNotNull { (entry, decoded) ->
                    val isSeed = decoded?.matchesSeedArtist() == true || matchesSeedKey(entry.artistKey, entry.profileId)
                    if (isSeed) entry.playedAtMs else null
                }
                if (seedTimestamps.isNotEmpty()) {
                    for ((entry, decoded) in decodedEntries) {
                        if (seedTimestamps.none { ts -> abs(entry.playedAtMs - ts) <= COOCCURRENCE_WINDOW_MS }) {
                            continue
                        }
                        if (decoded?.matchesSeedArtist() == true || matchesSeedKey(entry.artistKey, entry.profileId)) {
                            continue
                        }
                        val stripped = OfflineRadio.stripProfilePrefix(entry.artistKey, entry.profileId)
                            .lowercase(Locale.ROOT)
                        val full = entry.artistKey.trim().lowercase(Locale.ROOT)
                        if (stripped.isNotEmpty()) {
                            out += stripped
                            out += OfflineRadio.artistTokens(stripped)
                        }
                        if (full.isNotEmpty()) out += full
                        if (decoded != null) {
                            addTrackArtistKeys(decoded, out)
                        }
                    }
                }
            }
        }

        out
    }

    private suspend fun loadDriveTracksForRadio(
        seed: Track,
        similarArtistKeys: Set<String>,
    ): List<Track> = withContext(Dispatchers.IO) {
        val dao = driveTrackDao ?: return@withContext emptyList()
        val store = profileStore
        if (store != null) {
            runCatching { store.preloadIfNeeded() }
            val driveProfiles = store.activeProfiles.value.filter { it.type == BackendType.GOOGLE_DRIVE }
            if (driveProfiles.isNotEmpty()) {
                return@withContext driveProfiles.flatMap { profile ->
                    loadProfileDriveTracks(dao, profile.id, profile.name, seed, similarArtistKeys)
                }
            }
        }
        val seedProfileId = GlobalId.profileIdOrNull(seed.id) ?: return@withContext emptyList()
        if (repo.capabilitiesFor(seed.id).supportsRadioMix) return@withContext emptyList()
        loadProfileDriveTracks(dao, seedProfileId, seed.sourceLabel, seed, similarArtistKeys)
    }

    private suspend fun loadProfileDriveTracks(
        dao: DriveTrackDao,
        profileId: String,
        sourceLabel: String?,
        seed: Track,
        similarArtistKeys: Set<String>,
    ): List<Track> {
        val total = runCatching { dao.countForProfile(profileId) }.getOrDefault(0)
        if (total <= MAX_FULL_DRIVE_POOL) {
            return dao.tracksForProfile(profileId).map { it.toDomainTrack(sourceLabel = sourceLabel) }
        }
        val collected = LinkedHashMap<String, DriveTrackEntity>()
        fun collect(rows: List<DriveTrackEntity>) {
            for (row in rows) collected.putIfAbsent(row.songId, row)
        }
        seed.artistId?.takeIf { it.isNotBlank() }?.let { artistKey ->
            collect(dao.tracksByArtist(artistKey))
        }
        for (token in OfflineRadio.artistTokens(seed.artist).take(3)) {
            collect(dao.searchTracks(profileId, token, limit = ARTIST_SEARCH_LIMIT))
        }
        for (key in similarArtistKeys.take(5)) {
            if (key.startsWith("ar:")) {
                collect(dao.tracksByArtist("$profileId:$key"))
            } else {
                collect(dao.searchTracks(profileId, key, limit = 40))
            }
        }
        for (genreToken in OfflineRadio.genreTokens(seed.genre).take(3)) {
            collect(dao.randomTracks(profileId, limit = GENRE_RANDOM_LIMIT, genre = genreToken))
        }
        collect(dao.randomTracks(profileId, limit = FALLBACK_RANDOM_LIMIT, genre = null))
        return collected.values.map { it.toDomainTrack(sourceLabel = sourceLabel) }
    }

    suspend fun fetchBatch(
        seed: Track,
        excludeIds: Set<String>,
        want: Int = RadioProgrammer.BATCH_SIZE,
        initialLastTrack: Track? = seed,
    ): Result<List<Track>> {
        if (want <= 0) return Result.Ok(emptyList())
        val effectiveExcludeIds = if (seed.id.isNotBlank()) excludeIds + seed.id else excludeIds
        if (!repo.capabilitiesFor(seed.id).supportsRadioMix) {
            return Result.Ok(
                fetchLocalBatch(
                    seed = seed,
                    excludeIds = effectiveExcludeIds,
                    want = want,
                    includeDriveTracks = true,
                    initialLastTrack = initialLastTrack,
                ),
            )
        }

        val songId = seed.id.takeIf { it.isNotBlank() }
        val artistId = seed.artistId?.takeIf { it.isNotBlank() }
        val primaryGenre = OfflineRadio.primaryGenre(seed.genre)
        val seedProfileId = seed.sourceProfileId?.takeIf { it.isNotBlank() }
            ?: GlobalId.profileIdOrNull(seed.id)

        val (similarRes, genreRes, discoveryRes) = supervisorScope {
            val simDeferred = if (songId != null || artistId != null || seed.artist.isNotBlank()) {
                async {
                    repo.similarSongs(
                        songId = songId,
                        artistId = artistId,
                        count = maxOf(want, 30),
                    )
                }
            } else {
                null
            }
            val genreDeferred = if (primaryGenre != null) {
                async {
                    repo.randomSongs(
                        size = maxOf(want, 25),
                        genre = primaryGenre,
                        profileId = seedProfileId,
                    )
                }
            } else {
                null
            }
            val discoveryDeferred = async {
                repo.randomSongs(
                    size = maxOf(want / 2, 15),
                    genre = null,
                    profileId = seedProfileId,
                )
            }
            Triple(
                simDeferred?.await(),
                genreDeferred?.await(),
                discoveryDeferred.await(),
            )
        }

        val anyOk = similarRes is Result.Ok || genreRes is Result.Ok || discoveryRes is Result.Ok
        if (!anyOk) return Result.Err("Radio unavailable")

        val seedArtistId = seed.artistId?.trim()?.takeIf { it.isNotEmpty() }?.lowercase(Locale.ROOT)
        val seedArtistTokens = OfflineRadio.artistTokens(seed.artist)
        val seedYear = seed.year

        fun Track.isSeedArtist(): Boolean {
            val candArtistId = artistId?.trim()?.takeIf { it.isNotEmpty() }?.lowercase(Locale.ROOT)
            if (seedArtistId != null && candArtistId == seedArtistId) return true
            return seedArtistTokens.isNotEmpty() && OfflineRadio.artistTokens(artist).any { it in seedArtistTokens }
        }

        val seenIds = HashSet<String>()
        val tier1 = ArrayList<Track>()
        val tier2 = ArrayList<Track>()
        val tier3a = ArrayList<Track>()
        val tier3b = ArrayList<Track>()
        val tier4 = ArrayList<Track>()

        for (t in (similarRes as? Result.Ok)?.value.orEmpty()) {
            if (t.id in effectiveExcludeIds || !seenIds.add(t.id)) continue
            if (t.isSeedArtist()) tier1 += t else tier2 += t
        }
        for (t in (genreRes as? Result.Ok)?.value.orEmpty()) {
            if (t.id in effectiveExcludeIds || !seenIds.add(t.id)) continue
            if (t.isSeedArtist()) {
                tier1 += t
            } else {
                val trackYear = t.year
                if (trackYear != null && seedYear != null && abs(trackYear - seedYear) <= 10) {
                    tier3a += t
                } else {
                    tier3b += t
                }
            }
        }
        for (t in (discoveryRes as? Result.Ok)?.value.orEmpty()) {
            if (t.id in effectiveExcludeIds || !seenIds.add(t.id)) continue
            if (t.isSeedArtist()) tier1 += t else tier4 += t
        }

        return Result.Ok(
            OfflineRadio.mixTiered(
                seed = seed,
                tier1 = tier1,
                tier2 = tier2,
                tier3a = tier3a,
                tier3b = tier3b,
                tier4 = tier4,
                excludeIds = effectiveExcludeIds,
                want = want,
                initialLastTrack = initialLastTrack,
            ),
        )
    }
}

/** A stored download as a playable domain track (offline radio + Downloads tab). */
fun com.feishin.mobile.data.db.DownloadEntity.toDomainTrack(): Track = Track(
    id = songId,
    title = title,
    album = album,
    albumId = albumId,
    artist = artist,
    artistId = artistId,
    coverArt = coverArt,
    durationSec = durationSec,
    trackNo = trackNo,
    year = year,
    genre = genre,
    suffix = suffix,
    starred = false,
    path = path,
    replayGainTrack = replayGainTrack,
    replayGainAlbum = replayGainAlbum,
    replayGainPeak = replayGainPeak,
)

/** An indexed Google Drive track mapped to a playable domain track for radio mixes. */
fun DriveTrackEntity.toDomainTrack(
    starred: Boolean = false,
    sourceLabel: String? = null,
): Track = Track(
    id = songId,
    title = title,
    album = album,
    albumId = albumKey,
    artist = artist,
    artistId = artistKey,
    coverArt = coverArtId,
    durationSec = durationSec,
    trackNo = trackNo,
    year = year,
    genre = genre,
    suffix = suffix,
    starred = starred,
    sizeBytes = sizeBytes,
    bitRate = bitRate?.takeIf { it > 0 }?.let { if (it > 10_000) it / 1000 else it },
    path = parentFolderPath,
    sourceProfileId = profileId,
    sourceLabel = sourceLabel,
)
