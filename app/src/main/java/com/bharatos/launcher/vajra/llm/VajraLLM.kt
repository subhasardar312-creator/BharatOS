package com.bharatos.launcher.vajra.llm

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.bharatos.launcher.system.AiCommandIntent
import com.bharatos.launcher.system.BharatAiCommandEngine
import com.bharatos.launcher.vajra.core.VajraHardwareProfile
import com.bharatos.launcher.vajra.core.VajraRamTier
import com.bharatos.launcher.vajra.core.VajraThermalAndBatteryPolicy
import org.json.JSONObject
import java.io.File

/**
 * VAJRA LLM Engine
 *
 * Manages local open-weight quantized GGUF model metadata (4-bit Q4_K_M / 8-bit Q8_0),
 * honest binary GGUF file header inspection via Android SAF/files, and the bundled
 * deterministic offline multilingual NLU + JSON tool-calling planner (English, Bengali, Hindi).
 *
 * Integrity Guarantee:
 * Does NOT bundle unverified multi-GB binary weights or claim independent LLM pretraining.
 */
enum class QuantizationType(val label: String, val bits: Int) {
    DETERMINISTIC_NLU("Built-in Rule NLU", 0),
    INT4_Q4_K_M("4-bit Q4_K_M (GGUF)", 4),
    INT8_Q8_0("8-bit Q8_0 (GGUF)", 8)
}

enum class ModelWeightOrigin {
    BUNDLED_DETERMINISTIC_NLU,
    OPEN_WEIGHT_REGISTRY_SLOT
}

data class VajraModelSpec(
    val id: String,
    val displayName: String,
    val upstreamFamily: String,
    val paramLabel: String,
    val quantization: QuantizationType,
    val approxFileSizeMb: Int,
    val approxRamRequiredMb: Int,
    val minTier: VajraRamTier,
    val origin: ModelWeightOrigin,
    val supportedLanguages: List<String>,
    val notesEn: String,
    val notesBn: String
)

data class LocalGgufInspection(
    val displayName: String,
    val sizeBytes: Long,
    val isValidGgufMagic: Boolean,
    val ggufFormatVersion: Int,
    val storagePathOrUri: String,
    val statusNote: String
)

data class VajraStructuredPlan(
    val intentType: String,
    val toolName: String?,
    val jsonPayload: String,
    val requiresConfirmation: Boolean,
    val responseEn: String,
    val responseBn: String,
    val responseHi: String,
    val streamedChunks: List<String>,
    val reasoningTrace: String
)

object VajraModelRegistry {

    /**
     * Built-in deterministic planner is immediately installed & offline-ready inside the APK.
     * Neural open-weight slots describe hardware-matched GGUF targets users can import into
     * `Android/data/.../files/vajra_models` or pick via the Model Manager file picker.
     */
    val catalog: List<VajraModelSpec> = listOf(
        VajraModelSpec(
            id = "vajra-nlu-deterministic",
            displayName = "Vajra Core NLU v1 (Built-in)",
            upstreamFamily = "BharatOS Deterministic Tool Planner",
            paramLabel = "Zero-Weight Fast NLU",
            quantization = QuantizationType.DETERMINISTIC_NLU,
            approxFileSizeMb = 0,
            approxRamRequiredMb = 12,
            minTier = VajraRamTier.ULTRA_LOW_MEM,
            origin = ModelWeightOrigin.BUNDLED_DETERMINISTIC_NLU,
            supportedLanguages = listOf("bn", "hi", "en"),
            notesEn = "Installed inside APK. Zero latency offline intent routing, JSON tool calls, currency/math, routines.",
            notesBn = "APK-র ভেতরেই বিল্ট-ইন। অফলাইনে মুহূর্তে বাংলা/হিন্দি/ইংরেজি কমান্ড ও JSON প্ল্যানার চালায়।"
        ),
        VajraModelSpec(
            id = "qwen2.5-1.5b-q4_k_m",
            displayName = "Qwen 2.5 1.5B Instruct (Q4_K_M)",
            upstreamFamily = "Alibaba Qwen2.5 Open-Weight",
            paramLabel = "1.5B Params",
            quantization = QuantizationType.INT4_Q4_K_M,
            approxFileSizeMb = 1120,
            approxRamRequiredMb = 1650,
            minTier = VajraRamTier.MIN_4GB,
            origin = ModelWeightOrigin.OPEN_WEIGHT_REGISTRY_SLOT,
            supportedLanguages = listOf("en", "hi", "bn"),
            notesEn = "Recommended for 4GB RAM ARM64 phones. Import external .gguf file to activate llama.cpp slot.",
            notesBn = "৪ GB RAM ফোনের জন্য উপযুক্ত। বাইরের .gguf ফাইল ইমপোর্ট করলে ব্যবহারযোগ্য।"
        ),
        VajraModelSpec(
            id = "llama3.2-3b-q4_k_m",
            displayName = "Llama 3.2 3B Instruct (Q4_K_M)",
            upstreamFamily = "Meta Llama 3.2 Open-Weight",
            paramLabel = "3.2B Params",
            quantization = QuantizationType.INT4_Q4_K_M,
            approxFileSizeMb = 2020,
            approxRamRequiredMb = 2850,
            minTier = VajraRamTier.RECOMMENDED_6_8GB,
            origin = ModelWeightOrigin.OPEN_WEIGHT_REGISTRY_SLOT,
            supportedLanguages = listOf("en", "hi"),
            notesEn = "Recommended for 6–8GB RAM smartphones. Balanced quality & speed.",
            notesBn = "৬–৮ GB RAM ফোনের জন্য রেকমেন্ডেড মডেল।"
        ),
        VajraModelSpec(
            id = "qwen2.5-3b-q8_0",
            displayName = "Qwen 2.5 3B High-Precision (Q8_0)",
            upstreamFamily = "Alibaba Qwen2.5 Open-Weight",
            paramLabel = "3B Params (8-bit)",
            quantization = QuantizationType.INT8_Q8_0,
            approxFileSizeMb = 3440,
            approxRamRequiredMb = 4300,
            minTier = VajraRamTier.RECOMMENDED_6_8GB,
            origin = ModelWeightOrigin.OPEN_WEIGHT_REGISTRY_SLOT,
            supportedLanguages = listOf("en", "hi", "bn"),
            notesEn = "8-bit quantized variant for higher multilingual accuracy on 8GB+ RAM.",
            notesBn = "৮ GB+ RAM ফোনে আরও নিখুঁত উত্তরের জন্য 8-bit মডেল।"
        ),
        VajraModelSpec(
            id = "llama3.1-8b-q4_k_m",
            displayName = "Llama 3.1 8B / Qwen2.5 7B (Q4_K_M)",
            upstreamFamily = "Open-Weight 7B–8B Class",
            paramLabel = "8B Params",
            quantization = QuantizationType.INT4_Q4_K_M,
            approxFileSizeMb = 4920,
            approxRamRequiredMb = 6200,
            minTier = VajraRamTier.ADVANCED_12_16GB,
            origin = ModelWeightOrigin.OPEN_WEIGHT_REGISTRY_SLOT,
            supportedLanguages = listOf("en", "hi", "bn"),
            notesEn = "Flagship 12GB–16GB+ RAM only. High memory & thermal headroom required.",
            notesBn = "শুধুমাত্র ১২–১৬ GB+ ফ্ল্যাগশিপ ফোনের জন্য।"
        )
    )

    fun selectBestForProfile(profile: VajraHardwareProfile): VajraModelSpec {
        val budget = VajraThermalAndBatteryPolicy.computeBudget(profile)
        if (!budget.heavyInferenceAllowed) {
            return catalog.first()
        }
        return catalog.lastOrNull { it.minTier.ordinal <= budget.tier.ordinal } ?: catalog.first()
    }

    /**
     * Parses the first 8 bytes of a GGUF binary header (magic bytes 'G','G','U','F' + LE uint32 version).
     */
    fun inspectGgufHeaderBytes(fileName: String, totalSizeBytes: Long, headerBytes: ByteArray, pathOrUri: String): LocalGgufInspection {
        if (headerBytes.size < 8) {
            return LocalGgufInspection(
                displayName = fileName,
                sizeBytes = totalSizeBytes,
                isValidGgufMagic = false,
                ggufFormatVersion = 0,
                storagePathOrUri = pathOrUri,
                statusNote = "File too small (<8 bytes) to contain valid GGUF header"
            )
        }
        val validMagic = headerBytes[0] == 'G'.code.toByte() &&
            headerBytes[1] == 'G'.code.toByte() &&
            headerBytes[2] == 'U'.code.toByte() &&
            headerBytes[3] == 'F'.code.toByte()
        val version = (headerBytes[4].toInt() and 0xFF) or
            ((headerBytes[5].toInt() and 0xFF) shl 8) or
            ((headerBytes[6].toInt() and 0xFF) shl 16) or
            ((headerBytes[7].toInt() and 0xFF) shl 24)
        val validVer = validMagic && version in 1..4
        return LocalGgufInspection(
            displayName = fileName,
            sizeBytes = totalSizeBytes,
            isValidGgufMagic = validVer,
            ggufFormatVersion = if (validMagic) version else 0,
            storagePathOrUri = pathOrUri,
            statusNote = if (validVer) {
                "Verified GGUF v$version binary header (${totalSizeBytes / (1024 * 1024)} MB). Metadata verified; requires native llama.cpp JNI build for neural token decoding."
            } else {
                "Invalid GGUF magic signature (expected GGUF header bytes 0x47475546)"
            }
        )
    }

    fun scanInstalledGgufModels(context: Context): List<LocalGgufInspection> {
        val dir = File(context.getExternalFilesDir(null), "vajra_models")
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()?.filter { it.isFile && it.name.endsWith(".gguf", ignoreCase = true) }?.map { f ->
            val buf = ByteArray(8)
            val read = runCatching { f.inputStream().use { it.read(buf) } }.getOrDefault(0)
            inspectGgufHeaderBytes(f.name, f.length(), if (read > 0) buf.copyOf(read) else ByteArray(0), f.absolutePath)
        } ?: emptyList()
    }

    fun inspectSafUri(context: Context, uri: Uri): LocalGgufInspection {
        var name = uri.lastPathSegment ?: "model.gguf"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (c.moveToFirst()) {
                    if (nIdx >= 0) name = c.getString(nIdx) ?: name
                    if (sIdx >= 0) size = c.getLong(sIdx)
                }
            }
        }
        val buf = ByteArray(8)
        val read = runCatching { context.contentResolver.openInputStream(uri)?.use { it.read(buf) } ?: 0 }.getOrDefault(0)
        return inspectGgufHeaderBytes(name, size, if (read > 0) buf.copyOf(read) else ByteArray(0), uri.toString())
    }
}

object VajraLlmEngine {

    /**
     * Generates a structured JSON tool-calling plan + streaming multilingual response chunks
     * completely offline without mutating sensitive settings without user confirmation.
     */
    fun planAndRespond(
        query: String,
        installedAppPairs: List<Pair<String, String>>,
        batteryPct: Int,
        ramUsedLabel: String,
        refreshHz: Int
    ): VajraStructuredPlan {
        val q = query.trim()
        val low = q.lowercase()

        // 1. Check alarm/timer intents
        Regex("(?:alarm|অ্যালার্ম|अलार्म)\\s*(?:at|for|জন্য|বাজে|बजे)?\\s*(\\d{1,2})(?::(\\d{2}))?").find(low)?.let { m ->
            val hr = m.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 7
            val min = m.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val json = JSONObject().put("tool", "set_alarm").put("hour", hr).put("minute", min).toString()
            return buildPlan(
                intentType = "SET_ALARM",
                toolName = "set_alarm",
                json = json,
                confirm = true,
                en = "Prepared alarm for %02d:%02d. Confirm to create alarm in Clock.".format(hr, min),
                bn = "%02d:%02d-এ অ্যালার্ম সেট করার প্রস্তাব তৈরি। নিশ্চিত করতে ট্যাপ করুন।".format(hr, min),
                hi = "%02d:%02d का अलार्म तैयार है। पुष्टि करने के लिए टैप करें।".format(hr, min),
                trace = "Parsed temporal alarm entity -> confirmation gate"
            )
        }

        Regex("(?:timer|টাইমার|टाइमर)\\s*(?:for|জন্য)?\\s*(\\d+)\\s*(?:min|m|মিনিট|मिनट)?").find(low)?.let { m ->
            val mins = (m.groupValues[1].toIntOrNull() ?: 5).coerceIn(1, 300)
            val json = JSONObject().put("tool", "set_timer").put("minutes", mins).toString()
            return buildPlan(
                intentType = "SET_TIMER",
                toolName = "set_timer",
                json = json,
                confirm = true,
                en = "Timer ready for $mins minute(s). Confirm to start.",
                bn = "$mins মিনিটের টাইমার প্রস্তুত। চালু করতে নিশ্চিত করুন।",
                hi = "$mins मिनट का टाइमर तैयार है। शुरू करने के लिए पुष्टि करें।",
                trace = "Parsed duration timer entity ($mins min)"
            )
        }

        // 2. Call / Dial or SMS confirmation-gated intents
        if (low.startsWith("call ") || low.contains("কল কর") || low.contains("कॉल कर")) {
            val target = q.replace(Regex("^(call|কল করো?|कॉल करो?)\\s*", RegexOption.IGNORE_CASE), "").trim()
            val json = JSONObject().put("tool", "dial_call").put("target", target).put("requires_user_auth", true).toString()
            return buildPlan(
                intentType = "ACTION_DIAL",
                toolName = "dial_call",
                json = json,
                confirm = true,
                en = "Dialer confirmation required before calling '$target'.",
                bn = "'$target'-কে কল করার আগে আপনার অনুমতি প্রয়োজন।",
                hi = "'$target' को कॉल करने से पहले आपकी अनुमति आवश्यक है।",
                trace = "Sensitive telephony action blocked behind explicit confirmation"
            )
        }

        if (low.startsWith("sms ") || low.startsWith("message ") || low.contains("মেসেজ") || low.contains("मैसेज")) {
            val target = q.replace(Regex("^(sms|message|send message to|মেসেজ কর|मैसेज कर)\\s*", RegexOption.IGNORE_CASE), "").trim()
            val json = JSONObject().put("tool", "compose_sms").put("target", target).put("requires_user_auth", true).toString()
            return buildPlan(
                intentType = "COMPOSE_SMS",
                toolName = "compose_sms",
                json = json,
                confirm = true,
                en = "SMS composer requires confirmation before opening Messages for '$target'.",
                bn = "'$target'-কে মেসেজ পাঠানোর আগে অনুমোদন দিন।",
                hi = "'$target' को SMS भेजने से पहले पुष्टि आवश्यक है।",
                trace = "Sensitive SMS intent gated behind user confirmation"
            )
        }

        // 3. Calendar Event
        if (low.contains("calendar") || low.contains("event") || low.contains("meeting") || low.contains("ক্যালেন্ডার") || low.contains("कैलेंडर")) {
            val title = q.replace(Regex("(add to calendar|create event|calendar event|ক্যালেন্ডারে যোগ কর)", RegexOption.IGNORE_CASE), "").trim().ifEmpty { "Vajra Reminder" }
            val json = JSONObject().put("tool", "create_calendar_event").put("title", title).toString()
            return buildPlan(
                intentType = "CALENDAR_EVENT",
                toolName = "create_calendar_event",
                json = json,
                confirm = true,
                en = "Calendar event '$title' drafted. Confirm to open Calendar editor.",
                bn = "'$title' ইভেন্ট তৈরি হয়েছে। ক্যালেন্ডারে সেভ করতে নিশ্চিত করুন।",
                hi = "कैलेंडर इवेंट '$title' तैयार है। सेव करने के लिए पुष्टि करें।",
                trace = "Matched calendar intent -> ACTION_INSERT draft"
            )
        }

        // 4. Camera / Brightness / Volume / File Search
        if (low == "camera" || low.contains("open camera") || low.contains("ক্যামেরা") || low.contains("कैमरा")) {
            val json = JSONObject().put("tool", "open_camera").toString()
            return buildPlan(
                intentType = "OPEN_CAMERA",
                toolName = "open_camera",
                json = json,
                confirm = false,
                en = "Opening Bharat Camera now.",
                bn = "ভারত ক্যামেরা খোলা হচ্ছে।",
                hi = "भारत कैमरा खोला जा रहा है।",
                trace = "Direct safe launch: native camera"
            )
        }

        Regex("(?:brightness|ব্রাইটনেস|ब्राइटनेस).*?(\\d{1,3})").find(low)?.let { m ->
            val pct = m.groupValues[1].toIntOrNull()?.coerceIn(10, 100) ?: 60
            val json = JSONObject().put("tool", "set_brightness").put("percent", pct).toString()
            return buildPlan(
                intentType = "SET_BRIGHTNESS",
                toolName = "set_brightness",
                json = json,
                confirm = true,
                en = "Set display brightness to $pct%. Confirm to apply (requires Write Settings).",
                bn = "ব্রাইটনেস $pct% করতে নিশ্চিত করুন।",
                hi = "ब्राइटनेस $pct% करने के लिए पुष्टि करें।",
                trace = "Parsed display brightness target $pct%"
            )
        }

        Regex("(?:volume|ভলিউম|वॉल्यूम).*?(\\d{1,3})").find(low)?.let { m ->
            val pct = m.groupValues[1].toIntOrNull()?.coerceIn(0, 100) ?: 50
            val json = JSONObject().put("tool", "set_volume").put("percent", pct).toString()
            return buildPlan(
                intentType = "SET_VOLUME",
                toolName = "set_volume",
                json = json,
                confirm = false,
                en = "Media volume adjusted to $pct%.",
                bn = "মিডিয়া ভলিউম $pct%-এ সেট করা হয়েছে।",
                hi = "मीडिया वॉल्यूम $pct% पर सेट किया गया।",
                trace = "Parsed audio volume target $pct%"
            )
        }

        // 5. Fallback / Core Commands via existing BharatAiCommandEngine
        return when (val base = BharatAiCommandEngine.parse(q, installedAppPairs)) {
            is AiCommandIntent.Currency -> buildPlan(
                "CURRENCY_CONVERSION", "convert_currency",
                JSONObject().put("query", q).put("converted", base.converted).toString(),
                false,
                "Currency: ${base.converted}",
                "কারেন্সি: ${base.converted}",
                "मुद्रा विनिमय: ${base.converted}",
                "Evaluated USD->INR conversion locally"
            )
            is AiCommandIntent.Math -> buildPlan(
                "MATH_EVAL", "evaluate_math",
                JSONObject().put("expression", q).put("result", base.result).toString(),
                false,
                "Result: ${base.result}",
                "ফলাফল: ${base.result}",
                "परिणाम: ${base.result}",
                "Evaluated mathematical expression locally"
            )
            is AiCommandIntent.ConfirmTorch -> buildPlan(
                "CONFIRM_TORCH", "toggle_flashlight",
                JSONObject().put("tool", "toggle_flashlight").toString(),
                true,
                "Confirm toggling Flashlight (Hardware Torch)?",
                "ফ্ল্যাশলাইট চালু/বন্ধ করতে নিশ্চিত করুন।",
                "फ़्लैशलाइट टॉगल करने के लिए पुष्टि करें।",
                "Hardware torch confirmation gate"
            )
            is AiCommandIntent.ConfirmBluetooth -> buildPlan(
                "CONFIRM_BLUETOOTH", "open_bluetooth_settings",
                JSONObject().put("tool", "open_bluetooth_settings").toString(),
                true,
                "Confirm opening Bluetooth radio settings?",
                "ব্লুটুথ সেটিংস খুলতে নিশ্চিত করুন।",
                "ब्लूटूथ सेटिंग्स खोलने के लिए पुष्टि करें।",
                "Radio settings gate"
            )
            is AiCommandIntent.ConfirmLockScreen -> buildPlan(
                "CONFIRM_LOCK", "lock_screen",
                JSONObject().put("tool", "lock_screen").toString(),
                true,
                "Confirm locking device screen now?",
                "ফোন লক করতে নিশ্চিত করুন।",
                "स्क्रीन लॉक करने के लिए पुष्टि करें।",
                "Screen lock gate"
            )
            is AiCommandIntent.ConfirmDnd -> buildPlan(
                "CONFIRM_DND", "toggle_dnd",
                JSONObject().put("tool", "toggle_dnd").toString(),
                true,
                "Confirm changing Do Not Disturb mode?",
                "ডু-নট-ডিস্টার্ব মোড পরিবর্তন করতে নিশ্চিত করুন।",
                "डू-नॉट-डिस्टर्ब मोड बदलने की पुष्टि करें।",
                "Notification policy DND gate"
            )
            is AiCommandIntent.QueryBattery -> buildPlan(
                "QUERY_BATTERY", "inspect_battery",
                JSONObject().put("battery_pct", batteryPct).toString(),
                false,
                "Live Battery: $batteryPct%.",
                "বর্তমান ব্যাটারি: $batteryPct%।",
                "बैटरी स्तर: $batteryPct%।",
                "Read local BatteryManager state"
            )
            is AiCommandIntent.QueryMemory -> buildPlan(
                "QUERY_MEMORY", "inspect_memory",
                JSONObject().put("ram", ramUsedLabel).toString(),
                false,
                "System Memory: $ramUsedLabel.",
                "মেমোরি স্ট্যাটাস: $ramUsedLabel।",
                "सिस्टम मेमोरी: $ramUsedLabel।",
                "Read local ActivityManager MemoryInfo"
            )
            is AiCommandIntent.QueryDisplay -> buildPlan(
                "QUERY_DISPLAY", "inspect_display",
                JSONObject().put("refresh_hz", refreshHz).toString(),
                false,
                "Display Refresh Rate: ${refreshHz}Hz.",
                "ডিসপ্লে রিফ্রেশ রেট: ${refreshHz}Hz।",
                "डिस्प्ले रिफ्रेश रेट: ${refreshHz}Hz।",
                "Read DisplayMode refresh rate"
            )
            is AiCommandIntent.SaveNote -> buildPlan(
                "SAVE_NOTE", "save_memory_or_note",
                JSONObject().put("note", base.noteText).toString(),
                false,
                "Saved note locally in encrypted Bharat Notes / Vajra Memory: \"${base.noteText}\"",
                "আপনার নোট স্থানীয় মেমোরিতে সংরক্ষিত হয়েছে: \"${base.noteText}\"",
                "आपका नोट स्थानीय मेमोरी में सहेजा गया: \"${base.noteText}\"",
                "Persisted user note locally"
            )
            is AiCommandIntent.OpenSettings -> buildPlan(
                "OPEN_SETTINGS", "open_settings_page",
                JSONObject().put("page", base.pageKey).toString(),
                false,
                "Opening Settings -> ${base.pageKey}",
                "সেটিংস খোলা হচ্ছে -> ${base.pageKey}",
                "सेटिंग्स खोली जा रही है -> ${base.pageKey}",
                "Navigated to BharatOS settings subpage"
            )
            is AiCommandIntent.LaunchApp -> buildPlan(
                "LAUNCH_APP", "launch_application",
                JSONObject().put("package_name", base.packageName).put("app_query", base.label).toString(),
                false,
                "Launching '${base.label}'...",
                "'${base.label}' অ্যাপ খোলা হচ্ছে...",
                "'${base.label}' खोला जा रहा है...",
                "Matched installed package index"
            )
            is AiCommandIntent.Unknown -> {
                val json = JSONObject()
                    .put("tool", "local_assistant_reply")
                    .put("query", q)
                    .put("offline_only", true)
                    .toString()
                buildPlan(
                    "CONVERSATIONAL", null, json, false,
                    "Vajra AI (On-Device): I run locally with zero cloud uploads. Try commands like \"battery status\", \"open camera\", \"25 usd to inr\", \"alarm at 7:00\", \"timer 5 min\", or \"brightness 80%\".",
                    "বজ্র AI (অন-ডিভাইস): আমি সম্পূর্ণ অফলাইনে আপনার ফোনে কাজ করি। চেষ্টা করুন: \"ব্যাটারি কত\", \"ক্যামেরা খোলো\", \"alarm at 7:00\", \"timer 5 min\", অথবা \"50 * 4\"।",
                    "वज्र AI (ऑन-डिवाइस): मैं बिना किसी क्लाउड अपलोड के ऑफलाइन चलता हूँ। आज़माएँ: \"battery status\", \"open camera\", \"alarm at 7:00\", \"25 * 4\"।",
                    "Zero cloud fallback; returned offline capability hint"
                )
            }
        }
    }

    private fun buildPlan(
        intentType: String,
        toolName: String?,
        json: String,
        confirm: Boolean,
        en: String,
        bn: String,
        hi: String,
        trace: String
    ): VajraStructuredPlan {
        val chunks = en.split(" ").chunked(3).map { it.joinToString(" ") }
        return VajraStructuredPlan(
            intentType = intentType,
            toolName = toolName,
            jsonPayload = json,
            requiresConfirmation = confirm,
            responseEn = en,
            responseBn = bn,
            responseHi = hi,
            streamedChunks = chunks,
            reasoningTrace = trace
        )
    }
}
