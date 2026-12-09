package com.mydownloader.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mydownloader.app.core.AppStrings
import com.mydownloader.app.ui.HistoryScreen
import com.mydownloader.app.ui.HomeFeedScreen
import com.mydownloader.app.ui.MainViewModel
import com.mydownloader.app.ui.OfflineVideoPlayerOverlay
import com.mydownloader.app.ui.OnlineVideoPlayerOverlay
import com.mydownloader.app.ui.ProfileScreen
import com.mydownloader.app.ui.QyvroDownloadBottomSheet
import com.mydownloader.app.ui.QyvroSplashScreen
import com.mydownloader.app.ui.UrlDownloaderScreen
import com.mydownloader.app.ui.WebViewLoginScreen
import com.mydownloader.app.ui.theme.QyvroNeon
import com.mydownloader.app.ui.theme.QyvroTheme

private enum class QyvroTab {
    HOME,
    URL,
    HISTORY,
    PROFILE
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestRuntimePermissions()
        handleIncomingSharedIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsState()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            QyvroTheme(themeMode = state.themeMode) {
                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(420),
                    label = "qyvroSplash"
                ) { isSplash ->
                    if (isSplash) {
                        QyvroSplashScreen(onFinished = { showSplash = false })
                    } else {
                        QyvroMainApp(viewModel = viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingSharedIntent(intent)
    }

    private fun handleIncomingSharedIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val extractedUrl = Regex("""https?://\S+""").find(sharedText)?.value
            if (!extractedUrl.isNullOrBlank()) {
                viewModel.updateUrlInput(extractedUrl)
                viewModel.fetchUrl(extractedUrl, saveToUrlHistory = true)
            }
        }
    }

    private fun requestRuntimePermissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }
}

@Composable
private fun QyvroMainApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val strings = AppStrings.forCode(state.languageCode)

    var currentTab by rememberSaveable { mutableStateOf(QyvroTab.HOME) }
    var showAccountsWebView by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = QyvroNeon,
                        selectedTextColor = QyvroNeon,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = QyvroNeon.copy(alpha = 0.14f)
                    )

                    NavigationBarItem(
                        selected = currentTab == QyvroTab.HOME,
                        onClick = { currentTab = QyvroTab.HOME },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = strings.tabHome) },
                        label = { Text(strings.tabHome) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = currentTab == QyvroTab.URL,
                        onClick = { currentTab = QyvroTab.URL },
                        icon = { Icon(Icons.Rounded.Link, contentDescription = strings.tabUrl) },
                        label = { Text(strings.tabUrl) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = currentTab == QyvroTab.HISTORY,
                        onClick = { currentTab = QyvroTab.HISTORY },
                        icon = { Icon(Icons.Rounded.History, contentDescription = strings.tabHistory) },
                        label = { Text(strings.tabHistory) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = currentTab == QyvroTab.PROFILE,
                        onClick = { currentTab = QyvroTab.PROFILE },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = strings.tabProfile) },
                        label = { Text(strings.tabProfile) },
                        colors = navColors
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    QyvroTab.HOME -> HomeFeedScreen(viewModel = viewModel, strings = strings)
                    QyvroTab.URL -> UrlDownloaderScreen(viewModel = viewModel, strings = strings)
                    QyvroTab.HISTORY -> HistoryScreen(viewModel = viewModel, strings = strings)
                    QyvroTab.PROFILE -> ProfileScreen(
                        viewModel = viewModel,
                        strings = strings,
                        onOpenAccounts = { showAccountsWebView = true }
                    )
                }
            }
        }

        // Built-in Online Video Player Overlay
        state.activeOnlineVideo?.let { videoDetails ->
            OnlineVideoPlayerOverlay(
                details = videoDetails,
                isLoadingStream = state.isLoadingPlayer,
                relatedVideos = state.relatedVideos,
                strings = strings,
                onClose = { viewModel.closeOnlineVideo() },
                onSelectRelated = { viewModel.openOnlineVideo(it) },
                onDownload = { url -> viewModel.fetchUrl(url, saveToUrlHistory = false) }
            )
        }

        // Built-in Offline Video Player Overlay
        state.activeOfflineVideo?.let { savedItem ->
            OfflineVideoPlayerOverlay(
                item = savedItem,
                strings = strings,
                onClose = { viewModel.closeOfflineVideo() }
            )
        }

        // Private On-Device Connected Accounts WebView (Opened from Profile)
        if (showAccountsWebView) {
            BackHandler { showAccountsWebView = false }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showAccountsWebView = false }) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = strings.connectedAccounts,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    WebViewLoginScreen(viewModel = viewModel)
                }
            }
        }

        // Global MP3/MP4 Download Bottom Sheet (Works from Home, Player, URL, and History)
        if (state.showDownloadSheet && state.fetchedMedia != null) {
            QyvroDownloadBottomSheet(
                media = state.fetchedMedia!!,
                strings = strings,
                onDismiss = { viewModel.dismissDownloadSheet() },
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
