package com.minimalist.launcher.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.minimalist.launcher.data.MediaAction
import com.minimalist.launcher.data.MediaState
import com.minimalist.launcher.notification.NotificationListener
import com.minimalist.launcher.ui.components.toMonochrome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MediaWidgetController(context: Context) {

    private val appContext = context.applicationContext
    private val sessionManager =
        appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val listenerComponent =
        ComponentName(appContext, NotificationListener::class.java)

    private val _state = MutableStateFlow<MediaState?>(null)
    val state: StateFlow<MediaState?> = _state.asStateFlow()

    private val _artwork = MutableStateFlow<ImageBitmap?>(null)
    val artwork: StateFlow<ImageBitmap?> = _artwork.asStateFlow()

    private var current: MediaController? = null
    private var registered = false
    private var lastArtworkKey: String? = null
    private var lastArtworkBitmap: ImageBitmap? = null

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishCurrent()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishCurrent()
        }

        override fun onSessionDestroyed() {
            current?.unregisterCallback(this)
            current = null
            _state.value = null
            _artwork.value = null
            refresh()
        }
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bind(controllers)
        }

    fun refresh() {
        if (sessionManager == null) return
        try {
            if (!registered) {
                sessionManager.addOnActiveSessionsChangedListener(
                    sessionsListener,
                    listenerComponent
                )
                registered = true
            }
        } catch (e: Exception) {
            registered = false
        }
        try {
            bind(sessionManager.getActiveSessions(listenerComponent))
        } catch (e: Exception) {
            // Notification access has not been granted yet
            _state.value = null
            _artwork.value = null
        }
    }

    private fun bind(controllers: List<MediaController>?) {
        val list = controllers.orEmpty()
        val chosen = list.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: list.firstOrNull()

        if (chosen == null) {
            current?.unregisterCallback(callback)
            current = null
            _state.value = null
            _artwork.value = null
            return
        }

        if (chosen.sessionToken != current?.sessionToken) {
            current?.unregisterCallback(callback)
            current = chosen
            chosen.registerCallback(callback)
        }
        publish(chosen)
    }

    private fun publishCurrent() {
        current?.let { publish(it) }
    }

    private fun publish(controller: MediaController) {
        val playback = controller.playbackState
        val metadata = controller.metadata
        val state = MediaState(
            packageName = controller.packageName,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "",
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "",
            artworkUri = null,
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            position = playback?.position ?: 0L,
            duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            actions = parseActions(playback?.actions ?: 0L)
        )
        _state.value = state
        updateArtwork(metadata)
    }

    private fun updateArtwork(metadata: MediaMetadata?) {
        if (metadata == null) {
            _artwork.value = null
            return
        }
        val trackKey = metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty() +
            "|" + metadata.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        if (trackKey == lastArtworkKey && lastArtworkBitmap != null) {
            _artwork.value = lastArtworkBitmap
            return
        }
        val bitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        if (bitmap == null) {
            lastArtworkKey = null
            lastArtworkBitmap = null
            _artwork.value = null
            return
        }
        val mono = runCatching {
            bitmap.toMonochrome(maxSize = 192).asImageBitmap()
        }.getOrNull()
        lastArtworkKey = trackKey
        lastArtworkBitmap = mono
        _artwork.value = mono
    }

    private fun parseActions(actions: Long): Set<MediaAction> {
        val result = mutableSetOf<MediaAction>()
        if ((actions and PlaybackState.ACTION_PLAY.toLong()) != 0L ||
            (actions and PlaybackState.ACTION_PAUSE.toLong()) != 0L
        ) {
            result.add(MediaAction.PLAY_PAUSE)
        }
        if ((actions and PlaybackState.ACTION_SKIP_TO_NEXT.toLong()) != 0L) {
            result.add(MediaAction.NEXT)
        }
        if ((actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS.toLong()) != 0L) {
            result.add(MediaAction.PREVIOUS)
        }
        return result
    }

    fun playPause() {
        val controller = current ?: return
        val state = controller.playbackState?.state
        runCatching {
            if (state == PlaybackState.STATE_PLAYING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }
    }

    fun skipNext() {
        current?.let { controller ->
            runCatching { controller.transportControls.skipToNext() }
        }
    }

    fun skipPrevious() {
        current?.let { controller ->
            runCatching { controller.transportControls.skipToPrevious() }
        }
    }
}
