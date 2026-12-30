package com.bharatos.launcher.ui.apps

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** Complete Built-In BharatOS Flagship Native App Ecosystem (14 Self-Contained Micro-Apps!). */
enum class BharatNativeApp(
    val id: String,
    val labelBn: String,
    val labelEn: String,
    val icon: ImageVector,
    val gradStart: Color,
    val gradEnd: Color
) {
    PHONE("phone", "ফোন", "Phone", Icons.Rounded.Call, Color(0xFF22C55E), Color(0xFF138808)),
    MESSAGES("messages", "মেসেজ", "Messages", Icons.Rounded.Sms, Color(0xFF0A84FF), Color(0xFF2563EB)),
    CAMERA("camera", "ক্যামেরা", "Camera", Icons.Rounded.CameraAlt, Color(0xFF334155), Color(0xFF0F172A)),
    CONTACTS("contacts", "কন্টাক্টস", "Contacts", Icons.Rounded.Contacts, Color(0xFFFF9933), Color(0xFFEA580C)),
    GALLERY("gallery", "গ্যালারি", "Photos", Icons.Rounded.PhotoLibrary, Color(0xFFEC4899), Color(0xFF8B5CF6)),
    FILES("files", "ফাইলস", "Files", Icons.Rounded.Folder, Color(0xFF38BDF8), Color(0xFF0284C7)),
    BROWSER("browser", "ব্রাউজার", "Browser", Icons.Rounded.Language, Color(0xFF10B981), Color(0xFF047857)),
    MEDIA_PLAYER("media_player", "মিডিয়া প্লেয়ার", "Media", Icons.Rounded.PlayCircle, Color(0xFFA855F7), Color(0xFF7C3AED)),
    RECORDER("recorder", "রেকর্ডার", "Recorder", Icons.Rounded.Mic, Color(0xFFEF4444), Color(0xFFB91C1C)),
    STORE("store", "ভারত স্টোর", "BharatStore", Icons.Rounded.Storefront, Color(0xFFFF9933), Color(0xFF138808)),
    CALCULATOR("calculator", "ক্যালকুলেটর", "Calculator", Icons.Rounded.Calculate, Color(0xFFF59E0B), Color(0xFFD97706)),
    CLOCK("clock", "ঘড়ি ও ক্যালেন্ডার", "Clock", Icons.Rounded.Schedule, Color(0xFF0A84FF), Color(0xFF1D4ED8)),
    NOTES("notes", "নোটস", "Notes", Icons.Rounded.EditNote, Color(0xFFFBBF24), Color(0xFFD97706)),
    WALLPAPERS("wallpapers", "ওয়ালপেপার", "Wallpapers", Icons.Rounded.Wallpaper, Color(0xFF8B5CF6), Color(0xFF06B6D4)),
    VIDEO("video", "ভিডিও", "Video", Icons.Rounded.VideoLibrary, Color(0xFFEC4899), Color(0xFFBE185D)),
    CALENDAR("calendar", "ক্যালেন্ডার", "Calendar", Icons.Rounded.CalendarMonth, Color(0xFFEF4444), Color(0xFFB91C1C)),
    WEATHER("weather", "আবহাওয়া", "Weather", Icons.Rounded.WbSunny, Color(0xFF38BDF8), Color(0xFF0284C7)),
    COMPASS("compass", "কম্পাস", "Compass", Icons.Rounded.Explore, Color(0xFFD4AF37), Color(0xFF92400E)),
    SECURITY("security", "সিকিউরিটি", "Security", Icons.Rounded.Shield, Color(0xFF10B981), Color(0xFF047857)),
    THEMES("themes", "থিম স্টুডিও", "Themes", Icons.Rounded.Palette, Color(0xFFA855F7), Color(0xFF6D28D9)),
    CLOUD("cloud", "ভারত ক্লাউড", "Bharat Cloud", Icons.Rounded.CloudSync, Color(0xFF06B6D4), Color(0xFF0369A1)),
    AI_ASSISTANT("ai_assistant", "ভারত AI", "Bharat AI", Icons.Rounded.AutoAwesome, Color(0xFFFF9933), Color(0xFFEA580C)),
    PASSWORD_MANAGER("password_mgr", "পাসওয়ার্ড ভল্ট", "Passwords", Icons.Rounded.VpnKey, Color(0xFF6366F1), Color(0xFF4338CA)),
    DEVICE_MANAGER("device_mgr", "ডিভাইস ম্যানেজার", "Device Mgr", Icons.Rounded.Memory, Color(0xFF14B8A6), Color(0xFF0F766E));

    companion object {
        fun fromId(id: String): BharatNativeApp? = entries.firstOrNull { it.id == id }
    }
}

object BharatNativeAppMatcher {

    /**
     * Maps stock Android / OEM system packages (Camera, Phone/Dialer, SMS, Contacts, Gallery,
     * Files, Recorder, Browser, Media Player, Calculator, Clock, Notes, Calendar, Weather, Compass)
     * directly onto BharatOS's own native Liquid Glass apps so users stay seamlessly inside BharatOS.
     */
    fun matchPackage(packageName: String, label: String = ""): BharatNativeApp? {
        val pkg = packageName.lowercase()
        val lbl = label.lowercase()

        if (pkg.contains("camera") && !pkg.contains("scanner") && !pkg.contains("qr")) {
            return BharatNativeApp.CAMERA
        }
        if (lbl == "camera" || lbl == "ক্যামেরা") return BharatNativeApp.CAMERA

        if (pkg.contains("dialer") || pkg == "com.android.phone" || pkg.contains(".incallui") || pkg.endsWith(".telecom")) {
            return BharatNativeApp.PHONE
        }
        if (lbl == "phone" || lbl == "ফোন") return BharatNativeApp.PHONE

        if (pkg.contains("messaging") || pkg == "com.android.mms" || pkg.contains("samsung.android.messaging") || pkg.contains("google.android.apps.messaging")) {
            return BharatNativeApp.MESSAGES
        }
        if (lbl == "messages" || lbl == "মেসেজ") return BharatNativeApp.MESSAGES

        if (pkg.contains("contacts") && !pkg.contains("backup")) {
            return BharatNativeApp.CONTACTS
        }
        if (lbl == "contacts" || lbl == "কন্টাক্টস") return BharatNativeApp.CONTACTS

        if (pkg.contains("gallery") || pkg == "com.google.android.apps.photos" || pkg.endsWith(".photos")) {
            return BharatNativeApp.GALLERY
        }

        if (pkg.contains("documentsui") || pkg.contains("filemanager") || pkg == "com.google.android.apps.nbu.files" || pkg.contains("myfiles")) {
            return BharatNativeApp.FILES
        }

        if (pkg.contains("soundrecorder") || pkg.contains("voicenote") || pkg.contains("audiorecorder") || pkg == "com.google.android.apps.recorder") {
            return BharatNativeApp.RECORDER
        }

        if (pkg == "com.android.browser" || pkg.contains("sec.android.app.sbrowser") || pkg.contains("mi.globalbrowser")) {
            return BharatNativeApp.BROWSER
        }

        if (pkg == "com.android.music" || pkg.contains("miui.player") || pkg.contains("sec.android.app.music") || pkg.contains("coloros.music")) {
            return BharatNativeApp.MEDIA_PLAYER
        }

        if (pkg.contains("calculator")) {
            return BharatNativeApp.CALCULATOR
        }

        if (pkg.contains("deskclock") || pkg.contains("clockpackage") || pkg.contains("alarmclock") || pkg == "com.android.clock") {
            return BharatNativeApp.CLOCK
        }

        if (pkg == "com.samsung.android.app.notes" || pkg == "com.miui.notes" || pkg == "com.coloros.note" || pkg == "com.oneplus.note") {
            return BharatNativeApp.NOTES
        }

        if (pkg == "com.google.android.calendar" || pkg == "com.samsung.android.calendar" || pkg == "com.android.calendar") {
            return BharatNativeApp.CALENDAR
        }

        if (pkg.contains(".weather") && !pkg.contains("widget")) {
            return BharatNativeApp.WEATHER
        }

        if (pkg.contains("compass")) {
            return BharatNativeApp.COMPASS
        }

        return null
    }
}
