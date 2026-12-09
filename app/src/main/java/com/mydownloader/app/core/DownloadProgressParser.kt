package com.mydownloader.app.core

import com.mydownloader.app.model.formatFileSize
import java.util.Locale
import kotlin.math.roundToInt

data class ParsedProgress(
    val percent: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedText: String,
    val isMerging: Boolean,
    val formattedLine: String
)

object DownloadProgressParser {

    private val ariaRegex = Regex(
        """(\d+(?:\.\d+)?)\s*(B|KiB|MiB|GiB|KB|MB|GB)\s*/\s*(\d+(?:\.\d+)?)\s*(B|KiB|MiB|GiB|KB|MB|GB)\((\d+)%\).*?DL:\s*(\d+(?:\.\d+)?)\s*(B|KiB|MiB|GiB|KB|MB|GB)""",
        RegexOption.IGNORE_CASE
    )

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
                speedText = "Finalizing",
                isMerging = true,
                formattedLine = "Saving final video..."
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
                speedText = "Finalizing",
                isMerging = true,
                formattedLine = "Saving audio file..."
            )
        }

        ariaRegex.find(trimmed)?.let { match ->
            val downloaded = toBytes(match.groupValues[1].toDoubleOrNull() ?: 0.0, match.groupValues[2])
            val total = toBytes(match.groupValues[3].toDoubleOrNull() ?: 0.0, match.groupValues[4])
            val percent = match.groupValues[5].toIntOrNull()?.coerceIn(0, 100) ?: 0
            val speedBytes = toBytes(match.groupValues[6].toDoubleOrNull() ?: 0.0, match.groupValues[7])
            val speedText = formatSpeed(speedBytes)
            val safeTotal = total.coerceAtLeast(downloaded)

            return ParsedProgress(
                percent = percent,
                downloadedBytes = downloaded,
                totalBytes = safeTotal,
                speedText = speedText,
                isMerging = false,
                formattedLine = buildSummaryLine(downloaded, safeTotal, speedText, percent)
            )
        }

        ytdlpRegex.find(trimmed)?.let { match ->
            val percentFloat = match.groupValues[1].toFloatOrNull() ?: 0f
            val percent = percentFloat.roundToInt().coerceIn(0, 100)
            val total = toBytes(match.groupValues[2].toDoubleOrNull() ?: 0.0, match.groupValues[3])
            val downloaded = (total * (percentFloat / 100f)).toLong().coerceIn(0L, total)
            val speedBytes = toBytes(match.groupValues[4].toDoubleOrNull() ?: 0.0, match.groupValues[5])
            val speedText = formatSpeed(speedBytes)

            return ParsedProgress(
                percent = percent,
                downloadedBytes = downloaded,
                totalBytes = total,
                speedText = speedText,
                isMerging = false,
                formattedLine = buildSummaryLine(downloaded, total, speedText, percent)
            )
        }

        if (callbackProgress in 0f..100f) {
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
            speedText = "Starting...",
            isMerging = false,
            formattedLine = "Starting download..."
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
        return when (unit.lowercase(Locale.US)) {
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
            String.format(Locale.US, "%.1f MB/s", mb)
        } else {
            String.format(Locale.US, "%.0f KB/s", kb.coerceAtLeast(1.0))
        }
    }
}
