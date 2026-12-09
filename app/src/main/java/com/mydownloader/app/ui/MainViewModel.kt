package com.mydownloader.app.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mydownloader.app.MyDownloaderApp
import com.mydownloader.app.core.AppPrefs
import com.mydownloader.app.core.CookieHelper
import com.mydownloader.app.core.DownloaderManager
import com.mydownloader.app.core.StorageHelper
import com.mydownloader.app.model.AudioContainer
import com.mydownloader.app.model.DownloadMediaType
import com.mydownloader.app.model.DownloadTaskSpec
import com.mydownloader.app.model.FeedVideoItem
import com.mydownloader.app.model.FetchedMediaInfo
import com.mydownloader.app.model.SavedMediaItem
import com.mydownloader.app.model.VideoContainer
import com.mydownloader.app.model.VideoPlaybackDetails
import com.mydownloader.app.model.formatFileSize
import com.mydownloader.app.service.DownloadForegroundService
import com.mydownloader.app.service.MusicPlayerService
import com.mydownloader.app.ui.theme.AppThemeMode
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

data class QyvroUiState(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val languageCode: String = "en",
    val profileName: String = "QYVRO User",
    val avatarIndex: Int = 0,
    val wifiOnly: Boolean = false,
    val defaultQuality: String = "ask",
    val hasLocalCookies: Boolean = false,
    val isUpdatingEngine: Boolean = false,
    val toastMessage: String? = null,

    // URL Downloader state
    val urlInput: String = "",
    val isFetching: Boolean = false,
    val fetchError: String? = null,
    val fetchedMedia: FetchedMediaInfo? = null,
    val showDownloadSheet: Boolean = false,

    // History lists
    val searchHistory: List<String> = emptyList(),
    val urlHistory: List<String> = emptyList(),

    // Home Feed state
    val feedVideos: List<FeedVideoItem> = emptyList(),
    val isLoadingFeed: Boolean = false,
    val isRefreshingFeed: Boolean = false,
    val isLoadingMoreFeed: Boolean = false,
    val feedError: String? = null,
    val activeSearchQuery: String = "",

    // Built-in Video Player state
    val activeOnlineVideo: VideoPlaybackDetails? = null,
    val isLoadingPlayer: Boolean = false,
    val relatedVideos: List<FeedVideoItem> = emptyList(),
    val activeOfflineVideo: SavedMediaItem? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(
        QyvroUiState(
            themeMode = AppPrefs.getThemeMode(application),
            languageCode = AppPrefs.getLanguage(application),
            profileName = AppPrefs.getProfileName(application),
            avatarIndex = AppPrefs.getAvatarIndex(application),
            wifiOnly = AppPrefs.isWifiOnly(application),
            defaultQuality = AppPrefs.getDefaultQuality(application),
            hasLocalCookies = CookieHelper.hasActiveCookies(application),
            searchHistory = AppPrefs.getSearchHistory(application),
            urlHistory = AppPrefs.getUrlHistory(application)
        )
    )
    val uiState: StateFlow<QyvroUiState> = _uiState.asStateFlow()

    private val _savedMedia = MutableStateFlow<List<SavedMediaItem>>(emptyList())
    val savedMedia: StateFlow<List<SavedMediaItem>> = _savedMedia.asStateFlow()

    val activeDownload = DownloadForegroundService.activeDownload
    val musicState = MusicPlayerService.state

    private val seenFeedIds = LinkedHashSet<String>()
    private var feedPageCursor = 0

    private val discoveryTopics = listOf(
        "latest trending hindi songs",
        "viral comedy shorts india",
        "new movie trailers 2026",
        "cricket highlights india",
        "tech review hindi",
        "bollywood music video",
        "lofi chill beats",
        "travel vlog india",
        "gaming highlights",
        "motivational speech hindi"
    )

    init {
        refreshDownloads()
        observeServiceEvents()
        loadInitialFeed()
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

    // ==================== HOME FEED & SMART ALGORITHM ====================

    private fun nextSmartQuery(): String {
        val interests = AppPrefs.getInterests(getApplication())
        val pool = (interests + discoveryTopics).distinct()
        val query = pool[feedPageCursor % pool.size]
        feedPageCursor++
        return query
    }

    fun loadInitialFeed() {
        if (_uiState.value.feedVideos.isNotEmpty() || _uiState.value.isLoadingFeed) return
        _uiState.value = _uiState.value.copy(isLoadingFeed = true, feedError = null)
        viewModelScope.launch(Dispatchers.IO) {
            MyDownloaderApp.engineReady.first { it }
            runCatching {
                val query = nextSmartQuery()
                DownloaderManager.searchYouTube(getApplication(), query, limit = 14)
            }.onSuccess { list ->
                seenFeedIds.clear()
                val unique = list.filter { seenFeedIds.add(it.id) }
                _uiState.value = _uiState.value.copy(
                    feedVideos = unique,
                    isLoadingFeed = false,
                    feedError = if (unique.isEmpty()) "No videos found. Pull down to retry." else null
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoadingFeed = false,
                    feedError = err.localizedMessage ?: "Unable to load feed. Check internet."
                )
            }
        }
    }

    fun refreshFeed() {
        if (_uiState.value.isRefreshingFeed) return
        _uiState.value = _uiState.value.copy(isRefreshingFeed = true, feedError = null)
        viewModelScope.launch(Dispatchers.IO) {
            MyDownloaderApp.engineReady.first { it }
            val query = _uiState.value.activeSearchQuery.ifBlank { nextSmartQuery() }
            runCatching {
                DownloaderManager.searchYouTube(getApplication(), query, limit = 16)
            }.onSuccess { list ->
                val fresh = list.filter { it.id !in seenFeedIds }
                val finalBatch = if (fresh.isNotEmpty()) {
                    fresh.forEach { seenFeedIds.add(it.id) }
                    fresh + _uiState.value.feedVideos.take(10)
                } else {
                    seenFeedIds.clear()
                    list.shuffled().filter { seenFeedIds.add(it.id) }
                }
                _uiState.value = _uiState.value.copy(
                    feedVideos = finalBatch.distinctBy { it.id },
                    isRefreshingFeed = false,
                    feedError = null
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isRefreshingFeed = false,
                    feedError = err.localizedMessage ?: "Refresh failed"
                )
            }
        }
    }

    fun loadMoreFeed() {
        val s = _uiState.value
        if (s.isLoadingMoreFeed || s.isLoadingFeed || s.isRefreshingFeed) return
        _uiState.value = s.copy(isLoadingMoreFeed = true)
        viewModelScope.launch(Dispatchers.IO) {
            MyDownloaderApp.engineReady.first { it }
            val query = if (s.activeSearchQuery.isNotBlank()) {
                "${s.activeSearchQuery} ${listOf("latest", "new", "hd", "official", "full")[feedPageCursor++ % 5]}"
            } else {
                nextSmartQuery()
            }
            runCatching {
                DownloaderManager.searchYouTube(getApplication(), query, limit = 12)
            }.onSuccess { more ->
                val uniqueNew = more.filter { seenFeedIds.add(it.id) }
                _uiState.value = _uiState.value.copy(
                    feedVideos = _uiState.value.feedVideos + uniqueNew,
                    isLoadingMoreFeed = false
                )
            }.onFailure {
                _uiState.value = _uiState.value.copy(isLoadingMoreFeed = false)
            }
        }
    }

    fun searchVideos(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return
        AppPrefs.addSearchHistory(getApplication(), query)
        _uiState.value = _uiState.value.copy(
            activeSearchQuery = query,
            searchHistory = AppPrefs.getSearchHistory(getApplication()),
            isLoadingFeed = true,
            feedError = null
        )
        viewModelScope.launch(Dispatchers.IO) {
            MyDownloaderApp.engineReady.first { it }
            runCatching {
                DownloaderManager.searchYouTube(getApplication(), query, limit = 16)
            }.onSuccess { results ->
                seenFeedIds.clear()
                val unique = results.filter { seenFeedIds.add(it.id) }
                _uiState.value = _uiState.value.copy(
                    feedVideos = unique,
                    isLoadingFeed = false,
                    feedError = if (unique.isEmpty()) "No videos matched \"$query\"" else null
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoadingFeed = false,
                    feedError = err.localizedMessage ?: "Search failed"
                )
            }
        }
    }

    fun clearSearchFilter() {
        _uiState.value = _uiState.value.copy(activeSearchQuery = "")
        seenFeedIds.clear()
        _uiState.value = _uiState.value.copy(feedVideos = emptyList())
        loadInitialFeed()
    }

    fun removeSearchHistory(query: String) {
        AppPrefs.removeSearchHistory(getApplication(), query)
        _uiState.value = _uiState.value.copy(searchHistory = AppPrefs.getSearchHistory(getApplication()))
    }

    fun clearSearchHistory() {
        AppPrefs.clearSearchHistory(getApplication())
        _uiState.value = _uiState.value.copy(searchHistory = emptyList())
    }

    // ==================== BUILT-IN VIDEO PLAYERS ====================

    fun openOnlineVideo(item: FeedVideoItem) {
        AppPrefs.recordInterest(getApplication(), item.title.split(" ").take(3).joinToString(" "))
        _uiState.value = _uiState.value.copy(
            isLoadingPlayer = true,
            activeOnlineVideo = VideoPlaybackDetails(
                videoId = item.id,
                sourceUrl = item.url,
                streamUrl = "",
                title = item.title,
                channelName = item.channelName,
                subscriberCount = 0L,
                viewCount = item.viewCount,
                likeCount = 0L,
                durationSeconds = item.durationSeconds,
                thumbnailUrl = item.thumbnailUrl,
                description = ""
            ),
            relatedVideos = _uiState.value.feedVideos.filter { it.id != item.id }.take(10)
        )
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                DownloaderManager.fetchPlaybackDetails(getApplication(), item.url)
            }.onSuccess { details ->
                if (_uiState.value.activeOnlineVideo?.videoId == item.id) {
                    _uiState.value = _uiState.value.copy(
                        activeOnlineVideo = details,
                        isLoadingPlayer = false
                    )
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(isLoadingPlayer = false)
                showMessage(err.localizedMessage ?: "Could not load video stream")
            }
        }
    }

    fun closeOnlineVideo() {
        _uiState.value = _uiState.value.copy(activeOnlineVideo = null, isLoadingPlayer = false)
    }

    fun openOfflineVideo(item: SavedMediaItem) {
        _uiState.value = _uiState.value.copy(activeOfflineVideo = item)
    }

    fun closeOfflineVideo() {
        _uiState.value = _uiState.value.copy(activeOfflineVideo = null)
    }

    // ==================== URL DOWNLOADER & HISTORY ====================

    fun updateUrlInput(url: String) {
        _uiState.value = _uiState.value.copy(urlInput = url, fetchError = null)
    }

    fun fetchUrl(rawUrl: String = _uiState.value.urlInput, saveToUrlHistory: Boolean = true) {
        val cleaned = rawUrl.trim()
        if (cleaned.isEmpty() || (!cleaned.startsWith("http://") && !cleaned.startsWith("https://"))) {
            _uiState.value = _uiState.value.copy(fetchError = "Please paste a valid http/https link.")
            return
        }

        if (saveToUrlHistory) {
            AppPrefs.addUrlHistory(getApplication(), cleaned)
        }

        _uiState.value = _uiState.value.copy(
            urlInput = cleaned,
            urlHistory = AppPrefs.getUrlHistory(getApplication()),
            isFetching = true,
            fetchError = null,
            showDownloadSheet = false
        )

        viewModelScope.launch(Dispatchers.IO) {
            MyDownloaderApp.engineReady.first { it }
            runCatching {
                DownloaderManager.fetchMetadata(getApplication(), cleaned)
            }.onSuccess { info ->
                _uiState.value = _uiState.value.copy(
                    isFetching = false,
                    fetchedMedia = info,
                    showDownloadSheet = true,
                    fetchError = null
                )
            }.onFailure { e ->
                _uiState.value = _uiState.value.copy(
                    isFetching = false,
                    fetchError = e.localizedMessage ?: "Failed to fetch link. Try signing in via Profile > Connected Accounts."
                )
            }
        }
    }

    fun dismissDownloadSheet() {
        _uiState.value = _uiState.value.copy(showDownloadSheet = false)
    }

    private fun canDownloadOnCurrentNetwork(): Boolean {
        if (!_uiState.value.wifiOnly) return true
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    fun startAudioDownload(container: AudioContainer, bitrateKbps: Int, estimatedBytes: Long) {
        if (!canDownloadOnCurrentNetwork()) {
            showMessage("Wi-Fi Only mode is ON. Connect to Wi-Fi or turn it off in Profile.")
            return
        }
        val media = _uiState.value.fetchedMedia ?: return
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
        dismissDownloadSheet()
        showMessage("Downloading MP3 ${bitrateKbps}k...")
    }

    fun startVideoDownload(container: VideoContainer, height: Int, estimatedBytes: Long) {
        if (!canDownloadOnCurrentNetwork()) {
            showMessage("Wi-Fi Only mode is ON. Connect to Wi-Fi or turn it off in Profile.")
            return
        }
        val media = _uiState.value.fetchedMedia ?: return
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
        dismissDownloadSheet()
        showMessage("Downloading MP4 ${height}p...")
    }

    fun cancelActiveDownload() {
        val active = activeDownload.value ?: return
        DownloadForegroundService.cancelDownload(getApplication(), active.taskId)
    }

    fun removeUrlHistory(url: String) {
        AppPrefs.removeUrlHistory(getApplication(), url)
        _uiState.value = _uiState.value.copy(urlHistory = AppPrefs.getUrlHistory(getApplication()))
    }

    fun clearUrlHistory() {
        AppPrefs.clearUrlHistory(getApplication())
        _uiState.value = _uiState.value.copy(urlHistory = emptyList())
    }

    fun refreshDownloads() {
        viewModelScope.launch(Dispatchers.IO) {
            _savedMedia.value = StorageHelper.listCompletedDownloads(getApplication())
        }
    }

    fun deleteSavedMedia(item: SavedMediaItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = StorageHelper.deleteMedia(getApplication(), item)
            refreshDownloads()
            showMessage(if (ok) "Deleted" else "Could not delete file")
        }
    }

    fun renameSavedMedia(item: SavedMediaItem, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val ok = StorageHelper.renameMedia(getApplication(), item, newName)
            refreshDownloads()
            showMessage(if (ok) "Renamed" else "Could not rename file")
        }
    }

    // ==================== PROFILE & SETTINGS ====================

    fun setThemeMode(mode: AppThemeMode) {
        AppPrefs.setThemeMode(getApplication(), mode)
        _uiState.value = _uiState.value.copy(themeMode = mode)
    }

    fun setLanguage(code: String) {
        AppPrefs.setLanguage(getApplication(), code)
        _uiState.value = _uiState.value.copy(languageCode = code)
    }

    fun updateProfile(name: String, avatarIndex: Int) {
        AppPrefs.setProfileName(getApplication(), name)
        AppPrefs.setAvatarIndex(getApplication(), avatarIndex)
        _uiState.value = _uiState.value.copy(
            profileName = AppPrefs.getProfileName(getApplication()),
            avatarIndex = avatarIndex
        )
    }

    fun setWifiOnly(enabled: Boolean) {
        AppPrefs.setWifiOnly(getApplication(), enabled)
        _uiState.value = _uiState.value.copy(wifiOnly = enabled)
    }

    fun setDefaultQuality(quality: String) {
        AppPrefs.setDefaultQuality(getApplication(), quality)
        _uiState.value = _uiState.value.copy(defaultQuality = quality)
    }

    fun clearCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = StorageHelper.clearAppCache(getApplication())
            showMessage("Cache cleared (${formatFileSize(freed)})")
        }
    }

    fun updateEngine() {
        if (_uiState.value.isUpdatingEngine) return
        _uiState.value = _uiState.value.copy(isUpdatingEngine = true)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                YoutubeDL.getInstance().updateYoutubeDL(getApplication())
            }.onSuccess { status ->
                val msg = when (status) {
                    YoutubeDL.UpdateStatus.DONE -> "Engine updated to latest!"
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "Engine is already up to date"
                    else -> "Engine ready"
                }
                _uiState.value = _uiState.value.copy(isUpdatingEngine = false)
                showMessage(msg)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(isUpdatingEngine = false)
                showMessage(err.localizedMessage ?: "Engine update failed")
            }
        }
    }

    fun refreshCookieStatus() {
        _uiState.value = _uiState.value.copy(
            hasLocalCookies = CookieHelper.hasActiveCookies(getApplication())
        )
    }

    fun showMessage(msg: String) {
        _uiState.value = _uiState.value.copy(toastMessage = msg)
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(toastMessage = null)
    }
}
