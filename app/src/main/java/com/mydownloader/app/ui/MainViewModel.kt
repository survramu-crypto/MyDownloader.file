package com.mydownloader.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mydownloader.app.core.CookieHelper
import com.mydownloader.app.core.DownloaderManager
import com.mydownloader.app.core.StorageHelper
import com.mydownloader.app.model.AudioContainer
import com.mydownloader.app.model.DownloadMediaType
import com.mydownloader.app.model.DownloadTaskSpec
import com.mydownloader.app.model.FetchedMediaInfo
import com.mydownloader.app.model.SavedMediaItem
import com.mydownloader.app.model.VideoContainer
import com.mydownloader.app.service.DownloadForegroundService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class HomeUiState(
    val urlInput: String = "",
    val isFetching: Boolean = false,
    val fetchError: String? = null,
    val fetchedMedia: FetchedMediaInfo? = null,
    val showBottomSheet: Boolean = false,
    val hasLocalCookies: Boolean = false,
    val toastMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _homeState = MutableStateFlow(
        HomeUiState(hasLocalCookies = CookieHelper.hasActiveCookies(application))
    )
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _savedMedia = MutableStateFlow<List<SavedMediaItem>>(emptyList())
    val savedMedia: StateFlow<List<SavedMediaItem>> = _savedMedia.asStateFlow()

    val activeDownload = DownloadForegroundService.activeDownload

    init {
        refreshDownloads()
        observeServiceEvents()
    }

    private fun observeServiceEvents() {
        viewModelScope.launch {
            DownloadForegroundService.events.collect { event ->
                when (event) {
                    is DownloadForegroundService.DownloadEvent.Completed -> {
                        refreshDownloads()
                        showMessage("Saved: ${event.fileName}")
                    }
                    is DownloadForegroundService.DownloadEvent.Cancelled -> {
                        showMessage("Download cancelled")
                    }
                    is DownloadForegroundService.DownloadEvent.Failed -> {
                        showMessage("Error: ${event.message}")
                    }
                }
            }
        }
    }

    fun updateUrlInput(url: String) {
        _homeState.value = _homeState.value.copy(urlInput = url, fetchError = null)
    }

    fun fetchUrl(rawUrl: String = _homeState.value.urlInput) {
        val cleaned = rawUrl.trim()
        if (cleaned.isEmpty() || (!cleaned.startsWith("http://") && !cleaned.startsWith("https://"))) {
            _homeState.value = _homeState.value.copy(fetchError = "Please paste a valid http/https video URL.")
            return
        }

        _homeState.value = _homeState.value.copy(
            urlInput = cleaned,
            isFetching = true,
            fetchError = null,
            showBottomSheet = false
        )

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val info = DownloaderManager.fetchMetadata(getApplication(), cleaned)
                _homeState.value = _homeState.value.copy(
                    isFetching = false,
                    fetchedMedia = info,
                    showBottomSheet = true,
                    fetchError = null
                )
            } catch (e: Exception) {
                _homeState.value = _homeState.value.copy(
                    isFetching = false,
                    fetchError = e.localizedMessage ?: "Failed to fetch metadata. Try signing in via Login tab if login is required."
                )
            }
        }
    }

    fun dismissBottomSheet() {
        _homeState.value = _homeState.value.copy(showBottomSheet = false)
    }

    fun startAudioDownload(container: AudioContainer, bitrateKbps: Int, estimatedBytes: Long) {
        val media = _homeState.value.fetchedMedia ?: return
        val spec = DownloadTaskSpec(
            id = UUID.randomUUID().toString(),
            url = media.sourceUrl,
            title = media.title,
            mediaType = DownloadMediaType.AUDIO,
            audioContainer = container,
            audioBitrateKbps = bitrateKbps,
            estimatedTotalBytes = estimatedBytes
        )
        DownloadForegroundService.enqueueDownload(getApplication(), spec)
        dismissBottomSheet()
        showMessage("Started ${container.label} ${bitrateKbps}k download")
    }

    fun startVideoDownload(container: VideoContainer, height: Int, estimatedBytes: Long) {
        val media = _homeState.value.fetchedMedia ?: return
        val spec = DownloadTaskSpec(
            id = UUID.randomUUID().toString(),
            url = media.sourceUrl,
            title = media.title,
            mediaType = DownloadMediaType.VIDEO,
            videoContainer = container,
            videoHeight = height,
            estimatedTotalBytes = estimatedBytes
        )
        DownloadForegroundService.enqueueDownload(getApplication(), spec)
        dismissBottomSheet()
        showMessage("Started ${container.label} ${height}p download")
    }

    fun cancelActiveDownload() {
        val active = activeDownload.value ?: return
        DownloadForegroundService.cancelDownload(getApplication(), active.taskId)
    }

    fun refreshDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = StorageHelper.listCompletedDownloads(getApplication())
            _savedMedia.value = list
        }
    }

    fun refreshCookieStatus() {
        _homeState.value = _homeState.value.copy(
            hasLocalCookies = CookieHelper.hasActiveCookies(getApplication())
        )
    }

    fun showMessage(msg: String) {
        _homeState.value = _homeState.value.copy(toastMessage = msg)
    }

    fun clearMessage() {
        _homeState.value = _homeState.value.copy(toastMessage = null)
    }
}
