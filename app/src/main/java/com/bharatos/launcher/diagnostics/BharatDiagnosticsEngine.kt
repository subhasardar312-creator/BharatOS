package com.bharatos.launcher.diagnostics

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.os.Debug
import com.bharatos.launcher.core.hardware.BharatHardwareManager
import com.bharatos.launcher.core.hardware.HardwareInventorySnapshot
import com.bharatos.launcher.system.DeviceMetrics
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.system.network.BharatNetworkEngine
import com.bharatos.launcher.system.network.NetworkHealthSnapshot
import com.bharatos.launcher.system.telephony.BharatTelephonyEngine
import com.bharatos.launcher.system.telephony.TelephonySnapshot
import org.json.JSONArray
import org.json.JSONObject

data class CrashReportRecord(
    val timestampMs: Long,
    val threadName: String,
    val exceptionType: String,
    val message: String,
    val stackPreview: String
)

data class ExitReasonRecord(
    val timestampMs: Long,
    val reasonLabel: String,
    val description: String,
    val importance: Int
)

data class MemoryDiagnosticSample(
    val jvmUsedMb: Float,
    val jvmMaxMb: Float,
    val nativeHeapAllocatedMb: Float,
    val leakWarning: Boolean
)

/**
 * BHARAT OS V3.0 Developer, Diagnostics & System Quality Control Engine (Parts 8 & 16).
 * - Chained Crash Reporter persisting unhandled exceptions without hiding crashes from Android
 * - Historical ANR / Crash exit reader via ApplicationExitInfo (API 30+)
 * - Real-time JVM/Native heap telemetry
 * - Exportable JSON diagnostic report
 */
object BharatDiagnosticsEngine {

    private const val PREF_CRASH = "bharatos_crash_reports"
    private const val KEY_CRASH_LIST = "crash_list_json"
    @Volatile
    private var crashHandlerInstalled = false

    fun installCrashHandler(context: Context) {
        if (crashHandlerInstalled) return
        val appCtx = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            recordCrash(appCtx, thread.name, throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
        crashHandlerInstalled = true
    }

    fun recordCrash(context: Context, threadName: String, throwable: Throwable) {
        runCatching {
            val stack = throwable.stackTrace.take(8).joinToString("\n") { "at $it" }
            val prefs = context.getSharedPreferences(PREF_CRASH, Context.MODE_PRIVATE)
            val prevArr = JSONArray(prefs.getString(KEY_CRASH_LIST, "[]") ?: "[]")
            val nextArr = JSONArray()
            nextArr.put(
                JSONObject()
                    .put("ts", System.currentTimeMillis())
                    .put("thread", threadName)
                    .put("type", throwable.javaClass.name)
                    .put("msg", throwable.message ?: "No message")
                    .put("stack", stack)
            )
            for (i in 0 until prevArr.length().coerceAtMost(14)) {
                nextArr.put(prevArr.get(i))
            }
            prefs.edit().putString(KEY_CRASH_LIST, nextArr.toString()).commit()
        }
    }

    fun readCrashReports(context: Context): List<CrashReportRecord> {
        val raw = context.getSharedPreferences(PREF_CRASH, Context.MODE_PRIVATE).getString(KEY_CRASH_LIST, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CrashReportRecord(
                    timestampMs = o.optLong("ts"),
                    threadName = o.optString("thread", "main"),
                    exceptionType = o.optString("type", "Throwable"),
                    message = o.optString("msg", ""),
                    stackPreview = o.optString("stack", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun clearCrashReports(context: Context) {
        context.getSharedPreferences(PREF_CRASH, Context.MODE_PRIVATE).edit().remove(KEY_CRASH_LIST).apply()
    }

    fun readHistoricalExitReasons(context: Context): List<ExitReasonRecord> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return emptyList()
        return runCatching {
            am.getHistoricalProcessExitReasons(context.packageName, 0, 12).map { info ->
                ExitReasonRecord(
                    timestampMs = info.timestamp,
                    reasonLabel = mapExitReason(info.reason),
                    description = info.description.orEmpty().ifBlank { "Exit status=${info.status}" },
                    importance = info.importance
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun mapExitReason(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_ANR -> "ANR (App Not Responding)"
        ApplicationExitInfo.REASON_CRASH -> "Java/Kotlin Crash"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "Native C/C++ Crash"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LMK (Low Memory Kill)"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "User Closed"
        ApplicationExitInfo.REASON_EXIT_SELF -> "Clean Exit"
        else -> "Exit #$reason"
    }

    fun readMemoryTelemetry(): MemoryDiagnosticSample {
        val rt = Runtime.getRuntime()
        val used = ((rt.totalMemory() - rt.freeMemory()) / (1024f * 1024f)).coerceAtLeast(0f)
        val max = (rt.maxMemory() / (1024f * 1024f)).coerceAtLeast(1f)
        val nativeMb = (Debug.getNativeHeapAllocatedSize() / (1024f * 1024f)).coerceAtLeast(0f)
        return MemoryDiagnosticSample(
            jvmUsedMb = used,
            jvmMaxMb = max,
            nativeHeapAllocatedMb = nativeMb,
            leakWarning = (used / max) > 0.85f
        )
    }

    fun exportDiagnosticBundleJson(
        context: Context,
        metrics: DeviceMetrics = DeviceSystemHelper.readMetrics(context),
        hw: HardwareInventorySnapshot = BharatHardwareManager.collectInventory(context),
        tel: TelephonySnapshot = BharatTelephonyEngine.readSnapshot(context),
        net: NetworkHealthSnapshot = BharatNetworkEngine.readSnapshot(context)
    ): String {
        val mem = readMemoryTelemetry()
        return JSONObject()
            .put("schema", "bharatos.diagnostics.v3")
            .put("timestampMs", System.currentTimeMillis())
            .put("device", JSONObject()
                .put("model", metrics.deviceModel)
                .put("android", metrics.androidRelease)
                .put("sdk", metrics.androidSdkInt)
                .put("abi", metrics.cpuAbi)
                .put("cores", metrics.cpuCores)
                .put("activeHz", metrics.currentRefreshHz)
                .put("maxHz", metrics.maxSupportedRefreshHz)
                .put("privilegedApp", metrics.isPrivilegedSystemApp))
            .put("boot", JSONObject()
                .put("activeSlot", hw.bootStatus.activeSlot)
                .put("verifiedBoot", hw.bootStatus.verifiedBootState)
                .put("encryption", hw.bootStatus.cryptoEncryptionState)
                .put("safeMode", hw.bootStatus.safeModeActive))
            .put("memory", JSONObject()
                .put("jvmUsedMb", mem.jvmUsedMb.toDouble())
                .put("jvmMaxMb", mem.jvmMaxMb.toDouble())
                .put("nativeMb", mem.nativeHeapAllocatedMb.toDouble()))
            .put("telephony", JSONObject()
                .put("sims", tel.activeSims.size)
                .put("esimSupported", tel.esimSupported)
                .put("dataGen", tel.dataNetworkGen)
                .put("operator", tel.operatorName))
            .put("network", JSONObject()
                .put("transport", net.activeTransport)
                .put("validated", net.isValidatedInternet)
                .put("privateDns", net.privateDnsMode))
            .put("sensorsCount", hw.sensors.size)
            .put("crashReportsCount", readCrashReports(context).size)
            .toString(2)
    }
}
