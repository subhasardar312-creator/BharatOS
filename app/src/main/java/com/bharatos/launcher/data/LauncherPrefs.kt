package com.bharatos.launcher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class WallpaperStyle(val id: String, val displayName: String) {
    WEATHER_LIVE("weather_live", "Live Weather"),
    TIRANGA("tiranga", "Tiranga Horizon"),
    NOTHING("nothing", "Nothing Obsidian"),
    HIMALAYA("himalaya", "Himalaya Dusk"),
    JAIPUR("jaipur", "Jaipur Sandstone"),
    SYSTEM("system", "Phone Wallpaper");

    companion object {
        fun fromId(id: String?): WallpaperStyle = entries.firstOrNull { it.id == id } ?: TIRANGA
    }
}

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
    NOTHING_DOT("nothing_dot", "Nothing Dot-Matrix"),
    SERIF_CLASSIC("serif", "Classic Serif");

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
    TIRANGA_TURBO("tiranga", "Tiranga Turbo"),
    NOTHING_GLYPH("nothing", "Nothing Glyph Arc"),
    LIQUID_SURGE("liquid", "Liquid Glass Surge");

    companion object {
        fun fromId(id: String?): ChargingStyle = entries.firstOrNull { it.id == id } ?: TIRANGA_TURBO
    }
}

enum class IndianCity(val id: String, val nameEn: String, val nameBn: String, val lat: Double, val lon: Double) {
    KOLKATA("kolkata", "Kolkata", "কলকাতা", 22.5726, 88.3639),
    DELHI("delhi", "New Delhi", "নতুন দিল্লি", 28.6139, 77.2090),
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

const val DEFAULT_OTA_MANIFEST_URL =
    "https://raw.githubusercontent.com/subhasardar312-creator/BharatOS/main/bharatos-ota.json"

data class LauncherConfig(
    val language: String = "bn",
    val nothingMonochrome: Boolean = false,
    val wallpaperStyle: WallpaperStyle = WallpaperStyle.TIRANGA,
    val routineMode: RoutineMode = RoutineMode.NORMAL,
    val gridColumns: Int = 4,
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
    val lockClockColorIndex: Int = 0, // 0=White, 1=Saffron, 2=Emerald, 3=NothingRed, 4=IceBlue
    val fingerprintStyle: FingerprintStyle = FingerprintStyle.TIRANGA_RIPPLE,
    val chargingStyle: ChargingStyle = ChargingStyle.TIRANGA_TURBO,
    val showChargingAnimOnPlug: Boolean = true,
    val lockScreenOnWake: Boolean = true,
    val lockScreenRequireAuth: Boolean = true,
    val immersiveStatusBar: Boolean = true,
    val dynamicIslandEnabled: Boolean = false,
    val ccShortcutIds: List<String> = ControlShortcut.DEFAULT_IDS,
    val ccShowMedia: Boolean = true,
    val ccShowSliders: Boolean = true,
    val ccGlassStyle: Int = 0, // 0=Dark Frosted, 1=Crystal Clear, 2=Tiranga Glass
    val quickNote: String = "BharatOS 2.0 • Tiranga Edition",
    val otaManifestUrl: String = DEFAULT_OTA_MANIFEST_URL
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
        val savedOta = prefs.getString("ota_manifest_url", "")?.trim().orEmpty()
        val ccRaw = prefs.getString("cc_shortcuts", null)
        val ccIds = if (ccRaw.isNullOrBlank()) {
            ControlShortcut.DEFAULT_IDS
        } else {
            ccRaw.split(",").map { it.trim() }.filter { ControlShortcut.fromId(it) != null }
                .ifEmpty { ControlShortcut.DEFAULT_IDS }
        }

        return LauncherConfig(
            language = prefs.getString("lang", "bn") ?: "bn",
            nothingMonochrome = prefs.getBoolean("nothing_mono", false),
            wallpaperStyle = WallpaperStyle.fromId(prefs.getString("wallpaper", WallpaperStyle.TIRANGA.id)),
            routineMode = RoutineMode.fromId(prefs.getString("routine", RoutineMode.NORMAL.id)),
            gridColumns = prefs.getInt("grid_cols", 4).coerceIn(4, 5),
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
            lockClockColorIndex = prefs.getInt("lock_clock_color", 0).coerceIn(0, 4),
            fingerprintStyle = FingerprintStyle.fromId(prefs.getString("fp_style", FingerprintStyle.TIRANGA_RIPPLE.id)),
            chargingStyle = ChargingStyle.fromId(prefs.getString("charge_style", ChargingStyle.TIRANGA_TURBO.id)),
            showChargingAnimOnPlug = prefs.getBoolean("charge_anim_plug", true),
            lockScreenOnWake = prefs.getBoolean("lock_on_wake", true),
            lockScreenRequireAuth = prefs.getBoolean("lock_require_auth", true),
            immersiveStatusBar = prefs.getBoolean("immersive_status_bar", true),
            dynamicIslandEnabled = prefs.getBoolean("dynamic_island_enabled", false),
            ccShortcutIds = ccIds,
            ccShowMedia = prefs.getBoolean("cc_show_media", true),
            ccShowSliders = prefs.getBoolean("cc_show_sliders", true),
            ccGlassStyle = prefs.getInt("cc_glass_style", 0).coerceIn(0, 2),
            quickNote = prefs.getString("quick_note", "BharatOS 2.0 • Tiranga Edition") ?: "",
            otaManifestUrl = savedOta.ifBlank { DEFAULT_OTA_MANIFEST_URL }
        )
    }

    fun save(config: LauncherConfig) {
        prefs.edit()
            .putString("lang", config.language)
            .putBoolean("nothing_mono", config.nothingMonochrome)
            .putString("wallpaper", config.wallpaperStyle.id)
            .putString("routine", config.routineMode.id)
            .putInt("grid_cols", config.gridColumns)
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
            .putInt("lock_clock_color", config.lockClockColorIndex)
            .putString("fp_style", config.fingerprintStyle.id)
            .putString("charge_style", config.chargingStyle.id)
            .putBoolean("charge_anim_plug", config.showChargingAnimOnPlug)
            .putBoolean("lock_on_wake", config.lockScreenOnWake)
            .putBoolean("lock_require_auth", config.lockScreenRequireAuth)
            .putBoolean("immersive_status_bar", config.immersiveStatusBar)
            .putBoolean("dynamic_island_enabled", config.dynamicIslandEnabled)
            .putString("cc_shortcuts", config.ccShortcutIds.joinToString(","))
            .putBoolean("cc_show_media", config.ccShowMedia)
            .putBoolean("cc_show_sliders", config.ccShowSliders)
            .putInt("cc_glass_style", config.ccGlassStyle)
            .putString("quick_note", config.quickNote)
            .putString("ota_manifest_url", config.otaManifestUrl)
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
