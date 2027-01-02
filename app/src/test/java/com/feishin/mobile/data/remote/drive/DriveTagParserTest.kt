package com.feishin.mobile.data.remote.drive

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DriveTagParserTest {

    private lateinit var server: MockWebServer
    private lateinit var coversDir: File

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        coversDir = Files.createTempDirectory("drive-tag-parser-test").toFile()
    }

    @After
    fun tearDown() {
        server.shutdown()
        coversDir.deleteRecursively()
    }

    // --- Ogg Opus & Vorbis ---

    @Test
    fun `opus head plus tail granule position computes duration with preSkip and bitrate`() {
        val preSkip = 3_120
        val targetDurationSec = 185L
        val granulePos = preSkip + (targetDurationSec * 48_000L) + 24_000L
        val fileSizeBytes = 3_700_000L // ~160 kbps for 185s

        val opusHead = ByteArray(19).apply {
            "OpusHead".toByteArray(StandardCharsets.ISO_8859_1).copyInto(this, 0)
            this[8] = 1 // version
            this[9] = 2 // channels
            putUint16LE(this, 10, preSkip)
            putUint32LE(this, 12, 48_000L)
        }
        val opusTags = buildVorbisCommentPayload(
            prefix = "OpusTags".toByteArray(StandardCharsets.ISO_8859_1),
            comments = listOf("TITLE=Night Drive", "ARTIST=Synth Unit", "ALBUM=Late"),
        )
        val headerBuf = buildOggPage(granulePos = 0L, headerType = 0x02, payload = opusHead) +
            buildOggPage(granulePos = 0L, headerType = 0x00, payload = opusTags)

        // First pass without tail has durationSec == 0
        val firstPass = DriveTagParser.parseOgg(headerBuf, fileSizeBytes)
        assertNotNull(firstPass)
        assertEquals(0, firstPass!!.durationSec)
        assertEquals("Night Drive", firstPass.title)

        // Tail page with granule position + fake "OggS" bytes inside payload should still resolve cleanly
        val eosPage = buildOggPage(
            granulePos = granulePos,
            headerType = 0x04,
            payload = "fakeOggSdata".toByteArray(StandardCharsets.ISO_8859_1),
        )
        val withTail = DriveTagParser.parseOgg(headerBuf, fileSizeBytes, tailBuffer = eosPage)
        assertNotNull(withTail)
        assertEquals(targetDurationSec.toInt(), withTail!!.durationSec)
        assertEquals(160, withTail.bitRateKbps)
    }

    @Test
    fun `vorbis vbr without nominal bitrate computes duration from tail granule position`() {
        val sampleRate = 44_100L
        val targetDurationSec = 240L
        val granulePos = targetDurationSec * sampleRate
        val fileSizeBytes = 6_000_000L // 200 kbps for 240s

        val vorbisId = ByteArray(30).apply {
            this[0] = 1
            "vorbis".toByteArray(StandardCharsets.ISO_8859_1).copyInto(this, 1)
            putUint32LE(this, 7, 0L) // version
            this[11] = 2 // channels
            putUint32LE(this, 12, sampleRate)
            putUint32LE(this, 16, 0L) // max bitrate
            putUint32LE(this, 20, 0L) // nominal bitrate = 0 (VBR)
            putUint32LE(this, 24, 0L) // min bitrate
        }
        val vorbisComments = buildVorbisCommentPayload(
            prefix = byteArrayOf(3) + "vorbis".toByteArray(StandardCharsets.ISO_8859_1),
            comments = listOf("TITLE=VBR Track", "ARTIST=Ogg Artist"),
        )
        val headerBuf = buildOggPage(granulePos = 0L, headerType = 0x02, payload = vorbisId) +
            buildOggPage(granulePos = 0L, headerType = 0x00, payload = vorbisComments)
        val tailBuf = buildOggPage(granulePos = granulePos, headerType = 0x04, payload = byteArrayOf(1, 2, 3, 4)) +
            // Trailing page with granule = -1 must be skipped in favor of positive granule page before it
            buildOggPage(granulePos = -1L, headerType = 0x04, payload = byteArrayOf(5, 6))

        val parsed = DriveTagParser.parseOgg(headerBuf, fileSizeBytes, tailBuffer = tailBuf)
        assertNotNull(parsed)
        assertEquals(targetDurationSec.toInt(), parsed!!.durationSec)
        assertEquals(200, parsed.bitRateKbps)
        assertEquals("VBR Track", parsed.title)
    }

    @Test
    fun `DriveRangeReader fetches tail range for opus files and recovers duration`() = runTest {
        val preSkip = 312
        val targetDurationSec = 120L
        val granulePos = preSkip + (targetDurationSec * 48_000L)
        val opusHead = ByteArray(19).apply {
            "OpusHead".toByteArray(StandardCharsets.ISO_8859_1).copyInto(this, 0)
            this[8] = 1
            this[9] = 2
            putUint16LE(this, 10, preSkip)
            putUint32LE(this, 12, 48_000L)
        }
        val opusTags = buildVorbisCommentPayload(
            prefix = "OpusTags".toByteArray(StandardCharsets.ISO_8859_1),
            comments = listOf("TITLE=Opus Stream", "ARTIST=Drive"),
        )
        val header = buildOggPage(0L, 0x02, opusHead) + buildOggPage(0L, 0x00, opusTags)
        val eos = buildOggPage(granulePos, 0x04, ByteArray(16))
        val fileBytes = header + ByteArray(200_000) + eos

        val ranges = mutableListOf<String>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val range = request.getHeader("Range") ?: ""
                ranges += range
                return serveRange(range, fileBytes)
            }
        }
        val reader = createReader()
        val result = reader.readTrackMetadata(
            profileId = "gd1",
            fileId = "opus-1",
            fileName = "song.opus",
            fileSizeBytes = fileBytes.size.toLong(),
            extractCoverArt = false,
        )

        assertEquals(targetDurationSec.toInt(), result.metadata.durationSec)
        assertTrue("Expected tail Range fetch, got $ranges", ranges.size >= 2)
        assertTrue("Expected bitrate > 0", (result.metadata.bitRate ?: 0) > 0)
    }

    // --- Oversized ID3v2 (>512 KB APIC) MPEG seek ---

    @Test
    fun `parseRawMpegAudioAtOffset reads Xing and CBR duration relative to id3EndOffset`() {
        // Xing header: MPEG1 Layer III, 44100 Hz, 1152 samples/frame, stereo (sideInfo = 32)
        val totalFrames = 7_656L // 7656 * 1152 / 44100 = 199s
        val xingFrame = ByteArray(256).apply {
            this[0] = 0xFF.toByte()
            this[1] = 0xFB.toByte()
            this[2] = 0x90.toByte() // 128 kbps, 44100 Hz
            this[3] = 0x00.toByte() // stereo -> sideInfo = 32
            "Xing".toByteArray(StandardCharsets.ISO_8859_1).copyInto(this, 36)
            putUint32BE(this, 40, 0x01L) // frames flag
            putUint32BE(this, 44, totalFrames)
        }
        val audioStart = 700_000L
        val fileSize = audioStart + 3_200_000L
        val xingTags = DriveTagParser.parseRawMpegAudioAtOffset(xingFrame, audioStart, fileSize)
        assertNotNull(xingTags)
        assertEquals(199, xingTags!!.durationSec)
        assertEquals(((3_200_000L * 8L) / (199L * 1000L)).toInt(), xingTags.bitRateKbps)

        // CBR fallback without Xing/VBRI excludes oversized ID3v2 header bytes
        val cbrFrame = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00.toByte()) + ByteArray(64)
        val cbrTags = DriveTagParser.parseRawMpegAudioAtOffset(cbrFrame, audioStart, audioStart + 1_600_000L)
        assertNotNull(cbrTags)
        assertEquals(100, cbrTags!!.durationSec)
        assertEquals(128, cbrTags.bitRateKbps)
    }

    @Test
    fun `DriveRangeReader seeks past oversized 600KB APIC header to parse MPEG duration`() = runTest {
        val apicPayload = ByteArray(600_000) { 0x11 }
        val frames = ByteArrayOutputStream().apply {
            write(id3TextFrame("TIT2", "Big Art Track"))
            write(id3TextFrame("TPE1", "Cover Artist"))
            write(id3ApicFrame(apicPayload))
        }.toByteArray()
        val id3Header = ByteArrayOutputStream().apply {
            write("ID3".toByteArray(StandardCharsets.ISO_8859_1))
            write(4)
            write(0)
            write(0)
            write(synchsafe32(frames.size))
            write(frames)
        }.toByteArray()

        // Valid 128 kbps CBR MPEG1 L3 audio of 1_600_000 bytes => 100s
        val audioBytes = ByteArray(1_600_000).apply {
            this[0] = 0xFF.toByte()
            this[1] = 0xFB.toByte()
            this[2] = 0x90.toByte()
            this[3] = 0x00.toByte()
        }
        val fileBytes = id3Header + audioBytes
        val audioStart = id3Header.size.toLong()

        val ranges = mutableListOf<String>()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val range = request.getHeader("Range") ?: ""
                ranges += range
                return serveRange(range, fileBytes)
            }
        }
        val reader = createReader()
        val result = reader.readTrackMetadata(
            profileId = "gd1",
            fileId = "big-apic-1",
            fileName = "big.mp3",
            fileSizeBytes = fileBytes.size.toLong(),
            extractCoverArt = false,
        )

        assertEquals("Big Art Track", result.metadata.title)
        assertEquals(100, result.metadata.durationSec)
        assertEquals(128, result.metadata.bitRate)
        assertTrue(
            "Expected targeted seek at id3EndOffset=$audioStart, got $ranges",
            ranges.any { it.startsWith("bytes=$audioStart-") },
        )
    }

    // --- Oversized MP4 moov partial mvhd duration ---

    @Test
    fun `oversized mp4 moov fetches partial peek and extracts mvhd duration while skipping covr`() = runTest {
        val mvhd = mp4Box(
            "mvhd",
            ByteArray(100).apply {
                this[0] = 0 // version 0
                putUint32BE(this, 12, 1_000L) // timescale
                putUint32BE(this, 16, 215_000L) // duration = 215s
            },
        )
        val hugeCovrPayload = ByteArray(5_000_000) // > MAX_MOOV_BYTES (4 MB)
        val declaredMoovSize = 8L + mvhd.size.toLong() + 8L + hugeCovrPayload.size.toLong()
        val moovHeader = ByteArray(8).apply {
            putUint32BE(this, 0, declaredMoovSize)
            "moov".toByteArray(StandardCharsets.ISO_8859_1).copyInto(this, 4)
        }
        val ftyp = mp4Box("ftyp", ByteArray(16))
        val mdat = mp4Box("mdat", ByteArray(128))
        val fileSize = ftyp.size.toLong() + mdat.size.toLong() + declaredMoovSize
        val moovOffset = ftyp.size.toLong() + mdat.size.toLong()

        val initialBuf = ftyp + mdat
        val truncatedMoovPrefix = (moovHeader + mvhd + ByteArray(200_000))
            .copyOfRange(0, Mp4TailMoovFetcher.MAX_OVERSIZED_MOOV_PEEK_BYTES.toInt())

        val fetchedRanges = mutableListOf<Pair<Long, Long>>()
        val moovResult = Mp4TailMoovFetcher.fetchMoov(initialBuf, fileSize) { start, end ->
            fetchedRanges += start to end
            if (start == moovOffset) {
                val len = (end - start + 1L).toInt()
                truncatedMoovPrefix.copyOfRange(0, len)
            } else {
                null
            }
        }

        assertNotNull(moovResult)
        assertTrue(moovResult!!.isTruncated)
        assertEquals(Mp4TailMoovFetcher.MAX_OVERSIZED_MOOV_PEEK_BYTES.toInt(), moovResult.moovBytes.size)
        assertEquals(
            listOf(
                moovOffset to (moovOffset + 15L),
                moovOffset to (moovOffset + Mp4TailMoovFetcher.MAX_OVERSIZED_MOOV_PEEK_BYTES - 1L),
            ),
            fetchedRanges,
        )

        val parsed = DriveTagParser.parseMp4Moov(moovResult.moovBytes, moovResult.moovOffset, fileSize)
        assertNotNull(parsed)
        assertEquals(215, parsed!!.durationSec)
        assertNull(parsed.embeddedArt)
    }

    @Test
    fun `truncated mp4 moov descends into trak mdia to recover mdhd when mvhd absent`() {
        val mdhd = mp4Box(
            "mdhd",
            ByteArray(24).apply {
                this[0] = 0
                putUint32BE(this, 12, 48_000L)
                putUint32BE(this, 16, 48_000L * 142L) // 142s
            },
        )
        // Declare trak/mdia/moov larger than buffer so partial container descent is exercised
        val mdiaHeader = ByteArray(8).apply {
            putUint32BE(this, 0, 5_000_000L)
            "mdia".toByteArray(StandardCharsets.ISO_8859_1).copyInto(this, 4)
        }
        val trakHeader = ByteArray(8).apply {
            putUint32BE(this, 0, 5_000_008L)
            "trak".toByteArray(StandardCharsets.ISO_8859_1).copyInto(this, 4)
        }
        val moovHeader = ByteArray(8).apply {
            putUint32BE(this, 0, 5_000_016L)
            "moov".toByteArray(StandardCharsets.ISO_8859_1).copyInto(this, 4)
        }
        val truncated = moovHeader + trakHeader + mdiaHeader + mdhd
        val parsed = DriveTagParser.parseMp4Moov(truncated, moovFileOffset = 0L, fileSizeBytes = 10_000_000L)
        assertNotNull(parsed)
        assertEquals(142, parsed!!.durationSec)
    }

    @Test
    fun `id3v2_4 footer flag skips 10-byte footer before mpeg header`() {
        val mpegFrame = cbrMp3Frame128kbps()
        val payloadSize = 16
        val header = byteArrayOf(
            'I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(),
            4, 0, 0x10, // footer flag set
        ) + synchsafe32(payloadSize)
        val body = ByteArray(payloadSize)
        val footer = "3DI".toByteArray(StandardCharsets.ISO_8859_1) + byteArrayOf(4, 0, 0x10) + synchsafe32(payloadSize)
        val totalTagSpan = header.size + body.size + footer.size
        val fileSize = totalTagSpan.toLong() + 160_000L // 10s @ 128kbps
        val buf = header + body + footer + mpegFrame

        val info = DriveTagParser.inspectId3v2Header(buf)
        assertNotNull(info)
        assertEquals(totalTagSpan.toLong(), info!!.totalTagSpanBytes)

        val parsed = DriveTagParser.parseId3v2(buf, fileSizeBytes = fileSize)
        assertNotNull(parsed)
        assertEquals(10, parsed!!.tags.durationSec)
    }

    @Test
    fun `id3v2_2 header skips v2_2 tag body and parses mpeg duration`() {
        val header = byteArrayOf(
            'I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(),
            2, 0, 0,
        ) + synchsafe32(12)
        val buf = header + ByteArray(12) + cbrMp3Frame128kbps()
        val fileSize = 10L + 12L + 320_000L // 20s @ 128kbps

        val parsed = DriveTagParser.parseId3v2(buf, fileSizeBytes = fileSize)
        assertNotNull(parsed)
        assertEquals(20, parsed!!.tags.durationSec)
    }

    @Test
    fun `id3v2-prefixed flac extracts duration via DriveRangeReader seek`() = runTest {
        // Fake ID3v2.4 header spanning 70 KB (> initial 64 KB buffer) followed by fLaC STREAMINFO
        val tagSize = 70_000
        val id3Header = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 4, 0, 0) +
            synchsafe32(tagSize)
        val streamInfo = ByteArray(34).apply {
            // 44100 Hz (20-bit starting at byte 10)
            this[10] = 0x0A
            this[11] = 0xC4.toByte()
            this[12] = 0x40
            // totalSamples = 44100 * 185 = 8_158_500 (0x00007C7D14)
            val totalSamples = 44_100L * 185L
            this[13] = ((totalSamples ushr 32) and 0x0F).toByte()
            this[14] = ((totalSamples ushr 24) and 0xFF).toByte()
            this[15] = ((totalSamples ushr 16) and 0xFF).toByte()
            this[16] = ((totalSamples ushr 8) and 0xFF).toByte()
            this[17] = (totalSamples and 0xFF).toByte()
        }
        val flacHeader = "fLaC".toByteArray(StandardCharsets.ISO_8859_1) +
            byteArrayOf(0x80.toByte(), 0x00, 0x00, 34) + streamInfo
        val fileBytes = id3Header + ByteArray(tagSize) + flacHeader + ByteArray(2048)

        val localServer = MockWebServer()
        localServer.start()
        try {
            localServer.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val m = Regex("""bytes=(\d+)-(\d+)""").matchEntire(request.getHeader("Range").orEmpty())
                        ?: return MockResponse().setResponseCode(400)
                    val s = m.groupValues[1].toLong()
                    val e = minOf(m.groupValues[2].toLong(), fileBytes.size.toLong() - 1L)
                    val slice = fileBytes.copyOfRange(s.toInt(), e.toInt() + 1)
                    return MockResponse()
                        .setResponseCode(206)
                        .addHeader("Content-Range", "bytes $s-$e/${fileBytes.size}")
                        .setBody(Buffer().write(slice))
                }
            }
            val reader = DriveRangeReader(
                client = OkHttpClient(),
                coversDirProvider = { coversDir },
                transcoder = DriveCoverTranscoder { _, _ -> null },
                fileUrlBuilder = { localServer.url("/file/$it").toString() },
            )
            val result = reader.readTrackMetadata(
                profileId = "gd1",
                fileId = "flac-id3",
                fileName = "song.flac",
                fileSizeBytes = fileBytes.size.toLong(),
                extractCoverArt = false,
            )
            assertEquals(185, result.metadata.durationSec)
        } finally {
            localServer.shutdown()
        }
    }

    @Test
    fun `wav container parses duration from fmt byteRate and data size`() {
        val sampleRate = 44100
        val byteRate = sampleRate * 2 * 2 // 176400 B/s
        val dataSize = byteRate * 95 // 95s
        val fmtChunk = "fmt ".toByteArray(StandardCharsets.ISO_8859_1) +
            int32LE(16) +
            byteArrayOf(1, 0, 2, 0) +
            int32LE(sampleRate) +
            int32LE(byteRate) +
            byteArrayOf(4, 0, 16, 0)
        val dataHeader = "data".toByteArray(StandardCharsets.ISO_8859_1) + int32LE(dataSize)
        val wav = "RIFF".toByteArray(StandardCharsets.ISO_8859_1) +
            int32LE(36 + dataSize) +
            "WAVE".toByteArray(StandardCharsets.ISO_8859_1) +
            fmtChunk + dataHeader + ByteArray(64)

        val parsed = DriveTagParser.parseWav(wav, fileSizeBytes = 44L + dataSize.toLong())
        assertNotNull(parsed)
        assertEquals(95, parsed!!.durationSec)
    }

    @Test
    fun `aiff container parses 80-bit extended sample rate and duration`() {
        // 44100.0 in IEEE 754 80-bit extended: exp = 16383 + 15 = 0x400E, mantissa = 0xAC44000000000000
        val sr80 = byteArrayOf(0x40, 0x0E, 0xAC.toByte(), 0x44, 0, 0, 0, 0, 0, 0)
        val numFrames = 44100L * 123L
        val commPayload = ByteArray(18).apply {
            this[0] = 0; this[1] = 2 // 2 channels
            putUint32BE(this, 2, numFrames)
            this[6] = 0; this[7] = 16 // 16-bit
            sr80.copyInto(this, 8)
        }
        val aiff = "FORM".toByteArray(StandardCharsets.ISO_8859_1) +
            byteArrayOf(0, 0, 0, 30) +
            "AIFF".toByteArray(StandardCharsets.ISO_8859_1) +
            "COMM".toByteArray(StandardCharsets.ISO_8859_1) +
            byteArrayOf(0, 0, 0, 18) + commPayload

        val parsed = DriveTagParser.parseAiff(aiff, fileSizeBytes = 10_000_000L)
        assertNotNull(parsed)
        assertEquals(123, parsed!!.durationSec)
    }

    @Test
    fun `adts aac raw stream estimates duration from consecutive frames`() {
        // 44100 Hz (idx 4), frameLen = 372 bytes -> avg = 372; 4 frames in buffer
        val frame = adtsFrame(sampleRateIdx = 4, frameLen = 372)
        val buf = frame + frame + frame + frame
        // Target ~100s: estFrames = 100 * 44100 / 1024 = 4306.64 -> fileSize ~= 4307 * 372
        val fileSize = 4307L * 372L
        val parsed = DriveTagParser.parseRawMpegAudioAtOffset(buf, audioStartFileOffset = 0L, fileSizeBytes = fileSize)
        assertNotNull(parsed)
        assertEquals(100, parsed!!.durationSec)
    }

    @Test
    fun `mp4 mvhd v0 unknown 0xFFFFFFFF sentinel falls back to mdhd`() {
        val mvhd = mp4Box(
            "mvhd",
            ByteArray(24).apply {
                this[0] = 0
                putUint32BE(this, 12, 1_000L)
                putUint32BE(this, 16, 0xFFFFFFFFL) // unknown sentinel
            },
        )
        val mdhd = mp4Box(
            "mdhd",
            ByteArray(24).apply {
                this[0] = 0
                putUint32BE(this, 12, 48_000L)
                putUint32BE(this, 16, 48_000L * 207L)
            },
        )
        val moov = mp4Box("moov", mvhd + mp4Box("trak", mp4Box("mdia", mdhd)))
        val parsed = DriveTagParser.parseMp4Moov(moov, moovFileOffset = 0L, fileSizeBytes = 5_000_000L)
        assertNotNull(parsed)
        assertEquals(207, parsed!!.durationSec)
    }

    private fun cbrMp3Frame128kbps(): ByteArray =
        byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00, 0x00, 0x00, 0x00, 0x00)

    private fun adtsFrame(sampleRateIdx: Int, frameLen: Int): ByteArray = ByteArray(frameLen).apply {
        this[0] = 0xFF.toByte()
        this[1] = 0xF1.toByte() // MPEG-4 ADTS, no CRC
        this[2] = (0x40 or ((sampleRateIdx and 0x0F) shl 2)).toByte() // AAC-LC
        this[3] = (0x80 or ((frameLen ushr 11) and 0x03)).toByte()
        this[4] = ((frameLen ushr 3) and 0xFF).toByte()
        this[5] = (((frameLen and 0x07) shl 5) or 0x1F).toByte()
        this[6] = 0xFC.toByte()
    }

    // --- Helpers ---

    private fun createReader() = DriveRangeReader(
        client = OkHttpClient(),
        coversDirProvider = { coversDir },
        transcoder = DriveCoverTranscoder { bytes, _ -> bytes },
        fileUrlBuilder = { id -> server.url("/drive/v3/files/$id?alt=media").toString() },
    )

    private fun serveRange(rangeHeader: String, data: ByteArray): MockResponse {
        val m = Regex("""bytes=(\d+)-(\d*)""").matchEntire(rangeHeader)
            ?: return MockResponse().setResponseCode(200).setBody(Buffer().write(data))
        val start = m.groupValues[1].toInt()
        val end = m.groupValues[2].toIntOrNull()?.coerceAtMost(data.lastIndex) ?: data.lastIndex
        val slice = data.copyOfRange(start, end + 1)
        return MockResponse()
            .setResponseCode(206)
            .addHeader("Content-Range", "bytes $start-$end/${data.size}")
            .setBody(Buffer().write(slice))
    }

    private fun buildOggPage(granulePos: Long, headerType: Int, payload: ByteArray): ByteArray {
        val segs = mutableListOf<Int>()
        var rem = payload.size
        while (rem >= 255) {
            segs += 255
            rem -= 255
        }
        segs += rem
        val out = ByteArrayOutputStream()
        out.write("OggS".toByteArray(StandardCharsets.ISO_8859_1))
        out.write(0) // version
        out.write(headerType)
        out.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(granulePos).array())
        out.write(ByteArray(12)) // serial + pageSeq + crc
        out.write(segs.size)
        segs.forEach { out.write(it) }
        out.write(payload)
        return out.toByteArray()
    }

    private fun buildVorbisCommentPayload(prefix: ByteArray, comments: List<String>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(prefix)
        val vendor = "test".toByteArray(StandardCharsets.UTF_8)
        out.write(int32LE(vendor.size))
        out.write(vendor)
        out.write(int32LE(comments.size))
        comments.forEach { c ->
            val b = c.toByteArray(StandardCharsets.UTF_8)
            out.write(int32LE(b.size))
            out.write(b)
        }
        return out.toByteArray()
    }

    private fun mp4Box(type: String, payload: ByteArray): ByteArray {
        val out = ByteArray(8 + payload.size)
        putUint32BE(out, 0, out.size.toLong())
        type.toByteArray(StandardCharsets.ISO_8859_1).copyInto(out, 4)
        payload.copyInto(out, 8)
        return out
    }

    private fun id3TextFrame(id: String, value: String): ByteArray {
        val payload = byteArrayOf(3) + value.toByteArray(StandardCharsets.UTF_8)
        return id.toByteArray(StandardCharsets.ISO_8859_1) + synchsafe32(payload.size) + byteArrayOf(0, 0) + payload
    }

    private fun id3ApicFrame(jpeg: ByteArray): ByteArray {
        val payload = byteArrayOf(0) + "image/jpeg".toByteArray(StandardCharsets.ISO_8859_1) + byteArrayOf(0, 3, 0) + jpeg
        return "APIC".toByteArray(StandardCharsets.ISO_8859_1) + synchsafe32(payload.size) + byteArrayOf(0, 0) + payload
    }

    private fun synchsafe32(value: Int): ByteArray = byteArrayOf(
        ((value shr 21) and 0x7F).toByte(),
        ((value shr 14) and 0x7F).toByte(),
        ((value shr 7) and 0x7F).toByte(),
        (value and 0x7F).toByte(),
    )

    private fun int32LE(value: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()

    private fun putUint16LE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    private fun putUint32LE(buf: ByteArray, offset: Int, value: Long) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun putUint32BE(buf: ByteArray, offset: Int, value: Long) {
        buf[offset] = ((value ushr 24) and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 3] = (value and 0xFF).toByte()
    }
}
