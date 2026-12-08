package com.mydownloader.app.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mydownloader.app.core.CookieHelper
import com.mydownloader.app.ui.theme.BrandAccentGreen
import com.mydownloader.app.ui.theme.BrandRed
import com.mydownloader.app.ui.theme.DarkBg
import com.mydownloader.app.ui.theme.DarkCard
import com.mydownloader.app.ui.theme.DarkSurface
import com.mydownloader.app.ui.theme.TextPrimary
import com.mydownloader.app.ui.theme.TextSecondary

private data class SitePreset(val name: String, val url: String)

private val presets = listOf(
    SitePreset("YouTube", "https://m.youtube.com"),
    SitePreset("Instagram", "https://www.instagram.com/accounts/login/"),
    SitePreset("Facebook", "https://m.facebook.com"),
    SitePreset("X / Twitter", "https://x.com/i/flow/login"),
    SitePreset("TikTok", "https://www.tiktok.com/login")
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewLoginScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    var addressText by remember { mutableStateOf(presets.first().url) }
    var currentLoadedUrl by remember { mutableStateOf(presets.first().url) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        // Top Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Local Account Login",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Cookies stay 100% on your device (Netscape cookies.txt)",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                IconButton(onClick = {
                    CookieHelper.clearCookies(context)
                    viewModel.refreshCookieStatus()
                    viewModel.showMessage("Cleared all local cookies")
                }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Clear Cookies", tint = Color(0xFFFF7A7A))
                }

                Button(
                    onClick = {
                        val count = CookieHelper.captureCookiesForUrl(context, currentLoadedUrl)
                        viewModel.refreshCookieStatus()
                        if (count > 0) {
                            viewModel.showMessage("Saved $count local cookies to cookies.txt")
                        } else {
                            viewModel.showMessage("No session cookies found yet—please sign in first")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandAccentGreen, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Save", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Quick Site Presets
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { preset ->
                    FilterChip(
                        selected = currentLoadedUrl.contains(preset.url.substringAfter("://").substringBefore("/")),
                        onClick = {
                            addressText = preset.url
                            webViewRef?.loadUrl(preset.url)
                        },
                        label = { Text(preset.name, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandRed,
                            selectedLabelColor = Color.White,
                            containerColor = DarkCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = addressText,
                    onValueChange = { addressText = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandRed,
                        unfocusedBorderColor = Color(0xFF343A4A),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = DarkCard,
                        unfocusedContainerColor = DarkCard
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val target = addressText.trim().let {
                            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
                        }
                        addressText = target
                        webViewRef?.loadUrl(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Go", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Embedded WebView with Automatic Local Cookie Capture
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true

                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            return false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (!url.isNullOrBlank()) {
                                currentLoadedUrl = url
                                addressText = url
                                // Automatically mirror local session cookies into Netscape cookies.txt
                                val saved = CookieHelper.captureCookiesForUrl(ctx, url)
                                if (saved > 0) {
                                    viewModel.refreshCookieStatus()
                                }
                            }
                        }
                    }

                    loadUrl(addressText)
                    webViewRef = this
                }
            }
        )
    }
}
