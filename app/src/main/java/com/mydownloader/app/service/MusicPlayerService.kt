package com.mydownloader.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.mydownloader.app.MainActivity
import com.mydownloader.app.R
import com.mydownloader.app.model.SavedMediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MusicPlayerState(
    val currentTrack: SavedMediaItem? = null,
    val playlist: List<SavedMediaItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val isRepeatOne: Boolean = false,
    val isShuffle: Boolean = false
)

class MusicPlayerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var notificationManager: NotificationManager
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_INDEX -> {
                val index = intent.getIntExtra(EXTRA_INDEX, 0)
                playTrackAt(index)
            }
            ACTION_TOGGLE -> togglePlayPause()
            ACTION_NEXT -> playNext()
            ACTION_PREV -> playPrevious()
            ACTION_SEEK -> {
                val pos = intent.getIntExtra(EXTRA_SEEK_MS, 0)
                seekTo(pos)
            }
            ACTION_TOGGLE_REPEAT -> {
                _state.value = _state.value.copy(isRepeatOne = !_state.value.isRepeatOne)
            }
            ACTION_TOGGLE_SHUFFLE -> {
                _state.value = _state.value.copy(isShuffle = !_state.value.isShuffle)
            }
            ACTION_STOP -> stopPlayer()
        }
        return START_NOT_STICKY
    }

    private fun playTrackAt(index: Int) {
        val list = pendingPlaylist.ifEmpty { _state.value.playlist }
        if (list.isEmpty()) return
        val safeIndex = index.coerceIn(0, list.lastIndex)
        val item = list[safeIndex]

        releasePlayer()

        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnPreparedListener { mp ->
                mp.start()
                _state.value = _state.value.copy(
                    currentTrack = item,
                    playlist = list,
                    currentIndex = safeIndex,
                    isPlaying = true,
                    positionMs = 0,
                    durationMs = mp.duration.coerceAtLeast(0)
                )
                updateForegroundNotification()
                startProgressLoop()
            }
            setOnCompletionListener {
                if (_state.value.isRepeatOne) {
                    seekTo(0)
                    start()
                } else {
                    playNext()
                }
            }
            setOnErrorListener { _, _, _ ->
                _state.value = _state.value.copy(isPlaying = false)
                true
            }
        }

        runCatching {
            player.setDataSource(applicationContext, item.uri)
            player.prepareAsync()
            mediaPlayer = player
            _state.value = _state.value.copy(
                currentTrack = item,
                playlist = list,
                currentIndex = safeIndex,
                isPlaying = true
            )
            updateForegroundNotification()
        }.onFailure {
            player.release()
        }
    }

    private fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            mp.pause()
            _state.value = _state.value.copy(isPlaying = false)
        } else {
            mp.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressLoop()
        }
        updateForegroundNotification()
    }

    private fun playNext() {
        val s = _state.value
        if (s.playlist.isEmpty()) return
        val nextIndex = if (s.isShuffle && s.playlist.size > 1) {
            (s.playlist.indices - s.currentIndex).random()
        } else {
            (s.currentIndex + 1) % s.playlist.size
        }
        playTrackAt(nextIndex)
    }

    private fun playPrevious() {
        val s = _state.value
        if (s.playlist.isEmpty()) return
        if ((mediaPlayer?.currentPosition ?: 0) > 3500) {
            seekTo(0)
            return
        }
        val prevIndex = if (s.currentIndex <= 0) s.playlist.lastIndex else s.currentIndex - 1
        playTrackAt(prevIndex)
    }

    private fun seekTo(posMs: Int) {
        val mp = mediaPlayer ?: return
        val target = posMs.coerceIn(0, mp.duration.coerceAtLeast(0))
        mp.seekTo(target)
        _state.value = _state.value.copy(positionMs = target)
    }

    private fun stopPlayer() {
        releasePlayer()
        _state.value = MusicPlayerState()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NOTIF_ID)
        stopSelf()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = serviceScope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && mp.isPlaying) {
                    _state.value = _state.value.copy(
                        positionMs = mp.currentPosition.coerceAtLeast(0),
                        durationMs = mp.duration.coerceAtLeast(_state.value.durationMs)
                    )
                }
                delay(400)
            }
        }
    }

    private fun releasePlayer() {
        progressJob?.cancel()
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "QYVRO Music Player",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background offline music playback controls"
                setShowBadge(false)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun updateForegroundNotification() {
        val track = _state.value.currentTrack ?: return
        val notification = buildNotification(track.displayName, _state.value.isPlaying)
        ServiceCompat.startForeground(
            this,
            NOTIF_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
        )
    }

    private fun buildNotification(title: String, isPlaying: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this, 300, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        fun actionPending(action: String, code: Int): PendingIntent {
            val i = Intent(this, MusicPlayerService::class.java).apply { this.action = action }
            return PendingIntent.getService(this, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_download)
            .setColor(0xFF00E676.toInt())
            .setContentTitle(title.substringBeforeLast('.'))
            .setContentText(if (isPlaying) "QYVRO Music • Playing" else "QYVRO Music • Paused")
            .setOngoing(isPlaying)
            .setSilent(true)
            .setContentIntent(openPending)
            .addAction(R.drawable.ic_download, "Prev", actionPending(ACTION_PREV, 301))
            .addAction(R.drawable.ic_check_circle, if (isPlaying) "Pause" else "Play", actionPending(ACTION_TOGGLE, 302))
            .addAction(R.drawable.ic_download, "Next", actionPending(ACTION_NEXT, 303))
            .addAction(R.drawable.ic_cancel, "Close", actionPending(ACTION_STOP, 304))
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        releasePlayer()
        serviceScope.cancel()
    }

    companion object {
        private const val CHANNEL_ID = "qyvro_music_playback"
        private const val NOTIF_ID = 3001

        private const val ACTION_PLAY_INDEX = "com.qyvro.app.music.PLAY_INDEX"
        private const val ACTION_TOGGLE = "com.qyvro.app.music.TOGGLE"
        private const val ACTION_NEXT = "com.qyvro.app.music.NEXT"
        private const val ACTION_PREV = "com.qyvro.app.music.PREV"
        private const val ACTION_SEEK = "com.qyvro.app.music.SEEK"
        private const val ACTION_TOGGLE_REPEAT = "com.qyvro.app.music.REPEAT"
        private const val ACTION_TOGGLE_SHUFFLE = "com.qyvro.app.music.SHUFFLE"
        private const val ACTION_STOP = "com.qyvro.app.music.STOP"
        private const val EXTRA_INDEX = "extra_index"
        private const val EXTRA_SEEK_MS = "extra_seek_ms"

        @Volatile
        private var pendingPlaylist: List<SavedMediaItem> = emptyList()

        private val _state = MutableStateFlow(MusicPlayerState())
        val state: StateFlow<MusicPlayerState> = _state

        fun playFromList(context: Context, list: List<SavedMediaItem>, index: Int) {
            pendingPlaylist = list
            val intent = Intent(context, MusicPlayerService::class.java).apply {
                action = ACTION_PLAY_INDEX
                putExtra(EXTRA_INDEX, index)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun togglePlayPause(context: Context) {
            context.startService(Intent(context, MusicPlayerService::class.java).apply { action = ACTION_TOGGLE })
        }

        fun next(context: Context) {
            context.startService(Intent(context, MusicPlayerService::class.java).apply { action = ACTION_NEXT })
        }

        fun previous(context: Context) {
            context.startService(Intent(context, MusicPlayerService::class.java).apply { action = ACTION_PREV })
        }

        fun seekTo(context: Context, posMs: Int) {
            context.startService(Intent(context, MusicPlayerService::class.java).apply {
                action = ACTION_SEEK
                putExtra(EXTRA_SEEK_MS, posMs)
            })
        }

        fun toggleRepeat(context: Context) {
            context.startService(Intent(context, MusicPlayerService::class.java).apply { action = ACTION_TOGGLE_REPEAT })
        }

        fun toggleShuffle(context: Context) {
            context.startService(Intent(context, MusicPlayerService::class.java).apply { action = ACTION_TOGGLE_SHUFFLE })
        }

        fun stop(context: Context) {
            context.startService(Intent(context, MusicPlayerService::class.java).apply { action = ACTION_STOP })
        }
    }
}
