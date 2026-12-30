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
    VINTAGE_ROMAN("vintage_roman", "1857 Vintage Roman"),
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
    LIQUID_WAVE("liquid_wave", "Liquid Ripple Wave"),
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
    val packages: List<String>,
    val enlarged: Boolean = false // ColorOS 2x2 Smart Folder — tap inner apps directly!
)

enum class OsLookPreset(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val tagBn: String,
    val tagEn: String
) {
    HERITAGE_1857_DARK("heritage_1857_dark", "১৮৫৭ হেরিটেজ ডার্ক", "1857 Heritage Dark", "চারকোল + গোল্ড + মেরুন", "Charcoal + Gold + Maroon"),
    HERITAGE_1857_LIGHT("heritage_1857_light", "১৮৫৭ হেরিটেজ লাইট", "1857 Heritage Light", "পার্চমেন্ট ক্রিম + ব্রোঞ্জ", "Parchment Cream + Bronze"),
    HYBRID("hybrid", "ভারত হাইব্রিড মিক্স", "Bharat Hybrid Mix", "সব OS-এর সেরা কম্বো", "Best of All OS Mixed"),
    IOS("ios", "iOS 26 লিকুইড গ্লাস", "iOS 26 Liquid Glass", "ফ্রস্টেড ব্লার ও ক্যাপসুল", "Frosted Blur & Capsule"),
    ONE_UI("one_ui", "One UI (এক হাতে)", "Samsung One UI", "নিচের দিকে মেনু ও স্ট্যাক", "One-Handed Reach & Stack"),
    COLOR_OS("color_os", "ColorOS / OriginOS", "ColorOS × OriginOS", "বড় ফোল্ডার ও অ্যাটমিক কার্ড", "Enlarged Folders & Atomic"),
    NOTHING_OS("nothing_os", "Nothing OS (ডট-ম্যাট্রিক্স)", "Nothing OS Matrix", "মনোক্রোম ও রেট্রো ডট", "Monochrome & Dot Matrix"),
    HYPER_OS("hyper_os", "HyperOS (সুপার আইকন)", "Xiaomi HyperOS", "সুপার আইকন ও স্মার্ট হোম", "Super Icons & Smart Home"),
    PIXEL_UI("pixel_ui", "Pixel Material You", "Google Pixel You", "ওয়ালপেপার অটো-কালার", "Wallpaper Dynamic Color"),
    OXYGEN_OS("oxygen_os", "OnePlus OxygenOS", "OnePlus OxygenOS", "জেন মোড, ফাস্ট 0.6x ও শেল্ফ", "Zen Mode, Fast 0.6x & Shelf"),
    XOS_HIOS("xos_hios", "Infinix XOS / HiOS", "Infinix XOS / HiOS", "ডাইনামিক বার ও প্রো গেম বুস্ট", "Dynamic Bar & Pro Gaming");

    companion object {
        fun fromId(id: String?): OsLookPreset = entries.firstOrNull { it.id == id } ?: HERITAGE_1857_DARK
    }
}

data class SmartRoutineRule(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val enabled: Boolean = true,
    val triggerType: String = "time", // "time", "game", "battery_low"
    val triggerHour: Int = 23, // 0..23
    val triggerBatteryPct: Int = 20,
    val enableEyeComfort: Boolean = true,
    val enableMute: Boolean = true,
    val enableMaxBrightness: Boolean = false,
    val enableGameHud: Boolean = false
)

fun defaultSmartRoutines(): List<SmartRoutineRule> = listOf(
    SmartRoutineRule(
        id = "night_sleep",
        nameBn = "রাত ১১টা অটো নাইট + সাইলেন্ট",
        nameEn = "11 PM Night Shift + Mute",
        enabled = true,
        triggerType = "time",
        triggerHour = 23,
        enableEyeComfort = true,
        enableMute = true
    ),
    SmartRoutineRule(
        id = "game_turbo",
        nameBn = "গেম খুললেই ফুল ব্রাইটনেস + DND",
        nameEn = "Game Launch: Max Bright + DND",
        enabled = true,
        triggerType = "game",
        enableEyeComfort = false,
        enableMute = true,
        enableMaxBrightness = true,
        enableGameHud = true
    ),
    SmartRoutineRule(
        id = "low_battery",
        nameBn = "২০% ব্যাটারিতে পাওয়ার সেভার",
        nameEn = "20% Battery Smart Saver",
        enabled = true,
        triggerType = "battery_low",
        triggerBatteryPct = 20,
        enableEyeComfort = true,
        enableMute = false
    )
)

enum class ControlShortcut(val id: String, val labelEn: String, val labelBn: String) {
    HOTSPOT("hotspot", "Hotspot", "হটস্পট"),
    LOCATION("location", "GPS", "লোকেশন"),
    DARK_MODE("dark_mode", "Dark/Light", "ডার্ক/লাইট"),
    EYE_COMFORT("eye_comfort", "Eye Comfort", "আই কমফোর্ট"),
    BATTERY_SAVER("battery_saver", "Power Save", "পাওয়ার সেভার"),
    TORCH("torch", "Flashlight", "ফ্ল্যাশলাইট"),
    NFC("nfc", "NFC", "NFC"),
    CAST("cast", "Cast", "স্ক্রিন কাস্ট"),
    SILENT("silent", "Alert", "রিং/সাইলেন্ট"),
    EXTRA_DIM("extra_dim", "Extra Dim", "এক্সট্রা ডিম"),
    SCREEN_RECORDER("screen_rec", "Screen Rec", "স্ক্রিন রেক"),
    SCREENSHOT("screenshot", "Screenshot", "স্ক্রিনশট"),
    GAME_MODE("game_mode", "Game Mode", "গেম মোড"),
    CALCULATOR("calculator", "Calculator", "ক্যালকুলেটর"),
    QR_SCANNER("qr_scanner", "QR Scan", "QR স্ক্যানার"),
    TIMER("timer", "Alarm/Timer", "অ্যালার্ম/টাইমার"),
    CAMERA("camera", "Camera", "ক্যামেরা"),
    BATTERY_SHARE("battery_share", "Batt Share", "ব্যাটারি শেয়ার"),
    RAM_CLEANER("ram_cleaner", "RAM Boost", "RAM ক্লিনার"),
    UPI("upi", "UPI Pay", "UPI পে"),
    LOCK_SCREEN("lock_screen", "Lock", "লক স্ক্রিন"),
    HIDDEN_VAULT("hidden_vault", "Vault", "হাইডেন ভল্ট"),
    VPN("vpn", "VPN", "VPN"),
    PRIVATE_DNS("private_dns", "Private DNS", "প্রাইভেট DNS"),
    READING_MODE("reading_mode", "Reading", "রিডিং মোড"),
    REFRESH_RATE("refresh_rate", "Hz Mode", "রিফ্রেশ রেট"),
    ACCESSIBILITY("accessibility", "Access.", "অ্যাক্সেসিবিলিটি"),
    NEARBY_SHARE("nearby_share", "Nearby", "নিয়ারবাই শেয়ার"),
    AI_ASSISTANT("ai_assistant", "Bharat AI", "ভারত AI");

    companion object {
        val DEFAULT_IDS = listOf(
            HOTSPOT.id, LOCATION.id, DARK_MODE.id, EYE_COMFORT.id,
            BATTERY_SAVER.id, TORCH.id, NFC.id, CAST.id,
            SILENT.id, EXTRA_DIM.id, SCREEN_RECORDER.id, SCREENSHOT.id,
            GAME_MODE.id, CALCULATOR.id, QR_SCANNER.id, TIMER.id,
            CAMERA.id, AI_ASSISTANT.id, RAM_CLEANER.id, LOCK_SCREEN.id
        )
        fun fromId(id: String): ControlShortcut? = entries.firstOrNull { it.id == id }
    }
}

/** 17 Rich Interactive Liquid Glass & 1857 Heritage Home Screen Widgets! */
enum class HomeWidgetType(
    val id: String,
    val nameBn: String,
    val nameEn: String,
    val descBn: String,
    val descEn: String,
    val isFullWidth: Boolean
) {
    CLOCK("clock", "কাস্টম হোম ঘড়ি", "Custom Home Clock", "৬টি স্টাইল, কালার ও ওয়েদার", "6 styles, colors & weather", false),
    HISTORY_1857("history_1857", "১৮৫৭ ডেইলি হিস্ট্রি কোট", "1857 Daily History Quote", "প্রতিদিন ১৮৫৭ স্বাধীনতা সংগ্রামের তথ্য ও তারিখ", "Daily 1857 freedom history facts & dates", true),
    SMART_STACK("smart_stack", "স্মার্ট স্ট্যাক", "iOS Smart Stack", "ব্যাটারি, নোট ও ফোকাস মোড", "Battery, Notes & Focus", false),
    WEATHER("weather", "লাইভ ওয়েদার", "Live Weather", "শহর, তাপমাত্রা ও বাতাস", "City, temp & forecast", false),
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
    DAILY_QUOTE("daily_quote", "আজকের বাণী", "Daily Quote", "অনুপ্রেরণামূলক তিরঙ্গা কার্ড", "Inspiring Tiranga quote card", true),
    PHONE_MANAGER("phone_manager", "ফোন ম্যানেজার অপ্টিমাইজার", "One-Tap Optimizer", "RAM, স্টোরেজ ও তাপমাত্রা মিটার", "Live RAM, Storage & Temp optimizer", true),
    ATOMIC_CARD("atomic_card", "OriginOS অ্যাটমিক কার্ড", "Atomic Action Card", "১ ক্লিকে মিউজিক, রেকর্ডার, OTP, UPI ও ফাইল", "1-tap Music, Recorder, OTP, UPI & Files", true);

    companion object {
        val DEFAULT_IDS = listOf(CLOCK.id, SMART_STACK.id, HISTORY_1857.id)
        fun fromId(id: String): HomeWidgetType? = entries.firstOrNull { it.id == id }
    }
}

const val DEFAULT_OTA_MANIFEST_URL =
    "https://raw.githubusercontent.com/subhasardar312-creator/BharatOS/main/bharatos-ota.json"

data class LauncherConfig(
    val language: String = "bn", // bn, en, hi, ta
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
    val glassTintIndex: Int = 0, // 0..6
    val homeClockStyle: Int = 0, // 0..5
    val homeClockSizeScale: Float = 1.0f, // 0.75..1.35
    val homeClockColorIndex: Int = 0, // 0..7
    val homeClockShowSeconds: Boolean = false,
    val homeClockShowWeather: Boolean = true,
    val homeClockGlassBacking: Boolean = true,
    val homeWidgetIds: List<String> = HomeWidgetType.DEFAULT_IDS,
    val photoWidgetWpId: String = "photo_lotus",
    val useNativeBharatApps: Boolean = true,
    val homeItemOrder: List<String> = emptyList(),
    val accentColorIndex: Int = 0,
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
    val lockClockSizeSp: Int = 78,
    val lockClockColorIndex: Int = 0,
    val lockWidgetIds: List<String> = listOf("weather", "battery", "calendar"),
    val lockLeftShortcut: String = "torch",
    val lockRightShortcut: String = "camera",
    val lockShowLiquidNotifs: Boolean = true,
    val fingerprintStyle: FingerprintStyle = FingerprintStyle.TIRANGA_RIPPLE,
    val chargingStyle: ChargingStyle = ChargingStyle.LIQUID_WAVE,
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
    val autoUpdateEnabled: Boolean = true,

    // === v2.5.7 NEW FLAGSHIP MICRO-DETAILS & SYSTEM ENGINE ===
    // 1. Status Bar & Notification Micro-Details
    val statusBatteryStyle: Int = 0, // 0=Horizontal, 1=Vertical, 2=Circle Ring, 3=Percentage Only
    val statusShowNetSpeed: Boolean = true,
    val statusClockSeconds: Boolean = false,
    val statusShowVolte: Boolean = false,
    val statusShowAlarm: Boolean = true,
    val statusShowNetwork: Boolean = true,
    val edgeLightingEnabled: Boolean = true,
    val edgeLightingColorIdx: Int = 0, // 0=Tiranga, 1=iOS Blue, 2=Nothing Red, 3=Aurora, 4=Emerald
    val notifBadgeStyle: Int = 0, // 0=Unread Count Number, 1=Adaptive Color Dot, 2=Off

    // 2. Audio, Glass Volume Panel & Organic UI Sounds
    val customVolumePanelEnabled: Boolean = true,
    val volumePanelSide: Int = 0, // 0=Right, 1=Left
    val uiSoundEffectsEnabled: Boolean = false,
    val perAppVolumes: Map<String, Float> = emptyMap(),

    // 3. Multitasking, Sidebar, Dock & 2-Mode App Drawer
    val sidebarFavoritePkgs: List<String> = emptyList(),
    val lockedRecentPkgs: Set<String> = emptySet(),
    val drawerCategoryMode: Boolean = false, // false = A-Z list, true = iOS Auto-Categories
    val bharatHubEnabled: Boolean = true, // Minus-One (-1) Screen on left swipe!
    val dockSlotCount: Int = 4, // 4 or 5 slots in Floating Glass Dock

    // 4. Screenshot, Clipboard, Torch & Charging Health
    val threeFingerScreenshot: Boolean = true,
    val torchBrightnessLevel: Int = 2, // 1=Low, 2=Mid, 3=High
    val smartChargeAlert80: Boolean = true,
    val smartChargeAlert100: Boolean = true,
    val clipboardPreviewEnabled: Boolean = true,

    // 5. Privacy, Digital Wellbeing & Bharat Game Mode
    val privacyDotEnabled: Boolean = true,
    val grayscaleFocusEnabled: Boolean = false,
    val appTimersMinutes: Map<String, Int> = emptyMap(), // package -> daily limit minutes
    val gameModeAutoEnabled: Boolean = true,
    val gameModePackages: Set<String> = emptySet(),

    // 6. Polish: Animation Speed, Custom App Rename & Font Scale
    val animationSpeedScale: Float = 1.0f, // 0.5f=Fast, 1.0f=Balanced, 1.5f=Relaxed
    val customAppLabels: Map<String, String> = emptyMap(),
    val fontSizeScale: Float = 1.0f, // 0.85f..1.25f

    // === v2.5.8 GLOBAL HYBRID DESIGN ENGINE, ADVANCED CC & SMART ROUTINES ===
    val osLookPreset: OsLookPreset = OsLookPreset.HYBRID,
    val materialYouDynamicColor: Boolean = false,
    val oneHandedLayout: Boolean = false,
    val superIconKeys: Set<String> = emptySet(), // HyperOS oversized 2x1 Super Icons
    val iconCornerRadiusDp: Int = 16, // 4..28 dp custom corner roundness
    val iconBorderWidthDp: Float = 1.0f, // 0f..2.5f dp
    val iconShadowEnabled: Boolean = true,
    val systemFontStyle: Int = 0, // 0=Sans, 1=Nothing Dot Mono, 2=Serif, 3=Rounded, 4=Bold Display
    val statusClockPosition: Int = 0, // 0=Left, 1=Center, 2=Right
    val ccButtonShape: Int = 0, // 0=Circle, 1=Rounded Square, 2=Pill
    val ccBlurDp: Int = 18, // 0..28 dp Control Center backdrop blur
    val ccCardColorIdx: Int = 0, // 0=Dark Frost, 1=Navy, 2=Tiranga, 3=Emerald, 4=Crystal
    val ccShowSmartHome: Boolean = false,
    val autoBrightnessEnabled: Boolean = false,
    val hapticStrength: Int = 2, // 1=Light, 2=Medium, 3=Strong
    val swipeLeftDownAction: Int = 0, // 0=Notif Center, 1=Control Center, 2=Spot Search
    val swipeRightDownAction: Int = 1, // 0=Notif Center, 1=Control Center, 2=Spot Search
    val dialerCallScreenStyle: Int = 0, // 0=iOS Glass, 1=Nothing Mono
    val dialerAutoRecord: Boolean = false,
    val dialerToneStyle: Int = 0, // 0=Organic, 1=Nothing Retro, 2=DTMF
    val smsBubbleTheme: Int = 0, // 0=iOS Blue, 1=Tiranga Saffron, 2=Nothing Mono, 3=Material You
    val smartRoutines: List<SmartRoutineRule> = defaultSmartRoutines(),
    // === v2.5.9 OXYGENOS, XOS/HIOS PRO GAME & BOOT ANIMATION ===
    val showBootAnimationOnStart: Boolean = true,
    val gameVoiceChangerIdx: Int = 0, // 0=Off, 1=Deep, 2=Robot, 3=Anime, 4=Squad
    val gameBypassCharging: Boolean = false,
    // === v3.0 "KRANTI 1857 EDITION" ONBOARDING, POST-UPDATE & EXPANDED CC ===
    val firstLaunchCompleted: Boolean = false,
    val lastSeenVersionCode: Int = 0,
    val extraDimEnabled: Boolean = false,
    val batteryShareEnabled: Boolean = false,
    val heritageLightMode: Boolean = false,
    // === v3.0.1 MASTER SPEC UPGRADE (HONEST DISPLAY, ACCESSIBILITY, THEME, NOTIFS) ===
    val preferredRefreshRateHz: Int = 0, // 0=Adaptive/Auto, 60/90/120/144, -1=Max Supported
    val themeColorSchemeMode: Int = 0, // 0=Dark Glass, 1=Light/Parchment, 2=AMOLED Pitch Black
    val displayColorProfile: Int = 0, // 0=Natural, 1=Vivid, 2=Reading Warm
    val reducedMotionEnabled: Boolean = false,
    val highContrastBorders: Boolean = false,
    val showLiveFpsOverlay: Boolean = false,
    val mutedNotifPackages: Set<String> = emptySet()
)

class LauncherPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("bharatos_launcher_prefs", Context.MODE_PRIVATE)

    fun load(): LauncherConfig {
        val pinned = prefs.getString("pinned_packages", "").orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val hidden = prefs.getString("hidden_packages", "").orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val locked = prefs.getString("locked_packages", "").orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val homeOrder = prefs.getString("home_item_order", "").orEmpty().split("|").map { it.trim() }.filter { it.isNotEmpty() }
        val savedOta = prefs.getString("ota_manifest_url", "")?.trim().orEmpty()
        val ccRaw = prefs.getString("cc_shortcuts", null)
        val ccIds = if (ccRaw.isNullOrBlank()) ControlShortcut.DEFAULT_IDS else ccRaw.split(",").map { it.trim() }.filter { ControlShortcut.fromId(it) != null }.ifEmpty { ControlShortcut.DEFAULT_IDS }
        val widgetsRaw = prefs.getString("home_widget_ids", null)
        val widgetIds = if (widgetsRaw == null) HomeWidgetType.DEFAULT_IDS else widgetsRaw.split(",").map { it.trim() }.filter { HomeWidgetType.fromId(it) != null }
        val lockWidgetsRaw = prefs.getString("lock_widget_ids", null)
        val lockWIds = if (lockWidgetsRaw == null) listOf("weather", "battery", "calendar") else lockWidgetsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        val sidebarFavs = prefs.getString("sidebar_fav_pkgs", "").orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val lockedRecents = prefs.getString("locked_recent_pkgs", "").orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val gamePkgs = prefs.getString("game_mode_pkgs", "").orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val superIcons = prefs.getString("super_icon_keys", "").orEmpty().split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val hasExistingPrefs = prefs.contains("lang") || prefs.contains("wallpaper")
        if (hasExistingPrefs && !prefs.getBoolean("quiet_ui_sound_v341", false)) {
            prefs.edit().putBoolean("ui_sound_effects", false).putBoolean("quiet_ui_sound_v341", true).apply()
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
            iconThemeMode = prefs.getInt("icon_theme_mode", 6).coerceIn(0, 6),
            iconInnerScale = prefs.getFloat("icon_inner_scale", 0.82f).coerceIn(0.58f, 0.96f),
            iconLabelSizeSp = prefs.getInt("icon_label_size_sp", 11).coerceIn(9, 14),
            liquidGlassEverywhere = prefs.getBoolean("liquid_glass_everywhere", true),
            glassStyle = prefs.getInt("glass_style", 2).coerceIn(0, 5),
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
            chargingStyle = ChargingStyle.fromId(prefs.getString("charge_style", ChargingStyle.LIQUID_WAVE.id)),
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
            autoUpdateEnabled = prefs.getBoolean("auto_update_enabled", true),
            // v2.5.7 fields
            statusBatteryStyle = prefs.getInt("status_battery_style", 0).coerceIn(0, 3),
            statusShowNetSpeed = prefs.getBoolean("status_show_net_speed", true),
            statusClockSeconds = prefs.getBoolean("status_clock_seconds", false),
            statusShowVolte = prefs.getBoolean("status_show_volte", false),
            statusShowAlarm = prefs.getBoolean("status_show_alarm", true),
            statusShowNetwork = prefs.getBoolean("status_show_network", true),
            edgeLightingEnabled = prefs.getBoolean("edge_lighting_enabled", true),
            edgeLightingColorIdx = prefs.getInt("edge_lighting_color", 0).coerceIn(0, 4),
            notifBadgeStyle = prefs.getInt("notif_badge_style", 0).coerceIn(0, 2),
            customVolumePanelEnabled = prefs.getBoolean("custom_volume_panel", true),
            volumePanelSide = prefs.getInt("volume_panel_side", 0).coerceIn(0, 1),
            uiSoundEffectsEnabled = prefs.getBoolean("ui_sound_effects", false),
            perAppVolumes = decodeFloatMap(prefs.getString("per_app_volumes_json", null)),
            sidebarFavoritePkgs = sidebarFavs,
            lockedRecentPkgs = lockedRecents,
            drawerCategoryMode = prefs.getBoolean("drawer_category_mode", false),
            bharatHubEnabled = prefs.getBoolean("bharat_hub_enabled", true),
            dockSlotCount = prefs.getInt("dock_slot_count", 4).coerceIn(4, 5),
            threeFingerScreenshot = prefs.getBoolean("three_finger_ss", true),
            torchBrightnessLevel = prefs.getInt("torch_level", 2).coerceIn(1, 3),
            smartChargeAlert80 = prefs.getBoolean("smart_charge_80", true),
            smartChargeAlert100 = prefs.getBoolean("smart_charge_100", true),
            clipboardPreviewEnabled = prefs.getBoolean("clipboard_preview", true),
            privacyDotEnabled = prefs.getBoolean("privacy_dot", true),
            grayscaleFocusEnabled = prefs.getBoolean("grayscale_focus", false),
            appTimersMinutes = decodeIntMap(prefs.getString("app_timers_json", null)),
            gameModeAutoEnabled = prefs.getBoolean("game_mode_auto", true),
            gameModePackages = gamePkgs,
            animationSpeedScale = prefs.getFloat("anim_speed_scale", 1.0f).coerceIn(0.5f, 1.5f),
            customAppLabels = decodeStringMap(prefs.getString("custom_app_labels_json", null)),
            fontSizeScale = prefs.getFloat("font_size_scale", 1.0f).coerceIn(0.85f, 1.25f),
            // v2.5.8 fields
            osLookPreset = OsLookPreset.fromId(prefs.getString("os_look_preset", OsLookPreset.HYBRID.id)),
            materialYouDynamicColor = prefs.getBoolean("material_you_dynamic", false),
            oneHandedLayout = prefs.getBoolean("one_handed_layout", false),
            superIconKeys = superIcons,
            iconCornerRadiusDp = prefs.getInt("icon_corner_radius_dp", 16).coerceIn(4, 28),
            iconBorderWidthDp = prefs.getFloat("icon_border_width_dp", 1.0f).coerceIn(0f, 2.5f),
            iconShadowEnabled = prefs.getBoolean("icon_shadow_enabled", true),
            systemFontStyle = prefs.getInt("system_font_style", 0).coerceIn(0, 4),
            statusClockPosition = prefs.getInt("status_clock_pos", 0).coerceIn(0, 2),
            ccButtonShape = prefs.getInt("cc_button_shape", 0).coerceIn(0, 2),
            ccBlurDp = prefs.getInt("cc_blur_dp", 18).coerceIn(0, 28),
            ccCardColorIdx = prefs.getInt("cc_card_color_idx", 0).coerceIn(0, 4),
            ccShowSmartHome = prefs.getBoolean("cc_show_smart_home", false),
            autoBrightnessEnabled = prefs.getBoolean("auto_brightness", false),
            hapticStrength = prefs.getInt("haptic_strength", 2).coerceIn(1, 3),
            swipeLeftDownAction = prefs.getInt("swipe_left_down", 0).coerceIn(0, 2),
            swipeRightDownAction = prefs.getInt("swipe_right_down", 1).coerceIn(0, 2),
            dialerCallScreenStyle = prefs.getInt("dialer_call_style", 0).coerceIn(0, 1),
            dialerAutoRecord = prefs.getBoolean("dialer_auto_rec", false),
            dialerToneStyle = prefs.getInt("dialer_tone_style", 0).coerceIn(0, 2),
            smsBubbleTheme = prefs.getInt("sms_bubble_theme", 0).coerceIn(0, 3),
            smartRoutines = decodeRoutines(prefs.getString("smart_routines_json", null)),
            showBootAnimationOnStart = prefs.getBoolean("show_boot_anim", true),
            gameVoiceChangerIdx = prefs.getInt("game_voice_changer", 0).coerceIn(0, 4),
            gameBypassCharging = prefs.getBoolean("game_bypass_charging", false),
            firstLaunchCompleted = prefs.getBoolean("first_launch_done", hasExistingPrefs),
            lastSeenVersionCode = prefs.getInt("last_seen_ver_code", if (hasExistingPrefs) 17 else 0),
            extraDimEnabled = prefs.getBoolean("extra_dim_enabled", false),
            batteryShareEnabled = prefs.getBoolean("battery_share_enabled", false),
            heritageLightMode = prefs.getBoolean("heritage_light_mode", false),
            preferredRefreshRateHz = prefs.getInt("preferred_refresh_hz", 0),
            themeColorSchemeMode = prefs.getInt("theme_color_scheme_mode", 0).coerceIn(0, 2),
            displayColorProfile = prefs.getInt("display_color_profile", 0).coerceIn(0, 2),
            reducedMotionEnabled = prefs.getBoolean("reduced_motion_enabled", false),
            highContrastBorders = prefs.getBoolean("high_contrast_borders", false),
            showLiveFpsOverlay = prefs.getBoolean("show_live_fps_overlay", false),
            mutedNotifPackages = prefs.getString("muted_notif_pkgs", "").orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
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
            // v2.5.7 fields
            .putInt("status_battery_style", config.statusBatteryStyle)
            .putBoolean("status_show_net_speed", config.statusShowNetSpeed)
            .putBoolean("status_clock_seconds", config.statusClockSeconds)
            .putBoolean("status_show_volte", config.statusShowVolte)
            .putBoolean("status_show_alarm", config.statusShowAlarm)
            .putBoolean("status_show_network", config.statusShowNetwork)
            .putBoolean("edge_lighting_enabled", config.edgeLightingEnabled)
            .putInt("edge_lighting_color", config.edgeLightingColorIdx)
            .putInt("notif_badge_style", config.notifBadgeStyle)
            .putBoolean("custom_volume_panel", config.customVolumePanelEnabled)
            .putInt("volume_panel_side", config.volumePanelSide)
            .putBoolean("ui_sound_effects", config.uiSoundEffectsEnabled)
            .putString("per_app_volumes_json", encodeFloatMap(config.perAppVolumes))
            .putString("sidebar_fav_pkgs", config.sidebarFavoritePkgs.joinToString(","))
            .putString("locked_recent_pkgs", config.lockedRecentPkgs.joinToString(","))
            .putBoolean("drawer_category_mode", config.drawerCategoryMode)
            .putBoolean("bharat_hub_enabled", config.bharatHubEnabled)
            .putInt("dock_slot_count", config.dockSlotCount)
            .putBoolean("three_finger_ss", config.threeFingerScreenshot)
            .putInt("torch_level", config.torchBrightnessLevel)
            .putBoolean("smart_charge_80", config.smartChargeAlert80)
            .putBoolean("smart_charge_100", config.smartChargeAlert100)
            .putBoolean("clipboard_preview", config.clipboardPreviewEnabled)
            .putBoolean("privacy_dot", config.privacyDotEnabled)
            .putBoolean("grayscale_focus", config.grayscaleFocusEnabled)
            .putString("app_timers_json", encodeIntMap(config.appTimersMinutes))
            .putBoolean("game_mode_auto", config.gameModeAutoEnabled)
            .putString("game_mode_pkgs", config.gameModePackages.joinToString(","))
            .putFloat("anim_speed_scale", config.animationSpeedScale)
            .putString("custom_app_labels_json", encodeStringMap(config.customAppLabels))
            .putFloat("font_size_scale", config.fontSizeScale)
            // v2.5.8 fields
            .putString("os_look_preset", config.osLookPreset.id)
            .putBoolean("material_you_dynamic", config.materialYouDynamicColor)
            .putBoolean("one_handed_layout", config.oneHandedLayout)
            .putString("super_icon_keys", config.superIconKeys.joinToString("|"))
            .putInt("icon_corner_radius_dp", config.iconCornerRadiusDp)
            .putFloat("icon_border_width_dp", config.iconBorderWidthDp)
            .putBoolean("icon_shadow_enabled", config.iconShadowEnabled)
            .putInt("system_font_style", config.systemFontStyle)
            .putInt("status_clock_pos", config.statusClockPosition)
            .putInt("cc_button_shape", config.ccButtonShape)
            .putInt("cc_blur_dp", config.ccBlurDp)
            .putInt("cc_card_color_idx", config.ccCardColorIdx)
            .putBoolean("cc_show_smart_home", config.ccShowSmartHome)
            .putBoolean("auto_brightness", config.autoBrightnessEnabled)
            .putInt("haptic_strength", config.hapticStrength)
            .putInt("swipe_left_down", config.swipeLeftDownAction)
            .putInt("swipe_right_down", config.swipeRightDownAction)
            .putInt("dialer_call_style", config.dialerCallScreenStyle)
            .putBoolean("dialer_auto_rec", config.dialerAutoRecord)
            .putInt("dialer_tone_style", config.dialerToneStyle)
            .putInt("sms_bubble_theme", config.smsBubbleTheme)
            .putString("smart_routines_json", encodeRoutines(config.smartRoutines))
            // v2.5.9 fields
            .putBoolean("show_boot_anim", config.showBootAnimationOnStart)
            .putInt("game_voice_changer", config.gameVoiceChangerIdx)
            .putBoolean("game_bypass_charging", config.gameBypassCharging)
            // v3.0 fields
            .putBoolean("first_launch_done", config.firstLaunchCompleted)
            .putInt("last_seen_ver_code", config.lastSeenVersionCode)
            .putBoolean("extra_dim_enabled", config.extraDimEnabled)
            .putBoolean("battery_share_enabled", config.batteryShareEnabled)
            .putBoolean("heritage_light_mode", config.heritageLightMode)
            // v3.0.1 fields
            .putInt("preferred_refresh_hz", config.preferredRefreshRateHz)
            .putInt("theme_color_scheme_mode", config.themeColorSchemeMode)
            .putInt("display_color_profile", config.displayColorProfile)
            .putBoolean("reduced_motion_enabled", config.reducedMotionEnabled)
            .putBoolean("high_contrast_borders", config.highContrastBorders)
            .putBoolean("show_live_fps_overlay", config.showLiveFpsOverlay)
            .putString("muted_notif_pkgs", config.mutedNotifPackages.joinToString(","))
            .apply()
    }

    /** Export entire BharatOS layout, widgets, folders, icons & settings into a `.bharatos` JSON snapshot! */
    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("bharatos_backup_version", 2)
        root.put("exported_at", System.currentTimeMillis())
        val map = JSONObject()
        prefs.all.forEach { (k, v) ->
            when (v) {
                is Boolean -> map.put(k, JSONObject().put("t", "b").put("v", v))
                is Int -> map.put(k, JSONObject().put("t", "i").put("v", v))
                is Long -> map.put(k, JSONObject().put("t", "l").put("v", v))
                is Float -> map.put(k, JSONObject().put("t", "f").put("v", v.toDouble()))
                is String -> map.put(k, JSONObject().put("t", "s").put("v", v))
            }
        }
        root.put("prefs", map)
        return root.toString(2)
    }

    /** Restore entire BharatOS layout & settings from a `.bharatos` backup file! */
    fun importBackupJson(jsonStr: String): LauncherConfig? {
        return try {
            val root = JSONObject(jsonStr)
            val map = root.optJSONObject("prefs") ?: return null
            val editor = prefs.edit()
            val keys = map.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val entry = map.optJSONObject(k) ?: continue
                when (entry.optString("t")) {
                    "b" -> editor.putBoolean(k, entry.optBoolean("v"))
                    "i" -> editor.putInt(k, entry.optInt("v"))
                    "l" -> editor.putLong(k, entry.optLong("v"))
                    "f" -> editor.putFloat(k, entry.optDouble("v").toFloat())
                    "s" -> editor.putString(k, entry.optString("v"))
                }
            }
            editor.apply()
            load()
        } catch (_: Throwable) {
            null
        }
    }

    private fun encodeFolders(folders: List<AppFolder>): String {
        val arr = JSONArray()
        for (f in folders) {
            val obj = JSONObject()
            obj.put("id", f.id)
            obj.put("name", f.name)
            obj.put("enlarged", f.enlarged)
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
                        packages = pkgs,
                        enlarged = obj.optBoolean("enlarged", false)
                    )
                )
            }
            list
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun encodeStringMap(m: Map<String, String>): String {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v) }
        return o.toString()
    }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val o = JSONObject(raw)
            val res = mutableMapOf<String, String>()
            val ks = o.keys()
            while (ks.hasNext()) {
                val k = ks.next()
                res[k] = o.optString(k)
            }
            res
        } catch (_: Throwable) { emptyMap() }
    }

    private fun encodeIntMap(m: Map<String, Int>): String {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v) }
        return o.toString()
    }

    private fun decodeIntMap(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val o = JSONObject(raw)
            val res = mutableMapOf<String, Int>()
            val ks = o.keys()
            while (ks.hasNext()) {
                val k = ks.next()
                res[k] = o.optInt(k)
            }
            res
        } catch (_: Throwable) { emptyMap() }
    }

    private fun encodeFloatMap(m: Map<String, Float>): String {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v.toDouble()) }
        return o.toString()
    }

    private fun decodeFloatMap(raw: String?): Map<String, Float> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val o = JSONObject(raw)
            val res = mutableMapOf<String, Float>()
            val ks = o.keys()
            while (ks.hasNext()) {
                val k = ks.next()
                res[k] = o.optDouble(k, 0.7).toFloat().coerceIn(0f, 1f)
            }
            res
        } catch (_: Throwable) { emptyMap() }
    }

    private fun encodeRoutines(list: List<SmartRoutineRule>): String {
        val arr = JSONArray()
        for (r in list) {
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("nameBn", r.nameBn)
                    .put("nameEn", r.nameEn)
                    .put("enabled", r.enabled)
                    .put("triggerType", r.triggerType)
                    .put("triggerHour", r.triggerHour)
                    .put("triggerBatteryPct", r.triggerBatteryPct)
                    .put("enableEyeComfort", r.enableEyeComfort)
                    .put("enableMute", r.enableMute)
                    .put("enableMaxBrightness", r.enableMaxBrightness)
                    .put("enableGameHud", r.enableGameHud)
            )
        }
        return arr.toString()
    }

    private fun decodeRoutines(raw: String?): List<SmartRoutineRule> {
        if (raw.isNullOrBlank()) return defaultSmartRoutines()
        return try {
            val arr = JSONArray(raw)
            if (arr.length() == 0) return defaultSmartRoutines()
            val out = mutableListOf<SmartRoutineRule>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    SmartRoutineRule(
                        id = o.optString("id", "r_$i"),
                        nameBn = o.optString("nameBn", "রুটিন"),
                        nameEn = o.optString("nameEn", "Routine"),
                        enabled = o.optBoolean("enabled", true),
                        triggerType = o.optString("triggerType", "time"),
                        triggerHour = o.optInt("triggerHour", 23).coerceIn(0, 23),
                        triggerBatteryPct = o.optInt("triggerBatteryPct", 20).coerceIn(5, 50),
                        enableEyeComfort = o.optBoolean("enableEyeComfort", true),
                        enableMute = o.optBoolean("enableMute", true),
                        enableMaxBrightness = o.optBoolean("enableMaxBrightness", false),
                        enableGameHud = o.optBoolean("enableGameHud", false)
                    )
                )
            }
            out
        } catch (_: Throwable) {
            defaultSmartRoutines()
        }
    }
}
