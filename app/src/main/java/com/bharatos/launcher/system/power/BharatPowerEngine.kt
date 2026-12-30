package com.bharatos.launcher.system.power

import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import com.bharatos.launcher.system.DeviceMetrics
import org.json.JSONArray
import org.json.JSONObject

data class ChargingHistoryEntry(
    val timestampMs: Long,
    val batteryPct: Int,
    val plugType: String,
    val tempC: Float
)

data class ThermalProtectionAssessment(
    val isOverheating: Boolean,
    val severityLabel: String,
    val recommendedProfile: String, // "balanced", "powersave", "emergency_thermal"
    val advisoryMessageEn: String,
    val advisoryMessageBn: String
)

/**
 * BHARAT OS V3.0 Advanced Power & Thermal Protection Engine (Part 5).
 * Tracks real charging sessions, detects thermal overheating risk, and inspects App Standby Buckets.
 */
object BharatPowerEngine {

    private const val PREF_POWER = "bharatos_power_history"
    private const val KEY_CHARGE_HIST = "charge_events"

    fun assessThermalRisk(tempC: Float, isCharging: Boolean): ThermalProtectionAssessment {
        return when {
            tempC >= 46.0f -> ThermalProtectionAssessment(
                isOverheating = true,
                severityLabel = "CRITICAL (${String.format("%.1f°C", tempC)})",
                recommendedProfile = "emergency_thermal",
                advisoryMessageEn = "Overheating detected! Lowering refresh rate & advising unplug if charging.",
                advisoryMessageBn = "অতিরিক্ত গরম শনাক্ত হয়েছে! রিফ্রেশ রেট কমানো ও চার্জার খোলার পরামর্শ দেওয়া হচ্ছে।"
            )
            tempC >= 42.5f -> ThermalProtectionAssessment(
                isOverheating = true,
                severityLabel = "WARM (${String.format("%.1f°C", tempC)})",
                recommendedProfile = "powersave",
                advisoryMessageEn = if (isCharging) "Battery warming up during charge; smart protection active." else "Elevated temperature; consider Power Saving profile.",
                advisoryMessageBn = if (isCharging) "চার্জিংয়ের সময় তাপমাত্রা বাড়ছে; স্মার্ট সুরক্ষা সক্রিয়।" else "তাপমাত্রা কিছুটা বেশি; পাওয়ার সেভিং চালু রাখতে পারেন।"
            )
            else -> ThermalProtectionAssessment(
                isOverheating = false,
                severityLabel = "NOMINAL (${String.format("%.1f°C", tempC)})",
                recommendedProfile = "balanced",
                advisoryMessageEn = "Battery thermal health nominal.",
                advisoryMessageBn = "ব্যাটারির তাপমাত্রা স্বাভাবিক আছে।"
            )
        }
    }

    fun recordChargingEvent(context: Context, metrics: DeviceMetrics) {
        if (!metrics.isCharging) return
        runCatching {
            val prefs = context.getSharedPreferences(PREF_POWER, Context.MODE_PRIVATE)
            val arr = JSONArray(prefs.getString(KEY_CHARGE_HIST, "[]") ?: "[]")
            val lastTs = if (arr.length() > 0) arr.optJSONObject(0)?.optLong("ts") ?: 0L else 0L
            // Log at most once every 10 minutes for clean history ring
            if (System.currentTimeMillis() - lastTs < 10 * 60_000L) return

            val next = JSONArray()
            next.put(
                JSONObject()
                    .put("ts", System.currentTimeMillis())
                    .put("pct", metrics.batteryPct)
                    .put("plug", metrics.batteryPlugType)
                    .put("temp", metrics.batteryTempC.toDouble())
            )
            for (i in 0 until arr.length().coerceAtMost(29)) {
                next.put(arr.get(i))
            }
            prefs.edit().putString(KEY_CHARGE_HIST, next.toString()).apply()
        }
    }

    fun readChargingHistory(context: Context): List<ChargingHistoryEntry> {
        val raw = context.getSharedPreferences(PREF_POWER, Context.MODE_PRIVATE).getString(KEY_CHARGE_HIST, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ChargingHistoryEntry(
                    timestampMs = o.optLong("ts"),
                    batteryPct = o.optInt("pct"),
                    plugType = o.optString("plug", "USB"),
                    tempC = o.optDouble("temp", 30.0).toFloat()
                )
            }
        }.getOrDefault(emptyList())
    }

    fun readSelfStandbyBucketLabel(context: Context): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return "Legacy Power Management"
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return "Unavailable"
        return when (usm.appStandbyBucket) {
            UsageStatsManager.STANDBY_BUCKET_ACTIVE -> "Active"
            UsageStatsManager.STANDBY_BUCKET_WORKING_SET -> "Working Set"
            UsageStatsManager.STANDBY_BUCKET_FREQUENT -> "Frequent"
            UsageStatsManager.STANDBY_BUCKET_RARE -> "Rare"
            45 -> "Restricted"
            else -> "Exempt / Privileged"
        }
    }
}
