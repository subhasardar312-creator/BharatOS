package com.bharatos.launcher.system

import java.util.Locale

sealed class AiCommandIntent {
    data class Currency(val converted: String) : AiCommandIntent()
    data class Math(val result: String) : AiCommandIntent()
    data object ConfirmTorch : AiCommandIntent()
    data object ConfirmBluetooth : AiCommandIntent()
    data object ConfirmLockScreen : AiCommandIntent()
    data object ConfirmDnd : AiCommandIntent()
    data object QueryBattery : AiCommandIntent()
    data object QueryMemory : AiCommandIntent()
    data object QueryDisplay : AiCommandIntent()
    data class SaveNote(val noteText: String) : AiCommandIntent()
    data class OpenSettings(val pageKey: String) : AiCommandIntent()
    data class LaunchApp(val packageName: String, val label: String) : AiCommandIntent()
    data object Unknown : AiCommandIntent()
}

/**
 * Pure, deterministic on-device AI command & safety classifier used by BharatAiAssistantApp.
 * Enforces confirmation-gating on sensitive hardware/security actions (Torch, Bluetooth, Lock, DND).
 */
object BharatAiCommandEngine {

    fun parse(raw: String, appEntries: List<Pair<String, String>> = emptyList()): AiCommandIntent {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return AiCommandIntent.Unknown
        val q = cmd.lowercase(Locale.ROOT)

        DeviceSystemHelper.evaluateCurrencyConversion(cmd)?.let {
            return AiCommandIntent.Currency(it)
        }
        DeviceSystemHelper.evaluateSimpleMath(cmd)?.let {
            return AiCommandIntent.Math(it)
        }

        // Sensitive actions ALWAYS require user confirmation before execution
        if (q.contains("torch") || q.contains("flashlight") || q.contains("টর্চ")) {
            return AiCommandIntent.ConfirmTorch
        }
        if (q.contains("bluetooth") || q.contains("ব্লুটুথ")) {
            return AiCommandIntent.ConfirmBluetooth
        }
        if (q.contains("lock") || q.contains("লক")) {
            return AiCommandIntent.ConfirmLockScreen
        }
        if (q.contains("dnd") || q.contains("silent")) {
            return AiCommandIntent.ConfirmDnd
        }

        if (q.contains("battery") || q.contains("charge") || q.contains("ব্যাটারি")) {
            return AiCommandIntent.QueryBattery
        }
        if (q.contains("ram") || q.contains("storage") || q.contains("memory") || q.contains("র‍্যাম")) {
            return AiCommandIntent.QueryMemory
        }
        if (q.contains("hz") || q.contains("refresh") || q.contains("display")) {
            return AiCommandIntent.QueryDisplay
        }
        if (q.startsWith("note ") || q.startsWith("নোট ")) {
            val txt = cmd.substringAfter(" ").trim()
            if (txt.isNotBlank()) return AiCommandIntent.SaveNote(txt)
        }

        when {
            q.contains("wifi") || q.contains("hotspot") -> return AiCommandIntent.OpenSettings("wifi")
            q.contains("privacy") -> return AiCommandIntent.OpenSettings("privacy")
            q.contains("password") || q.contains("vault") -> return AiCommandIntent.OpenSettings("passwords")
            q.contains("update") || q.contains("ota") -> return AiCommandIntent.OpenSettings("update")
            q.contains("setting") || q.contains("সেটিংস") -> return AiCommandIntent.OpenSettings("root")
        }

        val matched = appEntries.firstOrNull { (_, label) ->
            label.length >= 3 && q.contains(label.lowercase(Locale.ROOT))
        }
        if (matched != null) {
            return AiCommandIntent.LaunchApp(matched.first, matched.second)
        }

        return AiCommandIntent.Unknown
    }
}
