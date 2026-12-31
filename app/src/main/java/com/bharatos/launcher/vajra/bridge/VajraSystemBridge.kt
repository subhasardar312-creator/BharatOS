package com.bharatos.launcher.vajra.bridge

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import com.bharatos.launcher.vajra.security.VajraSecurityEngine

/**
 * VAJRA System Bridge
 *
 * Inspects exact OS vs App-layer privilege boundaries so VAJRA AI never lies about
 * what stock Android permissions allow vs what requires a privileged AOSP system ROM build.
 */
enum class BridgeCapabilityLevel(val badgeEn: String, val badgeBn: String) {
    DIRECT_API("Direct Android API", "সরাসরি Android API"),
    USER_CONFIRM_REQUIRED("Confirmation Gate", "ইউজার কনফার্মেশন"),
    PERMISSION_REQUIRED("Grant Permission", "পারমিশন প্রয়োজন"),
    SYSTEM_SETTINGS_PANEL("System Panel Redirect", "সিস্টেম প্যানেল"),
    PRIVILEGED_ROM_ONLY("AOSP System Signature", "AOSP প্রিভিলেজড ROM")
}

data class VajraPermissionStatus(
    val permissionName: String,
    val labelEn: String,
    val labelBn: String,
    val granted: Boolean,
    val purposeEn: String
)

data class VajraSystemBridgePosture(
    val manufacturer: String,
    val sdkInt: Int,
    val isPrivilegedRom: Boolean,
    val canWriteSystemSettings: Boolean,
    val canManageDnd: Boolean,
    val permissions: List<VajraPermissionStatus>,
    val capabilityMatrix: Map<String, BridgeCapabilityLevel>
)

object VajraSystemBridge {

    fun inspectBridge(context: Context): VajraSystemBridgePosture {
        val writeSettings = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val dndAccess = runCatching { nm?.isNotificationPolicyAccessGranted == true }.getOrDefault(false)
        val romProp = runCatching {
            val c = Class.forName("android.os.SystemProperties")
            val get = c.getMethod("get", String::class.java, String::class.java)
            get.invoke(null, "ro.bharatos.version", "") as? String ?: ""
        }.getOrDefault("")
        val isRom = romProp.isNotBlank()

        val mic = VajraSecurityEngine.isPermissionGranted(context, Manifest.permission.RECORD_AUDIO)
        val cam = VajraSecurityEngine.isPermissionGranted(context, Manifest.permission.CAMERA)
        val call = VajraSecurityEngine.isPermissionGranted(context, Manifest.permission.CALL_PHONE)
        val sms = VajraSecurityEngine.isPermissionGranted(context, Manifest.permission.SEND_SMS)
        val contacts = VajraSecurityEngine.isPermissionGranted(context, Manifest.permission.READ_CONTACTS)
        val cal = VajraSecurityEngine.isPermissionGranted(context, Manifest.permission.READ_CALENDAR)
        val media = if (Build.VERSION.SDK_INT >= 33) {
            VajraSecurityEngine.isPermissionGranted(context, Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            VajraSecurityEngine.isPermissionGranted(context, Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        val perms = listOf(
            VajraPermissionStatus(Manifest.permission.RECORD_AUDIO, "Microphone (STT)", "মাইক্রোফোন", mic, "Voice commands & wake phrase detection (only when Mic Privacy Switch is ON)"),
            VajraPermissionStatus(Manifest.permission.CAMERA, "Camera & Vision", "ক্যামেরা ও ভিশন", cam, "Bharat Camera shortcut & permission-gated visual scan"),
            VajraPermissionStatus(Manifest.permission.CALL_PHONE, "Phone Dial/Call", "ফোন কল", call, "Confirmation-gated calling via Bharat Dialer"),
            VajraPermissionStatus(Manifest.permission.SEND_SMS, "Messages (SMS)", "মেসেজ", sms, "Confirmation-gated SMS composition"),
            VajraPermissionStatus(Manifest.permission.READ_CONTACTS, "Contacts Search", "কন্টাক্টস", contacts, "Find matching contacts locally before call/SMS confirm"),
            VajraPermissionStatus(Manifest.permission.READ_CALENDAR, "Calendar Events", "ক্যালেন্ডার", cal, "Insert events & inspect upcoming reminders"),
            VajraPermissionStatus("media_images", "Gallery / Vision Media", "গ্যালারি/ছবি", media, "Local image inspection & OCR metadata when triggered by user")
        )

        val caps = linkedMapOf(
            "Launch Apps / Alarms / Timers / Notes" to BridgeCapabilityLevel.DIRECT_API,
            "Display Brightness" to if (writeSettings) BridgeCapabilityLevel.DIRECT_API else BridgeCapabilityLevel.PERMISSION_REQUIRED,
            "Do Not Disturb (DND)" to if (dndAccess) BridgeCapabilityLevel.USER_CONFIRM_REQUIRED else BridgeCapabilityLevel.PERMISSION_REQUIRED,
            "Phone Call / SMS Send" to BridgeCapabilityLevel.USER_CONFIRM_REQUIRED,
            "Wi-Fi / Bluetooth Radio Toggle (Android 10+)" to if (isRom) BridgeCapabilityLevel.PRIVILEGED_ROM_ONLY else BridgeCapabilityLevel.SYSTEM_SETTINGS_PANEL,
            "Silent Force-Stop Other Apps" to if (isRom) BridgeCapabilityLevel.PRIVILEGED_ROM_ONLY else BridgeCapabilityLevel.SYSTEM_SETTINGS_PANEL
        )

        return VajraSystemBridgePosture(
            manufacturer = Build.MANUFACTURER ?: "OEM",
            sdkInt = Build.VERSION.SDK_INT,
            isPrivilegedRom = isRom,
            canWriteSystemSettings = writeSettings,
            canManageDnd = dndAccess,
            permissions = perms,
            capabilityMatrix = caps
        )
    }
}
