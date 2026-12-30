package com.feishin.mobile.core.common

import com.feishin.mobile.domain.model.Album
import com.feishin.mobile.domain.model.Track
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Deterministic cross-backend deduplication for federated Track and Album lists.
 *
 * Keeps the highest-quality copy (lossless tier > lossy bitrate > unknown bitrate),
 * treating copies within [BITRATE_SIMILARITY_KBPS] kbps (or both lossless / both unknown)
 * as equivalent and breaking ties deterministically by:
 * 1. Lower `ServerProfile.priority`
 * 2. Lexicographically smaller `profileId`
 * 3. Lexicographically smaller `itemId`
 */
object FederatedDeduplicator {
    const val BITRATE_SIMILARITY_KBPS = 16
    const val DURATION_TOLERANCE_SEC = 5

    val LOSSLESS_SUFFIXES: Set<String> = setOf(
        "flac",
        "alac",
        "wav",
        "aiff",
        "dsd",
        "dsf",
        "wv",
        "ape",
    )

    private const val VARIANT_MARKERS =
        """acoustic|live|instrumental|remix|tv[\s-]*size|short\s*ver|piano|orchestral|cover"""
    private val BRACKETED_NOISE = Regex(
        """\s*[\(\[](?![^\)\]]*\b(?:$VARIANT_MARKERS)\b)(?:[^\)\]]*\b)?(?:remaster(?:ed)?|deluxe|explicit|clean|bonus\s+track|feat\.?\b)[^\)\]]*[\)\]]""",
    )
    private val TRAILING_FEAT = Regex("""\s+\bfeat\.?\s+.*$""")
    private val BARE_EDITION_NOISE = Regex(
        """(?:\s*[-–—]\s*|\s+)\b(?:remaster(?:ed)?|deluxe(?:\s+edition)?|bonus\s+track)\b(?:\s+\d{4})?""",
    )
    private val TRAILING_ADVISORY = Regex("""\s*[-–—]\s*\b(?:explicit|clean)\b$""")
    private val NON_ALNUM_UNICODE = Regex("""[^\p{L}\p{N} ]""")
    private val MULTI_SPACE = Regex("""\s+""")

    fun normalizeText(raw: String): String =
        Normalizer.normalize(raw, Normalizer.Form.NFKC)
            .lowercase(Locale.ROOT)
            .replace(BRACKETED_NOISE, "")
            .replace(TRAILING_FEAT, "")
            .replace(BARE_EDITION_NOISE, "")
            .replace(TRAILING_ADVISORY, "")
            .replace(NON_ALNUM_UNICODE, " ")
            .replace(MULTI_SPACE, " ")
            .trim()

    fun trackKey(t: Track): String {
        val durBucket = (t.durationSec + 1) / 2
        return "${normalizeText(t.artist)}|${normalizeText(t.album)}|${normalizeText(t.title)}|$durBucket"
    }

    fun albumKey(a: Album): String =
        "${normalizeText(a.artist)}|${normalizeText(a.name)}|${a.year ?: 0}"

    fun isLossless(suffix: String?): Boolean =
        suffix?.trim()?.lowercase(Locale.ROOT) in LOSSLESS_SUFFIXES

    fun qualityScore(track: Track): Int {
        val br = track.bitRate?.takeIf { it > 0 }
        return when {
            isLossless(track.suffix) -> 10_000 + (br ?: 1_000)
            br != null -> br
            else -> 0
        }
    }

    fun isSimilarQuality(a: Track, b: Track): Boolean {
        val losslessA = isLossless(a.suffix)
        val losslessB = isLossless(b.suffix)
        if (losslessA && losslessB) return true
        if (losslessA != losslessB) return false
        val brA = a.bitRate?.takeIf { it > 0 } ?: 0
        val brB = b.bitRate?.takeIf { it > 0 } ?: 0
        if (brA == 0 && brB == 0) return true
        if (brA == 0 || brB == 0) return false
        return abs(brA - brB) <= BITRATE_SIMILARITY_KBPS
    }

    fun deduplicateTracks(
        tracks: List<Track>,
        profilePriorities: Map<String, Int> = emptyMap(),
    ): List<Track> {
        if (tracks.size <= 1) return tracks
        val primaryGroups = LinkedHashMap<String, MutableList<IndexedTrack>>(tracks.size)
        for (track in tracks) {
            val indexed = IndexedTrack(
                track = track,
                artistNorm = normalizeText(track.artist),
                albumNorm = normalizeText(track.album),
                titleNorm = normalizeText(track.title),
            )
            val durBucket = (track.durationSec + 1) / 2
            val key = "${indexed.artistNorm}|${indexed.albumNorm}|${indexed.titleNorm}|$durBucket"
            primaryGroups.getOrPut(key) { mutableListOf() }.add(indexed)
        }
        val mergedGroups = ArrayList<MutableList<IndexedTrack>>(primaryGroups.size)
        val clustersByArtistTitle = HashMap<String, MutableList<MutableList<IndexedTrack>>>(primaryGroups.size)
        for (group in primaryGroups.values) {
            val rep = group[0]
            val existingClusters = if (rep.titleNorm.isNotEmpty()) {
                clustersByArtistTitle[rep.artistTitleKey]
            } else {
                null
            }
            val target = existingClusters?.firstOrNull { cluster ->
                group.all { g -> cluster.all { c -> canFuzzyMerge(g, c) } }
            }
            if (target != null) {
                target.addAll(group)
            } else {
                val newCluster = ArrayList(group)
                mergedGroups.add(newCluster)
                if (rep.titleNorm.isNotEmpty()) {
                    clustersByArtistTitle.getOrPut(rep.artistTitleKey) { mutableListOf() }.add(newCluster)
                }
            }
        }
        return mergedGroups.map { candidates ->
            if (candidates.size == 1) candidates[0].track
            else pickBestTrack(candidates, profilePriorities)
        }
    }

    fun deduplicateAlbums(
        albums: List<Album>,
        profilePriorities: Map<String, Int> = emptyMap(),
        albumQualityScores: Map<String, Int> = emptyMap(),
    ): List<Album> {
        if (albums.size <= 1) return albums
        val groups = LinkedHashMap<String, MutableList<Album>>(albums.size)
        for (album in albums) {
            groups.getOrPut(albumKey(album)) { mutableListOf() }.add(album)
        }
        return groups.values.map { candidates ->
            if (candidates.size == 1) candidates[0]
            else pickBestAlbum(candidates, profilePriorities, albumQualityScores)
        }
    }

    private class IndexedTrack(
        val track: Track,
        val artistNorm: String,
        val albumNorm: String,
        val titleNorm: String,
    ) {
        val artistTitleKey: String get() = "$artistNorm|$titleNorm"
        val isUnknownAlbum: Boolean get() = isUnknownOrBlankAlbumNorm(albumNorm)
    }

    private fun isUnknownOrBlankAlbumNorm(albumNorm: String): Boolean =
        albumNorm.isEmpty() || albumNorm == "unknown album"

    private fun canFuzzyMerge(a: IndexedTrack, b: IndexedTrack): Boolean {
        val albumMatches = a.albumNorm == b.albumNorm || a.isUnknownAlbum || b.isUnknownAlbum
        if (!albumMatches) return false
        val durA = a.track.durationSec
        val durB = b.track.durationSec
        return durA <= 0 || durB <= 0 || abs(durA - durB) <= DURATION_TOLERANCE_SEC
    }

    private fun pickBestTrack(
        candidates: List<IndexedTrack>,
        profilePriorities: Map<String, Int>,
    ): Track {
        val lossless = candidates.filter { isLossless(it.track.suffix) }
        val topTier: List<IndexedTrack> = when {
            lossless.isNotEmpty() -> lossless
            else -> {
                val knownLossy = candidates.filter { (it.track.bitRate ?: 0) > 0 }
                if (knownLossy.isNotEmpty()) {
                    val maxBr = knownLossy.maxOf { it.track.bitRate ?: 0 }
                    knownLossy.filter { maxBr - (it.track.bitRate ?: 0) <= BITRATE_SIMILARITY_KBPS }
                } else {
                    candidates
                }
            }
        }
        val tieBreak = trackTieBreakComparator(profilePriorities)
        val winner = topTier.minWith { a, b -> tieBreak.compare(a.track, b.track) }
        return enrichTrack(winner, candidates, tieBreak)
    }

    private fun enrichTrack(
        winner: IndexedTrack,
        candidates: List<IndexedTrack>,
        tieBreak: Comparator<Track>,
    ): Track {
        var durationSec = winner.track.durationSec
        var album = winner.track.album
        var albumUnknown = winner.isUnknownAlbum
        var coverArt = winner.track.coverArt
        if (durationSec > 0 && !albumUnknown && !coverArt.isNullOrBlank()) {
            return winner.track
        }
        val orderedLosers = candidates
            .filter { it !== winner }
            .sortedWith { a, b -> tieBreak.compare(a.track, b.track) }
        for (candidate in orderedLosers) {
            if (durationSec <= 0 && candidate.track.durationSec > 0) {
                durationSec = candidate.track.durationSec
            }
            if (albumUnknown && !candidate.isUnknownAlbum) {
                album = candidate.track.album
                albumUnknown = false
            }
            if (coverArt.isNullOrBlank() && !candidate.track.coverArt.isNullOrBlank()) {
                coverArt = candidate.track.coverArt
            }
            if (durationSec > 0 && !albumUnknown && !coverArt.isNullOrBlank()) {
                break
            }
        }
        return if (durationSec == winner.track.durationSec && album == winner.track.album && coverArt == winner.track.coverArt) {
            winner.track
        } else {
            winner.track.copy(
                durationSec = durationSec,
                album = album,
                coverArt = coverArt,
            )
        }
    }

    private fun pickBestAlbum(
        candidates: List<Album>,
        profilePriorities: Map<String, Int>,
        albumQualityScores: Map<String, Int>,
    ): Album {
        val scored = candidates.filter { (albumQualityScores[it.id] ?: 0) > 0 }
        val pool: List<Album> = if (scored.isNotEmpty()) {
            val maxScore = scored.maxOf { albumQualityScores[it.id] ?: 0 }
            val threshold = if (maxScore >= 10_000) Int.MAX_VALUE else BITRATE_SIMILARITY_KBPS
            scored.filter { candidate ->
                val s = albumQualityScores[candidate.id] ?: 0
                if (maxScore >= 10_000) s >= 10_000 else maxScore - s <= threshold
            }
        } else {
            val maxSongs = candidates.maxOf { it.songCount }
            candidates.filter { it.songCount == maxSongs }
        }
        return pool.minWith(albumTieBreakComparator(profilePriorities))
    }

    private fun trackTieBreakComparator(profilePriorities: Map<String, Int>): Comparator<Track> =
        compareBy<Track>(
            { priorityOf(it.sourceProfileId ?: GlobalId.profileIdOrNull(it.id), profilePriorities) },
            { it.sourceProfileId ?: GlobalId.profileIdOrNull(it.id) ?: "" },
            { GlobalId.rawId(it.id) },
        )

    private fun albumTieBreakComparator(profilePriorities: Map<String, Int>): Comparator<Album> =
        compareBy<Album>(
            { priorityOf(it.sourceProfileId ?: GlobalId.profileIdOrNull(it.id), profilePriorities) },
            { it.sourceProfileId ?: GlobalId.profileIdOrNull(it.id) ?: "" },
            { GlobalId.rawId(it.id) },
        )

    private fun priorityOf(profileId: String?, profilePriorities: Map<String, Int>): Int =
        if (profileId != null) profilePriorities[profileId] ?: Int.MAX_VALUE else Int.MAX_VALUE
}
