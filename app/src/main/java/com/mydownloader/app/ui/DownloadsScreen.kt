package com.mydownloader.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mydownloader.app.core.UiStrings
import com.mydownloader.app.model.DownloadMediaType
import com.mydownloader.app.model.SavedMediaItem
import com.mydownloader.app.model.formatDuration
import com.mydownloader.app.model.formatFileSize
import com.mydownloader.app.service.MusicPlayerService
import com.mydownloader.app.service.MusicPlayerState
import com.mydownloader.app.ui.theme.QyvroNeon
import com.mydownloader.app.ui.theme.QyvroTeal

private enum class HistorySection { DOWNLOADS, URLS }
private enum class MediaFilter { ALL, VIDEO, MUSIC }

@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    strings: UiStrings
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val state by viewModel.uiState.collectAsState()
    val savedItems by viewModel.savedMedia.collectAsState()
    val activeDownload by viewModel.activeDownload.collectAsState()
    val musicState by viewModel.musicState.collectAsState()

    var activeSection by remember { mutableStateOf(HistorySection.DOWNLOADS) }
    var filter by remember { mutableStateOf(MediaFilter.ALL) }
    var renameTarget by remember { mutableStateOf<SavedMediaItem?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var showFullMusicPlayer by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshDownloads()
    }

    val audioPlaylist = remember(savedItems) {
        savedItems.filter { it.mediaType == DownloadMediaType.AUDIO }
    }

    val filteredItems = remember(savedItems, filter) {
        when (filter) {
            MediaFilter.ALL -> savedItems
            MediaFilter.VIDEO -> savedItems.filter { it.mediaType == DownloadMediaType.VIDEO }
            MediaFilter.MUSIC -> savedItems.filter { it.mediaType == DownloadMediaType.AUDIO }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.tabHistory,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = { viewModel.refreshDownloads() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.onBackground)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Switcher: Downloads | URL History
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SectionTogglePill(
                    label = "${strings.downloads} (${savedItems.size})",
                    selected = activeSection == HistorySection.DOWNLOADS,
                    onClick = { activeSection = HistorySection.DOWNLOADS },
                    modifier = Modifier.weight(1f)
                )
                SectionTogglePill(
                    label = "${strings.urlHistory} (${state.urlHistory.size})",
                    selected = activeSection == HistorySection.URLS,
                    onClick = { activeSection = HistorySection.URLS },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            if (activeSection == HistorySection.DOWNLOADS) {
                activeDownload?.let { active ->
                    LiveGreenDownloadBanner(
                        state = active,
                        cancelLabel = strings.cancel,
                        onCancel = { viewModel.cancelActiveDownload() }
                    )
                    Spacer(Modifier.height(10.dp))
                }

                // Filter Chips: All / Video / Music
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        MediaFilter.ALL to strings.all,
                        MediaFilter.VIDEO to strings.video,
                        MediaFilter.MUSIC to strings.music
                    ).forEach { (tab, label) ->
                        FilterChip(
                            selected = filter == tab,
                            onClick = { filter = tab },
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = QyvroNeon,
                                selectedLabelColor = Color(0xFF04140B),
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (filteredItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.noDownloadsYet,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val isPlayingThis = musicState.currentTrack?.id == item.id && musicState.isPlaying
                            DownloadedMediaRow(
                                item = item,
                                isPlaying = isPlayingThis,
                                strings = strings,
                                onPlay = {
                                    if (item.mediaType == DownloadMediaType.AUDIO) {
                                        val idx = audioPlaylist.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                                        MusicPlayerService.playFromList(context, audioPlaylist, idx)
                                    } else {
                                        viewModel.openOfflineVideo(item)
                                    }
                                },
                                onRename = {
                                    renameTarget = item
                                    renameDraft = item.displayName.substringBeforeLast('.')
                                },
                                onShare = { shareSavedMedia(context, item, viewModel) },
                                onDelete = { viewModel.deleteSavedMedia(item) }
                            )
                        }
                    }
                }
            } else {
                // URL HISTORY SECTION
                if (state.urlHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = strings.clearAll,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { viewModel.clearUrlHistory() }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }

                if (state.urlHistory.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.noUrlHistoryYet,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(state.urlHistory, key = { it }) { url ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.fetchUrl(url, saveToUrlHistory = true) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(QyvroNeon.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = QyvroNeon, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = url,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(url))
                                        viewModel.showMessage("Link copied")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { viewModel.fetchUrl(url, saveToUrlHistory = true) }) {
                                        Icon(Icons.Rounded.Download, contentDescription = strings.download, tint = QyvroNeon, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { viewModel.removeUrlHistory(url) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mini Background Music Player Bar
        musicState.currentTrack?.let {
            MiniMusicPlayerBar(
                state = musicState,
                onExpand = { showFullMusicPlayer = true },
                onTogglePlay = { MusicPlayerService.togglePlayPause(context) },
                onNext = { MusicPlayerService.next(context) },
                onClose = { MusicPlayerService.stop(context) }
            )
        }
    }

    // Rename Dialog
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(strings.rename, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameSavedMedia(target, renameDraft)
                    renameTarget = null
                }) {
                    Text(strings.save, color = QyvroNeon, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Full Built-in Music Player Sheet
    if (showFullMusicPlayer && musicState.currentTrack != null) {
        FullMusicPlayerSheet(
            state = musicState,
            strings = strings,
            onDismiss = { showFullMusicPlayer = false }
        )
    }
}

@Composable
private fun SectionTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) QyvroNeon else Color.Transparent,
        modifier = modifier
            .height(38.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (selected) Color(0xFF04140B) else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DownloadedMediaRow(
    item: SavedMediaItem,
    isPlaying: Boolean,
    strings: UiStrings,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val isAudio = item.mediaType == DownloadMediaType.AUDIO
    val accent = if (isAudio) QyvroNeon else QyvroTeal
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isPlaying) QyvroNeon else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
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
                    text = item.displayName.substringBeforeLast('.'),
                    color = if (isPlaying) QyvroNeon else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${if (isAudio) "MP3" else "MP4"}  •  ${formatFileSize(item.sizeBytes)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }

            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = accent
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.rename) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.share) },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onShare()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.delete, color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MiniMusicPlayerBar(
    state: MusicPlayerState,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    val track = state.currentTrack ?: return
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, QyvroNeon.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onExpand() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(QyvroNeon.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = QyvroNeon)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.displayName.substringBeforeLast('.'),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatDuration(state.positionMs / 1000)} / ${formatDuration(state.durationMs / 1000)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onTogglePlay) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = QyvroNeon
                )
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullMusicPlayerSheet(
    state: MusicPlayerState,
    strings: UiStrings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val track = state.currentTrack ?: return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = strings.nowPlaying,
                color = QyvroNeon,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .size(160.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(QyvroNeon.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = QyvroNeon,
                    modifier = Modifier.size(74.dp)
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = track.displayName.substringBeforeLast('.'),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(18.dp))

            Slider(
                value = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f,
                onValueChange = { frac ->
                    MusicPlayerService.seekTo(context, (frac * state.durationMs).toInt())
                },
                colors = SliderDefaults.colors(
                    thumbColor = QyvroNeon,
                    activeTrackColor = QyvroNeon
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatDuration(state.positionMs / 1000), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Text(formatDuration(state.durationMs / 1000), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { MusicPlayerService.toggleShuffle(context) }) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (state.isShuffle) QyvroNeon else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { MusicPlayerService.previous(context) }) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Prev", modifier = Modifier.size(34.dp))
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(QyvroNeon)
                        .clickable { MusicPlayerService.togglePlayPause(context) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color(0xFF04140B),
                        modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = { MusicPlayerService.next(context) }) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = { MusicPlayerService.toggleRepeat(context) }) {
                    Icon(
                        imageVector = if (state.isRepeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (state.isRepeatOne) QyvroNeon else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(26.dp))
        }
    }
}

private fun shareSavedMedia(context: Context, item: SavedMediaItem, viewModel: MainViewModel) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = item.mimeType
        putExtra(Intent.EXTRA_STREAM, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, item.displayName))
    }.onFailure {
        viewModel.showMessage("Unable to share file")
    }
}
