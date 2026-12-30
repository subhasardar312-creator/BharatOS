package com.bharatos.launcher.system.network

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Process
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject

data class AppDataUsageRecord(
    val uid: Int,
    val packageName: String,
    val rxBytes: Long,
    val txBytes: Long
) {
    val totalBytes: Long get() = rxBytes + txBytes
}

data class NetworkHealthSnapshot(
    val activeTransport: String,
    val isValidatedInternet: Boolean,
    val isUnmetered: Boolean,
    val isVpnActive: Boolean,
    val linkDownKbps: Int,
    val linkUpKbps: Int,
    val privateDnsMode: String,
    val usageAccessGranted: Boolean,
    val wifiMonthlyBytes: Long,
    val mobileMonthlyBytes: Long,
    val topAppsByUsage: List<AppDataUsageRecord>
)

/**
 * BHARAT OS V3.0 Advanced Network Engine (Part 4).
 * Reads real ConnectivityManager capabilities, Private DNS state, connection history log,
 * USB/BT Tethering system panels, and NetworkStatsManager device & per-UID usage.
 */
object BharatNetworkEngine {

    private const val PREF_NET_HISTORY = "bharatos_network_history"
    private const val KEY_EVENTS = "conn_events"

    fun hasUsageStatsPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Throwable) {
            false
        }
    }

    fun openUsageAccessSettings(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openTetherSettings(context: Context) {
        val candidates = listOf("android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS)
        for (act in candidates) {
            val ok = runCatching {
                context.startActivity(Intent(act).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)
            if (ok) return
        }
    }

    @Suppress("DEPRECATION")
    fun readSnapshot(context: Context): NetworkHealthSnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val net = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(net)

        val transport = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth Tethering"
            else -> "Connected"
        }
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val unmetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
        val vpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val downKbps = caps?.linkDownstreamBandwidthKbps ?: 0
        val upKbps = caps?.linkUpstreamBandwidthKbps ?: 0

        val privateDns = runCatching {
            Settings.Global.getString(context.contentResolver, "private_dns_mode")?.ifBlank { "opportunistic" } ?: "opportunistic"
        }.getOrDefault("Unavailable")

        val usagePerm = hasUsageStatsPermission(context)
        var wifiBytes = 0L
        var mobileBytes = 0L
        val perUidTotals = HashMap<Int, Pair<Long, Long>>()

        if (usagePerm) {
            val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
            val now = System.currentTimeMillis()
            val thirtyDaysAgo = now - 30L * 24L * 3600L * 1000L

            if (nsm != null) {
                runCatching {
                    val b = nsm.querySummaryForDevice(ConnectivityManager.TYPE_WIFI, "", thirtyDaysAgo, now)
                    wifiBytes = b.rxBytes + b.txBytes
                }
                runCatching {
                    val b = nsm.querySummaryForDevice(ConnectivityManager.TYPE_MOBILE, null, thirtyDaysAgo, now)
                    mobileBytes = b.rxBytes + b.txBytes
                }
                runCatching {
                    val stats = nsm.querySummary(ConnectivityManager.TYPE_WIFI, "", thirtyDaysAgo, now)
                    val bucket = NetworkStats.Bucket()
                    while (stats.hasNextBucket()) {
                        stats.getNextBucket(bucket)
                        val prev = perUidTotals[bucket.uid] ?: (0L to 0L)
                        perUidTotals[bucket.uid] = (prev.first + bucket.rxBytes) to (prev.second + bucket.txBytes)
                    }
                    stats.close()
                }
            }
        }

        val pm = context.packageManager
        val topApps = perUidTotals.entries
            .sortedByDescending { it.value.first + it.value.second }
            .take(10)
            .map { (uid, rxTx) ->
                val pkg = runCatching { pm.getPackagesForUid(uid)?.firstOrNull() }.getOrNull() ?: "uid:$uid"
                AppDataUsageRecord(uid, pkg, rxTx.first, rxTx.second)
            }

        recordConnectionEvent(context, transport, validated, vpn)

        return NetworkHealthSnapshot(
            activeTransport = transport,
            isValidatedInternet = validated,
            isUnmetered = unmetered,
            isVpnActive = vpn,
            linkDownKbps = downKbps,
            linkUpKbps = upKbps,
            privateDnsMode = privateDns,
            usageAccessGranted = usagePerm,
            wifiMonthlyBytes = wifiBytes,
            mobileMonthlyBytes = mobileBytes,
            topAppsByUsage = topApps
        )
    }

    fun recordConnectionEvent(context: Context, transport: String, validated: Boolean, vpn: Boolean) {
        runCatching {
            val prefs = context.getSharedPreferences(PREF_NET_HISTORY, Context.MODE_PRIVATE)
            val arr = JSONArray(prefs.getString(KEY_EVENTS, "[]") ?: "[]")
            val summary = "$transport • Validated=$validated • VPN=$vpn"
            val lastSummary = if (arr.length() > 0) arr.optJSONObject(0)?.optString("summary") else null
            if (lastSummary == summary) return

            val next = JSONArray()
            next.put(
                JSONObject()
                    .put("ts", System.currentTimeMillis())
                    .put("summary", summary)
            )
            for (i in 0 until arr.length().coerceAtMost(24)) {
                next.put(arr.get(i))
            }
            prefs.edit().putString(KEY_EVENTS, next.toString()).apply()
        }
    }

    fun readConnectionHistory(context: Context): List<Pair<Long, String>> {
        val raw = context.getSharedPreferences(PREF_NET_HISTORY, Context.MODE_PRIVATE).getString(KEY_EVENTS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                o.optLong("ts") to o.optString("summary")
            }
        }.getOrDefault(emptyList())
    }

    fun formatBytesReadable(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format("%.1f MB", mb)
        return String.format("%.2f GB", mb / 1024.0)
    }
}
