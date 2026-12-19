package com.nightglance.standby.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nightglance.standby.NotificationAccessService

/**
 * Reads the active media session (for example YouTube Music) and drives its
 * transport controls. Needs notification access, which the setup screen requests.
 */
class NowPlaying(private val context: Context) {

    var title by mutableStateOf("")
    var artist by mutableStateOf("")
    var playing by mutableStateOf(false)
    var connected by mutableStateOf(false)
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var hasAccess by mutableStateOf(false)

    private var manager: MediaSessionManager? = null
    private var controller: MediaController? = null
    private var listening = false
    private val handler = Handler(Looper.getMainLooper())
    private val listenerComponent by lazy { ComponentName(context, NotificationAccessService::class.java) }

    private val activeListener = MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
        onSessions(sessions)
    }

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = sync()
        override fun onPlaybackStateChanged(state: PlaybackState?) = sync()
        override fun onSessionDestroyed() {
            runCatching {
                controller?.unregisterCallback(this)
            }
            controller = null
            connected = false
            playing = false
            title = ""
            artist = ""
        }
    }

    private fun notificationAccessGranted(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        return enabled != null && enabled.contains(context.packageName)
    }

    fun start() {
        hasAccess = notificationAccessGranted()
        val m = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        manager = m
        if (!hasAccess) return
        runCatching {
            m.addOnActiveSessionsChangedListener(activeListener, listenerComponent)
            listening = true
            onSessions(m.getActiveSessions(listenerComponent))
        }.onFailure {
            listening = false
        }
    }

    fun stop() {
        if (listening) {
            try {
                manager?.removeOnActiveSessionsChangedListener(activeListener)
            } catch (_: Exception) {
            }
            listening = false
        }
        runCatching { controller?.unregisterCallback(callback) }
        controller = null
        connected = false
    }

    private fun onSessions(sessions: List<MediaController>?) {
        runCatching {
            val youtubeMusic = "com.google.android.apps.youtube.music"
            val next = sessions?.firstOrNull { it.packageName == youtubeMusic } ?: sessions?.firstOrNull()
            if (next?.sessionToken == controller?.sessionToken) {
                sync()
                return
            }
            runCatching { controller?.unregisterCallback(callback) }
            controller = next
            if (next != null) {
                runCatching { next.registerCallback(callback, handler) }
            }
            sync()
        }.onFailure { reset() }
    }

    private fun reset() {
        connected = false
        playing = false
        title = ""
        artist = ""
        durationMs = 0L
        positionMs = 0L
    }

    /** Reads the session. A dead or busy player must never take the app down. */
    private fun sync() {
        val c = controller
        if (c == null) {
            reset()
            return
        }
        // A player process can die at any moment, so every read is guarded.
        runCatching {
            val metadata = c.metadata
            val newTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
            val newArtist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
                ?: ""
            val newDuration = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
            val state = c.playbackState
            val newPlaying = state?.state == PlaybackState.STATE_PLAYING
            val newPosition = (state?.position ?: 0L).coerceAtLeast(0L)
            title = newTitle
            artist = newArtist
            durationMs = newDuration
            playing = newPlaying
            positionMs = if (newDuration > 0) newPosition.coerceAtMost(newDuration) else newPosition
            connected = true
        }.onFailure {
            // Session is gone or not ready. Clear it and wait for the next song.
            runCatching { c.unregisterCallback(callback) }
            controller = null
            reset()
        }
    }

    /** Call about twice a second while the screen is open. */
    fun tick() {
        if (!playing) return
        val limit = if (durationMs > 0) durationMs else Long.MAX_VALUE
        positionMs = (positionMs + 500L).coerceAtMost(limit)
    }

    fun toggle() {
        runCatching {
            val c = controller ?: return
            if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
            else c.transportControls.play()
        }
    }

    fun next() {
        runCatching { controller?.transportControls?.skipToNext() }
    }

    fun previous() {
        runCatching { controller?.transportControls?.skipToPrevious() }
    }
}
