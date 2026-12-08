package com.mydownloader.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mydownloader.app.model.DownloadMediaType
import com.mydownloader.app.model.SavedMediaItem
import com.mydownloader.app.model.formatFileSize
import com.mydownloader.app.ui.theme.BrandAccentGreen
import com.mydownloader.app.ui.theme.BrandRed
import com.mydownloader.app.ui.theme.DarkBg
import com.mydownloader.app.ui.theme.DarkCard
import com.mydownloader.app.ui.theme.TextPrimary
import com.mydownloader.app.ui.theme.TextSecondary

private enum class DownloadsFilter(val label: String) {
    ALL("All"),
    VIDEO("Video"),
    MUSIC("Music")
}

@Composable
fun DownloadsScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val items by viewModel.savedMedia.collectAsState()
    var filter by remember { mutableStateOf(DownloadsFilter.ALL) }

    LaunchedEffect(Unit) {
        viewModel.refreshDownloads()
    }

    val filteredItems = remember(items, filter) {
        when (filter) {
            DownloadsFilter.ALL -> items
            DownloadsFilter.VIDEO -> items.filter { it.mediaType == DownloadMediaType.VIDEO }
            DownloadsFilter.MUSIC -> items.filter { it.mediaType == DownloadMediaType.AUDIO }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Downloads",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                Text(
                    text = "Downloads/MyDownloader/Music & Video",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
            IconButton(onClick = { viewModel.refreshDownloads() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = TextPrimary)
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DownloadsFilter.entries.forEach { tab ->
                FilterChip(
                    selected = filter == tab,
                    onClick = { filter = tab },
                    label = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandRed,
                        selectedLabelColor = Color.White,
                        containerColor = DarkCard,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No completed files yet.\nDownload a video or audio from Home.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    DownloadedFileCard(
                        item = item,
                        onPlay = { openMedia(context, item, viewModel) },
                        onShare = { shareMedia(context, item, viewModel) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadedFileCard(
    item: SavedMediaItem,
    onPlay: () -> Unit,
    onShare: () -> Unit
) {
    val isAudio = item.mediaType == DownloadMediaType.AUDIO
    val accent = if (isAudio) BrandAccentGreen else BrandRed

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkCard,
        border = BorderStroke(1.dp, Color(0xFF2B3140)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isAudio) Icons.Rounded.MusicNote else Icons.Rounded.Videocam,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${if (isAudio) "Music" else "Video"} • ${formatFileSize(item.sizeBytes)}",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            IconButton(onClick = onPlay) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = accent)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = TextSecondary)
            }
        }
    }
}

private fun openMedia(context: Context, item: SavedMediaItem, viewModel: MainViewModel) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(item.uri, item.mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Play with"))
    }.onFailure {
        viewModel.showMessage("No player app found for ${item.mimeType}")
    }
}

private fun shareMedia(context: Context, item: SavedMediaItem, viewModel: MainViewModel) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = item.mimeType
        putExtra(Intent.EXTRA_STREAM, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Share ${item.displayName}"))
    }.onFailure {
        viewModel.showMessage("Unable to share file")
    }
}
