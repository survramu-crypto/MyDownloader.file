package com.mydownloader.app.core

import android.content.Context
import com.mydownloader.app.model.AudioContainer
import com.mydownloader.app.model.AudioQualityOption
import com.mydownloader.app.model.DownloadMediaType
import com.mydownloader.app.model.DownloadTaskSpec
import com.mydownloader.app.model.FetchedMediaInfo
import com.mydownloader.app.model.VideoContainer
import com.mydownloader.app.model.VideoQualityOption
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoFormat
import java.io.File
import kotlin.math.abs

object DownloaderManager {

    private val supportedVideoHeights = listOf(144, 360, 480, 720, 1080, 1440, 2160)
    private val supportedAudioBitrates = listOf(128, 192, 256, 320)

    /**
     * Fetches real on-device metadata using yt-dlp and builds exact available Music & Video options
     * with real estimated file sizes from the source formats.
     */
    fun fetchMetadata(context: Context, url: String): FetchedMediaInfo {
        val request = YoutubeDLRequest(url).apply {
            addOption("--no-playlist")
            addOption("--no-warnings")
            attachCookiesIfAvailable(context, this)
        }

        val info = YoutubeDL.getInstance().getInfo(request)
        val formats = info.formats.orEmpty()
        val duration = info.duration.coerceAtLeast(0)

        val audioFormats = formats.filter { isAudioStream(it) }
        val videoFormats = formats.filter { isVideoStream(it) && it.height > 0 }

        // Best audio stream size (used to calculate real merged Video + Audio size)
        val bestAudioSize = estimateBestAudioSize(audioFormats, duration)
        val maxSourceAudioKbps: Int = audioFormats
            .mapNotNull { it.tbr.toInt().takeIf { br -> br > 0 } }
            .maxOrNull() ?: 256

        // Build Music (Audio) options (128k, 192k, 256k [Best], 320k) filtered realistically
        val availableBitrates = supportedAudioBitrates.filter { bitrate ->
            bitrate <= maxSourceAudioKbps.coerceAtLeast(256) || maxSourceAudioKbps >= 256
        }.ifEmpty { listOf(128, 192, 256) }

        val audioOptions = availableBitrates.map { kbps ->
            val estSize = estimateAudioOptionSize(kbps, duration, audioFormats)
            AudioQualityOption(
                bitrateKbps = kbps,
                label = "${kbps}k",
                isBest = kbps == 256,
                estimatedBytes = estSize
            )
        }

        // Build Video options STRICTLY from resolutions actually provided by this URL
        val matchedVideoOptions = mutableListOf<VideoQualityOption>()
        for (targetHeight in supportedVideoHeights) {
            val matchingStreams = videoFormats.filter { fmt ->
                abs(fmt.height - targetHeight) <= resolutionTolerance(targetHeight)
            }
            if (matchingStreams.isNotEmpty()) {
                val h264Stream = matchingStreams
                    .filter { it.vcodec?.startsWith("avc1", ignoreCase = true) == true }
                    .maxByOrNull { estimateFormatSize(it, duration) }

                val preferredStream = h264Stream
                    ?: matchingStreams.maxByOrNull { estimateFormatSize(it, duration) }
                    ?: matchingStreams.first()

                val videoOnlySize = estimateFormatSize(preferredStream, duration)
                val includesAudio = !preferredStream.acodec.isNullOrBlank() &&
                    !preferredStream.acodec.equals("none", ignoreCase = true)
                val totalMergedEstimate = if (includesAudio) {
                    videoOnlySize
                } else {
                    videoOnlySize + bestAudioSize
                }

                val maxFps = matchingStreams.maxOfOrNull { it.fps.toInt() } ?: 30
                matchedVideoOptions.add(
                    VideoQualityOption(
                        height = targetHeight,
                        label = formatResolutionLabel(targetHeight),
                        fps = if (maxFps > 0) maxFps else 30,
                        estimatedBytes = totalMergedEstimate,
                        hasNativeH264 = h264Stream != null
                    )
                )
            }
        }

        // Fallback if a non-standard source only reports unusual heights (e.g. 540p or 720x1280)
        if (matchedVideoOptions.isEmpty() && videoFormats.isNotEmpty()) {
            val grouped = videoFormats
                .groupBy { it.height }
                .entries
                .sortedBy { it.key }
            grouped.forEach { (h, list) ->
                val best = list.maxByOrNull { estimateFormatSize(it, duration) } ?: list.first()
                val baseSize = estimateFormatSize(best, duration)
                val includesAudio = !best.acodec.isNullOrBlank() && !best.acodec.equals("none", ignoreCase = true)
                val bestFps = best.fps.toInt()
                matchedVideoOptions.add(
                    VideoQualityOption(
                        height = h,
                        label = "${h}p",
                        fps = bestFps.takeIf { it > 0 } ?: 30,
                        estimatedBytes = if (includesAudio) baseSize else baseSize + bestAudioSize,
                        hasNativeH264 = list.any { it.vcodec?.startsWith("avc1", ignoreCase = true) == true }
                    )
                )
            }
        }

        return FetchedMediaInfo(
            sourceUrl = url,
            title = info.title?.takeIf { it.isNotBlank() } ?: "Untitled Media",
            uploader = info.uploader?.takeIf { it.isNotBlank() } ?: "",
            thumbnailUrl = info.thumbnail,
            durationSeconds = duration,
            audioOptions = audioOptions,
            videoOptions = matchedVideoOptions.sortedByDescending { it.height }
        )
    }

    /**
     * Executes high-speed aria2c multi-connection download + FFmpeg audio/video merging.
     * Guarantees every video file has original sound merged directly inside the single video file.
     */
    fun executeDownload(
        context: Context,
        spec: DownloadTaskSpec,
        workDir: File,
        onProgress: (Float, Long, String) -> Unit
    ): File {
        val outputTemplate = File(workDir, "%(title).120B.%(ext)s").absolutePath
        val request = YoutubeDLRequest(spec.url).apply {
            addOption("--no-playlist")
            addOption("--no-mtime")
            addOption("--restrict-filenames")
            addOption("-o", outputTemplate)

            // High-speed multi-connection downloading with bundled aria2c
            addOption("--downloader", "libaria2c.so")
            addOption("--downloader-args", "aria2c:-x 16 -s 16 -k 1M --file-allocation=none --summary-interval=1")

            // Local Netscape cookies if user logged in via in-app WebView
            attachCookiesIfAvailable(context, this)

            when (spec.mediaType) {
                DownloadMediaType.AUDIO -> configureAudioRequest(this, spec)
                DownloadMediaType.VIDEO -> configureVideoRequest(this, spec)
            }
        }

        YoutubeDL.getInstance().execute(request, spec.id) { progress, etaInSeconds, line ->
            onProgress(progress, etaInSeconds, line)
        }

        // Locate the final merged media file inside workDir (ignoring temp/part/thumbnail leftovers)
        val ignoredExts = setOf("part", "ytdl", "aria2", "jpg", "jpeg", "png", "webp", "temp")
        val targetExt = if (spec.mediaType == DownloadMediaType.AUDIO) {
            spec.audioContainer.ext
        } else {
            spec.videoContainer.ext
        }

        val candidates = workDir.listFiles()
            ?.filter { it.isFile && it.length() > 0L && it.extension.lowercase() !in ignoredExts }
            .orEmpty()

        return candidates.firstOrNull { it.extension.equals(targetExt, ignoreCase = true) }
            ?: candidates.maxByOrNull { it.length() }
            ?: throw IllegalStateException("Download finished, but output media file was not found.")
    }

    private fun configureAudioRequest(request: YoutubeDLRequest, spec: DownloadTaskSpec) {
        request.addOption("-f", "bestaudio/best")
        request.addOption("--extract-audio")
        request.addOption("--audio-format", spec.audioContainer.ext)
        request.addOption("--audio-quality", "${spec.audioBitrateKbps}K")
        request.addOption("--embed-metadata")

        // MP3 and M4A containers support native embedded thumbnail cover art via FFmpeg
        if (spec.audioContainer == AudioContainer.MP3 || spec.audioContainer == AudioContainer.M4A) {
            request.addOption("--embed-thumbnail")
            request.addOption("--convert-thumbnails", "jpg")
        }
    }

    private fun configureVideoRequest(request: YoutubeDLRequest, spec: DownloadTaskSpec) {
        val h = spec.videoHeight
        when (spec.videoContainer) {
            VideoContainer.MP4 -> {
                // Prefer H.264 (avc1) video + AAC/M4A audio merged directly into a single MP4
                val selector =
                    "bestvideo[height<=$h][vcodec^=avc1]+bestaudio[ext=m4a]/" +
                        "bestvideo[height<=$h][vcodec^=avc1]+bestaudio/" +
                        "bestvideo[height<=$h]+bestaudio[ext=m4a]/" +
                        "bestvideo[height<=$h]+bestaudio/" +
                        "best[height<=$h][ext=mp4]/best[height<=$h]/best"
                request.addOption("-f", selector)
                request.addOption("-S", "vcodec:h264,acodec:aac,ext:mp4:m4a")
                request.addOption("--merge-output-format", "mp4")
                request.addOption("--remux-video", "mp4")
            }

            VideoContainer.WEBM -> {
                val selector =
                    "bestvideo[height<=$h][ext=webm]+bestaudio[ext=webm]/" +
                        "bestvideo[height<=$h]+bestaudio/best[height<=$h]/best"
                request.addOption("-f", selector)
                request.addOption("--merge-output-format", "webm")
            }

            VideoContainer.MKV -> {
                val selector = "bestvideo[height<=$h]+bestaudio/best[height<=$h]/best"
                request.addOption("-f", selector)
                request.addOption("--merge-output-format", "mkv")
            }

            VideoContainer.THREE_GP -> {
                val selector =
                    "best[height<=$h][ext=3gp]/" +
                        "bestvideo[height<=$h][vcodec^=avc1]+bestaudio[ext=m4a]/" +
                        "bestvideo[height<=$h]+bestaudio/best[height<=$h]/best"
                request.addOption("-f", selector)
                request.addOption("--recode-video", "3gp")
            }
        }
        request.addOption("--embed-metadata")
    }

    private fun attachCookiesIfAvailable(context: Context, request: YoutubeDLRequest) {
        if (CookieHelper.hasActiveCookies(context)) {
            request.addOption("--cookies", CookieHelper.getCookieFile(context).absolutePath)
        }
    }

    private fun isAudioStream(fmt: VideoFormat): Boolean {
        val hasAudio = !fmt.acodec.isNullOrBlank() && !fmt.acodec.equals("none", ignoreCase = true)
        val noVideo = fmt.vcodec.isNullOrBlank() || fmt.vcodec.equals("none", ignoreCase = true)
        return hasAudio && noVideo
    }

    private fun isVideoStream(fmt: VideoFormat): Boolean {
        return !fmt.vcodec.isNullOrBlank() && !fmt.vcodec.equals("none", ignoreCase = true)
    }

    private fun estimateFormatSize(fmt: VideoFormat, durationSeconds: Int): Long {
        if (fmt.fileSize > 0L) return fmt.fileSize
        if (fmt.fileSizeApproximate > 0L) return fmt.fileSizeApproximate
        if (fmt.tbr > 0 && durationSeconds > 0) {
            return (fmt.tbr.toLong() * 1000L / 8L) * durationSeconds.toLong()
        }
        return 0L
    }

    private fun estimateBestAudioSize(audioFormats: List<VideoFormat>, durationSeconds: Int): Long {
        val preferred = audioFormats
            .filter { it.ext.equals("m4a", ignoreCase = true) }
            .maxByOrNull { estimateFormatSize(it, durationSeconds) }
            ?: audioFormats.maxByOrNull { estimateFormatSize(it, durationSeconds) }

        val fromStream = preferred?.let { estimateFormatSize(it, durationSeconds) } ?: 0L
        if (fromStream > 0L) return fromStream
        return if (durationSeconds > 0) (128L * 1000L / 8L) * durationSeconds else 0L
    }

    private fun estimateAudioOptionSize(
        targetKbps: Int,
        durationSeconds: Int,
        audioFormats: List<VideoFormat>
    ): Long {
        if (durationSeconds > 0) {
            return (targetKbps.toLong() * 1000L / 8L) * durationSeconds.toLong()
        }
        return audioFormats.maxOfOrNull { it.fileSize.coerceAtLeast(it.fileSizeApproximate) } ?: 0L
    }

    private fun resolutionTolerance(targetHeight: Int): Int {
        return when (targetHeight) {
            144 -> 36
            360 -> 45
            480 -> 60
            720 -> 70
            1080 -> 90
            1440 -> 140
            2160 -> 200
            else -> 40
        }
    }

    private fun formatResolutionLabel(height: Int): String {
        return when (height) {
            1440 -> "2K / 1440p"
            2160 -> "4K / 2160p"
            else -> "${height}p"
        }
    }
}
