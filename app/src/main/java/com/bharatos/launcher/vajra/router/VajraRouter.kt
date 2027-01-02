package com.bharatos.launcher.vajra.router

import com.bharatos.launcher.system.AiCommandIntent
import com.bharatos.launcher.system.BharatAiCommandEngine
import com.bharatos.launcher.vajra.security.VajraPrivacyPosture

/**
 * VAJRA Hybrid AI Router (Module 03)
 *
 * Classifies every incoming request strictly into one of five classes:
 * A. LOCAL_ONLY — Default fast local inference/tools
 * B. OPTIONAL_CLOUD — Complex open-ended reasoning eligible for private cloud IF consent granted & online
 * C. SENSITIVE_ACTION — Telephony, SMS, Torch, DND, Lock, Alarms, Brightness (requires confirmation)
 * D. SYSTEM_ACTION — Authorized non-destructive local system tool / app launch / settings navigation
 * E. UNSUPPORTED — Actions impossible without AOSP system privilege or out-of-scope hardware
 *
 * Default policy:
 * - Always prefer local execution first
 * - Never silently send private data externally
 * - Fall back cleanly to local mode whenever offline or cloud consent is disabled
 */
enum class VajraRouteClass(val badgeEn: String, val badgeBn: String) {
    LOCAL_ONLY("Local Engine", "লোকাল ইঞ্জিন"),
    OPTIONAL_CLOUD("Optional Private Cloud", "ঐচ্ছিক ক্লাউড"),
    SENSITIVE_ACTION("Sensitive (Confirm Required)", "সংবেদনশীল (অনুমতি প্রয়োজন)"),
    SYSTEM_ACTION("System Tool", "সিস্টেম অ্যাকশন"),
    UNSUPPORTED("Unsupported / ROM-Only", "অসমর্থিত / ROM-প্রয়োজনীয়")
}

data class VajraRoutingDecision(
    val routeClass: VajraRouteClass,
    val shouldUseCloud: Boolean,
    val askCloudConsentBeforeSending: Boolean,
    val explanationEn: String,
    val explanationBn: String
)

object VajraHybridRouter {

    private val UNSUPPORTED_KEYWORDS = listOf(
        "flash rom", "unlock bootloader", "bypass otp", "hack password", "silent call without user", "force wipe other app"
    )

    private val CLOUD_COMPLEX_HINTS = listOf(
        "explain in detail", "deep analysis", "write essay", "summarize article", "translate paragraph",
        "code review", "complex math proof", "বিস্তারিত ব্যাখ্যা", "গভীর বিশ্লেষণ", "विस्तार से समझाओ"
    )

    fun classifyAndRoute(
        rawQuery: String,
        posture: VajraPrivacyPosture,
        isNetworkAvailable: Boolean,
        isCloudConfigured: Boolean,
        appEntries: List<Pair<String, String>> = emptyList()
    ): VajraRoutingDecision {
        val q = rawQuery.trim()
        val low = q.lowercase()

        // E. Explicit unsupported / privileged / forbidden operations
        if (q.isBlank() || UNSUPPORTED_KEYWORDS.any { low.contains(it) }) {
            return VajraRoutingDecision(
                routeClass = VajraRouteClass.UNSUPPORTED,
                shouldUseCloud = false,
                askCloudConsentBeforeSending = false,
                explanationEn = "Request is outside safe Android Sandbox permissions or unsupported on this device.",
                explanationBn = "এই অনুরোধটি Android-এর নিরাপদ অনুমতির বাইরে বা ডিভাইসে সমর্থিত নয়।"
            )
        }

        // C. Sensitive actions (Telephony, SMS, Torch, BT radio, DND, Lock, Alarms, Timers, Brightness, Calendar)
        val isSensitiveKeyword = low.startsWith("call ") || low.startsWith("sms ") || low.startsWith("message ") ||
            low.contains("কল কর") || low.contains("মেসেজ") || low.contains("कॉल कर") || low.contains("मैसेज") ||
            low.contains("alarm") || low.contains("অ্যালার্ম") || low.contains("timer") || low.contains("টাইমার") ||
            low.contains("brightness") || low.contains("ব্রাইটনেস") || low.contains("calendar") || low.contains("ক্যালেন্ডার")
        val coreIntent = BharatAiCommandEngine.parse(q, appEntries)
        val isSensitiveCore = coreIntent is AiCommandIntent.ConfirmTorch ||
            coreIntent is AiCommandIntent.ConfirmBluetooth ||
            coreIntent is AiCommandIntent.ConfirmLockScreen ||
            coreIntent is AiCommandIntent.ConfirmDnd

        if (isSensitiveKeyword || isSensitiveCore) {
            return VajraRoutingDecision(
                routeClass = VajraRouteClass.SENSITIVE_ACTION,
                shouldUseCloud = false,
                askCloudConsentBeforeSending = false,
                explanationEn = "Sensitive device action handled locally with mandatory explicit confirmation.",
                explanationBn = "সংবেদনশীল সিস্টেম অ্যাকশন — নিশ্চিত করার পরেই লোকালভাবে চালানো হবে।"
            )
        }

        // D. Authorized local system actions (App launch, camera, settings page, volume, live device queries)
        val forceOnlineKeyword = listOf(
            "gemini", "chatgpt", "openai", "gpt", "google", "search", "wikipedia",
            "weather", "forecast", "temperature", "news", "online", "internet",
            "আবহাওয়া", "তাপমাত্রা", "বৃষ্টি", "খবর", "অনলাইন", "ইন্টারনেট", "সার্চ",
            "গুগল", "চ্যাটজিপিটি", "জেমিনি", "मौसम", "खबर", "ऑनलाइन", "इंटरनेट"
        ).any { low.contains(it) }

        val isSystemAction = !forceOnlineKeyword && (
            coreIntent is AiCommandIntent.LaunchApp ||
                coreIntent is AiCommandIntent.OpenSettings ||
                coreIntent is AiCommandIntent.QueryBattery ||
                coreIntent is AiCommandIntent.QueryMemory ||
                coreIntent is AiCommandIntent.QueryDisplay ||
                low.contains("open camera") || low == "camera" || low.contains("ক্যামেরা") ||
                low.contains("volume") || low.contains("ভলিউম")
            )
        if (isSystemAction) {
            return VajraRoutingDecision(
                routeClass = VajraRouteClass.SYSTEM_ACTION,
                shouldUseCloud = false,
                askCloudConsentBeforeSending = false,
                explanationEn = "Authorized local system action routed directly on device.",
                explanationBn = "লোকাল সিস্টেম অ্যাকশন সরাসরি ডিভাইসে সম্পাদিত হচ্ছে।"
            )
        }

        // B. Optional Online AI / Live Web Knowledge candidate
        val isSimpleGreeting = low in setOf(
            "hi", "hello", "hey", "hello vajra", "hey vajra", "namaste",
            "নমস্কার", "হ্যালো", "হাই", "কেমন আছো", "नमस्ते", "हेलो"
        )
        val isOfflineUtilityTool = !forceOnlineKeyword && (
            coreIntent is AiCommandIntent.Math ||
                coreIntent is AiCommandIntent.Currency ||
                coreIntent is AiCommandIntent.SaveNote ||
                Regex("(?:alarm|অ্যালার্ম|अलार्म)\\s*(?:at|for|জন্য|বাজে|बजे)?\\s*\\d{1,2}").containsMatchIn(low) ||
                Regex("(?:timer|টাইমার|टाइमर)\\s*(?:for|জন্য)?\\s*\\d+").containsMatchIn(low) ||
                Regex("(?:brightness|ব্রাইটনেস|ब्राइटनेस).*?\\d{1,3}").containsMatchIn(low)
            )
        val wantsOnlineKnowledge = forceOnlineKeyword ||
            CLOUD_COMPLEX_HINTS.any { low.contains(it) } ||
            (coreIntent is AiCommandIntent.Unknown && !isSimpleGreeting && !isOfflineUtilityTool) ||
            q.length > 140

        if (wantsOnlineKnowledge) {
            return when {
                !isNetworkAvailable || !isCloudConfigured -> VajraRoutingDecision(
                    routeClass = VajraRouteClass.LOCAL_ONLY,
                    shouldUseCloud = false,
                    askCloudConsentBeforeSending = false,
                    explanationEn = "Internet offline or Online AI disabled — seamlessly fell back to local on-device engine.",
                    explanationBn = "ইন্টারনেট বা অনলাইন AI বন্ধ — স্বয়ংক্রিয়ভাবে লোকাল মোডে চলছে।"
                )
                !posture.cloudOptInEnabled -> VajraRoutingDecision(
                    routeClass = VajraRouteClass.OPTIONAL_CLOUD,
                    shouldUseCloud = false,
                    askCloudConsentBeforeSending = true,
                    explanationEn = "This question can be answered online via Gemini / ChatGPT / Live Web, but Online AI Mode is currently OFF.",
                    explanationBn = "এই প্রশ্নের উত্তর ইন্টারনেট (Gemini / ChatGPT / ওয়েব) থেকে আনা যায়, তবে অনলাইন AI এখন বন্ধ আছে।"
                )
                else -> VajraRoutingDecision(
                    routeClass = VajraRouteClass.OPTIONAL_CLOUD,
                    shouldUseCloud = true,
                    askCloudConsentBeforeSending = false,
                    explanationEn = "Routing minimized query to Online AI (Gemini / ChatGPT / Live Web).",
                    explanationBn = "আপনার সম্মতিসহ অনলাইন AI (Gemini / ChatGPT / ওয়েব)-এ পাঠানো হচ্ছে।"
                )
            }
        }

        // A. Default LOCAL_ONLY (offline math, currency, notes, greetings)
        return VajraRoutingDecision(
            routeClass = VajraRouteClass.LOCAL_ONLY,
            shouldUseCloud = false,
            askCloudConsentBeforeSending = false,
            explanationEn = "Processed 100% locally on device.",
            explanationBn = "১০০% ডিভাইসের ভেতরেই প্রসেস করা হয়েছে।"
        )
    }
}
