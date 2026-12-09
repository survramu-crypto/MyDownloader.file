package com.mydownloader.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.mydownloader.app.MainActivity
import com.mydownloader.app.R
import com.mydownloader.app.core.DownloadProgressParser
import com.mydownloader.app.core.DownloaderManager
import com.mydownloader.app.core.ParsedProgress
import com.mydownloader.app.core.StorageHelper
import com.mydownloader.app.model.ActiveDownloadState
import com.mydownloader.app.model.DownloadTaskSpec
import com.mydownloader.app.model.formatFileSize
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

class DownloadForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var notificationManager: NotificationManager

    private var activeJob: Job? = null
    private var currentTaskId: String? = null
    private var lastNotifyTimeMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannels()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                @Suppress("DEPRECATION")
                val spec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getSerializableExtra(EXTRA_TASK_SPEC, DownloadTaskSpec::class.java)
                } else {
                    intent.getSerializableExtra(EXTRA_TASK_SPEC) as? DownloadTaskSpec
                }
                if (spec != null) startDownloadTask(spec)
            }

            ACTION_CANCEL -> {
                val targetId = intent.getStringExtra(EXTRA_TASK_ID) ?: currentTaskId
                cancelCurrentDownload(targetId)
            }
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        cancelCurrentDownload(currentTaskId)
        stopSelf(startId)
    }

    private fun startDownloadTask(spec: DownloadTaskSpec) {
        currentTaskId?.let { YoutubeDL.getInstance().destroyProcessById(it) }
        activeJob?.cancel()

        currentTaskId = spec.id
        val initialNotification = buildProgressNotification(
            taskId = spec.id,
            title = spec.title,
            percent = 0,
            statusLine = "Starting download...",
            indeterminate = true
        )

        ServiceCompat.startForeground(
            this,
            PROGRESS_NOTIFICATION_ID,
            initialNotification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
        )

        _activeDownload.value = ActiveDownloadState(
            taskId = spec.id,
            title = spec.title,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = spec.estimatedTotalBytes,
            speedText = "Starting...",
            statusLine = "Starting download..."
        )

        activeJob = serviceScope.launch {
            val workDir = StorageHelper.createWorkDir(applicationContext, spec.id)
            var lastParsed: ParsedProgress? = null

            try {
                val finishedFile = DownloaderManager.executeDownload(
                    context = applicationContext,
                    spec = spec,
                    workDir = workDir
                ) { progress, _, line ->
                    val parsed = DownloadProgressParser.parse(
                        line = line,
                        callbackProgress = progress,
                        fallbackTotalBytes = spec.estimatedTotalBytes,
                        previous = lastParsed
                    )
                    lastParsed = parsed

                    _activeDownload.value = ActiveDownloadState(
                        taskId = spec.id,
                        title = spec.title,
                        progressPercent = parsed.percent,
                        downloadedBytes = parsed.downloadedBytes,
                        totalBytes = parsed.totalBytes,
                        speedText = parsed.speedText,
                        statusLine = parsed.formattedLine,
                        isMerging = parsed.isMerging
                    )

                    val now = System.currentTimeMillis()
                    if (now - lastNotifyTimeMs >= 350L || parsed.isMerging || parsed.percent >= 100) {
                        lastNotifyTimeMs = now
                        notificationManager.notify(
                            PROGRESS_NOTIFICATION_ID,
                            buildProgressNotification(
                                taskId = spec.id,
                                title = spec.title,
                                percent = parsed.percent,
                                statusLine = parsed.formattedLine,
                                indeterminate = parsed.isMerging || (parsed.percent == 0 && parsed.downloadedBytes == 0L)
                            )
                        )
                    }
                }

                val published = StorageHelper.publishToDownloads(
                    context = applicationContext,
                    sourceFile = finishedFile,
                    mediaType = spec.mediaType
                )

                workDir.deleteRecursively()

                showCompletionNotification(
                    displayName = published.displayName,
                    sizeBytes = published.sizeBytes,
                    mimeType = published.mimeType,
                    openUri = published.openUri
                )

                _events.emit(DownloadEvent.Completed(published.displayName))
            } catch (e: CancellationException) {
                workDir.deleteRecursively()
                _events.emit(DownloadEvent.Cancelled(spec.title))
            } catch (e: Exception) {
                workDir.deleteRecursively()
                val msg = e.localizedMessage ?: "Download failed"
                if (msg.contains("destroyed", ignoreCase = true) || msg.contains("interrupted", ignoreCase = true)) {
                    _events.emit(DownloadEvent.Cancelled(spec.title))
                } else {
                    Log.e(TAG, "Download error", e)
                    showFailureNotification(spec.title, msg)
                    _events.emit(DownloadEvent.Failed(msg))
                }
            } finally {
                if (currentTaskId == spec.id) {
                    currentTaskId = null
                    _activeDownload.value = null
                    ServiceCompat.stopForeground(this@DownloadForegroundService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    private fun cancelCurrentDownload(taskId: String?) {
        taskId?.let { YoutubeDL.getInstance().destroyProcessById(it) }
        activeJob?.cancel()
        activeJob = null
        currentTaskId = null
        _activeDownload.value = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(PROGRESS_NOTIFICATION_ID)
        stopSelf()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS_ID,
                "QYVRO Active Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live download progress and speed"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }

            val completeChannel = NotificationChannel(
                CHANNEL_COMPLETE_ID,
                "QYVRO Completed Downloads",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when downloads finish"
                enableVibration(true)
                enableLights(true)
            }

            notificationManager.createNotificationChannel(progressChannel)
            notificationManager.createNotificationChannel(completeChannel)
        }
    }

    private fun buildProgressNotification(
        taskId: String,
        title: String,
        percent: Int,
        statusLine: String,
        indeterminate: Boolean
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(this, DownloadForegroundService::class.java).apply {
            action = ACTION_CANCEL
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val cancelPendingIntent = PendingIntent.getService(
            this,
            101,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_PROGRESS_ID)
            .setSmallIcon(R.drawable.ic_download)
            .setColor(0xFF00E676.toInt())
            .setContentTitle(title)
            .setContentText(statusLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusLine))
            .setProgress(100, percent.coerceIn(0, 100), indeterminate)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openAppPendingIntent)
            .addAction(R.drawable.ic_cancel, "Cancel", cancelPendingIntent)
            .build()
    }

    private fun showCompletionNotification(
        displayName: String,
        sizeBytes: Long,
        mimeType: String,
        openUri: android.net.Uri
    ) {
        val playIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(openUri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val notifId = completionCounter.incrementAndGet()
        val tapPendingIntent = PendingIntent.getActivity(
            this,
            notifId,
            Intent.createChooser(playIntent, "Open with"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentLine = "$displayName • ${formatFileSize(sizeBytes)}"

        val notification = NotificationCompat.Builder(this, CHANNEL_COMPLETE_ID)
            .setSmallIcon(R.drawable.ic_check_circle)
            .setColor(0xFF00E676.toInt())
            .setContentTitle("QYVRO • Download Complete")
            .setContentText(contentLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentLine))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)
            .build()

        notificationManager.notify(notifId, notification)
    }

    private fun showFailureNotification(title: String, error: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_COMPLETE_ID)
            .setSmallIcon(R.drawable.ic_cancel)
            .setContentTitle("Download Failed")
            .setContentText("$title: $error")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(completionCounter.incrementAndGet(), notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    sealed class DownloadEvent {
        data class Completed(val fileName: String) : DownloadEvent()
        data class Cancelled(val title: String) : DownloadEvent()
        data class Failed(val message: String) : DownloadEvent()
    }

    companion object {
        private const val TAG = "DownloadFgService"
        private const val CHANNEL_PROGRESS_ID = "qyvro_download_progress"
        private const val CHANNEL_COMPLETE_ID = "qyvro_download_complete"
        private const val PROGRESS_NOTIFICATION_ID = 1001

        private const val ACTION_START = "com.qyvro.app.action.START_DOWNLOAD"
        private const val ACTION_CANCEL = "com.qyvro.app.action.CANCEL_DOWNLOAD"
        private const val EXTRA_TASK_SPEC = "extra_task_spec"
        private const val EXTRA_TASK_ID = "extra_task_id"

        private val completionCounter = AtomicInteger(2000)

        private val _activeDownload = MutableStateFlow<ActiveDownloadState?>(null)
        val activeDownload: StateFlow<ActiveDownloadState?> = _activeDownload

        private val _events = MutableSharedFlow<DownloadEvent>(extraBufferCapacity = 8)
        val events: SharedFlow<DownloadEvent> = _events

        fun enqueueDownload(context: Context, spec: DownloadTaskSpec) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TASK_SPEC, spec)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancelDownload(context: Context, taskId: String) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_TASK_ID, taskId)
            }
            context.startService(intent)
        }
    }
}
