package com.bharatos.launcher.ui.apps

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** All built-in BharatOS flagship native apps replacing stock OEM apps inside BharatOS. */
enum class BharatNativeApp(
    val id: String,
    val labelBn: String,
    val labelEn: String,
    val icon: ImageVector,
    val gradStart: Color,
    val gradEnd: Color
) {
    PHONE("phone", "ফোন", "Phone", Icons.Rounded.Call, Color(0xFF22C55E), Color(0xFF138808)),
    CAMERA("camera", "ক্যামেরা", "Camera", Icons.Rounded.CameraAlt, Color(0xFF334155), Color(0xFF0F172A)),
    CONTACTS("contacts", "কন্টাক্টস", "Contacts", Icons.Rounded.Contacts, Color(0xFFFF9933), Color(0xFFEA580C)),
    GALLERY("gallery", "গ্যালারি", "Photos", Icons.Rounded.PhotoLibrary, Color(0xFFEC4899), Color(0xFF8B5CF6)),
    STORE("store", "ভারত স্টোর", "BharatStore", Icons.Rounded.Storefront, Color(0xFFFF9933), Color(0xFF138808)),
    CALCULATOR("calculator", "ক্যালকুলেটর", "Calculator", Icons.Rounded.Calculate, Color(0xFFF59E0B), Color(0xFFD97706)),
    CLOCK("clock", "ঘড়ি", "Clock", Icons.Rounded.Schedule, Color(0xFF0A84FF), Color(0xFF1D4ED8)),
    NOTES("notes", "নোটস", "Notes", Icons.Rounded.EditNote, Color(0xFFFBBF24), Color(0xFFD97706)),
    WALLPAPERS("wallpapers", "ওয়ালপেপার", "Wallpapers", Icons.Rounded.Wallpaper, Color(0xFF8B5CF6), Color(0xFF06B6D4));

    companion object {
        fun fromId(id: String): BharatNativeApp? = entries.firstOrNull { it.id == id }
    }
}

object BharatNativeAppMatcher {

    /**
     * Maps stock Android / OEM system packages (Camera, Phone/Dialer, Contacts, Gallery, Calculator, Clock, Notes)
     * directly onto BharatOS's own native Liquid Glass apps so users stay 100% inside BharatOS.
     */
    fun matchPackage(packageName: String, label: String = ""): BharatNativeApp? {
        val pkg = packageName.lowercase()
        val lbl = label.lowercase()

        // Camera apps (Google, Samsung, Xiaomi/MIUI, Oppo/OnePlus/Realme, Vivo, Motorola, AOSP)
        if (pkg.contains("camera") && !pkg.contains("scanner") && !pkg.contains("qr")) {
            return BharatNativeApp.CAMERA
        }
        if (lbl == "camera" || lbl == "ক্যামেরা") return BharatNativeApp.CAMERA

        // Phone / Dialer
        if (pkg.contains("dialer") || pkg == "com.android.phone" || pkg.contains(".incallui") || pkg.endsWith(".telecom")) {
            return BharatNativeApp.PHONE
        }
        if (lbl == "phone" || lbl == "ফোন") return BharatNativeApp.PHONE

        // Contacts
        if (pkg.contains("contacts") && !pkg.contains("backup")) {
            return BharatNativeApp.CONTACTS
        }
        if (lbl == "contacts" || lbl == "কন্টাক্টস") return BharatNativeApp.CONTACTS

        // Gallery / Photos
        if (pkg.contains("gallery") || pkg == "com.google.android.apps.photos" || pkg.endsWith(".photos")) {
            return BharatNativeApp.GALLERY
        }

        // Calculator
        if (pkg.contains("calculator")) {
            return BharatNativeApp.CALCULATOR
        }

        // Clock
        if (pkg.contains("deskclock") || pkg.contains("clockpackage") || pkg.contains("alarmclock") || pkg == "com.android.clock") {
            return BharatNativeApp.CLOCK
        }

        // Stock Notes
        if (pkg == "com.samsung.android.app.notes" || pkg == "com.miui.notes" || pkg == "com.coloros.note" || pkg == "com.oneplus.note") {
            return BharatNativeApp.NOTES
        }

        return null
    }
}
