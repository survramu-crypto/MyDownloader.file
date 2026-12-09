package com.mydownloader.app.core

import android.content.Context
import com.mydownloader.app.model.AudioQualityOption
import com.mydownloader.app.model.DownloadMediaType
import com.mydownloader.app.model.DownloadTaskSpec
import com.mydownloader.app.model.FeedVideoItem
import com.mydownloader.app.model.FetchedMediaInfo
import com.mydownloader.app.model.VideoPlaybackDetails
import com.mydownloader.app.model.VideoQualityOption
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoFormat
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

object DownloaderManager {

    private val supportedVideoHeights = listOf(144, 360, 480, 720, 1080, 1440, 2160)
    private val supportedAudioBitrates = listOf(128, 192, 256, 320)

    fun fetchMetadata(context: Context, url: String): FetchedMediaInfo {
        val request = YoutubeDLRequest(url).apply {
            addOption("--no-playlist")
            addOption("--no-warnings")
            addOption("--no-check-certificates")
            addOption("--socket-timeout", "15")
            attachCookiesIfAvailable(context, this)
        }

        val info = YoutubeDL.getInstance().getInfo(request)
        val formats = info.formats.orEmpty()
        val duration = info.duration.coerceAtLeast(0)

        val audioFormats = formats.filter { isAudioStream(it) }
        val videoFormats = formats.filter { isVideoStream(it) && it.height > 0 }

        val bestAudioSize = estimateBestAudioSize(audioFormats, duration)
        val maxSourceAudioKbps: Int = audioFormats
            .mapNotNull { it.tbr.toInt().takeIf { br -> br > 0 } }
            .maxOrNull() ?: 256

        val availableBitrates = supportedAudioBitrates.filter { bitrate ->
            bitrate <= maxSourceAudioKbps.coerceAtLeast(256) || maxSourceAudioKbps >= 256
        }.ifEmpty { listOf(128, 192, 256) }

        val audioOptions = availableBitrates.map { kbps ->
            AudioQualityOption(
                bitrateKbps = kbps,
                label = "${kbps}k",
                isBest = kbps == 256,
                estimatedBytes = estimateAudioOptionSize(kbps, duration, audioFormats)
            )
        }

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
                val totalMergedEstimate = if (includesAudio) videoOnlySize else videoOnlySize + bestAudioSize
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

        if (matchedVideoOptions.isEmpty() && videoFormats.isNotEmpty()) {
            videoFormats.groupBy { it.height }.entries.sortedBy { it.key }.forEach { (h, list) ->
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
            addOption("--no-check-certificates")
            addOption("--restrict-filenames")
            addOption("--socket-timeout", "15")
            addOption("--retries", "3")
            addOption("--fragment-retries", "3")
            addOption("--concurrent-fragments", "8")
            addOption("-o", outputTemplate)

            // Tuned 8-connection aria2c: instant startup + full bandwidth without mobile handshake lag
            addOption("--downloader", "libaria2c.so")
            addOption(
                "--downloader-args",
                "aria2c:-x 8 -s 8 -k 1M --min-split-size=1M --file-allocation=none --connect-timeout=10 --summary-interval=1"
            )

            attachCookiesIfAvailable(context, this)

            when (spec.mediaType) {
                DownloadMediaType.AUDIO -> {
                    addOption("-f", "bestaudio/best")
                    addOption("--extract-audio")
                    addOption("--audio-format", "mp3")
                    addOption("--audio-quality", "${spec.audioBitrateKbps}K")
                    addOption("--embed-metadata")
                }

                DownloadMediaType.VIDEO -> {
                    val h = spec.videoHeight
                    val selector =
                        "bestvideo[height<=$h][vcodec^=avc1]+bestaudio[ext=m4a]/" +
                            "bestvideo[height<=$h][vcodec^=avc1]+bestaudio/" +
                            "bestvideo[height<=$h]+bestaudio[ext=m4a]/" +
                            "bestvideo[height<=$h]+bestaudio/" +
                            "best[height<=$h][ext=mp4]/best[height<=$h]/best"
                    addOption("-f", selector)
                    addOption("-S", "vcodec:h264,acodec:aac,ext:mp4:m4a")
                    addOption("--merge-output-format", "mp4")
                    addOption("--embed-metadata")
                }
            }
        }

        YoutubeDL.getInstance().execute(request, spec.id) { progress, etaInSeconds, line ->
            onProgress(progress, etaInSeconds, line)
        }

        val ignoredExts = setOf("part", "ytdl", "aria2", "jpg", "jpeg", "png", "webp", "temp")
        val targetExt = if (spec.mediaType == DownloadMediaType.AUDIO) "mp3" else "mp4"

        val candidates = workDir.listFiles()
            ?.filter { it.isFile && it.length() > 0L && it.extension.lowercase() !in ignoredExts }
            .orEmpty()

        return candidates.firstOrNull { it.extension.equals(targetExt, ignoreCase = true) }
            ?: candidates.maxByOrNull { it.length() }
            ?: throw IllegalStateException("Download finished, but output media file was not found.")
    }

    /**
     * Fetches real YouTube videos for the Home feed, Search results, and Related list using yt-dlp flat search.
     */
    fun searchYouTube(context: Context, query: String, limit: Int = 14): List<FeedVideoItem> {
        val cleanQuery = query.trim().ifEmpty { "latest trending hindi songs 2026" }
        val request = YoutubeDLRequest("ytsearch$limit:$cleanQuery").apply {
            addOption("--flat-playlist")
            addOption("--dump-json")
            addOption("--no-warnings")
            addOption("--skip-download")
            addOption("--no-check-certificates")
            addOption("--socket-timeout", "15")
            attachCookiesIfAvailable(context, this)
        }

        val response = YoutubeDL.getInstance().execute(request)
        val output = response.out.orEmpty()
        val results = mutableListOf<FeedVideoItem>()
        val seenIds = HashSet<String>()

        output.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (!trimmed.startsWith("{")) return@forEach
            runCatching {
                val obj = JSONObject(trimmed)
                val id = obj.optString("id").trim()
                if (id.isBlank() || !seenIds.add(id)) return@runCatching

                val title = obj.optString("title").trim()
                if (title.isBlank() || title.equals("[Deleted video]", true)) return@runCatching

                val channel = obj.optString("channel")
                    .ifBlank { obj.optString("uploader") }
                    .ifBlank { "Creator" }

                val rawThumb = obj.optString("thumbnail")
                val thumbUrl = if (rawThumb.startsWith("http")) {
                    rawThumb
                } else {
                    "https://i.ytimg.com/vi/$id/hqdefault.jpg"
                }

                val videoUrl = obj.optString("webpage_url")
                    .ifBlank { obj.optString("url") }
                    .let { if (it.startsWith("http")) it else "https://www.youtube.com/watch?v=$id" }

                val duration = obj.optDouble("duration", 0.0).toInt().coerceAtLeast(0)
                val views = obj.optLong("view_count", 0L).coerceAtLeast(0L)

                results.add(
                    FeedVideoItem(
                        id = id,
                        url = videoUrl,
                        title = title,
                        channelName = channel,
                        thumbnailUrl = thumbUrl,
                        durationSeconds = duration,
                        viewCount = views
                    )
                )
            }
        }
        return results
    }

    /**
     * Resolves direct playable stream URL + channel/subscriber/like info for the built-in Video Player.
     */
    fun fetchPlaybackDetails(context: Context, videoUrl: String): VideoPlaybackDetails {
        val request = YoutubeDLRequest(videoUrl).apply {
            addOption("--dump-single-json")
            addOption("--no-playlist")
            addOption("--no-warnings")
            addOption("--skip-download")
            addOption("--no-check-certificates")
            addOption("--socket-timeout", "15")
            attachCookiesIfAvailable(context, this)
        }

        val response = YoutubeDL.getInstance().execute(request)
        val obj = JSONObject(response.out.orEmpty().trim())

        val id = obj.optString("id")
        val title = obj.optString("title", "Video")
        val channel = obj.optString("channel").ifBlank { obj.optString("uploader", "Creator") }
        val subscribers = obj.optLong("channel_follower_count", 0L).coerceAtLeast(0L)
        val views = obj.optLong("view_count", 0L).coerceAtLeast(0L)
        val likes = obj.optLong("like_count", 0L).coerceAtLeast(0L)
        val duration = obj.optDouble("duration", 0.0).toInt().coerceAtLeast(0)
        val thumbnail = obj.optString("thumbnail")
            .ifBlank { if (id.isNotBlank()) "https://i.ytimg.com/vi/$id/hqdefault.jpg" else "" }
        val description = obj.optString("description", "")

        // Pick best progressive MP4 stream (contains both video & audio for instant native playback)
        var bestStreamUrl = ""
        var bestHeight = -1
        val formats = obj.optJSONArray("formats")
        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val fUrl = f.optString("url")
                if (!fUrl.startsWith("http")) continue
                val vcodec = f.optString("vcodec", "none")
                val acodec = f.optString("acodec", "none")
                val ext = f.optString("ext", "")
                val h = f.optInt("height", 0)
                val hasBoth = vcodec != "none" && vcodec.isNotBlank() && acodec != "none" && acodec.isNotBlank()
                if (hasBoth && ext.equals("mp4", true) && h in 1..720 && h >= bestHeight) {
                    bestHeight = h
                    bestStreamUrl = fUrl
                }
            }
            if (bestStreamUrl.isBlank()) {
                for (i in 0 until formats.length()) {
                    val f = formats.optJSONObject(i) ?: continue
                    val fUrl = f.optString("url")
                    val vcodec = f.optString("vcodec", "none")
                    val acodec = f.optString("acodec", "none")
                    if (fUrl.startsWith("http") && vcodec != "none" && acodec != "none") {
                        bestStreamUrl = fUrl
                        break
                    }
                }
            }
        }
        if (bestStreamUrl.isBlank()) {
            bestStreamUrl = obj.optString("url")
        }

        return VideoPlaybackDetails(
            videoId = id,
            sourceUrl = videoUrl,
            streamUrl = bestStreamUrl,
            title = title,
            channelName = channel,
            subscriberCount = subscribers,
            viewCount = views,
            likeCount = likes,
            durationSeconds = duration,
            thumbnailUrl = thumbnail,
            description = description
        )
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

    private fun resolutionTolerance(targetHeight: Int): Int = when (targetHeight) {
        144 -> 36
        360 -> 45
        480 -> 60
        720 -> 70
        1080 -> 90
        1440 -> 140
        2160 -> 200
        else -> 40
    }

    private fun formatResolutionLabel(height: Int): String = when (height) {
        1440 -> "2K / 1440p"
        2160 -> "4K / 2160p"
        else -> "${height}p"
    }
}
