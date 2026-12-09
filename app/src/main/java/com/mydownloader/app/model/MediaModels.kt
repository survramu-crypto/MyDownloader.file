package com.mydownloader.app.model

import android.net.Uri
import java.io.Serializable
import java.util.Locale

enum class DownloadMediaType : Serializable {
    AUDIO,
    VIDEO
}

enum class AudioContainer(val ext: String, val label: String) : Serializable {
    MP3("mp3", "MP3")
}

enum class VideoContainer(val ext: String, val label: String, val isBest: Boolean = false) : Serializable {
    MP4("mp4", "MP4", isBest = true)
}

data class AudioQualityOption(
    val bitrateKbps: Int,
    val label: String,
    val isBest: Boolean,
    val estimatedBytes: Long
)

data class VideoQualityOption(
    val height: Int,
    val label: String,
    val fps: Int,
    val estimatedBytes: Long,
    val hasNativeH264: Boolean
)

data class FetchedMediaInfo(
    val sourceUrl: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String?,
    val durationSeconds: Int,
    val audioOptions: List<AudioQualityOption>,
    val videoOptions: List<VideoQualityOption>
)

data class FeedVideoItem(
    val id: String,
    val url: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val durationSeconds: Int,
    val viewCount: Long,
    val uploadHint: String = ""
)

data class VideoPlaybackDetails(
    val videoId: String,
    val sourceUrl: String,
    val streamUrl: String,
    val title: String,
    val channelName: String,
    val subscriberCount: Long,
    val viewCount: Long,
    val likeCount: Long,
    val durationSeconds: Int,
    val thumbnailUrl: String,
    val description: String
)

data class DownloadTaskSpec(
    val id: String,
    val url: String,
    val title: String,
    val mediaType: DownloadMediaType,
    val audioContainer: AudioContainer = AudioContainer.MP3,
    val audioBitrateKbps: Int = 256,
    val videoContainer: VideoContainer = VideoContainer.MP4,
    val videoHeight: Int = 720,
    val estimatedTotalBytes: Long = 0L
) : Serializable

data class ActiveDownloadState(
    val taskId: String,
    val title: String,
    val progressPercent: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedText: String,
    val statusLine: String,
    val isMerging: Boolean = false
)

data class SavedMediaItem(
    val id: String,
    val displayName: String,
    val sizeBytes: Long,
    val dateAddedMillis: Long,
    val mediaType: DownloadMediaType,
    val mimeType: String,
    val uri: Uri,
    val filePath: String?
)

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "--"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}

fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "--:--"
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

fun formatCount(count: Long): String {
    if (count <= 0L) return ""
    return when {
        count >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
        count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}
