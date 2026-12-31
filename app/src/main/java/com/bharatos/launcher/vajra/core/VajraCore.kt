package com.bharatos.launcher.vajra.core

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import kotlin.math.max
import kotlin.math.min

/**
 * VAJRA AI Core (BharatOS Vajra Intelligence)
 *
 * Pure, independently testable hardware-tier analyzer, thermal/battery policy engine,
 * context window compressor, and token/latency benchmark calculator.
 * Targets 4GB (minimum), 6-8GB (recommended), and 12-16GB+ (flagship) ARM64 smartphones.
 */
enum class VajraRamTier(
    val id: String,
    val badgeName: String,
    val titleEn: String,
    val titleBn: String,
    val titleHi: String,
    val minRamMb: Int,
    val recommendedModelId: String,
    val maxContextTokens: Int,
    val threadCountHint: Int,
    val sequentialModelLoading: Boolean,
    val maxConcurrentModules: Int
) {
    ULTRA_LOW_MEM(
        id = "ultra_low",
        badgeName = "Emergency",
        titleEn = "Ultra-Compact (<4GB RAM)",
        titleBn = "আল্ট্রা-কম্প্যাক্ট (<৪ GB)",
        titleHi = "अल्ट्रा-कॉम्पैक्ट (<4GB)",
        minRamMb = 0,
        recommendedModelId = "vajra-nlu-deterministic",
        maxContextTokens = 1024,
        threadCountHint = 2,
        sequentialModelLoading = true,
        maxConcurrentModules = 1
    ),
    NANO_4GB(
        id = "nano_4gb",
        badgeName = "Nano",
        titleEn = "4GB RAM • Nano (Small Quantized LLM, Limited Context)",
        titleBn = "৪ GB RAM • Nano (ছোট quantized LLM, সীমিত context)",
        titleHi = "4GB RAM • Nano (छोटा quantized LLM, सीमित context)",
        minRamMb = 3500,
        recommendedModelId = "qwen2.5-1.5b-q4_k_m",
        maxContextTokens = 2048,
        threadCountHint = 4,
        sequentialModelLoading = true,
        maxConcurrentModules = 1
    ),
    LITE_6GB(
        id = "lite_6gb",
        badgeName = "Lite",
        titleEn = "6GB RAM • Lite (Conversational LLM + Voice + Memory)",
        titleBn = "৬ GB RAM • Lite (উন্নত কথোপকথন, সাধারণ Voice ও Memory)",
        titleHi = "6GB RAM • Lite (उन्नत बातचीत, Voice और Memory)",
        minRamMb = 5200,
        recommendedModelId = "qwen2.5-1.5b-q4_k_m",
        maxContextTokens = 3072,
        threadCountHint = 5,
        sequentialModelLoading = true,
        maxConcurrentModules = 2
    ),
    STANDARD_8GB(
        id = "standard_8gb",
        badgeName = "Standard",
        titleEn = "8GB RAM • Standard (Expanded Context + Extra AI)",
        titleBn = "৮ GB RAM • Standard (বেশি context এবং অতিরিক্ত AI ফিচার)",
        titleHi = "8GB RAM • Standard (अधिक context और अतिरिक्त AI फ़ीचर)",
        minRamMb = 7200,
        recommendedModelId = "llama3.2-3b-q4_k_m",
        maxContextTokens = 4096,
        threadCountHint = 6,
        sequentialModelLoading = false,
        maxConcurrentModules = 2
    ),
    ADVANCED_12GB(
        id = "advanced_12gb",
        badgeName = "Advanced",
        titleEn = "12GB RAM • Advanced (Deep Reasoning + Vision OCR)",
        titleBn = "১২ GB RAM • Advanced (উন্নত reasoning ও নির্বাচিত vision model)",
        titleHi = "12GB RAM • Advanced (उन्नत reasoning और चयनित vision model)",
        minRamMb = 10500,
        recommendedModelId = "qwen2.5-3b-q8_0",
        maxContextTokens = 6144,
        threadCountHint = 7,
        sequentialModelLoading = false,
        maxConcurrentModules = 3
    ),
    PRO_16GB_PLUS(
        id = "pro_16gb_plus",
        badgeName = "Pro",
        titleEn = "16GB+ RAM • Pro (Multi-Module & Multimodal)",
        titleBn = "১৬ GB+ RAM • Pro (একাধিক AI মডিউল ও উন্নত multimodal কাজ)",
        titleHi = "16GB+ RAM • Pro (मल्टी-मॉड्यूल और उन्नत multimodal कार्य)",
        minRamMb = 14000,
        recommendedModelId = "llama3.1-8b-q4_k_m",
        maxContextTokens = 8192,
        threadCountHint = 8,
        sequentialModelLoading = false,
        maxConcurrentModules = 4
    );

    companion object {
        fun forRamMb(totalRamMb: Int): VajraRamTier = when {
            totalRamMb >= PRO_16GB_PLUS.minRamMb -> PRO_16GB_PLUS
            totalRamMb >= ADVANCED_12GB.minRamMb -> ADVANCED_12GB
            totalRamMb >= STANDARD_8GB.minRamMb -> STANDARD_8GB
            totalRamMb >= LITE_6GB.minRamMb -> LITE_6GB
            totalRamMb >= NANO_4GB.minRamMb -> NANO_4GB
            else -> ULTRA_LOW_MEM
        }
    }
}

enum class VajraThermalAction {
    NORMAL,
    THROTTLE_THREADS,
    DEFER_HEAVY_LLM
}

data class VajraHardwareProfile(
    val deviceModel: String,
    val manufacturer: String,
    val totalRamMb: Int,
    val availableRamMb: Int,
    val freeStorageMb: Long,
    val abiPrimary: String,
    val isArm64: Boolean,
    val cpuCores: Int,
    val batteryPct: Int,
    val isCharging: Boolean,
    val thermalSeverity: Int, // 0=none, 1=light, 2=moderate, 3=severe, 4=critical/shutdown
    val isBatterySaverOn: Boolean,
    val sdkInt: Int
) {
    val tier: VajraRamTier get() = VajraRamTier.forRamMb(totalRamMb)

    val thermalLabelEn: String
        get() = when (thermalSeverity) {
            0 -> "Nominal"
            1 -> "Warm"
            2 -> "Moderate Throttle"
            3 -> "Severe Thermal"
            else -> "Critical"
        }

    val thermalLabelBn: String
        get() = when (thermalSeverity) {
            0 -> "স্বাভাবিক"
            1 -> "হালকা গরম"
            2 -> "মাঝারি থ্রটল"
            3 -> "অতিরিক্ত গরম"
            else -> "সর্বোচ্চ সতর্কতা"
        }
}

data class VajraRuntimeBudget(
    val tier: VajraRamTier,
    val activeThreads: Int,
    val maxContextTokens: Int,
    val maxKvCacheMb: Int,
    val thermalAction: VajraThermalAction,
    val heavyInferenceAllowed: Boolean,
    val policyReason: String
)

data class VajraTurnText(
    val role: String,
    val text: String,
    val pinned: Boolean = false
)

data class VajraBenchmarkResult(
    val engineId: String,
    val quantizedBits: Int,
    val prefillTokensPerSec: Float,
    val decodeTokensPerSec: Float,
    val firstTokenLatencyMs: Long,
    val heapDeltaKb: Long,
    val benchmarkTimestampMs: Long
)

object VajraThermalAndBatteryPolicy {

    /**
     * Pure deterministic runtime policy evaluating thermal state, battery reserve,
     * power saver, and free RAM so VAJRA AI never freezes the UI or overheats the device.
     */
    fun computeBudget(profile: VajraHardwareProfile): VajraRuntimeBudget {
        val tier = profile.tier
        val cpuBoundedThreads = min(tier.threadCountHint, max(1, profile.cpuCores - 1))

        if (profile.thermalSeverity >= 3) {
            return VajraRuntimeBudget(
                tier = tier,
                activeThreads = 1,
                maxContextTokens = 1024,
                maxKvCacheMb = 64,
                thermalAction = VajraThermalAction.DEFER_HEAVY_LLM,
                heavyInferenceAllowed = false,
                policyReason = "Thermal severity ${profile.thermalSeverity} — heavy neural weights paused; fast rule NLU active"
            )
        }

        if (profile.batteryPct in 1..14 && !profile.isCharging) {
            return VajraRuntimeBudget(
                tier = tier,
                activeThreads = 2,
                maxContextTokens = 1024,
                maxKvCacheMb = 96,
                thermalAction = VajraThermalAction.DEFER_HEAVY_LLM,
                heavyInferenceAllowed = false,
                policyReason = "Battery ${profile.batteryPct}% (unplugged) — power-saving deterministic mode active"
            )
        }

        if (profile.thermalSeverity == 2 || profile.isBatterySaverOn || profile.availableRamMb < 650) {
            val cappedThreads = max(2, cpuBoundedThreads / 2)
            return VajraRuntimeBudget(
                tier = tier,
                activeThreads = cappedThreads,
                maxContextTokens = min(2048, tier.maxContextTokens),
                maxKvCacheMb = 256,
                thermalAction = VajraThermalAction.THROTTLE_THREADS,
                heavyInferenceAllowed = profile.availableRamMb >= 500,
                policyReason = "Adaptive throttle active (free RAM ${profile.availableRamMb}MB, saver=${profile.isBatterySaverOn})"
            )
        }

        val kvCacheMb = when (tier) {
            VajraRamTier.PRO_16GB_PLUS -> 2048
            VajraRamTier.ADVANCED_12GB -> 1536
            VajraRamTier.STANDARD_8GB -> 768
            VajraRamTier.LITE_6GB -> 512
            VajraRamTier.NANO_4GB -> 384
            VajraRamTier.ULTRA_LOW_MEM -> 128
        }

        return VajraRuntimeBudget(
            tier = tier,
            activeThreads = cpuBoundedThreads,
            maxContextTokens = tier.maxContextTokens,
            maxKvCacheMb = kvCacheMb,
            thermalAction = VajraThermalAction.NORMAL,
            heavyInferenceAllowed = profile.isArm64 && profile.totalRamMb >= 3500,
            policyReason = "${tier.badgeName} (${cpuBoundedThreads} threads, ${tier.maxContextTokens} ctx)"
        )
    }

    /**
     * ComponentCallbacks2 trim-memory advisor: unloads heavy cached neural slots whenever Android signals OS memory pressure.
     */
    fun shouldUnloadNeuralModelsOnTrim(trimLevel: Int): Boolean =
        trimLevel >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
}

object VajraContextCompressor {

    /**
     * Approximate subword token estimate (handles Latin + Bengali/Devanagari scripts safely).
     */
    fun estimateTokens(text: String): Int {
        if (text.isBlank()) return 0
        val words = text.trim().split(Regex("\\s+")).size
        val charsDiv3 = (text.length + 2) / 3
        return max(words, charsDiv3)
    }

    /**
     * Compresses conversation turns to fit inside [tokenLimit] while preserving all pinned
     * memory facts and keeping the most recent exchanges intact.
     */
    fun compressTurns(turns: List<VajraTurnText>, tokenLimit: Int): List<VajraTurnText> {
        if (turns.isEmpty() || tokenLimit <= 0) return emptyList()
        val pinned = turns.filter { it.pinned }
        val unpinned = turns.filter { !it.pinned }
        var usedTokens = pinned.sumOf { estimateTokens(it.text) + 4 }
        val keptRecent = ArrayDeque<VajraTurnText>()

        for (i in unpinned.indices.reversed()) {
            val turn = unpinned[i]
            val cost = estimateTokens(turn.text) + 4
            if (usedTokens + cost <= tokenLimit || keptRecent.isEmpty()) {
                keptRecent.addFirst(turn)
                usedTokens += cost
            } else {
                break
            }
        }
        return pinned + keptRecent.toList()
    }
}

object VajraHardwareInspector {

    fun inspectDevice(context: Context): VajraHardwareProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        if (am != null) am.getMemoryInfo(mi)

        val totalRamMb = if (mi.totalMem > 0) (mi.totalMem / (1024L * 1024L)).toInt() else 4096
        val availRamMb = if (mi.availMem > 0) (mi.availMem / (1024L * 1024L)).toInt() else 1536

        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val freeStorageMb = if (stat != null) (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L) else 0L

        val abis = Build.SUPPORTED_ABIS ?: emptyArray()
        val primaryAbi = abis.firstOrNull() ?: "unknown"
        val isArm64 = abis.any { it.contains("arm64", ignoreCase = true) || it.contains("aarch64", ignoreCase = true) }

        val batIntent = runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 75
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val powerSave = pm?.isPowerSaveMode == true
        val thermalSeverity = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
            when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> 0
                PowerManager.THERMAL_STATUS_LIGHT -> 1
                PowerManager.THERMAL_STATUS_MODERATE -> 2
                PowerManager.THERMAL_STATUS_SEVERE -> 3
                else -> 4
            }
        } else 0

        return VajraHardwareProfile(
            deviceModel = Build.MODEL ?: "Android Device",
            manufacturer = Build.MANUFACTURER ?: "OEM",
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            freeStorageMb = freeStorageMb,
            abiPrimary = primaryAbi,
            isArm64 = isArm64,
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            batteryPct = batteryPct,
            isCharging = charging,
            thermalSeverity = thermalSeverity,
            isBatterySaverOn = powerSave,
            sdkInt = Build.VERSION.SDK_INT
        )
    }

    /**
     * Benchmarks the active deterministic token planner & memory allocation overhead locally on device.
     */
    fun runDeterministicLatencyBenchmark(samplePrompt: String, block: () -> String): VajraBenchmarkResult {
        val runtime = Runtime.getRuntime()
        val beforeUsed = runtime.totalMemory() - runtime.freeMemory()
        val startNs = System.nanoTime()
        val output = block()
        val elapsedNs = max(1_000_000L, System.nanoTime() - startNs)
        val afterUsed = runtime.totalMemory() - runtime.freeMemory()

        val inTokens = max(1, VajraContextCompressor.estimateTokens(samplePrompt))
        val outTokens = max(4, VajraContextCompressor.estimateTokens(output))
        val elapsedSec = elapsedNs / 1_000_000_000f

        return VajraBenchmarkResult(
            engineId = "vajra-nlu-deterministic",
            quantizedBits = 0,
            prefillTokensPerSec = (inTokens / elapsedSec).coerceIn(10f, 50000f),
            decodeTokensPerSec = (outTokens / elapsedSec).coerceIn(10f, 50000f),
            firstTokenLatencyMs = (elapsedNs / 1_000_000L).coerceAtLeast(1L),
            heapDeltaKb = ((afterUsed - beforeUsed) / 1024L).coerceAtLeast(0L),
            benchmarkTimestampMs = System.currentTimeMillis()
        )
    }
}
