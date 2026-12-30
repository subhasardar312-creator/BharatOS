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

/** Live Activity pill data (Zomato, Swiggy, Blinkit, Zepto, Uber, Ola, Rapido, Calls, Maps, Ongoing). */
data class LiveActivityBanner(
    val packageName: String,
    val appName: String,
    val title: String,
    val subtitle: String,
    val badge: String, // e.g., "FOOD", "RIDE", "CALL", "LIVE"
    val accentHex: Long
)

object LiveMediaAndNotifBus {
    private val _mediaState = MutableStateFlow(LiveMediaState())
    val mediaState: StateFlow<LiveMediaState> = _mediaState

    private val _notifications = MutableStateFlow<List<LiveNotificationItem>>(emptyList())
    val notifications: StateFlow<List<LiveNotificationItem>> = _notifications

    private val _liveActivity = MutableStateFlow<LiveActivityBanner?>(null)
    val liveActivity: StateFlow<LiveActivityBanner?> = _liveActivity

    private val _notificationHistory = MutableStateFlow<List<LiveNotificationItem>>(emptyList())
    val notificationHistory: StateFlow<List<LiveNotificationItem>> = _notificationHistory

    @Volatile
    private var activeController: MediaController? = null

    @Volatile
    private var serviceRef: java.lang.ref.WeakReference<BharatNotificationListenerService>? = null

    fun attachService(service: BharatNotificationListenerService?) {
        serviceRef = if (service != null) java.lang.ref.WeakReference(service) else null
    }

    fun updateMedia(controller: MediaController?, state: LiveMediaState) {
        activeController = controller
        _mediaState.value = state
    }

    fun updateNotifications(items: List<LiveNotificationItem>) {
        _notifications.value = items
    }

    fun recordHistoryItem(context: Context, item: LiveNotificationItem) {
        val current = _notificationHistory.value.filterNot { it.key == item.key && it.postTime == item.postTime }
        val updated = (listOf(item) + current).take(40)
        _notificationHistory.value = updated
        runCatching {
            val arr = org.json.JSONArray()
            updated.forEach { n ->
                arr.put(
                    org.json.JSONObject()
                        .put("key", n.key)
                        .put("pkg", n.packageName)
                        .put("app", n.appName)
                        .put("title", n.title)
                        .put("text", n.text)
                        .put("time", n.postTime)
                )
            }
            context.getSharedPreferences("bharatos_notif_history", Context.MODE_PRIVATE)
                .edit()
                .putString("history_json", arr.toString())
                .apply()
        }
    }

    fun loadHistoryIfNeeded(context: Context) {
        if (_notificationHistory.value.isNotEmpty()) return
        runCatching {
            val raw = context.getSharedPreferences("bharatos_notif_history", Context.MODE_PRIVATE)
                .getString("history_json", null) ?: return
            val arr = org.json.JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                LiveNotificationItem(
                    key = o.optString("key"),
                    packageName = o.optString("pkg"),
                    appName = o.optString("app"),
                    title = o.optString("title"),
                    text = o.optString("text"),
                    postTime = o.optLong("time")
                )
            }
            _notificationHistory.value = list
        }
    }

    fun clearHistory(context: Context) {
        _notificationHistory.value = emptyList()
        context.getSharedPreferences("bharatos_notif_history", Context.MODE_PRIVATE)
            .edit()
            .remove("history_json")
            .apply()
    }

    fun dismissNotification(key: String): Boolean {
        return try {
            serviceRef?.get()?.cancelNotification(key)
            _notifications.value = _notifications.value.filterNot { it.key == key }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun clearAllActive(): Boolean {
        return try {
            val svc = serviceRef?.get() ?: return false
            svc.cancelAllNotifications()
            _notifications.value = emptyList()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun updateLiveActivity(banner: LiveActivityBanner?) {
        _liveActivity.value = banner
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

    // Known Indian & global live-tracking apps that should trigger Dynamic Island automatically
    private val liveActivityPackages = mapOf(
        "com.application.zomato" to Pair("ZOMATO", 0xFFE23744L),
        "in.swiggy.android" to Pair("SWIGGY", 0xFFFC8019L),
        "com.grofers.customerapp" to Pair("BLINKIT", 0xFFF8CB46L),
        "com.zeptoconsumerapp" to Pair("ZEPTO", 0xFF8B5CF6L),
        "com.ubercab" to Pair("UBER", 0xFF38BDF8L),
        "com.olacabs.customer" to Pair("OLA", 0xFF22C55EL),
        "com.rapido.passenger" to Pair("RAPIDO", 0xFFFACC15L),
        "com.google.android.apps.maps" to Pair("MAPS", 0xFF34D399L),
        "com.google.android.dialer" to Pair("CALL", 0xFF22C55EL),
        "com.samsung.android.incallui" to Pair("CALL", 0xFF22C55EL),
        "com.android.incallui" to Pair("CALL", 0xFF22C55EL),
        "com.whatsapp" to Pair("CALL", 0xFF25D366L)
    )

    override fun onListenerConnected() {
        super.onListenerConnected()
        LiveMediaAndNotifBus.attachService(this)
        LiveMediaAndNotifBus.loadHistoryIfNeeded(applicationContext)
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
        LiveMediaAndNotifBus.attachService(null)
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Throwable) {}
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn != null && sbn.packageName != packageName && !sbn.isOngoing) {
            runCatching {
                val extras = sbn.notification?.extras ?: return@runCatching
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                if (title.isNotEmpty() || text.isNotEmpty()) {
                    val pm = packageManager
                    val appLabel = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
                    } catch (_: Throwable) { sbn.packageName.substringAfterLast('.') }
                    LiveMediaAndNotifBus.recordHistoryItem(
                        applicationContext,
                        LiveNotificationItem(
                            key = sbn.key,
                            packageName = sbn.packageName,
                            appName = appLabel,
                            title = title.ifEmpty { appLabel },
                            text = text,
                            postTime = sbn.postTime
                        )
                    )
                }
            }
        }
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
            val all = activeNotifications.orEmpty().filter { it.packageName != packageName }

            // 1. Detect Live Activity for Dynamic Island (Zomato, Swiggy, Rides, Calls, Navigation, Ongoing Order Tracking)
            var foundLive: LiveActivityBanner? = null
            for (sbn in all.sortedByDescending { it.postTime }) {
                val pkg = sbn.packageName
                val notif = sbn.notification ?: continue
                val extras = notif.extras ?: continue
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                if (title.isEmpty() && text.isEmpty()) continue

                val lowerPkg = pkg.lowercase()
                val lowerContent = "$title $text".lowercase()
                val known = liveActivityPackages[pkg]

                val isDeliveryOrRide = known != null && (
                    sbn.isOngoing ||
                        lowerPkg.contains("zomato") ||
                        lowerPkg.contains("swiggy") ||
                        lowerPkg.contains("grofers") ||
                        lowerPkg.contains("zepto") ||
                        lowerPkg.contains("uber") ||
                        lowerPkg.contains("ola") ||
                        lowerPkg.contains("rapido") ||
                        notif.category == Notification.CATEGORY_CALL ||
                        notif.category == Notification.CATEGORY_NAVIGATION
                    )
                val isGenericLiveOrder = sbn.isOngoing && (
                    lowerContent.contains("arriving") ||
                        lowerContent.contains("order") ||
                        lowerContent.contains("delivery") ||
                        lowerContent.contains("mins") ||
                        lowerContent.contains("min away") ||
                        lowerContent.contains("picked up") ||
                        lowerContent.contains("preparing") ||
                        lowerContent.contains("ride") ||
                        notif.category == Notification.CATEGORY_CALL ||
                        notif.category == Notification.CATEGORY_NAVIGATION ||
                        notif.category == Notification.CATEGORY_STOPWATCH
                    )

                if (isDeliveryOrRide || isGenericLiveOrder) {
                    val appLabel = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    } catch (_: Throwable) {
                        pkg.substringAfterLast('.')
                    }
                    foundLive = LiveActivityBanner(
                        packageName = pkg,
                        appName = appLabel,
                        title = title.ifEmpty { appLabel },
                        subtitle = text.ifEmpty { appLabel },
                        badge = known?.first ?: "LIVE",
                        accentHex = known?.second ?: 0xFFFF9933L
                    )
                    break
                }
            }
            LiveMediaAndNotifBus.updateLiveActivity(foundLive)

            // 2. Standard Notification Center items
            val items = all
                .asSequence()
                .filter { !it.isOngoing }
                .mapNotNull { sbn ->
                    val extras = sbn.notification?.extras ?: return@mapNotNull null
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                    if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
                    val appLabel = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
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
                .take(15)
                .toList()
            LiveMediaAndNotifBus.updateNotifications(items)
        } catch (_: Throwable) {}
    }
}
