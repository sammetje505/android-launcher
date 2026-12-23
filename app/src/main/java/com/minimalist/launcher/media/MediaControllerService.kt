package com.minimalist.launcher.media

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.minimalist.launcher.R
import com.minimalist.launcher.data.MediaAction
import com.minimalist.launcher.data.MediaState
import com.minimalist.launcher.MinimalistApplication

class MediaControllerService : Service() {

    private var mediaSessionManager: MediaSessionManager? = null
    private val activeControllers = mutableMapOf<String, MediaController>()
    private val mediaState = MutableLiveData<MediaState?>()
    private var mediaRepository: MediaRepository? = null

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "media_controller_channel"

        fun startIfNeeded(context: Context) {
            val intent = Intent(context, MediaControllerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        mediaRepository = (applicationContext as MinimalistApplication).mediaRepository
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                CHANNEL_ID,
                "Media Controller",
                android.app.NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(android.app.NotificationManager::class.java)?.createNotificationChannel(channel)
        }
        runCatching {
            val notification = createNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }
        listenForSessions()
    }

    override fun onDestroy() {
        activeControllers.values.forEach { it.unregisterCallback(controllerCallback) }
        stopForeground(true)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    fun getMediaState(): LiveData<MediaState?> = mediaState

    private fun listenForSessions() {
        runCatching {
            mediaSessionManager?.addOnActiveSessionsChangedListener(
                { controllers ->
                    updateControllers(controllers.orEmpty())
                },
                null
            )
        }
    }

    private fun updateControllers(controllers: List<MediaController>) {
        val currentPackages = activeControllers.keys.toSet()
        val newPackages = controllers.map { it.packageName }.toSet()

        currentPackages.minus(newPackages).forEach { pkg ->
            activeControllers[pkg]?.unregisterCallback(controllerCallback)
            activeControllers.remove(pkg)
        }

        controllers.forEach { controller ->
            if (!activeControllers.containsKey(controller.packageName)) {
                activeControllers[controller.packageName] = controller
                controller.registerCallback(controllerCallback)
                updateMediaState(controller)
            }
        }
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            state?.let { activeControllers.values.firstOrNull()?.let { updateMediaState(it) } }
        }

        override fun onMetadataChanged(metadata: android.media.MediaMetadata?) {
            metadata?.let { activeControllers.values.firstOrNull()?.let { updateMediaState(it) } }
        }
    }

    private fun updateMediaState(controller: MediaController) {
        val playbackState = controller.playbackState
        val metadata = controller.metadata

        val state = MediaState(
            packageName = controller.packageName,
            title = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE) ?: "",
            artist = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST) ?: "",
            artworkUri = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_ART_URI),
            isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING,
            position = playbackState?.position ?: 0,
            duration = metadata?.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION) ?: 0,
            actions = getAvailableActions(playbackState?.actions ?: 0)
        )

        mediaState.postValue(state)
        mediaRepository?.updateMediaState(state)
    }

    private fun getAvailableActions(actions: Long): Set<MediaAction> {
        val result = mutableSetOf<MediaAction>()
        if (actions and PlaybackState.ACTION_PLAY.toLong() != 0L) result.add(MediaAction.PLAY_PAUSE)
        if (actions and PlaybackState.ACTION_PAUSE.toLong() != 0L) result.add(MediaAction.PLAY_PAUSE)
        if (actions and PlaybackState.ACTION_SKIP_TO_NEXT.toLong() != 0L) result.add(MediaAction.NEXT)
        if (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS.toLong() != 0L) result.add(MediaAction.PREVIOUS)
        if (actions and PlaybackState.ACTION_STOP.toLong() != 0L) result.add(MediaAction.STOP)
        if (actions and PlaybackState.ACTION_REWIND.toLong() != 0L) result.add(MediaAction.REWIND)
        if (actions and PlaybackState.ACTION_FAST_FORWARD.toLong() != 0L) result.add(MediaAction.FAST_FORWARD)
        return result
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MediaControllerService::class.java)
        val pendingIntent = PendingIntent.getService(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_media_notification)
            .setContentTitle("Media Controller")
            .setContentText("Monitoring active media sessions")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
}