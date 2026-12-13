/*
 * VANSYC | Leovan Studio (Mhmmd Sofandi)
 * Based on Metrolist Project (GPL-3.0) | See LICENSE and git history for contributors.
 */

package com.metrolist.android.posterr

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.Surface
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

data class LiveExportResult(
    val file: File,
    val mediaStoreUri: Uri?,
    val isMotionPhoto: Boolean,
    val audioIncluded: Boolean,
)

/**
 * Hardware-accelerated Motion Photo (Live Photo .jpg) and Story Clip (.mp4) encoder for
 * VANSYC Posterr Live Mode. Supports smooth floating Liquid Glass cards, live lyric player
 * frames, and trimmed custom device audio muxing using standard Android MediaCodec/MediaMuxer.
 */
object PosterrLiveEncoder {
    private const val VIDEO_FPS = 24
    private const val VIDEO_BITRATE = 4_500_000
    private const val AUDIO_BITRATE = 128_000
    private const val MAX_EXPORT_EDGE = 960
    private const val CODEC_TIMEOUT_US = 10_000L

    fun probeAudioDurationMs(
        context: Context,
        uri: Uri,
    ): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun resolveAudioDisplayName(
        context: Context,
        uri: Uri,
    ): String {
        val fromCursor =
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (col >= 0) cursor.getString(col) else null
                    } else {
                        null
                    }
                }
            }.getOrNull()
        val raw =
            fromCursor
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "Custom Audio"
        return raw.substringBeforeLast('.').ifBlank { "Custom Audio" }
    }

    private fun alignTo16(value: Int): Int = ((value / 16) * 16).coerceAtLeast(320)

    private fun shareCacheDir(context: Context): File =
        File(context.cacheDir, "images").apply { mkdirs() }

    private fun resolveAlignedExportSize(
        photo: Bitmap,
        aspectRatio: PosterrAspectRatio,
    ): Pair<Int, Int> {
        val (w, h) =
            PosterrCompositor.resolveOutputDimensions(
                photoWidth = photo.width,
                photoHeight = photo.height,
                aspectRatio = aspectRatio,
                maxEdge = MAX_EXPORT_EDGE,
            )
        return alignTo16(w) to alignTo16(h)
    }

    suspend fun exportLivePhotoToGallery(
        context: Context,
        originalPhoto: Bitmap,
        foregroundCutout: Bitmap?,
        cards: List<PosterrCardModel>,
        tuning: PosterrBackgroundTuning,
        textOverlays: List<PosterrTextOverlay>,
        liveConfig: PosterrLiveConfig,
        saveToGallery: Boolean = true,
        onProgress: (Float) -> Unit = {},
    ): LiveExportResult =
        withContext(Dispatchers.Default) {
            val outDir = shareCacheDir(context)
            val timestamp = System.currentTimeMillis()
            val tempMp4 = File(outDir, "tmp_vansyc_live_$timestamp.mp4")
            val finalJpg = File(outDir, "MVIMG_VANSYC_LivePoster_$timestamp.jpg")
            val (outW, outH) = resolveAlignedExportSize(originalPhoto, tuning.aspectRatio)
            val cleanTuning = tuning.copy(showMaskOverlay = false)
            val activeLive = liveConfig.copy(enabled = true)

            try {
                val audioIncluded =
                    renderLiveMp4Internal(
                        context = context,
                        originalPhoto = originalPhoto,
                        foregroundCutout = foregroundCutout,
                        cards = cards,
                        tuning = cleanTuning,
                        textOverlays = textOverlays,
                        liveConfig = activeLive,
                        outW = outW,
                        outH = outH,
                        outputMp4 = tempMp4,
                        onProgress = { onProgress((it * 0.88f).coerceIn(0f, 0.88f)) },
                    )

                val heroBitmap =
                    PosterrCompositor.renderComposite(
                        originalPhoto = originalPhoto,
                        foregroundCutout = foregroundCutout,
                        cards = cards,
                        tuning = cleanTuning,
                        outputWidth = outW,
                        outputHeight = outH,
                        textOverlays = textOverlays,
                        animationTimeSec = 0f,
                        liveConfig = activeLive,
                    )
                onProgress(0.92f)

                try {
                    buildMotionPhotoJpeg(
                        heroBitmap = heroBitmap,
                        mp4File = tempMp4,
                        outputFile = finalJpg,
                    )
                    val label = cards.firstOrNull()?.title?.let { "Live $it" } ?: "Live Poster"
                    PosterrProjectStore.archivePoster(context, heroBitmap, label)
                } finally {
                    heroBitmap.recycle()
                }

                val galleryUri =
                    if (saveToGallery) {
                        insertMotionPhotoIntoMediaStore(context, finalJpg)
                    } else {
                        null
                    }
                onProgress(1f)
                LiveExportResult(
                    file = finalJpg,
                    mediaStoreUri = galleryUri,
                    isMotionPhoto = true,
                    audioIncluded = audioIncluded,
                )
            } finally {
                runCatching { tempMp4.delete() }
            }
        }

    suspend fun exportStoryClipToGallery(
        context: Context,
        originalPhoto: Bitmap,
        foregroundCutout: Bitmap?,
        cards: List<PosterrCardModel>,
        tuning: PosterrBackgroundTuning,
        textOverlays: List<PosterrTextOverlay>,
        liveConfig: PosterrLiveConfig,
        saveToGallery: Boolean = true,
        onProgress: (Float) -> Unit = {},
    ): LiveExportResult =
        withContext(Dispatchers.Default) {
            val outDir = shareCacheDir(context)
            val timestamp = System.currentTimeMillis()
            val finalMp4 = File(outDir, "VANSYC_LivePoster_$timestamp.mp4")
            val (outW, outH) = resolveAlignedExportSize(originalPhoto, tuning.aspectRatio)
            val cleanTuning = tuning.copy(showMaskOverlay = false)
            val activeLive = liveConfig.copy(enabled = true)

            val audioIncluded =
                renderLiveMp4Internal(
                    context = context,
                    originalPhoto = originalPhoto,
                    foregroundCutout = foregroundCutout,
                    cards = cards,
                    tuning = cleanTuning,
                    textOverlays = textOverlays,
                    liveConfig = activeLive,
                    outW = outW,
                    outH = outH,
                    outputMp4 = finalMp4,
                    onProgress = { onProgress((it * 0.90f).coerceIn(0f, 0.90f)) },
                )

            val heroBitmap =
                PosterrCompositor.renderComposite(
                    originalPhoto = originalPhoto,
                    foregroundCutout = foregroundCutout,
                    cards = cards,
                    tuning = cleanTuning,
                    outputWidth = outW,
                    outputHeight = outH,
                    textOverlays = textOverlays,
                    animationTimeSec = 0f,
                    liveConfig = activeLive,
                )
            try {
                val label = cards.firstOrNull()?.title?.let { "Live $it" } ?: "Live Poster"
                PosterrProjectStore.archivePoster(context, heroBitmap, label)
            } finally {
                heroBitmap.recycle()
            }

            val galleryUri =
                if (saveToGallery) {
                    insertVideoIntoMediaStore(context, finalMp4)
                } else {
                    null
                }
            onProgress(1f)
            LiveExportResult(
                file = finalMp4,
                mediaStoreUri = galleryUri,
                isMotionPhoto = false,
                audioIncluded = audioIncluded,
            )
        }

    fun shareLiveFile(
        context: Context,
        file: File,
        mimeType: String,
        title: String,
    ) {
        val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(intent, title))
    }

    /**
     * Packages a high-res JPEG hero frame + XMP Motion Photo / MicroVideo metadata + appended MP4
     * stream so Android galleries (Google Photos, HyperOS, Samsung, Pixel) recognize it as a
     * native Live Photo / Motion Photo (.jpg).
     */
    fun buildMotionPhotoJpeg(
        heroBitmap: Bitmap,
        mp4File: File,
        outputFile: File,
    ): File {
        val jpegBuffer = ByteArrayOutputStream()
        heroBitmap.compress(Bitmap.CompressFormat.JPEG, 95, jpegBuffer)
        val jpegBytes = jpegBuffer.toByteArray()
        require(jpegBytes.size > 4 && jpegBytes[0] == 0xFF.toByte() && jpegBytes[1] == 0xD8.toByte()) {
            "Invalid JPEG header generated for Motion Photo"
        }

        val mp4Length = mp4File.length()
        val xmpXml =
            buildString {
                append("""<x:xmpmeta xmlns:x="adobe:ns:meta/" x:xmptk="VANSYC Posterr">""")
                append("""<rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">""")
                append(
                    """<rdf:Description rdf:about="" """ +
                        """xmlns:GCamera="http://ns.google.com/photos/1.0/camera/" """ +
                        """xmlns:Container="http://ns.google.com/photos/1.0/container/" """ +
                        """xmlns:Item="http://ns.google.com/photos/1.0/container/item/" """ +
                        """GCamera:MotionPhoto="1" """ +
                        """GCamera:MotionPhotoVersion="1" """ +
                        """GCamera:MotionPhotoPresentationTimestampUs="0" """ +
                        """GCamera:MicroVideo="1" """ +
                        """GCamera:MicroVideoVersion="1" """ +
                        """GCamera:MicroVideoOffset="$mp4Length" """ +
                        """GCamera:MicroVideoPresentationTimestampUs="0">""",
                )
                append("""<Container:Directory><rdf:Seq>""")
                append(
                    """<rdf:li rdf:parseType="Resource"><Container:Item """ +
                        """Item:Mime="image/jpeg" Item:Semantic="Primary" Item:Length="0" Item:Padding="0"/></rdf:li>""",
                )
                append(
                    """<rdf:li rdf:parseType="Resource"><Container:Item """ +
                        """Item:Mime="video/mp4" Item:Semantic="MotionPhoto" Item:Length="$mp4Length" Item:Padding="0"/></rdf:li>""",
                )
                append("""</rdf:Seq></Container:Directory>""")
                append("""</rdf:Description></rdf:RDF></x:xmpmeta>""")
            }

        val headerBytes = "http://ns.adobe.com/xap/1.0/\u0000".toByteArray(StandardCharsets.UTF_8)
        val xmpBytes = xmpXml.toByteArray(StandardCharsets.UTF_8)
        val app1PayloadLen = headerBytes.size + xmpBytes.size + 2

        FileOutputStream(outputFile).use { out ->
            // JPEG SOI
            out.write(0xFF)
            out.write(0xD8)
            // XMP APP1 segment
            out.write(0xFF)
            out.write(0xE1)
            out.write((app1PayloadLen shr 8) and 0xFF)
            out.write(app1PayloadLen and 0xFF)
            out.write(headerBytes)
            out.write(xmpBytes)
            // Remaining JPEG body
            out.write(jpegBytes, 2, jpegBytes.size - 2)
            // Appended Motion Photo MP4 payload
            FileInputStream(mp4File).use { mp4In ->
                val chunk = ByteArray(16 * 1024)
                while (true) {
                    val read = mp4In.read(chunk)
                    if (read <= 0) break
                    out.write(chunk, 0, read)
                }
            }
            out.flush()
        }
        return outputFile
    }

    private fun renderLiveMp4Internal(
        context: Context,
        originalPhoto: Bitmap,
        foregroundCutout: Bitmap?,
        cards: List<PosterrCardModel>,
        tuning: PosterrBackgroundTuning,
        textOverlays: List<PosterrTextOverlay>,
        liveConfig: PosterrLiveConfig,
        outW: Int,
        outH: Int,
        outputMp4: File,
        onProgress: (Float) -> Unit,
    ): Boolean {
        val durationSec = liveConfig.durationSec.coerceIn(4, 15)
        val totalFrames = durationSec * VIDEO_FPS
        val durationUs = durationSec * 1_000_000L

        val trimmedAudioFile =
            liveConfig.audioUri?.let { uri ->
                prepareTrimmedAacAudioFile(
                    context = context,
                    audioUri = uri,
                    startMs = liveConfig.audioStartMs,
                    durationSec = durationSec,
                    outDir = outputMp4.parentFile ?: shareCacheDir(context),
                )
            }
        onProgress(0.12f)

        val videoFormat =
            MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(outputMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var audioExtractor: MediaExtractor? = null
        var audioSourceFormat: MediaFormat? = null
        var audioIncluded = false

        if (trimmedAudioFile != null && trimmedAudioFile.exists() && trimmedAudioFile.length() > 0L) {
            runCatching {
                val extractor = MediaExtractor()
                extractor.setDataSource(trimmedAudioFile.absolutePath)
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        extractor.selectTrack(i)
                        audioExtractor = extractor
                        audioSourceFormat = fmt
                        break
                    }
                }
                if (audioExtractor == null) extractor.release()
            }
        }

        val frameBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val frameCanvas = Canvas(frameBitmap)
        val bufferInfo = MediaCodec.BufferInfo()
        var inputSurface: Surface? = null
        var muxerStarted = false
        var videoTrackIndex = -1
        var audioTrackIndex = -1
        var encodedVideoFrames = 0L

        try {
            encoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    encoder.signalEndOfInputStream()
                }
                while (true) {
                    val outIndex = encoder.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                videoTrackIndex = muxer.addTrack(encoder.outputFormat)
                                val aFmt = audioSourceFormat
                                if (aFmt != null) {
                                    audioTrackIndex = muxer.addTrack(aFmt)
                                }
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIndex >= 0 -> {
                            val encodedData = encoder.getOutputBuffer(outIndex)
                            if (encodedData != null) {
                                val isCodecConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                                if (!isCodecConfig && bufferInfo.size > 0 && muxerStarted) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    bufferInfo.presentationTimeUs = encodedVideoFrames * 1_000_000L / VIDEO_FPS
                                    encodedVideoFrames++
                                    muxer.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                                }
                            }
                            encoder.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            val surface = requireNotNull(inputSurface)
            for (frameIdx in 0 until totalFrames) {
                val timeSec = frameIdx.toFloat() / VIDEO_FPS.toFloat()
                PosterrCompositor.renderCompositeIntoCanvas(
                    canvas = frameCanvas,
                    resolvedW = outW,
                    resolvedH = outH,
                    originalPhoto = originalPhoto,
                    foregroundCutout = foregroundCutout,
                    cards = cards,
                    tuning = tuning,
                    textOverlays = textOverlays,
                    animationTimeSec = timeSec,
                    liveConfig = liveConfig,
                )
                val surfaceCanvas = surface.lockCanvas(null)
                try {
                    surfaceCanvas.drawBitmap(frameBitmap, 0f, 0f, null)
                } finally {
                    surface.unlockCanvasAndPost(surfaceCanvas)
                }
                drainEncoder(endOfStream = false)
                onProgress(0.12f + 0.80f * ((frameIdx + 1).toFloat() / totalFrames.toFloat()))
            }

            drainEncoder(endOfStream = true)

            // Mux pre-trimmed AAC audio track cleanly up to clip duration
            val aExt = audioExtractor
            if (muxerStarted && audioTrackIndex >= 0 && aExt != null) {
                val sampleBuf = ByteBuffer.allocate(256 * 1024)
                val audioInfo = MediaCodec.BufferInfo()
                var basePts = -1L
                while (true) {
                    sampleBuf.clear()
                    val size = aExt.readSampleData(sampleBuf, 0)
                    if (size < 0) break
                    val pts = aExt.sampleTime
                    if (basePts < 0L) basePts = pts
                    val relPts = (pts - basePts).coerceAtLeast(0L)
                    if (relPts > durationUs) break
                    audioInfo.offset = 0
                    audioInfo.size = size
                    audioInfo.presentationTimeUs = relPts
                    audioInfo.flags = aExt.sampleFlags
                    muxer.writeSampleData(audioTrackIndex, sampleBuf, audioInfo)
                    audioIncluded = true
                    aExt.advance()
                }
            }
            onProgress(1f)
            return audioIncluded
        } finally {
            runCatching { frameBitmap.recycle() }
            runCatching { inputSurface?.release() }
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { audioExtractor?.release() }
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
            runCatching { trimmedAudioFile?.delete() }
        }
    }

    /**
     * Produces a clean trimmed AAC (.m4a) clip starting at [startMs] for [durationSec] seconds.
     * Uses direct stream copy when the source is already AAC, and MediaCodec decode->AAC-LC
     * transcode for MP3, OGG, Opus, WAV, or FLAC files.
     */
    private fun prepareTrimmedAacAudioFile(
        context: Context,
        audioUri: Uri,
        startMs: Long,
        durationSec: Int,
        outDir: File,
    ): File? =
        runCatching {
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, audioUri, null)
                var trackIdx = -1
                var sourceFormat: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        trackIdx = i
                        sourceFormat = fmt
                        break
                    }
                }
                if (trackIdx < 0 || sourceFormat == null) return@runCatching null
                extractor.selectTrack(trackIdx)
                val mime = sourceFormat.getString(MediaFormat.KEY_MIME).orEmpty()
                val startUs = startMs.coerceAtLeast(0L) * 1000L
                val durationUs = durationSec.coerceIn(4, 15) * 1_000_000L
                val outFile = File(outDir, "tmp_vansyc_audio_${System.currentTimeMillis()}.m4a")

                if (mime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)) {
                    val copied = copyAacSegment(extractor, sourceFormat, startUs, durationUs, outFile)
                    if (copied) outFile else {
                        outFile.delete()
                        null
                    }
                } else {
                    val transcoded = transcodeToAacSegment(extractor, sourceFormat, mime, startUs, durationUs, outFile)
                    if (transcoded) outFile else {
                        outFile.delete()
                        null
                    }
                }
            } finally {
                runCatching { extractor.release() }
            }
        }.getOrNull()

    private fun copyAacSegment(
        extractor: MediaExtractor,
        sourceFormat: MediaFormat,
        startUs: Long,
        durationUs: Long,
        outFile: File,
    ): Boolean {
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var started = false
        var wroteAny = false
        return try {
            val trackIndex = muxer.addTrack(sourceFormat)
            muxer.start()
            started = true
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            val buffer = ByteBuffer.allocate(256 * 1024)
            val info = MediaCodec.BufferInfo()
            var basePts = -1L
            while (true) {
                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val pts = extractor.sampleTime
                if (pts < startUs && basePts < 0L) {
                    extractor.advance()
                    continue
                }
                if (basePts < 0L) basePts = pts
                val relPts = (pts - basePts).coerceAtLeast(0L)
                if (relPts > durationUs) break
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = relPts
                info.flags = extractor.sampleFlags
                muxer.writeSampleData(trackIndex, buffer, info)
                wroteAny = true
                extractor.advance()
            }
            wroteAny
        } finally {
            if (started) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun transcodeToAacSegment(
        extractor: MediaExtractor,
        sourceFormat: MediaFormat,
        mime: String,
        startUs: Long,
        durationUs: Long,
        outFile: File,
    ): Boolean {
        val decoder = MediaCodec.createDecoderByType(mime)
        var encoder: MediaCodec? = null
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        var audioTrackIndex = -1
        var wroteAny = false
        var sampleRate =
            if (sourceFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                sourceFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                44_100
            }
        var channelCount =
            if (sourceFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                sourceFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
            } else {
                2
            }

        fun ensureEncoderStarted(): MediaCodec {
            encoder?.let { return it }
            val aacFmt =
                MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channelCount).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, AUDIO_BITRATE)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32 * 1024)
                }
            return MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).also { enc ->
                enc.configure(aacFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                enc.start()
                encoder = enc
            }
        }

        val decInfo = MediaCodec.BufferInfo()
        val encInfo = MediaCodec.BufferInfo()

        fun drainAudioEncoder(
            enc: MediaCodec,
            drainAll: Boolean,
        ) {
            while (true) {
                val outIdx = enc.dequeueOutputBuffer(encInfo, CODEC_TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!drainAll) break
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            audioTrackIndex = muxer.addTrack(enc.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = enc.getOutputBuffer(outIdx)
                        val isConfig = (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                        if (outBuf != null && !isConfig && encInfo.size > 0 && muxerStarted) {
                            outBuf.position(encInfo.offset)
                            outBuf.limit(encInfo.offset + encInfo.size)
                            muxer.writeSampleData(audioTrackIndex, outBuf, encInfo)
                            wroteAny = true
                        }
                        enc.releaseOutputBuffer(outIdx, false)
                        if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }
        }

        return try {
            decoder.configure(sourceFormat, null, null, 0)
            decoder.start()
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            var inputDone = false
            var decoderDone = false
            var totalPcmFramesWritten = 0L
            val endUs = startUs + durationUs

            while (!decoderDone) {
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val readSize = extractor.readSampleData(inBuf, 0)
                            val sampleTime = extractor.sampleTime
                            if (readSize < 0 || sampleTime > endUs + 250_000L) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, readSize, sampleTime, extractor.sampleFlags)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(decInfo, CODEC_TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = decoder.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
                        }
                    }
                    outIdx >= 0 -> {
                        val pcmBuf = decoder.getOutputBuffer(outIdx)
                        val reachedEos = (decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        if (pcmBuf != null && decInfo.size > 0 && decInfo.presentationTimeUs >= startUs) {
                            val enc = ensureEncoderStarted()
                            val bytesPerFrame = channelCount * 2
                            val pcmBytes = ByteArray(decInfo.size)
                            pcmBuf.position(decInfo.offset)
                            pcmBuf.get(pcmBytes)

                            var offset = 0
                            while (offset < pcmBytes.size) {
                                val currentPtsUs = totalPcmFramesWritten * 1_000_000L / sampleRate.coerceAtLeast(8000)
                                if (currentPtsUs >= durationUs) {
                                    decoderDone = true
                                    break
                                }
                                val encInIdx = enc.dequeueInputBuffer(CODEC_TIMEOUT_US)
                                if (encInIdx >= 0) {
                                    val encInBuf = enc.getInputBuffer(encInIdx) ?: continue
                                    encInBuf.clear()
                                    val chunkLen = minOf(encInBuf.remaining(), pcmBytes.size - offset)
                                    encInBuf.put(pcmBytes, offset, chunkLen)
                                    enc.queueInputBuffer(encInIdx, 0, chunkLen, currentPtsUs, 0)
                                    totalPcmFramesWritten += (chunkLen / bytesPerFrame).coerceAtLeast(1)
                                    offset += chunkLen
                                }
                                drainAudioEncoder(enc, drainAll = false)
                            }
                        }
                        decoder.releaseOutputBuffer(outIdx, false)
                        if (reachedEos) decoderDone = true
                    }
                }
            }

            encoder?.let { enc ->
                val endPtsUs = totalPcmFramesWritten * 1_000_000L / sampleRate.coerceAtLeast(8000)
                var queuedEos = false
                for (attempt in 0 until 20) {
                    val encInIdx = enc.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (encInIdx >= 0) {
                        enc.queueInputBuffer(encInIdx, 0, 0, endPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        queuedEos = true
                        break
                    }
                    drainAudioEncoder(enc, drainAll = false)
                }
                if (queuedEos) {
                    drainAudioEncoder(enc, drainAll = true)
                }
            }
            wroteAny
        } finally {
            runCatching { decoder.stop() }
            runCatching { decoder.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun insertMotionPhotoIntoMediaStore(
        context: Context,
        motionPhotoFile: File,
    ): Uri? {
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, motionPhotoFile.name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VANSYC")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(motionPhotoFile).use { input ->
                input.copyTo(out)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }

    private fun insertVideoIntoMediaStore(
        context: Context,
        mp4File: File,
    ): Uri? {
        val values =
            ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, mp4File.name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VANSYC")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            FileInputStream(mp4File).use { input ->
                input.copyTo(out)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri
    }
}
