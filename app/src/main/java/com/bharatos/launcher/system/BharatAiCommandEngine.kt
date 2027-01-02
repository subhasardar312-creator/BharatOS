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

    private fun containsAsciiWord(text: String, word: String): Boolean =
        Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(text)

    private fun containsIndicToken(text: String, token: String): Boolean =
        Regex("(^|[\\s.,?!।\"'(\\[])${Regex.escape(token)}($|[\\s.,?!।\"')\\]রটাটিগুলোেোয়য়])")
            .containsMatchIn(text)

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

        val explicitOnlineAi = listOf("gemini", "chatgpt", "openai", "google search", "wikipedia", "গুগল", "চ্যাটজিপিটি", "জেমিনি")
            .any { q.contains(it) }
        if (explicitOnlineAi) return AiCommandIntent.Unknown

        // Sensitive actions ALWAYS require user confirmation before execution
        if (containsAsciiWord(q, "torch") || containsAsciiWord(q, "flashlight") || containsIndicToken(q, "টর্চ")) {
            return AiCommandIntent.ConfirmTorch
        }
        if (containsAsciiWord(q, "bluetooth") || containsIndicToken(q, "ব্লুটুথ")) {
            return AiCommandIntent.ConfirmBluetooth
        }
        if (containsAsciiWord(q, "lock") || containsIndicToken(q, "লক")) {
            return AiCommandIntent.ConfirmLockScreen
        }
        if (containsAsciiWord(q, "dnd") || containsAsciiWord(q, "silent")) {
            return AiCommandIntent.ConfirmDnd
        }

        if (containsAsciiWord(q, "battery") || containsAsciiWord(q, "charge") || containsIndicToken(q, "ব্যাটারি")) {
            return AiCommandIntent.QueryBattery
        }
        if (containsAsciiWord(q, "ram") || containsAsciiWord(q, "storage") || containsAsciiWord(q, "memory") || containsIndicToken(q, "র‍্যাম")) {
            return AiCommandIntent.QueryMemory
        }
        if (containsAsciiWord(q, "hz") || containsAsciiWord(q, "refresh") || containsAsciiWord(q, "display")) {
            return AiCommandIntent.QueryDisplay
        }
        if (q.startsWith("note ") || q.startsWith("নোট ")) {
            val txt = cmd.substringAfter(" ").trim()
            if (txt.isNotBlank()) return AiCommandIntent.SaveNote(txt)
        }

        when {
            containsAsciiWord(q, "wifi") || containsAsciiWord(q, "hotspot") -> return AiCommandIntent.OpenSettings("wifi")
            containsAsciiWord(q, "privacy") -> return AiCommandIntent.OpenSettings("privacy")
            containsAsciiWord(q, "password") || containsAsciiWord(q, "vault") -> return AiCommandIntent.OpenSettings("passwords")
            containsAsciiWord(q, "update") || containsAsciiWord(q, "ota") -> return AiCommandIntent.OpenSettings("update")
            containsAsciiWord(q, "setting") || containsAsciiWord(q, "settings") || containsIndicToken(q, "সেটিংস") ->
                return AiCommandIntent.OpenSettings("root")
        }

        val matched = appEntries.firstOrNull { (_, label) ->
            val lbl = label.trim().lowercase(Locale.ROOT)
            lbl.length >= 3 && Regex("(^|[\\s.,?!।])${Regex.escape(lbl)}($|[\\s.,?!।])").containsMatchIn(q)
        }
        if (matched != null) {
            return AiCommandIntent.LaunchApp(matched.first, matched.second)
        }

        return AiCommandIntent.Unknown
    }
}
