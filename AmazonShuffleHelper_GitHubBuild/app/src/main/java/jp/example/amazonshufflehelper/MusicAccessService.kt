package jp.example.amazonshufflehelper

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlin.random.Random

class MusicAccessService : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private var controller: MediaController? = null
    private var callback: MediaController.Callback? = null
    private var lastTrackKey: String? = null
    private var lastPosition = -1L
    private var lastDuration = 0L
    private var endHandled = false
    private var lastSkipAt = 0L

    private val monitor = object : Runnable {
        override fun run() {
            if (isRunning()) {
                refreshController()
                monitorTrack()
            } else {
                detachController()
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        handler.removeCallbacks(monitor)
        handler.post(monitor)
    }

    override fun onListenerDisconnected() {
        handler.removeCallbacks(monitor)
        detachController()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        handler.post { refreshController() }
    }

    private fun refreshController() {
        val active = try {
            getSystemService(android.media.session.MediaSessionManager::class.java)
                .getActiveSessions(ComponentName(this, MusicAccessService::class.java))
        } catch (_: SecurityException) { emptyList() }

        val chosen = active.firstOrNull {
            val pkg = it.packageName.lowercase()
            pkg.contains("amazon") && pkg.contains("music")
        } ?: active.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        }

        if (chosen?.sessionToken != controller?.sessionToken) {
            detachController()
            controller = chosen
            lastTrackKey = null
            lastPosition = -1L
            endHandled = false
            chosen?.let { c ->
                callback = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        // The polling loop handles track transitions and end detection.
                    }
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        // Preserve the end marker until the polling loop sees the transition.
                    }
                }.also { c.registerCallback(it) }
            }
        }
    }

    private fun monitorTrack() {
        val c = controller ?: return
        val state = c.playbackState ?: return
        val metadata = c.metadata
        val key = trackKey(metadata)
        if (key != lastTrackKey) {
            if (endHandled && lastTrackKey != null) randomSkip()
            lastTrackKey = key
            endHandled = false
        }
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val position = state.position
        val playing = state.state == PlaybackState.STATE_PLAYING

        // End detection is heuristic: near-duration position followed by a reset/track transition.
        if (duration > 0 && playing && position >= duration - 2500 && !endHandled) {
            endHandled = true
            lastPosition = position
        } else if (endHandled && position >= 0 && position < 3000) {
            randomSkip()
            endHandled = false
        }
        lastDuration = duration
        lastPosition = position
    }

    private fun randomSkip() {
        val c = controller ?: return
        val now = System.currentTimeMillis()
        if (now - lastSkipAt < 8000) return
        lastSkipAt = now
        val count = Random.nextInt(1, 21) // 試作初期値：1～20回
        Thread {
            repeat(count) { index ->
                try {
                    c.transportControls.skipToNext()
                    Thread.sleep(650)
                } catch (_: Exception) { return@Thread }
            }
        }.start()
    }

    private fun trackKey(metadata: MediaMetadata?): String? {
        if (metadata == null) return null
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
        return "$title|$artist"
    }

    private fun detachController() {
        callback?.let { cb -> try { controller?.unregisterCallback(cb) } catch (_: Exception) {} }
        callback = null
        controller = null
    }

    private fun isRunning(): Boolean =
        getSharedPreferences("helper", MODE_PRIVATE).getBoolean("running", false)

    companion object {
        fun hasAccess(context: Context): Boolean {
            val enabled = android.provider.Settings.Secure.getString(
                context.contentResolver, "enabled_notification_listeners"
            ) ?: return false
            return enabled.contains(context.packageName)
        }

        fun requestRefresh(context: Context) {
            // Opening the listener settings or posting a notification can wake the listener.
            // Monitor loop reads the preference on its next tick.
        }
    }
}
