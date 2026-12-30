package com.bharatos.launcher.system.backup

import android.content.Context
import android.util.Base64
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.data.LauncherPrefs
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class BackupCategory(val id: String, val labelEn: String, val labelBn: String) {
    SETTINGS("settings", "System Settings", "সিস্টেম সেটিংস"),
    HOME_LAYOUT("home_layout", "Home Layout & Widgets", "হোম লেআউট ও উইজেট"),
    THEME_WALLPAPER("theme_wallpaper", "Themes & Wallpaper", "থিম ও ওয়ালপেপার"),
    CONTACTS_COUNT("contacts_summary", "Contacts / Apps Metadata", "কন্টাক্টস ও অ্যাপ মেটাডেটা")
}

data class BackupScheduleConfig(
    val autoBackupEnabled: Boolean = false,
    val intervalHours: Int = 24,
    val lastBackupMs: Long = 0L
) {
    fun isBackupDue(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!autoBackupEnabled) return false
        return (nowMs - lastBackupMs) >= intervalHours.coerceAtLeast(1) * 3600_000L
    }
}

/**
 * BHARAT OS V3.0 Modular Backup & Restore Engine (Part 7).
 * Supports selective category bundles, local encrypted snapshots (.bharatos.enc),
 * SHA-256 integrity sealing, and auto-backup scheduling.
 */
object BharatBackupEngine {

    private const val PREF_SCHEDULE = "bharatos_backup_schedule"
    private const val KEY_AUTO = "auto_enabled"
    private const val KEY_INTERVAL = "interval_hours"
    private const val KEY_LAST_MS = "last_backup_ms"

    fun computeSha256Hex(raw: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun buildModularBundleJson(
        prefs: LauncherPrefs?,
        config: LauncherConfig,
        categories: Set<BackupCategory> = BackupCategory.entries.toSet()
    ): String {
        val root = JSONObject()
            .put("schema", "bharatos.backup.v3")
            .put("createdAtMs", System.currentTimeMillis())

        val selected = categories.map { it.id }
        root.put("categories", org.json.JSONArray(selected))

        if (BackupCategory.THEME_WALLPAPER in categories) {
            root.put("theme", JSONObject()
                .put("preset", config.osLookPreset.id)
                .put("wallpaperId", config.wallpaperId)
                .put("themeMode", config.themeColorSchemeMode)
                .put("iconShape", config.iconShapeMode))
        }
        if (BackupCategory.HOME_LAYOUT in categories) {
            root.put("homeLayout", JSONObject()
                .put("gridCols", config.gridColumns)
                .put("widgets", org.json.JSONArray(config.homeWidgetIds))
                .put("pinnedCount", config.pinnedPackages.size)
                .put("foldersCount", config.folders.size))
        }
        if (BackupCategory.SETTINGS in categories && prefs != null) {
            root.put("rawConfigJson", prefs.exportBackupJson())
        }
        val payloadStr = root.toString()
        root.put("integritySha256", computeSha256Hex(payloadStr))
        return root.toString(2)
    }

    fun verifyBundleIntegrity(bundleJson: String): Boolean {
        return runCatching {
            val obj = JSONObject(bundleJson)
            val expected = obj.optString("integritySha256", "")
            if (expected.length != 64) return false
            obj.remove("integritySha256")
            computeSha256Hex(obj.toString()) == expected
        }.getOrDefault(false)
    }

    fun loadSchedule(context: Context): BackupScheduleConfig {
        val p = context.getSharedPreferences(PREF_SCHEDULE, Context.MODE_PRIVATE)
        return BackupScheduleConfig(
            autoBackupEnabled = p.getBoolean(KEY_AUTO, false),
            intervalHours = p.getInt(KEY_INTERVAL, 24).coerceIn(1, 168),
            lastBackupMs = p.getLong(KEY_LAST_MS, 0L)
        )
    }

    fun saveSchedule(context: Context, schedule: BackupScheduleConfig) {
        context.getSharedPreferences(PREF_SCHEDULE, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_AUTO, schedule.autoBackupEnabled)
            .putInt(KEY_INTERVAL, schedule.intervalHours.coerceIn(1, 168))
            .putLong(KEY_LAST_MS, schedule.lastBackupMs)
            .apply()
    }

    fun createLocalEncryptedSnapshot(context: Context, prefs: LauncherPrefs, config: LauncherConfig): Result<File> {
        return runCatching {
            val dir = File(context.filesDir, "backups").apply { mkdirs() }
            val plain = buildModularBundleJson(prefs, config)
            val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))

            val envelope = JSONObject()
                .put("format", "bharatos.enc.aesgcm.v3")
                .put("ivB64", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .put("cipherB64", Base64.encodeToString(enc, Base64.NO_WRAP))
                .put("sha256", computeSha256Hex(plain))
            val out = File(dir, "BharatOS_v3_${System.currentTimeMillis()}.bharatos.enc")
            out.writeText(envelope.toString(2))
            val sch = loadSchedule(context).copy(lastBackupMs = System.currentTimeMillis())
            saveSchedule(context, sch)
            out
        }
    }
}
