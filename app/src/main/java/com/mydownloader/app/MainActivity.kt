package com.mydownloader.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.mydownloader.app.ui.DownloadsScreen
import com.mydownloader.app.ui.HomeScreen
import com.mydownloader.app.ui.MainViewModel
import com.mydownloader.app.ui.WebViewLoginScreen
import com.mydownloader.app.ui.theme.BrandRed
import com.mydownloader.app.ui.theme.DarkBg
import com.mydownloader.app.ui.theme.DarkSurface
import com.mydownloader.app.ui.theme.MyDownloaderTheme
import com.mydownloader.app.ui.theme.TextSecondary

private enum class AppTab(val label: String) {
    HOME("Home"),
    DOWNLOADS("Downloads"),
    ACCOUNTS("Login")
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions handled gracefully; downloads still run even if notification denied */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestRuntimePermissions()
        handleIncomingSharedIntent(intent)

        setContent {
            MyDownloaderTheme {
                MainAppScaffold(viewModel = viewModel)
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
                viewModel.fetchUrl(extractedUrl)
            }
        }
    }

    private fun requestRuntimePermissions() {
        val needed = mutableListOf<String>()

        // Android 13+ (API 33+) runtime notification permission for live download shade & completion pop-ups
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                needed.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Android 7-9 (API 24-28) legacy external storage permission for public Downloads/MyDownloader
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
private fun MainAppScaffold(viewModel: MainViewModel) {
    val context = LocalContext.current
    val homeState by viewModel.homeState.collectAsState()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }

    LaunchedEffect(homeState.toastMessage) {
        homeState.toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = DarkBg,
        bottomBar = {
            NavigationBar(containerColor = DarkSurface) {
                NavigationBarItem(
                    selected = currentTab == AppTab.HOME,
                    onClick = { currentTab = AppTab.HOME },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                    label = { Text(AppTab.HOME.label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BrandRed,
                        selectedTextColor = BrandRed,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = BrandRed.copy(alpha = 0.14f)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.DOWNLOADS,
                    onClick = { currentTab = AppTab.DOWNLOADS },
                    icon = { Icon(Icons.Rounded.Folder, contentDescription = "Downloads") },
                    label = { Text(AppTab.DOWNLOADS.label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BrandRed,
                        selectedTextColor = BrandRed,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = BrandRed.copy(alpha = 0.14f)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.ACCOUNTS,
                    onClick = { currentTab = AppTab.ACCOUNTS },
                    icon = { Icon(Icons.Rounded.Language, contentDescription = "Login") },
                    label = { Text(AppTab.ACCOUNTS.label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = BrandRed,
                        selectedTextColor = BrandRed,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = BrandRed.copy(alpha = 0.14f)
                    )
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
                AppTab.HOME -> HomeScreen(
                    viewModel = viewModel,
                    onOpenLogin = { currentTab = AppTab.ACCOUNTS }
                )
                AppTab.DOWNLOADS -> DownloadsScreen(viewModel = viewModel)
                AppTab.ACCOUNTS -> WebViewLoginScreen(viewModel = viewModel)
            }
        }
    }
}
