package com.mydownloader.app.ui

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mydownloader.app.MyDownloaderApp
import com.mydownloader.app.model.ActiveDownloadState
import com.mydownloader.app.model.AudioContainer
import com.mydownloader.app.model.AudioQualityOption
import com.mydownloader.app.model.FetchedMediaInfo
import com.mydownloader.app.model.VideoContainer
import com.mydownloader.app.model.VideoQualityOption
import com.mydownloader.app.model.formatDuration
import com.mydownloader.app.model.formatFileSize
import com.mydownloader.app.ui.theme.BrandAccentGreen
import com.mydownloader.app.ui.theme.BrandRed
import com.mydownloader.app.ui.theme.DarkBg
import com.mydownloader.app.ui.theme.DarkCard
import com.mydownloader.app.ui.theme.DarkCardElevated
import com.mydownloader.app.ui.theme.DarkSurface
import com.mydownloader.app.ui.theme.TextPrimary
import com.mydownloader.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenLogin: () -> Unit
) {
    val state by viewModel.homeState.collectAsState()
    val activeDownload by viewModel.activeDownload.collectAsState()
    val engineStatus by MyDownloaderApp.engineStatus.collectAsState()
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "MyDownloader",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                Text(
                    text = engineStatus,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (state.hasLocalCookies) BrandAccentGreen.copy(alpha = 0.16f) else DarkCard,
                border = BorderStroke(
                    1.dp,
                    if (state.hasLocalCookies) BrandAccentGreen else Color(0xFF2F3546)
                ),
                modifier = Modifier.clickable { onOpenLogin() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = if (state.hasLocalCookies) BrandAccentGreen else TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (state.hasLocalCookies) "Cookies On" else "Sign In",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (state.hasLocalCookies) BrandAccentGreen else TextSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Main URL Card
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF262B38)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Paste Video or Music Link",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = state.urlInput,
                    onValueChange = { viewModel.updateUrlInput(it) },
                    placeholder = {
                        Text("https://...", color = TextSecondary, fontSize = 14.sp)
                    },
                    singleLine = true,
                    trailingIcon = {
                        if (state.urlInput.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateUrlInput("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = TextSecondary)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandRed,
                        unfocusedBorderColor = Color(0xFF343A4A),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = BrandRed,
                        focusedContainerColor = DarkCard,
                        unfocusedContainerColor = DarkCard
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val text = clipboard.getText()?.text?.trim().orEmpty()
                            if (text.isNotEmpty()) {
                                viewModel.updateUrlInput(text)
                            } else {
                                viewModel.showMessage("Clipboard is empty")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFF3A4154)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Paste", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = { viewModel.fetchUrl() },
                        enabled = !state.isFetching,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                    ) {
                        if (state.isFetching) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Fetching...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Fetch", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (!state.fetchError.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = state.fetchError!!,
                        color = Color(0xFFFF7A7A),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Live Active Download Card (Synced with Foreground Notification)
        activeDownload?.let { active ->
            ActiveDownloadBanner(
                state = active,
                onCancel = { viewModel.cancelActiveDownload() }
            )
            Spacer(Modifier.height(16.dp))
        }

        // Feature Highlights Card
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkCard),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = BrandRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("On-Device Engine Active", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
                }
                Text(
                    text = "• 16-connection aria2c acceleration for maximum speed\n" +
                        "• H.264 + AAC/M4A FFmpeg merging (always includes original sound)\n" +
                        "• Saves to Downloads/MyDownloader/Music & Video",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }

    // Vidmate-style Download Bottom Sheet
    if (state.showBottomSheet && state.fetchedMedia != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissBottomSheet() },
            sheetState = sheetState,
            containerColor = DarkSurface,
            contentColor = TextPrimary,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            VidmateDownloadSheetContent(
                media = state.fetchedMedia!!,
                onDownloadAudio = { container, option ->
                    viewModel.startAudioDownload(container, option.bitrateKbps, option.estimatedBytes)
                },
                onDownloadVideo = { container, option ->
                    viewModel.startVideoDownload(container, option.height, option.estimatedBytes)
                }
            )
        }
    }
}

@Composable
private fun ActiveDownloadBanner(
    state: ActiveDownloadState,
    onCancel: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DarkCardElevated),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.title,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Cancel",
                    color = BrandRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onCancel() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            if (state.isMerging) {
                LinearProgressIndicator(
                    color = BrandAccentGreen,
                    trackColor = DarkBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            } else {
                LinearProgressIndicator(
                    progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = BrandRed,
                    trackColor = DarkBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = state.statusLine,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun VidmateDownloadSheetContent(
    media: FetchedMediaInfo,
    onDownloadAudio: (AudioContainer, AudioQualityOption) -> Unit,
    onDownloadVideo: (VideoContainer, VideoQualityOption) -> Unit
) {
    var selectedAudioFormat by remember { mutableStateOf(AudioContainer.MP3) }
    var selectedVideoFormat by remember { mutableStateOf(VideoContainer.MP4) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Real Thumbnail + Title + Duration Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(124.dp)
                        .height(74.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkCard)
                ) {
                    if (!media.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = media.thumbnailUrl,
                            contentDescription = media.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(5.dp)
                            .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatDuration(media.durationSeconds),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media.title,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (media.uploader.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = media.uploader,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFF282D3B))
            Spacer(Modifier.height(16.dp))
        }

        // ==================== MUSIC (AUDIO) SECTION ====================
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = BrandAccentGreen, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Music (Audio)",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Spacer(Modifier.height(10.dp))

            // Audio Format Selector: MP3, M4A, AAC
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AudioContainer.entries) { format ->
                    FilterChip(
                        selected = selectedAudioFormat == format,
                        onClick = { selectedAudioFormat = format },
                        label = { Text(format.label, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandAccentGreen,
                            selectedLabelColor = Color.Black,
                            containerColor = DarkCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        items(media.audioOptions) { option ->
            QualityRowCard(
                primaryLabel = "${selectedAudioFormat.label}  •  ${option.label}",
                badgeText = if (option.isBest) "Best" else null,
                badgeColor = BrandAccentGreen,
                sizeText = formatFileSize(option.estimatedBytes),
                accentColor = BrandAccentGreen,
                onClick = { onDownloadAudio(selectedAudioFormat, option) }
            )
            Spacer(Modifier.height(8.dp))
        }

        // ==================== VIDEO SECTION ====================
        item {
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color(0xFF282D3B))
            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = BrandRed, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Video (Merged Audio)",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Spacer(Modifier.height(10.dp))

            // Video Format Selector: MP4 (Best), WEBM, MKV, 3GP
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VideoContainer.entries) { format ->
                    FilterChip(
                        selected = selectedVideoFormat == format,
                        onClick = { selectedVideoFormat = format },
                        label = {
                            val txt = if (format.isBest) "${format.label} ★ Best" else format.label
                            Text(txt, fontWeight = FontWeight.SemiBold)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandRed,
                            selectedLabelColor = Color.White,
                            containerColor = DarkCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (media.videoOptions.isEmpty()) {
            item {
                Text(
                    text = "No video streams found for this URL (Audio only).",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(media.videoOptions) { option ->
                val fpsBadge = if (option.fps >= 50) "${option.fps}fps" else null
                val badge = when {
                    option.height == 1080 -> "HD"
                    option.height >= 2160 -> "4K"
                    option.height >= 1440 -> "2K"
                    fpsBadge != null -> fpsBadge
                    else -> null
                }
                QualityRowCard(
                    primaryLabel = "${option.label}  •  ${selectedVideoFormat.label}",
                    badgeText = badge,
                    badgeColor = BrandRed,
                    sizeText = formatFileSize(option.estimatedBytes),
                    accentColor = BrandRed,
                    onClick = { onDownloadVideo(selectedVideoFormat, option) }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun QualityRowCard(
    primaryLabel: String,
    badgeText: String?,
    badgeColor: Color,
    sizeText: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DarkCard,
        border = BorderStroke(1.dp, Color(0xFF2B3140)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = primaryLabel,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                if (badgeText != null) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(badgeColor.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sizeText,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download",
                        tint = if (accentColor == BrandAccentGreen) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
