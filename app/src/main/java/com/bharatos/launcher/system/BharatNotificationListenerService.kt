package com.bharatos.launcher.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class LiveMediaState(
    val title: String = "",
    val artist: String = "",
    val packageName: String = "",
    val isPlaying: Boolean = false,
    val albumArt: ImageBitmap? = null,
    val hasActiveSession: Boolean = false
)

data class LiveNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTime: Long
)

object LiveMediaAndNotifBus {
    private val _mediaState = MutableStateFlow(LiveMediaState())
    val mediaState: StateFlow<LiveMediaState> = _mediaState

    private val _notifications = MutableStateFlow<List<LiveNotificationItem>>(emptyList())
    val notifications: StateFlow<List<LiveNotificationItem>> = _notifications

    @Volatile
    private var activeController: MediaController? = null

    fun updateMedia(controller: MediaController?, state: LiveMediaState) {
        activeController = controller
        _mediaState.value = state
    }

    fun updateNotifications(items: List<LiveNotificationItem>) {
        _notifications.value = items
    }

    fun playPause(): Boolean {
        val ctrl = activeController ?: return false
        return try {
            val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun skipNext(): Boolean {
        val ctrl = activeController ?: return false
        return try {
            ctrl.transportControls.skipToNext()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun skipPrevious(): Boolean {
        val ctrl = activeController ?: return false
        return try {
            ctrl.transportControls.skipToPrevious()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun isListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        return enabled.contains(context.packageName)
    }

    fun openListenerSettings(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Throwable) {}
    }
}

class BharatNotificationListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        syncMediaControllers(controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            sessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val comp = ComponentName(this, BharatNotificationListenerService::class.java)
            sessionManager?.addOnActiveSessionsChangedListener(sessionsListener, comp)
            syncMediaControllers(sessionManager?.getActiveSessions(comp))
        } catch (_: Throwable) {}
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Throwable) {}
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        refreshActiveNotifications()
        refreshMedia()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshActiveNotifications()
        refreshMedia()
    }

    private fun refreshMedia() {
        try {
            val comp = ComponentName(this, BharatNotificationListenerService::class.java)
            syncMediaControllers(sessionManager?.getActiveSessions(comp))
        } catch (_: Throwable) {}
    }

    private fun syncMediaControllers(controllers: List<MediaController>?) {
        if (controllers.isNullOrEmpty()) {
            LiveMediaAndNotifBus.updateMedia(null, LiveMediaState())
            return
        }
        val preferred = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.first()

        val meta = preferred.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        val artBmp: Bitmap? = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val isPlaying = preferred.playbackState?.state == PlaybackState.STATE_PLAYING

        LiveMediaAndNotifBus.updateMedia(
            preferred,
            LiveMediaState(
                title = title.ifBlank { "Now Playing" },
                artist = artist.ifBlank { preferred.packageName.substringAfterLast('.') },
                packageName = preferred.packageName,
                isPlaying = isPlaying,
                albumArt = artBmp?.asImageBitmap(),
                hasActiveSession = true
            )
        )
    }

    private fun refreshActiveNotifications() {
        try {
            val pm = packageManager
            val items = activeNotifications.orEmpty()
                .asSequence()
                .filter { !it.isOngoing && it.packageName != packageName }
                .mapNotNull { sbn ->
                    val extras = sbn.notification?.extras ?: return@mapNotNull null
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                    if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
                    val appLabel = try {
                        val ai = pm.getApplicationInfo(sbn.packageName, 0)
                        pm.getApplicationLabel(ai).toString()
                    } catch (_: Throwable) {
                        sbn.packageName.substringAfterLast('.')
                    }
                    LiveNotificationItem(
                        key = sbn.key,
                        packageName = sbn.packageName,
                        appName = appLabel,
                        title = title.ifEmpty { appLabel },
                        text = text,
                        postTime = sbn.postTime
                    )
                }
                .sortedByDescending { it.postTime }
                .take(12)
                .toList()
            LiveMediaAndNotifBus.updateNotifications(items)
        } catch (_: Throwable) {}
    }
}
