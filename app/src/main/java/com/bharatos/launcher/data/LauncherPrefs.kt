package com.bharatos.launcher.data

import android.content.Context
import com.bharatos.launcher.system.WallpaperEngine
import org.json.JSONArray
import org.json.JSONObject

enum class RoutineMode(val id: String, val label: String) {
    NORMAL("normal", "Normal"),
    WORK("work", "Work"),
    GAMING("gaming", "Gaming"),
    SLEEP("sleep", "Sleep");

    companion object {
        fun fromId(id: String?): RoutineMode = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class DepthScene(val id: String, val label: String) {
    HIMALAYA("himalaya", "Himalaya Peak"),
    TAJ("taj", "Taj Silhouette"),
    TIRANGA_WAVE("tiranga_wave", "Tiranga Horizon"),
    NOTHING_DOME("nothing_dome", "Nothing Matrix");

    companion object {
        fun fromId(id: String?): DepthScene = entries.firstOrNull { it.id == id } ?: HIMALAYA
    }
}

enum class LockClockStyle(val id: String, val label: String) {
    IOS_BOLD("ios_bold", "iOS Depth Bold"),
    NOTHING_DOT("nothing_dot", "Nothing Dot"),
    SERIF_CLASSIC("serif", "Classic Serif"),
    THIN_ELEGANT("thin", "Ultra Thin"),
    CONDENSED_POSTER("poster", "Bold Poster"),
    ROUNDED_BUBBLE("rounded", "Soft Rounded");

    companion object {
        fun fromId(id: String?): LockClockStyle = entries.firstOrNull { it.id == id } ?: IOS_BOLD
    }
}

enum class FingerprintStyle(val id: String, val label: String) {
    TIRANGA_RIPPLE("tiranga", "Tiranga Ripple"),
    NOTHING_DOT("nothing", "Nothing Dot Pulse"),
    IOS_HALO("ios_halo", "iOS Liquid Halo"),
    QUANTUM("quantum", "Quantum Swirl");

    companion object {
        fun fromId(id: String?): FingerprintStyle = entries.firstOrNull { it.id == id } ?: TIRANGA_RIPPLE
    }
}

enum class ChargingStyle(val id: String, val label: String) {
    TIRANGA_TURBO("tiranga_turbo", "Tiranga HyperCharge"),
    NOTHING_GLYPH("nothing_glyph", "Nothing Glyph Pulse"),
    LIQUID_SURGE("liquid_surge", "iOS Liquid Surge");

    companion object {
        fun fromId(id: String?): ChargingStyle = entries.firstOrNull { it.id == id } ?: TIRANGA_TURBO
    }
}

enum class IndianCity(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val lat: Double,
    val lon: Double
) {
    KOLKATA("kolkata", "Kolkata", "কলকাতা", 22.5726, 88.3639),
    DELHI("delhi", "New Delhi", "নয়াদিল্লি", 28.6139, 77.2090),
    MUMBAI("mumbai", "Mumbai", "মুম্বাই", 19.0760, 72.8777),
    BENGALURU("bengaluru", "Bengaluru", "বেঙ্গালুরু", 12.9716, 77.5946),
    CHENNAI("chennai", "Chennai", "চেন্নাই", 13.0827, 80.2707),
    HYDERABAD("hyderabad", "Hyderabad", "হায়দ্রাবাদ", 17.3850, 78.4867),
    JAIPUR("jaipur", "Jaipur", "জয়পুর", 26.9124, 75.7873),
    GUWAHATI("guwahati", "Guwahati", "গুয়াহাটি", 26.1445, 91.7362);

    companion object {
        fun fromId(id: String?): IndianCity = entries.firstOrNull { it.id == id } ?: KOLKATA
    }
}

data class AppFolder(
    val id: String,
    val name: String,
    val packages: List<String>
)

enum class ControlShortcut(val id: String, val labelEn: String, val labelBn: String) {
    TORCH("torch", "Torch", "টর্চ"),
    TIMER("timer", "Timer", "টাইমার"),
    UPI("upi", "UPI Pay", "UPI পে"),
    CAMERA("camera", "Camera", "ক্যামেরা"),
    SILENT("silent", "Silent/Ring", "সাইলেন্ট"),
    HOTSPOT("hotspot", "Hotspot", "হটস্পট"),
    BATTERY_SAVER("battery_saver", "Power Saver", "ব্যাটারি সেভার"),
    CALCULATOR("calculator", "Calculator", "ক্যালকুলেটর"),
    LOCATION("location", "Location", "লোকেশন"),
    CAST("cast", "Screen Cast", "স্ক্রিন কাস্ট"),
    LOCK_SCREEN("lock_screen", "Lock", "লক স্ক্রিন"),
    HIDDEN_VAULT("hidden_vault", "Vault", "হাইডেন ভল্ট");

    companion object {
        val DEFAULT_IDS = listOf(
            TORCH.id, TIMER.id, UPI.id, CAMERA.id,
            SILENT.id, HOTSPOT.id, BATTERY_SAVER.id, CALCULATOR.id
        )
        fun fromId(id: String): ControlShortcut? = entries.firstOrNull { it.id == id }
    }
}

/** 14 Rich Interactive Liquid Glass Home Screen Widgets! */
enum class HomeWidgetType(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val descBn: String,
    val descEn: String,
    val isFullWidth: Boolean
) {
    CLOCK("clock", "কাস্টম হোম ঘড়ি", "Custom Home Clock", "৬টি স্টাইল, কালার ও ওয়েদার", "6 styles, colors & weather", false),
    SMART_STACK("smart_stack", "স্মার্ট স্ট্যাক", "iOS Smart Stack", "ব্যাটারি, নোট ও ফোকাস মোড", "Battery, Notes & Focus", false),
    WEATHER("weather", "লাইভ ওয়েদার", "Live Weather", "শহর, তাপমাত্রা ও আর্দ্রতা", "City, temp & forecast", false),
    BATTERY("battery", "ব্যাটারি ও RAM", "Battery & RAM", "লাইভ ব্যাটারি রিং ও RAM", "Live battery ring & RAM", false),
    CALENDAR("calendar", "মাসিক ক্যালেন্ডার", "Month Calendar", "সম্পূর্ণ মাসের তারিখ গ্রিড", "Full live month grid", true),
    MUSIC("music", "মিউজিক প্লেয়ার", "Music Player", "প্লে/পজ ও নেক্সট কন্ট্রোল", "Play/Pause & skip controls", true),
    QUICK_TOGGLES("quick_toggles", "কুইক কন্ট্রোল", "Quick Controls", "Wi-Fi, BT, টর্চ, সাইলেন্ট", "1-tap Wi-Fi, BT, Torch, Silent", true),
    NOTES("notes", "স্টিকি নোট", "Quick Note", "হোমস্ক্রিনে জরুরি নোট", "Pinned quick memo", false),
    WORLD_CLOCK("world_clock", "ওয়ার্ল্ড ক্লক", "World Clock", "কলকাতা, লন্ডন, নিউ ইয়র্ক, টোকিও", "India, London, NY, Tokyo", true),
    QUICK_TIMER("quick_timer", "কুইক টাইমার", "Quick Timer", "১/৩/৫ মিনিট কাউন্টডাউন", "1m/3m/5m countdown", false),
    PHOTO_FRAME("photo_frame", "HD ফটো ফ্রেম", "HD Photo Frame", "প্রিয় নেচার/ফুল বা গ্যালারি ছবি", "Featured HD photo frame", false),
    WELLNESS("wellness", "ফিটনেস ও ফোকাস", "Wellness Ring", "দৈনিক স্টেপস ও ফোকাস রিং", "Daily wellness & focus ring", false),
    UPI_PAY("upi_pay", "UPI ও কুইক পে", "UPI Quick Pay", "স্ক্যান, পে ও কনট্যাক্ট শর্টকাট", "Scan, Pay & Contacts", true),
    DAILY_QUOTE("daily_quote", "আজকের বাণী", "Daily Quote", "অনুপ্রেরণামূলক তিরঙ্গা কার্ড", "Inspiring Tiranga quote card", true);

    companion object {
        val DEFAULT_IDS = listOf(CLOCK.id, SMART_STACK.id)
        fun fromId(id: String): HomeWidgetType? = entries.firstOrNull { it.id == id }
    }
}

const val DEFAULT_OTA_MANIFEST_URL =
    "https://raw.githubusercontent.com/subhasardar312-creator/BharatOS/main/bharatos-ota.json"

data class LauncherConfig(
    val language: String = "bn",
    val nothingMonochrome: Boolean = false,
    val wallpaperId: String = WallpaperEngine.DEFAULT_ID,
    val customWallpaperRev: Long = 0L,
    val autoShuffleWallpaper: Boolean = false,
    val routineMode: RoutineMode = RoutineMode.NORMAL,
    val gridColumns: Int = 4, // 4, 5, 6
    val showAppLabels: Boolean = true,
    val iconShapeMode: Int = 0, // 0=iOS Squircle, 1=One UI Cushion, 2=Circle, 3=Sharp, 4=Teardrop, 5=Soft Pill
    val appIconSizeDp: Int = 54, // 38..72 dp
    val iconThemeMode: Int = 0, // 0=Original, 1=Liquid Glass, 2=Dark Tinted, 3=Nothing Mono, 4=Accent Tinted, 5=Neon Glow
    val iconInnerScale: Float = 0.82f, // 0.58..0.96
    val iconLabelSizeSp: Int = 11, // 9..14 sp
    val liquidGlassEverywhere: Boolean = true,
    val glassStyle: Int = 0, // 0=Liquid Glass iOS 26, 1=Frosted Glass, 2=Tiranga Prism, 3=Nothing Dark, 4=Crystal Clear, 5=Aurora Iridescent
    val glassOpacity: Float = 0.44f, // 0.14..0.85
    val liquidSpecularHighlight: Boolean = true,
    val glassCornerRadiusDp: Int = 26, // 14..34 dp
    val glassTintIndex: Int = 0, // 0=Auto, 1=White Frost, 2=Saffron, 3=Sapphire, 4=Emerald, 5=Purple, 6=Crimson
    val homeClockStyle: Int = 0, // 0=Nothing Dot, 1=iOS Bold, 2=Analog Tiranga, 3=Giant Stacked, 4=Minimal Pill, 5=Classic Serif
    val homeClockSizeScale: Float = 1.0f, // 0.75..1.35
    val homeClockColorIndex: Int = 0, // 0..7
    val homeClockShowSeconds: Boolean = false,
    val homeClockShowWeather: Boolean = true,
    val homeClockGlassBacking: Boolean = true,
    val homeWidgetIds: List<String> = HomeWidgetType.DEFAULT_IDS,
    val photoWidgetWpId: String = "photo_lotus",
    val useNativeBharatApps: Boolean = true,
    val homeItemOrder: List<String> = emptyList(),
    val accentColorIndex: Int = 0, // 0=Saffron, 1=Nothing Red, 2=iOS Blue, 3=Emerald, 4=Royal Purple, 5=Cyan
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val lockedPackages: Set<String> = emptySet(),
    val folders: List<AppFolder> = emptyList(),
    val appLockPin: String = "1234",
    val useBiometricLock: Boolean = true,
    val city: IndianCity = IndianCity.KOLKATA,
    val depthEffectEnabled: Boolean = true,
    val depthScene: DepthScene = DepthScene.TIRANGA_WAVE,
    val lockClockStyle: LockClockStyle = LockClockStyle.IOS_BOLD,
    val lockClockSizeSp: Int = 78, // 54..108 sp
    val lockClockColorIndex: Int = 0, // 0..7
    val lockWidgetIds: List<String> = listOf("weather", "battery", "calendar"),
    val lockLeftShortcut: String = "torch", // torch, camera, phone, calculator, store, notes, none
    val lockRightShortcut: String = "camera",
    val lockShowLiquidNotifs: Boolean = true,
    val fingerprintStyle: FingerprintStyle = FingerprintStyle.TIRANGA_RIPPLE,
    val chargingStyle: ChargingStyle = ChargingStyle.TIRANGA_TURBO,
    val showChargingAnimOnPlug: Boolean = true,
    val lockScreenOnWake: Boolean = true,
    val lockScreenRequireAuth: Boolean = true,
    val lockScreenOwnerInfo: String = "",
    val hideLockNotificationContent: Boolean = false,
    val immersiveStatusBar: Boolean = true,
    val dynamicIslandEnabled: Boolean = false,
    val doubleTapToLock: Boolean = true,
    val doubleTapToWake: Boolean = true,
    val doubleTapLockMode: Int = 1,
    val aodEnabled: Boolean = true,
    val eyeComfortEnabled: Boolean = false,
    val eyeComfortIntensity: Float = 0.28f,
    val highRefreshRate120Hz: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val use24HourClock: Boolean = true,
    val screenTimeoutSeconds: Int = 60,
    val ccShortcutIds: List<String> = ControlShortcut.DEFAULT_IDS,
    val ccShowMedia: Boolean = true,
    val ccShowSliders: Boolean = true,
    val ccGlassStyle: Int = 0,
    val quickNote: String = "BharatOS 2.0 • Tiranga Edition",
    val otaManifestUrl: String = DEFAULT_OTA_MANIFEST_URL,
    val autoUpdateEnabled: Boolean = true
)

class LauncherPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("bharatos_launcher_prefs", Context.MODE_PRIVATE)

    fun load(): LauncherConfig {
        val pinned = prefs.getString("pinned_packages", "").orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val hidden = prefs.getString("hidden_packages", "").orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val locked = prefs.getString("locked_packages", "").orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val homeOrder = prefs.getString("home_item_order", "").orEmpty()
            .split("|").map { it.trim() }.filter { it.isNotEmpty() }
        val savedOta = prefs.getString("ota_manifest_url", "")?.trim().orEmpty()
        val ccRaw = prefs.getString("cc_shortcuts", null)
        val ccIds = if (ccRaw.isNullOrBlank()) {
            ControlShortcut.DEFAULT_IDS
        } else {
            ccRaw.split(",").map { it.trim() }.filter { ControlShortcut.fromId(it) != null }
                .ifEmpty { ControlShortcut.DEFAULT_IDS }
        }
        val widgetsRaw = prefs.getString("home_widget_ids", null)
        val widgetIds = if (widgetsRaw == null) {
            HomeWidgetType.DEFAULT_IDS
        } else {
            widgetsRaw.split(",").map { it.trim() }.filter { HomeWidgetType.fromId(it) != null }
        }
        val lockWidgetsRaw = prefs.getString("lock_widget_ids", null)
        val lockWIds = if (lockWidgetsRaw == null) {
            listOf("weather", "battery", "calendar")
        } else {
            lockWidgetsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }

        return LauncherConfig(
            language = prefs.getString("lang", "bn") ?: "bn",
            nothingMonochrome = prefs.getBoolean("nothing_mono", false),
            wallpaperId = WallpaperEngine.normalizeId(prefs.getString("wallpaper", WallpaperEngine.DEFAULT_ID)),
            customWallpaperRev = prefs.getLong("custom_wallpaper_rev", 0L),
            autoShuffleWallpaper = prefs.getBoolean("auto_shuffle_wallpaper", false),
            routineMode = RoutineMode.fromId(prefs.getString("routine", RoutineMode.NORMAL.id)),
            gridColumns = prefs.getInt("grid_cols", 4).coerceIn(4, 6),
            showAppLabels = prefs.getBoolean("show_app_labels", true),
            iconShapeMode = prefs.getInt("icon_shape_mode", 0).coerceIn(0, 5),
            appIconSizeDp = prefs.getInt("app_icon_size_dp", 54).coerceIn(38, 72),
            iconThemeMode = prefs.getInt("icon_theme_mode", 0).coerceIn(0, 5),
            iconInnerScale = prefs.getFloat("icon_inner_scale", 0.82f).coerceIn(0.58f, 0.96f),
            iconLabelSizeSp = prefs.getInt("icon_label_size_sp", 11).coerceIn(9, 14),
            liquidGlassEverywhere = prefs.getBoolean("liquid_glass_everywhere", true),
            glassStyle = prefs.getInt("glass_style", 0).coerceIn(0, 5),
            glassOpacity = prefs.getFloat("glass_opacity", 0.44f).coerceIn(0.14f, 0.85f),
            liquidSpecularHighlight = prefs.getBoolean("liquid_specular", true),
            glassCornerRadiusDp = prefs.getInt("glass_corner_radius_dp", 26).coerceIn(14, 34),
            glassTintIndex = prefs.getInt("glass_tint_idx", 0).coerceIn(0, 6),
            homeClockStyle = prefs.getInt("home_clock_style", 0).coerceIn(0, 5),
            homeClockSizeScale = prefs.getFloat("home_clock_size_scale", 1.0f).coerceIn(0.75f, 1.35f),
            homeClockColorIndex = prefs.getInt("home_clock_color_idx", 0).coerceIn(0, 7),
            homeClockShowSeconds = prefs.getBoolean("home_clock_show_seconds", false),
            homeClockShowWeather = prefs.getBoolean("home_clock_show_weather", true),
            homeClockGlassBacking = prefs.getBoolean("home_clock_glass_backing", true),
            homeWidgetIds = widgetIds,
            photoWidgetWpId = WallpaperEngine.normalizeId(prefs.getString("photo_widget_wp_id", "photo_lotus")),
            useNativeBharatApps = prefs.getBoolean("use_native_bharat_apps", true),
            homeItemOrder = homeOrder,
            accentColorIndex = prefs.getInt("accent_color_idx", 0).coerceIn(0, 5),
            pinnedPackages = pinned,
            hiddenPackages = hidden,
            lockedPackages = locked,
            folders = decodeFolders(prefs.getString("folders_json", null)),
            appLockPin = prefs.getString("app_lock_pin", "1234") ?: "1234",
            useBiometricLock = prefs.getBoolean("use_biometric", true),
            city = IndianCity.fromId(prefs.getString("weather_city", IndianCity.KOLKATA.id)),
            depthEffectEnabled = prefs.getBoolean("depth_enabled", true),
            depthScene = DepthScene.fromId(prefs.getString("depth_scene", DepthScene.TIRANGA_WAVE.id)),
            lockClockStyle = LockClockStyle.fromId(prefs.getString("lock_clock_style", LockClockStyle.IOS_BOLD.id)),
            lockClockSizeSp = prefs.getInt("lock_clock_size_sp", 78).coerceIn(54, 108),
            lockClockColorIndex = prefs.getInt("lock_clock_color", 0).coerceIn(0, 7),
            lockWidgetIds = lockWIds,
            lockLeftShortcut = prefs.getString("lock_left_shortcut", "torch") ?: "torch",
            lockRightShortcut = prefs.getString("lock_right_shortcut", "camera") ?: "camera",
            lockShowLiquidNotifs = prefs.getBoolean("lock_show_liquid_notifs", true),
            fingerprintStyle = FingerprintStyle.fromId(prefs.getString("fp_style", FingerprintStyle.TIRANGA_RIPPLE.id)),
            chargingStyle = ChargingStyle.fromId(prefs.getString("charge_style", ChargingStyle.TIRANGA_TURBO.id)),
            showChargingAnimOnPlug = prefs.getBoolean("charge_anim_plug", true),
            lockScreenOnWake = prefs.getBoolean("lock_on_wake", true),
            lockScreenRequireAuth = prefs.getBoolean("lock_require_auth", true),
            lockScreenOwnerInfo = prefs.getString("lock_owner_info", "") ?: "",
            hideLockNotificationContent = prefs.getBoolean("hide_lock_notif_content", false),
            immersiveStatusBar = prefs.getBoolean("immersive_status_bar", true),
            dynamicIslandEnabled = prefs.getBoolean("dynamic_island_enabled", false),
            doubleTapToLock = prefs.getBoolean("double_tap_lock", true),
            doubleTapToWake = prefs.getBoolean("double_tap_wake", true),
            doubleTapLockMode = prefs.getInt("double_tap_lock_mode", 1).coerceIn(0, 1),
            aodEnabled = prefs.getBoolean("aod_enabled", true),
            eyeComfortEnabled = prefs.getBoolean("eye_comfort_enabled", false),
            eyeComfortIntensity = prefs.getFloat("eye_comfort_intensity", 0.28f).coerceIn(0.10f, 0.55f),
            highRefreshRate120Hz = prefs.getBoolean("high_refresh_120hz", true),
            hapticFeedbackEnabled = prefs.getBoolean("haptic_feedback", true),
            use24HourClock = prefs.getBoolean("use_24h_clock", true),
            screenTimeoutSeconds = prefs.getInt("screen_timeout_sec", 60),
            ccShortcutIds = ccIds,
            ccShowMedia = prefs.getBoolean("cc_show_media", true),
            ccShowSliders = prefs.getBoolean("cc_show_sliders", true),
            ccGlassStyle = prefs.getInt("cc_glass_style", 0).coerceIn(0, 2),
            quickNote = prefs.getString("quick_note", "BharatOS 2.0 • Tiranga Edition") ?: "",
            otaManifestUrl = savedOta.ifBlank { DEFAULT_OTA_MANIFEST_URL },
            autoUpdateEnabled = prefs.getBoolean("auto_update_enabled", true)
        )
    }

    fun save(config: LauncherConfig) {
        prefs.edit()
            .putString("lang", config.language)
            .putBoolean("nothing_mono", config.nothingMonochrome)
            .putString("wallpaper", config.wallpaperId)
            .putLong("custom_wallpaper_rev", config.customWallpaperRev)
            .putBoolean("auto_shuffle_wallpaper", config.autoShuffleWallpaper)
            .putString("routine", config.routineMode.id)
            .putInt("grid_cols", config.gridColumns)
            .putBoolean("show_app_labels", config.showAppLabels)
            .putInt("icon_shape_mode", config.iconShapeMode)
            .putInt("app_icon_size_dp", config.appIconSizeDp)
            .putInt("icon_theme_mode", config.iconThemeMode)
            .putFloat("icon_inner_scale", config.iconInnerScale)
            .putInt("icon_label_size_sp", config.iconLabelSizeSp)
            .putBoolean("liquid_glass_everywhere", config.liquidGlassEverywhere)
            .putInt("glass_style", config.glassStyle)
            .putFloat("glass_opacity", config.glassOpacity)
            .putBoolean("liquid_specular", config.liquidSpecularHighlight)
            .putInt("glass_corner_radius_dp", config.glassCornerRadiusDp)
            .putInt("glass_tint_idx", config.glassTintIndex)
            .putInt("home_clock_style", config.homeClockStyle)
            .putFloat("home_clock_size_scale", config.homeClockSizeScale)
            .putInt("home_clock_color_idx", config.homeClockColorIndex)
            .putBoolean("home_clock_show_seconds", config.homeClockShowSeconds)
            .putBoolean("home_clock_show_weather", config.homeClockShowWeather)
            .putBoolean("home_clock_glass_backing", config.homeClockGlassBacking)
            .putString("home_widget_ids", config.homeWidgetIds.joinToString(","))
            .putString("photo_widget_wp_id", config.photoWidgetWpId)
            .putBoolean("use_native_bharat_apps", config.useNativeBharatApps)
            .putString("home_item_order", config.homeItemOrder.joinToString("|"))
            .putInt("accent_color_idx", config.accentColorIndex)
            .putString("pinned_packages", config.pinnedPackages.joinToString(","))
            .putString("hidden_packages", config.hiddenPackages.joinToString(","))
            .putString("locked_packages", config.lockedPackages.joinToString(","))
            .putString("folders_json", encodeFolders(config.folders))
            .putString("app_lock_pin", config.appLockPin)
            .putBoolean("use_biometric", config.useBiometricLock)
            .putString("weather_city", config.city.id)
            .putBoolean("depth_enabled", config.depthEffectEnabled)
            .putString("depth_scene", config.depthScene.id)
            .putString("lock_clock_style", config.lockClockStyle.id)
            .putInt("lock_clock_size_sp", config.lockClockSizeSp)
            .putInt("lock_clock_color", config.lockClockColorIndex)
            .putString("lock_widget_ids", config.lockWidgetIds.joinToString(","))
            .putString("lock_left_shortcut", config.lockLeftShortcut)
            .putString("lock_right_shortcut", config.lockRightShortcut)
            .putBoolean("lock_show_liquid_notifs", config.lockShowLiquidNotifs)
            .putString("fp_style", config.fingerprintStyle.id)
            .putString("charge_style", config.chargingStyle.id)
            .putBoolean("charge_anim_plug", config.showChargingAnimOnPlug)
            .putBoolean("lock_on_wake", config.lockScreenOnWake)
            .putBoolean("lock_require_auth", config.lockScreenRequireAuth)
            .putString("lock_owner_info", config.lockScreenOwnerInfo)
            .putBoolean("hide_lock_notif_content", config.hideLockNotificationContent)
            .putBoolean("immersive_status_bar", config.immersiveStatusBar)
            .putBoolean("dynamic_island_enabled", config.dynamicIslandEnabled)
            .putBoolean("double_tap_lock", config.doubleTapToLock)
            .putBoolean("double_tap_wake", config.doubleTapToWake)
            .putInt("double_tap_lock_mode", config.doubleTapLockMode)
            .putBoolean("aod_enabled", config.aodEnabled)
            .putBoolean("eye_comfort_enabled", config.eyeComfortEnabled)
            .putFloat("eye_comfort_intensity", config.eyeComfortIntensity)
            .putBoolean("high_refresh_120hz", config.highRefreshRate120Hz)
            .putBoolean("haptic_feedback", config.hapticFeedbackEnabled)
            .putBoolean("use_24h_clock", config.use24HourClock)
            .putInt("screen_timeout_sec", config.screenTimeoutSeconds)
            .putString("cc_shortcuts", config.ccShortcutIds.joinToString(","))
            .putBoolean("cc_show_media", config.ccShowMedia)
            .putBoolean("cc_show_sliders", config.ccShowSliders)
            .putInt("cc_glass_style", config.ccGlassStyle)
            .putString("quick_note", config.quickNote)
            .putString("ota_manifest_url", config.otaManifestUrl)
            .putBoolean("auto_update_enabled", config.autoUpdateEnabled)
            .apply()
    }

    private fun encodeFolders(folders: List<AppFolder>): String {
        val arr = JSONArray()
        for (f in folders) {
            val obj = JSONObject()
            obj.put("id", f.id)
            obj.put("name", f.name)
            val pkgs = JSONArray()
            f.packages.forEach { pkgs.put(it) }
            obj.put("packages", pkgs)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeFolders(raw: String?): List<AppFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<AppFolder>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pkgsArr = obj.optJSONArray("packages") ?: JSONArray()
                val pkgs = mutableListOf<String>()
                for (j in 0 until pkgsArr.length()) {
                    val p = pkgsArr.optString(j)
                    if (p.isNotEmpty()) pkgs.add(p)
                }
                list.add(
                    AppFolder(
                        id = obj.optString("id", "folder_$i"),
                        name = obj.optString("name", "Folder"),
                        packages = pkgs
                    )
                )
            }
            list
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
