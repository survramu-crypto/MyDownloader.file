package com.mydownloader.app.core

import com.mydownloader.app.model.formatFileSize
import kotlin.math.roundToInt

data class ParsedProgress(
    val percent: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedText: String,
    val isMerging: Boolean,
    val formattedLine: String
)

/**
 * Parses both aria2c multi-connection progress lines and standard yt-dlp progress lines
 * into clean live metrics such as "18.4 MB / 45.0 MB • 2.4 MB/s • 41%".
 */
object DownloadProgressParser {

    // Example aria2c: [#a1b2c3 18.4MiB/45.0MiB(41%) CN:16 DL:2.4MiB ETA:11s]
    private val ariaRegex = Regex(
        """(\d+(?:\.\d+)?)\s*(B|KiB|MiB|GiB|KB|MB|GB)\s*/\s*(\d+(?:\.\d+)?)\s*(B|KiB|MiB|GiB|KB|MB|GB)\((\d+)%\).*?DL:\s*(\d+(?:\.\d+)?)\s*(B|KiB|MiB|GiB|KB|MB|GB)""",
        RegexOption.IGNORE_CASE
    )

    // Example yt-dlp: [download]  41.2% of ~  45.00MiB at    2.40MiB/s ETA 00:11
    private val ytdlpRegex = Regex(
        """\[download]\s+(\d+(?:\.\d+)?)%\s+of\s+~?\s*(\d+(?:\.\d+)?)\s*(B|KiB|MiB|GiB|KB|MB|GB)\s+at\s+(\d+(?:\.\d+)?)\s*(B|KiB|MiB|GiB|KB|MB|GB)/s""",
        RegexOption.IGNORE_CASE
    )

    fun parse(
        line: String,
        callbackProgress: Float,
        fallbackTotalBytes: Long,
        previous: ParsedProgress?
    ): ParsedProgress {
        val trimmed = line.trim()

        if (trimmed.contains("[Merger]", ignoreCase = true) ||
            trimmed.contains("[Fixup", ignoreCase = true) ||
            trimmed.contains("Merging formats", ignoreCase = true)
        ) {
            return ParsedProgress(
                percent = 99,
                downloadedBytes = previous?.totalBytes ?: fallbackTotalBytes,
                totalBytes = previous?.totalBytes ?: fallbackTotalBytes,
                speedText = "Merging",
                isMerging = true,
                formattedLine = "Merging audio & video with FFmpeg..."
            )
        }

        if (trimmed.contains("[ExtractAudio]", ignoreCase = true) ||
            trimmed.contains("[EmbedThumbnail]", ignoreCase = true) ||
            trimmed.contains("[Metadata]", ignoreCase = true) ||
            trimmed.contains("[VideoConvertor]", ignoreCase = true)
        ) {
            return ParsedProgress(
                percent = 99,
                downloadedBytes = previous?.totalBytes ?: fallbackTotalBytes,
                totalBytes = previous?.totalBytes ?: fallbackTotalBytes,
                speedText = "Processing",
                isMerging = true,
                formattedLine = "Finalizing file & embedding metadata..."
            )
        }

        // 1. Try aria2c live line
        ariaRegex.find(trimmed)?.let { match ->
            val downloaded = toBytes(match.groupValues[1].toDoubleOrNull() ?: 0.0, match.groupValues[2])
            val total = toBytes(match.groupValues[3].toDoubleOrNull() ?: 0.0, match.groupValues[4])
            val percent = match.groupValues[5].toIntOrNull()?.coerceIn(0, 100) ?: 0
            val speedBytesPerSec = toBytes(match.groupValues[6].toDoubleOrNull() ?: 0.0, match.groupValues[7])
            val speedText = formatSpeed(speedBytesPerSec)

            return ParsedProgress(
                percent = percent,
                downloadedBytes = downloaded,
                totalBytes = total.coerceAtLeast(downloaded),
                speedText = speedText,
                isMerging = false,
                formattedLine = buildSummaryLine(downloaded, total.coerceAtLeast(downloaded), speedText, percent)
            )
        }

        // 2. Try standard yt-dlp live line
        ytdlpRegex.find(trimmed)?.let { match ->
            val percentFloat = match.groupValues[1].toFloatOrNull() ?: 0f
            val percent = percentFloat.roundToInt().coerceIn(0, 100)
            val total = toBytes(match.groupValues[2].toDoubleOrNull() ?: 0.0, match.groupValues[3])
            val downloaded = (total * (percentFloat / 100f)).toLong().coerceIn(0L, total)
            val speedBytesPerSec = toBytes(match.groupValues[4].toDoubleOrNull() ?: 0.0, match.groupValues[5])
            val speedText = formatSpeed(speedBytesPerSec)

            return ParsedProgress(
                percent = percent,
                downloadedBytes = downloaded,
                totalBytes = total,
                speedText = speedText,
                isMerging = false,
                formattedLine = buildSummaryLine(downloaded, total, speedText, percent)
            )
        }

        // 3. Fallback to callback percentage if valid
        if (callbackProgress >= 0f && callbackProgress <= 100f) {
            val pct = callbackProgress.roundToInt().coerceIn(0, 100)
            val total = previous?.totalBytes?.takeIf { it > 0 } ?: fallbackTotalBytes
            val downloaded = if (total > 0) (total * (callbackProgress / 100f)).toLong() else (previous?.downloadedBytes ?: 0L)
            val speed = previous?.speedText?.takeIf { it.isNotBlank() } ?: "Starting..."
            return ParsedProgress(
                percent = pct,
                downloadedBytes = downloaded,
                totalBytes = total,
                speedText = speed,
                isMerging = false,
                formattedLine = buildSummaryLine(downloaded, total, speed, pct)
            )
        }

        return previous ?: ParsedProgress(
            percent = 0,
            downloadedBytes = 0L,
            totalBytes = fallbackTotalBytes,
            speedText = "Connecting...",
            isMerging = false,
            formattedLine = "Connecting with aria2c (16 connections)..."
        )
    }

    private fun buildSummaryLine(downloaded: Long, total: Long, speedText: String, percent: Int): String {
        return if (total > 0L) {
            "${formatFileSize(downloaded)} / ${formatFileSize(total)} • $speedText • $percent%"
        } else {
            "$speedText • $percent%"
        }
    }

    private fun toBytes(value: Double, unit: String): Long {
        return when (unit.lowercase()) {
            "b" -> value.toLong()
            "kb", "kib" -> (value * 1024.0).toLong()
            "mb", "mib" -> (value * 1024.0 * 1024.0).toLong()
            "gb", "gib" -> (value * 1024.0 * 1024.0 * 1024.0).toLong()
            else -> value.toLong()
        }
    }

    private fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return "0 KB/s"
        val kb = bytesPerSec / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format("%.1f MB/s", mb)
        } else {
            String.format("%.0f KB/s", kb.coerceAtLeast(1.0))
        }
    }
}
