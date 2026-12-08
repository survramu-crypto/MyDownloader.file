package com.mydownloader.app

import android.app.Application
import android.util.Log
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MyDownloaderApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        initEngine()
    }

    private fun initEngine() {
        appScope.launch {
            try {
                YoutubeDL.getInstance().init(applicationContext)
                FFmpeg.getInstance().init(applicationContext)
                Aria2c.getInstance().init(applicationContext)
                _engineReady.value = true
                _engineStatus.value = "Checking yt-dlp updates..."
                val status = YoutubeDL.getInstance().updateYoutubeDL(applicationContext)
                _engineStatus.value = when (status) {
                    YoutubeDL.UpdateStatus.DONE -> "yt-dlp updated to latest"
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "Engine ready (up to date)"
                    else -> "Engine ready"
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize youtubedl-android", e)
                _engineStatus.value = "Init warning: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    companion object {
        private const val TAG = "MyDownloaderApp"

        private val _engineReady = MutableStateFlow(false)
        val engineReady: StateFlow<Boolean> = _engineReady

        private val _engineStatus = MutableStateFlow("Initializing on-device engine...")
        val engineStatus: StateFlow<String> = _engineStatus
    }
}
