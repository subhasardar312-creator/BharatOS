package com.bharatos.launcher.vajra.cloud

import android.content.Context
import com.bharatos.launcher.system.cloud.BharatCloudClient
import com.bharatos.launcher.vajra.database.VajraDatabaseCrypto
import com.bharatos.launcher.vajra.security.VajraPrivacyPosture
import com.bharatos.launcher.vajra.security.VajraSecurityEngine
import com.bharatos.launcher.vajra.voice.VajraLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * VAJRA Online AI & Live Web Knowledge Engine (BharatOS 3.7 Kranti 1857)
 *
 * Brings real online intelligence into VAJRA AI while honoring privacy posture:
 * - Zero external requests when cloudOptInEnabled is false.
 * - API keys (Google Gemini / OpenAI ChatGPT / custom OpenAI-compatible endpoints)
 *   are stored encrypted via AndroidKeyStore AES-256-GCM (never hardcoded in source).
 * - Multi-provider routing:
 *   1. Google Gemini API (generateContent + optional Google Search Grounding URLs)
 *   2. OpenAI / ChatGPT API (v1/chat/completions or OpenAI-compatible providers)
 *   3. Zero-key Live Web Knowledge (Wikipedia Summary + DuckDuckGo Instant Answer + Open-Meteo Weather)
 *   4. BharatOS Private Cloud Server (/v1/vajra/ai/infer)
 */
enum class OnlineAiProviderMode(
    val id: String,
    val labelEn: String,
    val labelBn: String,
    val labelHi: String
) {
    AUTO(
        id = "auto",
        labelEn = "Auto (Gemini -> ChatGPT -> Live Web)",
        labelBn = "অটো (Gemini -> ChatGPT -> লাইভ ওয়েব)",
        labelHi = "ऑटो (Gemini -> ChatGPT -> लाइव वेब)"
    ),
    GEMINI(
        id = "gemini",
        labelEn = "Google Gemini (Live Search)",
        labelBn = "Google Gemini (লাইভ সার্চসহ)",
        labelHi = "Google Gemini (लाइव सर्च सहित)"
    ),
    OPENAI_CHATGPT(
        id = "openai",
        labelEn = "ChatGPT (OpenAI / Compatible)",
        labelBn = "ChatGPT (OpenAI / কাস্টম)",
        labelHi = "ChatGPT (OpenAI / कस्टम)"
    ),
    LIVE_WEB_ONLY(
        id = "live_web",
        labelEn = "Live Internet Web (No Key Needed)",
        labelBn = "লাইভ ইন্টারনেট ওয়েব (API কী ছাড়া)",
        labelHi = "लाइव इंटरनेट वेब (बिना API कुंजी)"
    ),
    PRIVATE_CLOUD(
        id = "private_cloud",
        labelEn = "BharatOS Private Server",
        labelBn = "ভারত ওএস প্রাইভেট সার্ভার",
        labelHi = "भारत ओएस प्राइवेट सर्वर"
    );

    fun titleFor(lang: VajraLanguage): String = when (lang) {
        VajraLanguage.BENGALI -> labelBn
        VajraLanguage.HINDI -> labelHi
        VajraLanguage.ENGLISH -> labelEn
    }

    companion object {
        fun fromId(raw: String?): OnlineAiProviderMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: AUTO
    }
}

data class OnlineChatTurn(
    val fromUser: Boolean,
    val text: String
)

data class OnlineSourceLink(
    val title: String,
    val url: String
)

data class OnlineAiSettings(
    val providerMode: OnlineAiProviderMode = OnlineAiProviderMode.AUTO,
    val geminiModel: String = VajraOnlineAiEngine.DEFAULT_GEMINI_MODEL,
    val geminiSearchGrounding: Boolean = true,
    val geminiKeyMasked: String = "",
    val hasGeminiKey: Boolean = false,
    val openAiBaseUrl: String = VajraOnlineAiEngine.DEFAULT_OPENAI_BASE_URL,
    val openAiModel: String = VajraOnlineAiEngine.DEFAULT_OPENAI_MODEL,
    val openAiKeyMasked: String = "",
    val hasOpenAiKey: Boolean = false
)

data class OnlineAiResponse(
    val ok: Boolean,
    val answer: String,
    val providerLabel: String,
    val sources: List<OnlineSourceLink> = emptyList(),
    val leftDevice: Boolean = true,
    val errorMessage: String = ""
)

object VajraOnlineKeyVault {
    private const val PREF_NAME = "bharatos_vajra_online_ai_prefs"
    private const val KEY_PROVIDER_MODE = "provider_mode"
    private const val KEY_GEMINI_ENC = "gemini_api_key_enc"
    private const val KEY_GEMINI_MODEL = "gemini_model"
    private const val KEY_GEMINI_GROUNDING = "gemini_search_grounding"
    private const val KEY_OPENAI_ENC = "openai_api_key_enc"
    private const val KEY_OPENAI_BASE_URL = "openai_base_url"
    private const val KEY_OPENAI_MODEL = "openai_model"

    fun maskApiKey(rawKey: String): String {
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) return ""
        if (cleaned.length <= 8) return "••••" + cleaned.takeLast(2.coerceAtMost(cleaned.length))
        return cleaned.take(4) + "••••••••" + cleaned.takeLast(4)
    }

    fun normalizeOpenAiBaseUrl(rawUrl: String): String {
        var cleaned = rawUrl.trim().trimEnd('/')
        if (cleaned.endsWith("/chat/completions")) {
            cleaned = cleaned.removeSuffix("/chat/completions").trimEnd('/')
        }
        return cleaned.ifBlank { VajraOnlineAiEngine.DEFAULT_OPENAI_BASE_URL }
    }

    fun saveGeminiApiKey(context: Context, rawKey: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_GEMINI_ENC).apply()
            return
        }
        val cipher = VajraDatabaseCrypto.encryptField(cleaned)
        prefs.edit().putString(KEY_GEMINI_ENC, cipher).apply()
    }

    fun loadGeminiApiKey(context: Context): String {
        val enc = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GEMINI_ENC, null) ?: return ""
        return VajraDatabaseCrypto.decryptField(enc)?.trim().orEmpty()
    }

    fun saveOpenAiApiKey(context: Context, rawKey: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_OPENAI_ENC).apply()
            return
        }
        val cipher = VajraDatabaseCrypto.encryptField(cleaned)
        prefs.edit().putString(KEY_OPENAI_ENC, cipher).apply()
    }

    fun loadOpenAiApiKey(context: Context): String {
        val enc = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_OPENAI_ENC, null) ?: return ""
        return VajraDatabaseCrypto.decryptField(enc)?.trim().orEmpty()
    }

    fun savePreferences(
        context: Context,
        mode: OnlineAiProviderMode,
        geminiModel: String,
        geminiSearchGrounding: Boolean,
        openAiBaseUrl: String,
        openAiModel: String
    ) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_PROVIDER_MODE, mode.id)
            .putString(KEY_GEMINI_MODEL, geminiModel.trim().ifBlank { VajraOnlineAiEngine.DEFAULT_GEMINI_MODEL })
            .putBoolean(KEY_GEMINI_GROUNDING, geminiSearchGrounding)
            .putString(KEY_OPENAI_BASE_URL, normalizeOpenAiBaseUrl(openAiBaseUrl))
            .putString(KEY_OPENAI_MODEL, openAiModel.trim().ifBlank { VajraOnlineAiEngine.DEFAULT_OPENAI_MODEL })
            .apply()
    }

    fun loadSettings(context: Context): OnlineAiSettings {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val gemKey = loadGeminiApiKey(context)
        val oaiKey = loadOpenAiApiKey(context)
        return OnlineAiSettings(
            providerMode = OnlineAiProviderMode.fromId(prefs.getString(KEY_PROVIDER_MODE, OnlineAiProviderMode.AUTO.id)),
            geminiModel = prefs.getString(KEY_GEMINI_MODEL, VajraOnlineAiEngine.DEFAULT_GEMINI_MODEL)
                ?.ifBlank { VajraOnlineAiEngine.DEFAULT_GEMINI_MODEL }
                ?: VajraOnlineAiEngine.DEFAULT_GEMINI_MODEL,
            geminiSearchGrounding = prefs.getBoolean(KEY_GEMINI_GROUNDING, true),
            geminiKeyMasked = maskApiKey(gemKey),
            hasGeminiKey = gemKey.isNotEmpty(),
            openAiBaseUrl = normalizeOpenAiBaseUrl(
                prefs.getString(KEY_OPENAI_BASE_URL, VajraOnlineAiEngine.DEFAULT_OPENAI_BASE_URL)
                    ?: VajraOnlineAiEngine.DEFAULT_OPENAI_BASE_URL
            ),
            openAiModel = prefs.getString(KEY_OPENAI_MODEL, VajraOnlineAiEngine.DEFAULT_OPENAI_MODEL)
                ?.ifBlank { VajraOnlineAiEngine.DEFAULT_OPENAI_MODEL }
                ?: VajraOnlineAiEngine.DEFAULT_OPENAI_MODEL,
            openAiKeyMasked = maskApiKey(oaiKey),
            hasOpenAiKey = oaiKey.isNotEmpty()
        )
    }

    fun hasAnyConfiguredLlm(context: Context): Boolean {
        return loadGeminiApiKey(context).isNotBlank() ||
            loadOpenAiApiKey(context).isNotBlank() ||
            BharatCloudClient.getServerUrl(context).isNotBlank()
    }
}

object VajraOnlineAiEngine {
    const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
    const val DEFAULT_OPENAI_BASE_URL = "https://api.openai.com/v1"
    const val DEFAULT_OPENAI_MODEL = "gpt-4o-mini"
    private const val WIKI_USER_AGENT = "BharatOS-VajraAI/3.8 (Android; BharatOS)"
    private const val HTTP_TIMEOUT_MS = 22000

    fun buildSystemInstruction(language: VajraLanguage): String {
        val preferred = when (language) {
            VajraLanguage.BENGALI -> "Respond in natural, rich, clear Bengali unless the user writes in another language."
            VajraLanguage.HINDI -> "Respond in natural, rich, clear Hindi unless the user writes in another language."
            VajraLanguage.ENGLISH -> "Respond clearly in the user's language (English, Bengali, or Hindi)."
        }
        return "You are VAJRA AI, the flagship intelligent assistant of BharatOS (Kranti 1857 Edition). " +
            "$preferred Give thorough, complete, detailed, and well-structured answers covering every part of what the user asked for. " +
            "Use clean headings (**bold**), bullet points, concrete examples, or full code blocks whenever helpful. " +
            "Never truncate early, never give bare one-line stubs, and never just tell the user to search a link instead of answering directly."
    }

    fun buildGeminiRequestBody(
        userPrompt: String,
        history: List<OnlineChatTurn>,
        language: VajraLanguage,
        enableSearchGrounding: Boolean
    ): JSONObject {
        val root = JSONObject()
        root.put(
            "systemInstruction",
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", buildSystemInstruction(language))))
        )

        val contents = JSONArray()
        val recent = history.takeLast(10).filter { it.text.isNotBlank() }
        var lastRole: String? = null
        recent.forEach { turn ->
            val role = if (turn.fromUser) "user" else "model"
            val text = turn.text.take(2500)
            if (role == lastRole && contents.length() > 0) {
                val prev = contents.getJSONObject(contents.length() - 1)
                prev.getJSONArray("parts").put(JSONObject().put("text", text))
            } else {
                contents.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", text)))
                )
                lastRole = role
            }
        }
        if (lastRole == "user" && contents.length() > 0) {
            val prev = contents.getJSONObject(contents.length() - 1)
            prev.getJSONArray("parts").put(JSONObject().put("text", userPrompt))
        } else {
            contents.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            )
        }
        root.put("contents", contents)
        root.put(
            "generationConfig",
            JSONObject()
                .put("temperature", 0.7)
                .put("maxOutputTokens", 4096)
        )
        if (enableSearchGrounding) {
            root.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
        }
        return root
    }

    fun parseGeminiResponseJson(rawJson: String, searchGrounded: Boolean = true): OnlineAiResponse {
        return runCatching {
            val root = JSONObject(rawJson)
            val errObj = root.optJSONObject("error")
            if (errObj != null) {
                val msg = errObj.optString("message", "Gemini API Error")
                return OnlineAiResponse(
                    ok = false,
                    answer = "",
                    providerLabel = "Google Gemini",
                    errorMessage = msg
                )
            }
            val candidates = root.optJSONArray("candidates")
            val first = if (candidates != null && candidates.length() > 0) candidates.getJSONObject(0) else null
            val parts = first?.optJSONObject("content")?.optJSONArray("parts")
            val textParts = mutableListOf<String>()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val t = parts.optJSONObject(i)?.optString("text", "")?.trim().orEmpty()
                    if (t.isNotEmpty()) textParts.add(t)
                }
            }
            val answerText = textParts.joinToString("\n\n").trim()
            if (answerText.isEmpty()) {
                val reason = first?.optString("finishReason", "EMPTY_RESPONSE") ?: "NO_CANDIDATE"
                return OnlineAiResponse(
                    ok = false,
                    answer = "",
                    providerLabel = "Google Gemini",
                    errorMessage = "Gemini returned empty response ($reason)"
                )
            }

            val sources = mutableListOf<OnlineSourceLink>()
            val seenUrls = mutableSetOf<String>()
            val chunks = first?.optJSONObject("groundingMetadata")?.optJSONArray("groundingChunks")
            if (chunks != null) {
                for (i in 0 until chunks.length()) {
                    val web = chunks.optJSONObject(i)?.optJSONObject("web") ?: continue
                    val uri = web.optString("uri", "").trim()
                    val title = web.optString("title", "Web Source").trim().ifBlank { "Web Source" }
                    if (uri.startsWith("http") && seenUrls.add(uri)) {
                        sources.add(OnlineSourceLink(title = title, url = uri))
                        if (sources.size >= 5) break
                    }
                }
            }

            val label = if (sources.isNotEmpty() || searchGrounded) {
                "Google Gemini • Live Search"
            } else {
                "Google Gemini"
            }
            OnlineAiResponse(
                ok = true,
                answer = answerText,
                providerLabel = label,
                sources = sources,
                leftDevice = true
            )
        }.getOrElse { ex ->
            OnlineAiResponse(
                ok = false,
                answer = "",
                providerLabel = "Google Gemini",
                errorMessage = ex.message ?: "Failed to parse Gemini JSON"
            )
        }
    }

    fun buildOpenAiRequestBody(
        model: String,
        userPrompt: String,
        history: List<OnlineChatTurn>,
        language: VajraLanguage
    ): JSONObject {
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", buildSystemInstruction(language)))
        history.takeLast(10).filter { it.text.isNotBlank() }.forEach { turn ->
            messages.put(
                JSONObject()
                    .put("role", if (turn.fromUser) "user" else "assistant")
                    .put("content", turn.text.take(2500))
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", userPrompt))
        return JSONObject()
            .put("model", model.trim().ifBlank { DEFAULT_OPENAI_MODEL })
            .put("messages", messages)
            .put("temperature", 0.7)
            .put("max_tokens", 4096)
    }

    fun parseOpenAiResponseJson(rawJson: String, providerLabel: String = "ChatGPT (OpenAI)"): OnlineAiResponse {
        return runCatching {
            val root = JSONObject(rawJson)
            val errObj = root.optJSONObject("error")
            if (errObj != null) {
                val msg = errObj.optString("message", "OpenAI API Error")
                return OnlineAiResponse(
                    ok = false,
                    answer = "",
                    providerLabel = providerLabel,
                    errorMessage = msg
                )
            }
            val choices = root.optJSONArray("choices")
            val first = if (choices != null && choices.length() > 0) choices.getJSONObject(0) else null
            val content = first?.optJSONObject("message")?.optString("content", "")?.trim().orEmpty()
            if (content.isEmpty()) {
                return OnlineAiResponse(
                    ok = false,
                    answer = "",
                    providerLabel = providerLabel,
                    errorMessage = "Empty completion from ChatGPT endpoint"
                )
            }
            OnlineAiResponse(
                ok = true,
                answer = content,
                providerLabel = providerLabel,
                leftDevice = true
            )
        }.getOrElse { ex ->
            OnlineAiResponse(
                ok = false,
                answer = "",
                providerLabel = providerLabel,
                errorMessage = ex.message ?: "Failed to parse ChatGPT JSON"
            )
        }
    }

    fun extractSearchKeywords(rawQuery: String): String {
        val cleaned = rawQuery.trim()
            .replace(Regex("[?।!,\"']+"), " ")
            .replace(
                Regex(
                    "\\b(what is|what are|who is|who are|where is|when was|why do|why does|how to|how does|how do|tell me everything about|tell me about|explain in detail|explain|define|meaning of|definition of|search for|latest news about|news about|please|can you|in detail)\\b",
                    RegexOption.IGNORE_CASE
                ),
                " "
            )
            .replace(
                Regex("(কীভাবে|কিভাবে|কেন হয়|কারণ কি|কাকে বলে|মানে কি|অর্থ কি|সম্পর্কে সব বলো|সম্পর্কে বিস্তারিত বলো|সম্পর্কে বলো|সম্পর্কে জানাও|সম্পর্কে|বিস্তারিত বলো|বিস্তারিত|সমস্ত তথ্য দাও|সবটা বলো|সব বলো|জানতে চাই|আলোচনা করো|বলে দাও|জানাও|বলো তো|খবর|তথ্য দাও|কী|কি|কে ছিলেন|কে|কোন)"),
                " "
            )
            .replace(Regex("(क्या है|कौन है|के बारे में विस्तार से बताओ|के बारे में बताओ|कैसे होता है|जानकारी दो|बताओ)"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.ifBlank { rawQuery.trim() }
    }

    fun isWeatherQuery(rawQuery: String): Boolean {
        val low = rawQuery.lowercase()
        return low.contains("weather") || low.contains("forecast") || low.contains("temperature") ||
            low.contains("আবহাওয়া") || low.contains("আবহাওয়া") || low.contains("তাপমাত্রা") || low.contains("বৃষ্টি") ||
            low.contains("मौसम") || low.contains("तापमान")
    }

    fun extractWeatherCity(rawQuery: String): String {
        val stripped = rawQuery.trim()
            .replace(Regex("[?।!,]+"), " ")
            .replace(Regex("\\b(weather|forecast|temperature|rain|today|tomorrow|now|in|of|at|for|how is|what is|the)\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("(আজকের|আজ|আগামীকাল|এখনকার|এখন|আবহাওয়া|আবহাওয়া|তাপমাত্রা|বৃষ্টি|কেমন|এর)"), " ")
            .replace(Regex("(आज|कल|मौसम|तापमान|कैसा है|में|का)"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return stripped.ifBlank { "Kolkata" }
    }

    private fun describeWmoCode(code: Int, lang: VajraLanguage): String = when (code) {
        0 -> when (lang) { VajraLanguage.BENGALI -> "পরিষ্কার আকাশ ☀️"; VajraLanguage.HINDI -> "साफ़ आसमान ☀️"; else -> "Clear sky ☀️" }
        1, 2 -> when (lang) { VajraLanguage.BENGALI -> "আংশিক মেঘলা ⛅"; VajraLanguage.HINDI -> "आंशिक बादल ⛅"; else -> "Partly cloudy ⛅" }
        3 -> when (lang) { VajraLanguage.BENGALI -> "মেঘলা আকাশ ☁️"; VajraLanguage.HINDI -> "बादल छाए ☁️"; else -> "Overcast ☁️" }
        in 45..48 -> when (lang) { VajraLanguage.BENGALI -> "কুয়াশাচ্ছন্ন 🌫️"; VajraLanguage.HINDI -> "कोहरा 🌫️"; else -> "Foggy 🌫️" }
        in 51..67, in 80..82 -> when (lang) { VajraLanguage.BENGALI -> "বৃষ্টির সম্ভাবনা 🌧️"; VajraLanguage.HINDI -> "बारिश 🌧️"; else -> "Rain / Showers 🌧️" }
        in 95..99 -> when (lang) { VajraLanguage.BENGALI -> "বজ্রসহ বৃষ্টি ⛈️"; VajraLanguage.HINDI -> "आंधी-तूफ़ान ⛈️"; else -> "Thunderstorm ⛈️" }
        else -> when (lang) { VajraLanguage.BENGALI -> "স্বাভাবিক আবহাওয়া"; VajraLanguage.HINDI -> "सामान्य मौसम"; else -> "Moderate" }
    }

    fun parseOpenMeteoWeatherJson(
        cityDisplay: String,
        country: String,
        forecastJson: String,
        lang: VajraLanguage
    ): OnlineAiResponse {
        return runCatching {
            val root = JSONObject(forecastJson)
            val current = root.optJSONObject("current")
                ?: return OnlineAiResponse(false, "", "Live Weather", errorMessage = "No current weather payload")
            val temp = current.optDouble("temperature_2m", Double.NaN)
            val feels = current.optDouble("apparent_temperature", temp)
            val humidity = current.optInt("relative_humidity_2m", -1)
            val wind = current.optDouble("wind_speed_10m", 0.0)
            val wmo = current.optInt("weather_code", -1)
            val sky = if (wmo >= 0) describeWmoCode(wmo, lang) else ""
            val place = if (country.isNotBlank()) "$cityDisplay, $country" else cityDisplay

            val dailySection = StringBuilder()
            val daily = root.optJSONObject("daily")
            val times = daily?.optJSONArray("time")
            val maxArr = daily?.optJSONArray("temperature_2m_max")
            val minArr = daily?.optJSONArray("temperature_2m_min")
            val popArr = daily?.optJSONArray("precipitation_probability_max")
            if (times != null && times.length() > 0) {
                dailySection.append("\n\n")
                dailySection.append(
                    when (lang) {
                        VajraLanguage.BENGALI -> "**আগামী দিনের পূর্বাভাস:**"
                        VajraLanguage.HINDI -> "**आगामी दिनों का पूर्वानुमान:**"
                        VajraLanguage.ENGLISH -> "**Multi-Day Forecast:**"
                    }
                )
                for (i in 0 until minOf(4, times.length())) {
                    val dStr = times.optString(i)
                    val hi = maxArr?.optDouble(i)?.let { String.format("%.0f°C", it) } ?: "--"
                    val lo = minArr?.optDouble(i)?.let { String.format("%.0f°C", it) } ?: "--"
                    val rain = popArr?.optInt(i, -1)?.takeIf { it >= 0 }?.let { " • Rain $it%" } ?: ""
                    dailySection.append("\n• $dStr: $lo – $hi$rain")
                }
            }

            val body = when (lang) {
                VajraLanguage.BENGALI ->
                    "🌤️ **লাইভ আবহাওয়া ($place):**" +
                        (if (sky.isNotEmpty()) "\n• আকাশের অবস্থা: $sky" else "") +
                        "\n• বর্তমান তাপমাত্রা: ${String.format("%.1f", temp)}°C (অনুভূত: ${String.format("%.1f", feels)}°C)" +
                        "\n• আর্দ্রতা: ${if (humidity >= 0) "$humidity%" else "N/A"}" +
                        "\n• বাতাসের গতি: ${String.format("%.1f", wind)} km/h" +
                        dailySection.toString()
                VajraLanguage.HINDI ->
                    "🌤️ **लाइव मौसम ($place):**" +
                        (if (sky.isNotEmpty()) "\n• स्थिति: $sky" else "") +
                        "\n• तापमान: ${String.format("%.1f", temp)}°C (महसूस: ${String.format("%.1f", feels)}°C)" +
                        "\n• नमी: ${if (humidity >= 0) "$humidity%" else "N/A"}" +
                        "\n• हवा की गति: ${String.format("%.1f", wind)} km/h" +
                        dailySection.toString()
                VajraLanguage.ENGLISH ->
                    "🌤️ **Live Weather ($place):**" +
                        (if (sky.isNotEmpty()) "\n• Condition: $sky" else "") +
                        "\n• Temperature: ${String.format("%.1f", temp)}°C (Feels like ${String.format("%.1f", feels)}°C)" +
                        "\n• Humidity: ${if (humidity >= 0) "$humidity%" else "N/A"}" +
                        "\n• Wind Speed: ${String.format("%.1f", wind)} km/h" +
                        dailySection.toString()
            }
            OnlineAiResponse(
                ok = true,
                answer = body,
                providerLabel = "Live Weather (Open-Meteo)",
                sources = listOf(OnlineSourceLink("Open-Meteo Forecast", "https://open-meteo.com/")),
                leftDevice = true
            )
        }.getOrElse {
            OnlineAiResponse(false, "", "Live Weather", errorMessage = it.message ?: "Weather parse failed")
        }
    }

    fun extractDictionaryCandidate(rawQuery: String): String? {
        val m = Regex("(?:meaning of|define|definition of|what does)\\s+([a-zA-Z]{2,32})|(?:^|\\s)([a-zA-Z]{2,32})\\s+(?:মানে কি|মানে কী|অর্থ কি|অর্থ কী|meaning)", RegexOption.IGNORE_CASE).find(rawQuery.trim())
            ?: return null
        val w = m.groupValues[1].ifBlank { m.groupValues[2] }.trim()
        return w.takeIf { it.isNotEmpty() && !it.contains(" ") }
    }

    fun parseDictionaryApiJson(rawJson: String, lang: VajraLanguage): OnlineAiResponse? = runCatching {
        val arr = JSONArray(rawJson)
        if (arr.length() == 0) return null
        val first = arr.getJSONObject(0)
        val word = first.optString("word", "").trim()
        val phonetic = first.optString("phonetic", "").trim()
        val meanings = first.optJSONArray("meanings") ?: return null
        val sb = StringBuilder()
        sb.append("**$word**")
        if (phonetic.isNotEmpty()) sb.append("  $phonetic")
        sb.append("\n")
        for (i in 0 until minOf(3, meanings.length())) {
            val m = meanings.getJSONObject(i)
            val pos = m.optString("partOfSpeech", "")
            val defs = m.optJSONArray("definitions") ?: continue
            sb.append("\n**$pos:**")
            for (j in 0 until minOf(3, defs.length())) {
                val d = defs.getJSONObject(j)
                sb.append("\n• ${d.optString("definition")}")
                val ex = d.optString("example", "").trim()
                if (ex.isNotEmpty()) sb.append("\n  _Example: \"$ex\"_")
            }
            sb.append("\n")
        }
        val text = sb.toString().trim()
        if (text.length < word.length + 5) return null
        val label = if (lang == VajraLanguage.BENGALI) "Live Dictionary" else "English Dictionary"
        OnlineAiResponse(
            ok = true,
            answer = text,
            providerLabel = label,
            sources = listOf(OnlineSourceLink("Dictionary: $word", "https://en.wiktionary.org/wiki/$word")),
            leftDevice = true
        )
    }.getOrNull()

    fun parseWikipediaSearchTopTitle(rawJson: String): String? = runCatching {
        val search = JSONObject(rawJson).optJSONObject("query")?.optJSONArray("search") ?: return null
        if (search.length() == 0) return null
        search.getJSONObject(0).optString("title", "").trim().takeIf { it.isNotEmpty() }
    }.getOrNull()

    fun parseWikipediaFullExtractJson(rawJson: String, wikiCode: String = "bn"): OnlineAiResponse? = runCatching {
        val pages = JSONObject(rawJson).optJSONObject("query")?.optJSONObject("pages") ?: return null
        val keys = pages.keys()
        if (!keys.hasNext()) return null
        val page = pages.getJSONObject(keys.next())
        val title = page.optString("title", "").trim()
        val rawExtract = page.optString("extract", "").trim()
        if (title.isEmpty() || rawExtract.length < 40) return null

        val cleanedSections = trimArticleAtCleanBoundary(rawExtract, maxChars = 3800)
        val fullUrl = page.optString("fullurl", "").trim().ifBlank {
            "https://$wikiCode.wikipedia.org/wiki/${URLEncoder.encode(title.replace(' ', '_'), "UTF-8").replace("+", "%20")}"
        }
        OnlineAiResponse(
            ok = true,
            answer = "**$title**\n\n$cleanedSections",
            providerLabel = "Live Web Knowledge (Wikipedia ${wikiCode.uppercase()})",
            sources = listOf(OnlineSourceLink("Wikipedia: $title", fullUrl)),
            leftDevice = true
        )
    }.getOrNull()

    private fun trimArticleAtCleanBoundary(raw: String, maxChars: Int): String {
        val stopMarkers = listOf("\nতথ্যসূত্র\n", "\nআরও দেখুন\n", "\nবহিঃসংযোগ\n", "\nSee also\n", "\nReferences\n", "\nExternal links\n")
        var text = raw.replace(Regex("\n{3,}"), "\n\n").trim()
        stopMarkers.forEach { marker ->
            val idx = text.indexOf(marker, ignoreCase = true)
            if (idx > 250) text = text.substring(0, idx).trim()
        }
        if (text.length <= maxChars) return text
        val slice = text.substring(0, maxChars)
        val lastBreak = maxOf(slice.lastIndexOf("\n\n"), slice.lastIndexOf("। "), slice.lastIndexOf(". "))
        return (if (lastBreak > maxChars / 2) slice.substring(0, lastBreak + 1) else slice).trim()
    }

    fun parseWikipediaSearchSnippetsJson(rawJson: String, wikiCode: String, query: String): OnlineAiResponse? = runCatching {
        val search = JSONObject(rawJson).optJSONObject("query")?.optJSONArray("search") ?: return null
        if (search.length() == 0) return null
        val sb = StringBuilder()
        val sources = mutableListOf<OnlineSourceLink>()
        for (i in 0 until minOf(3, search.length())) {
            val item = search.getJSONObject(i)
            val title = item.optString("title", "").trim()
            val snippetHtml = item.optString("snippet", "")
            val cleanSnippet = snippetHtml.replace(Regex("<[^>]+>"), "").replace("&quot;", "\"").replace("&amp;", "&").trim()
            if (title.isNotEmpty() && cleanSnippet.isNotEmpty()) {
                if (sb.isNotEmpty()) sb.append("\n\n")
                sb.append("**$title**\n$cleanSnippet...")
                sources.add(
                    OnlineSourceLink(
                        title,
                        "https://$wikiCode.wikipedia.org/wiki/${URLEncoder.encode(title.replace(' ', '_'), "UTF-8").replace("+", "%20")}"
                    )
                )
            }
        }
        if (sb.isEmpty()) return null
        OnlineAiResponse(
            ok = true,
            answer = "**$query — প্রাসঙ্গিক তথ্য:**\n\n$sb",
            providerLabel = "Live Web Knowledge (Wikipedia)",
            sources = sources,
            leftDevice = true
        )
    }.getOrNull()

    fun parseWikipediaSummaryJson(rawJson: String): OnlineAiResponse? = runCatching {
        val o = JSONObject(rawJson)
        val extract = o.optString("extract", "").trim()
        if (extract.isEmpty()) return null
        val title = o.optString("title", "Wikipedia").trim()
        val description = o.optString("description", "").trim()
        val pageUrl = o.optJSONObject("content_urls")
            ?.optJSONObject("desktop")
            ?.optString("page", "")
            ?.trim()
            .orEmpty()
        val formatted = buildString {
            append(title)
            if (description.isNotEmpty()) append(" ($description)")
            append("\n\n")
            append(extract)
        }
        OnlineAiResponse(
            ok = true,
            answer = formatted,
            providerLabel = "Live Web (Wikipedia)",
            sources = if (pageUrl.startsWith("http")) listOf(OnlineSourceLink("Wikipedia: $title", pageUrl)) else emptyList(),
            leftDevice = true
        )
    }.getOrNull()

    fun parseDuckDuckGoJson(rawJson: String): OnlineAiResponse? = runCatching {
        val o = JSONObject(rawJson)
        val abstractText = o.optString("AbstractText", "").trim()
        val answer = o.optString("Answer", "").trim()
        val definition = o.optString("Definition", "").trim()
        val heading = o.optString("Heading", "").trim()
        val abstractUrl = o.optString("AbstractURL", "").trim()

        val snippets = mutableListOf<String>()
        if (answer.isNotEmpty()) snippets.add(answer)
        if (abstractText.isNotEmpty()) snippets.add(abstractText)
        if (definition.isNotEmpty() && definition != abstractText) snippets.add(definition)

        val sources = mutableListOf<OnlineSourceLink>()
        if (abstractUrl.startsWith("http")) {
            sources.add(OnlineSourceLink(heading.ifBlank { "DuckDuckGo Instant Result" }, abstractUrl))
        }
        val related = o.optJSONArray("RelatedTopics")
        if (snippets.isEmpty() && related != null) {
            for (i in 0 until minOf(3, related.length())) {
                val item = related.optJSONObject(i) ?: continue
                val txt = item.optString("Text", "").trim()
                val firstUrl = item.optString("FirstURL", "").trim()
                if (txt.isNotEmpty()) snippets.add("• $txt")
                if (firstUrl.startsWith("http") && sources.size < 3) {
                    sources.add(OnlineSourceLink(txt.take(40).ifBlank { "Web Result" }, firstUrl))
                }
            }
        }
        val combined = snippets.joinToString("\n\n").trim()
        if (combined.isEmpty()) return null
        OnlineAiResponse(
            ok = true,
            answer = if (heading.isNotEmpty() && !combined.startsWith(heading)) "$heading\n\n$combined" else combined,
            providerLabel = "Live Web (DuckDuckGo)",
            sources = sources,
            leftDevice = true
        )
    }.getOrNull()

    suspend fun executeOnlineQuery(
        context: Context,
        rawQuery: String,
        history: List<OnlineChatTurn>,
        posture: VajraPrivacyPosture,
        language: VajraLanguage
    ): OnlineAiResponse = withContext(Dispatchers.IO) {
        if (!VajraSecurityEngine.canSendRemoteInference(posture)) {
            return@withContext OnlineAiResponse(
                ok = false,
                answer = "",
                providerLabel = "Blocked by Privacy Switch",
                leftDevice = false,
                errorMessage = if (language == VajraLanguage.BENGALI) {
                    "অনলাইন AI অনুমতি এখন বন্ধ আছে।"
                } else {
                    "Online AI consent is currently OFF."
                }
            )
        }

        val minimizedPrompt = VajraSecurityEngine.minimizePromptForCloud(
            rawQuery.trim(),
            posture.cloudDataMinimization
        )
        val settings = VajraOnlineKeyVault.loadSettings(context)
        val geminiKey = VajraOnlineKeyVault.loadGeminiApiKey(context)
        val openAiKey = VajraOnlineKeyVault.loadOpenAiApiKey(context)
        val cloudUrl = BharatCloudClient.getServerUrl(context)

        val result = when (settings.providerMode) {
            OnlineAiProviderMode.GEMINI -> {
                if (geminiKey.isBlank()) {
                    OnlineAiResponse(
                        ok = false,
                        answer = "",
                        providerLabel = "Google Gemini",
                        leftDevice = false,
                        errorMessage = missingKeyGuide(language, isGemini = true)
                    )
                } else {
                    askGeminiBlocking(geminiKey, settings.geminiModel, minimizedPrompt, history, language, settings.geminiSearchGrounding)
                }
            }

            OnlineAiProviderMode.OPENAI_CHATGPT -> {
                if (openAiKey.isBlank()) {
                    OnlineAiResponse(
                        ok = false,
                        answer = "",
                        providerLabel = "ChatGPT (OpenAI)",
                        leftDevice = false,
                        errorMessage = missingKeyGuide(language, isGemini = false)
                    )
                } else {
                    askOpenAiBlocking(settings.openAiBaseUrl, openAiKey, settings.openAiModel, minimizedPrompt, history, language)
                }
            }

            OnlineAiProviderMode.PRIVATE_CLOUD -> {
                if (cloudUrl.isBlank()) {
                    OnlineAiResponse(
                        ok = false,
                        answer = "",
                        providerLabel = "BharatOS Private Cloud",
                        leftDevice = false,
                        errorMessage = "BharatOS Cloud server URL is not configured in Cloud Settings."
                    )
                } else {
                    val res = VajraCloudClient.sendConsentGatedCloudInference(context, minimizedPrompt, posture)
                    if (res.ok) {
                        val txt = runCatching { JSONObject(res.bodyJson).optString("reply") }.getOrDefault(res.bodyJson)
                        OnlineAiResponse(true, txt, "BharatOS Private Cloud", leftDevice = true)
                    } else {
                        OnlineAiResponse(false, "", "BharatOS Private Cloud", errorMessage = res.errorNote)
                    }
                }
            }

            OnlineAiProviderMode.LIVE_WEB_ONLY -> {
                searchLiveInternetBlocking(minimizedPrompt, language)
            }

            OnlineAiProviderMode.AUTO -> {
                var lastErr = ""
                var chosen: OnlineAiResponse? = null
                if (geminiKey.isNotBlank()) {
                    val gem = askGeminiBlocking(geminiKey, settings.geminiModel, minimizedPrompt, history, language, settings.geminiSearchGrounding)
                    if (gem.ok) chosen = gem else lastErr = "Gemini: ${gem.errorMessage}"
                }
                if (chosen == null && openAiKey.isNotBlank()) {
                    val oai = askOpenAiBlocking(settings.openAiBaseUrl, openAiKey, settings.openAiModel, minimizedPrompt, history, language)
                    if (oai.ok) chosen = oai else lastErr = if (lastErr.isBlank()) "ChatGPT: ${oai.errorMessage}" else "$lastErr | ChatGPT: ${oai.errorMessage}"
                }
                if (chosen == null && cloudUrl.isNotBlank() && VajraCloudClient.getBearerToken(context).isNotBlank()) {
                    val res = VajraCloudClient.sendConsentGatedCloudInference(context, minimizedPrompt, posture)
                    if (res.ok) {
                        val txt = runCatching { JSONObject(res.bodyJson).optString("reply") }.getOrDefault(res.bodyJson)
                        chosen = OnlineAiResponse(true, txt, "BharatOS Private Cloud", leftDevice = true)
                    } else {
                        lastErr = if (lastErr.isBlank()) res.errorNote else "$lastErr | ${res.errorNote}"
                    }
                }
                if (chosen == null) {
                    val web = searchLiveInternetBlocking(minimizedPrompt, language)
                    if (web.ok && lastErr.isNotBlank()) {
                        web.copy(answer = "⚠️ $lastErr\n\n${web.answer}")
                    } else if (!web.ok && lastErr.isNotBlank()) {
                        web.copy(errorMessage = "$lastErr\n${web.errorMessage}")
                    } else {
                        web
                    }
                } else {
                    chosen
                }
            }
        }

        if (result.leftDevice) {
            VajraSecurityEngine.appendAudit(
                context = context,
                module = "VajraOnlineAI",
                summary = "${result.providerLabel}: ${minimizedPrompt.take(26)} (${if (result.ok) "OK" else "ERR"})",
                leftDevice = true
            )
        }
        result
    }

    private fun missingKeyGuide(lang: VajraLanguage, isGemini: Boolean): String {
        val target = if (isGemini) "Google Gemini" else "ChatGPT (OpenAI)"
        return when (lang) {
            VajraLanguage.BENGALI ->
                "$target API Key সেভ করা নেই। উপরের 'Cloud & Online AI' ট্যাবে গিয়ে কী দিন, অথবা 'Auto / Live Web' মোড ব্যবহার করুন (API কী ছাড়াই লাইভ ইন্টারনেট সার্চ করবে)।"
            VajraLanguage.HINDI ->
                "$target API कुंजी सेव नहीं है। 'Cloud & Online AI' टैब में कुंजी जोड़ें या 'Auto / Live Web' चुनें।"
            VajraLanguage.ENGLISH ->
                "$target API key is not saved yet. Add it in the 'Cloud & Online AI' tab, or switch to 'Auto / Live Web' for key-free internet lookup."
        }
    }

    fun askGeminiBlocking(
        apiKey: String,
        model: String,
        prompt: String,
        history: List<OnlineChatTurn>,
        language: VajraLanguage,
        enableSearchGrounding: Boolean
    ): OnlineAiResponse {
        val cleanModel = model.trim().ifBlank { DEFAULT_GEMINI_MODEL }
        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$encodedKey"

        val bodyWithGrounding = buildGeminiRequestBody(prompt, history, language, enableSearchGrounding)
        var http = httpPostJsonBlocking(endpoint, bodyWithGrounding.toString(), emptyMap())
        if ((http.first == 400 || http.first == 404) && enableSearchGrounding &&
            (http.second.contains("google_search", ignoreCase = true) || http.second.contains("grounding", ignoreCase = true))
        ) {
            val fallbackBody = buildGeminiRequestBody(prompt, history, language, enableSearchGrounding = false)
            http = httpPostJsonBlocking(endpoint, fallbackBody.toString(), emptyMap())
            val parsed = parseGeminiResponseJson(http.second, searchGrounded = false)
            return if (parsed.ok) parsed else parsed.copy(errorMessage = "HTTP ${http.first}: ${parsed.errorMessage}")
        }
        val parsed = parseGeminiResponseJson(http.second, searchGrounded = enableSearchGrounding)
        return if (parsed.ok) {
            parsed
        } else if (http.first == 0) {
            parsed
        } else {
            parsed.copy(errorMessage = "HTTP ${http.first}: ${parsed.errorMessage}")
        }
    }

    fun askOpenAiBlocking(
        baseUrl: String,
        apiKey: String,
        model: String,
        prompt: String,
        history: List<OnlineChatTurn>,
        language: VajraLanguage
    ): OnlineAiResponse {
        val cleanBase = VajraOnlineKeyVault.normalizeOpenAiBaseUrl(baseUrl)
        val endpoint = "$cleanBase/chat/completions"
        val body = buildOpenAiRequestBody(model, prompt, history, language)
        val headers = mapOf("Authorization" to "Bearer ${apiKey.trim()}")
        val http = httpPostJsonBlocking(endpoint, body.toString(), headers)
        val label = if (cleanBase.contains("openai.com", ignoreCase = true)) {
            "ChatGPT (${model.ifBlank { DEFAULT_OPENAI_MODEL }})"
        } else {
            "Online LLM (${model.ifBlank { DEFAULT_OPENAI_MODEL }})"
        }
        val parsed = parseOpenAiResponseJson(http.second, label)
        return if (parsed.ok) {
            parsed
        } else if (http.first == 0) {
            parsed
        } else {
            parsed.copy(errorMessage = "HTTP ${http.first}: ${parsed.errorMessage}")
        }
    }

    fun searchLiveInternetBlocking(rawQuery: String, language: VajraLanguage): OnlineAiResponse {
        if (isWeatherQuery(rawQuery)) {
            val city = extractWeatherCity(rawQuery)
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(city, "UTF-8")}&count=1&language=en&format=json"
            val geo = httpGetBlocking(geoUrl)
            if (geo.first == 200) {
                runCatching {
                    val results = JSONObject(geo.second).optJSONArray("results")
                    if (results != null && results.length() > 0) {
                        val first = results.getJSONObject(0)
                        val lat = first.getDouble("latitude")
                        val lon = first.getDouble("longitude")
                        val place = first.optString("name", city)
                        val country = first.optString("country", "")
                        val forecastUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,weather_code&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&forecast_days=4&timezone=auto"
                        val fc = httpGetBlocking(forecastUrl)
                        if (fc.first == 200) {
                            val weatherResp = parseOpenMeteoWeatherJson(place, country, fc.second, language)
                            if (weatherResp.ok) return weatherResp
                        }
                    }
                }
            }
        }

        // Check dictionary definitions if user asks meaning/definition of an English word
        val dictWord = extractDictionaryCandidate(rawQuery)
        if (dictWord != null) {
            val dictUrl = "https://api.dictionaryapi.dev/api/v2/entries/en/${URLEncoder.encode(dictWord, "UTF-8")}"
            val dictRes = httpGetBlocking(dictUrl)
            if (dictRes.first == 200) {
                val parsedDict = parseDictionaryApiJson(dictRes.second, language)
                if (parsedDict != null) return parsedDict
            }
        }

        val keywords = extractSearchKeywords(rawQuery)
        val keywordCandidates = buildList {
            add(keywords)
            val words = keywords.split(" ").filter { it.length >= 2 }
            if (words.size > 3) add(words.take(3).joinToString(" "))
            if (words.size > 2) add(words.takeLast(2).joinToString(" "))
        }.distinct()

        val langChain = buildList {
            when {
                rawQuery.any { it in '\u0980'..'\u09FF' } || language == VajraLanguage.BENGALI -> {
                    add("bn")
                    add("en")
                }
                rawQuery.any { it in '\u0900'..'\u097F' } || language == VajraLanguage.HINDI -> {
                    add("hi")
                    add("en")
                }
                else -> add("en")
            }
        }

        // Try MediaWiki full multi-section extract first across keyword variations
        for (kw in keywordCandidates) {
            for (wikiCode in langChain) {
                val searchUrl = "https://$wikiCode.wikipedia.org/w/api.php?action=query&list=search&srsearch=${URLEncoder.encode(kw, "UTF-8")}&utf8=&format=json&srlimit=4"
                val searchRes = httpGetBlocking(searchUrl)
                if (searchRes.first == 200) {
                    val topTitle = parseWikipediaSearchTopTitle(searchRes.second)
                    if (!topTitle.isNullOrBlank()) {
                        val extractUrl = "https://$wikiCode.wikipedia.org/w/api.php?action=query&prop=extracts|info&inprop=url&explaintext=1&exsectionformat=plain&redirects=1&titles=${URLEncoder.encode(topTitle, "UTF-8")}&format=json"
                        val extractRes = httpGetBlocking(extractUrl)
                        if (extractRes.first == 200) {
                            val fullWiki = parseWikipediaFullExtractJson(extractRes.second, wikiCode)
                            if (fullWiki != null) return fullWiki
                        }
                        // Fallback to REST summary if extracts returned empty
                        val encodedTitle = URLEncoder.encode(topTitle.replace(' ', '_'), "UTF-8").replace("+", "%20")
                        val sumUrl = "https://$wikiCode.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
                        val sumRes = httpGetBlocking(sumUrl)
                        if (sumRes.first == 200) {
                            val parsedWiki = parseWikipediaSummaryJson(sumRes.second)
                            if (parsedWiki != null) return parsedWiki
                        }
                    }
                    // Try combining rich search snippets if title extract was unavailable
                    val snippetCombo = parseWikipediaSearchSnippetsJson(searchRes.second, wikiCode, kw)
                    if (snippetCombo != null) return snippetCombo
                }
            }
        }

        // Full-text Wikipedia search fallback (`srwhat=text`)
        for (wikiCode in langChain) {
            val textSearchUrl = "https://$wikiCode.wikipedia.org/w/api.php?action=query&list=search&srwhat=text&srsearch=${URLEncoder.encode(keywords, "UTF-8")}&utf8=&format=json&srlimit=4"
            val tsRes = httpGetBlocking(textSearchUrl)
            if (tsRes.first == 200) {
                val topTitle = parseWikipediaSearchTopTitle(tsRes.second)
                if (!topTitle.isNullOrBlank()) {
                    val extractUrl = "https://$wikiCode.wikipedia.org/w/api.php?action=query&prop=extracts|info&inprop=url&explaintext=1&exsectionformat=plain&redirects=1&titles=${URLEncoder.encode(topTitle, "UTF-8")}&format=json"
                    val extractRes = httpGetBlocking(extractUrl)
                    if (extractRes.first == 200) {
                        val fullWiki = parseWikipediaFullExtractJson(extractRes.second, wikiCode)
                        if (fullWiki != null) return fullWiki
                    }
                }
                val snippetCombo = parseWikipediaSearchSnippetsJson(tsRes.second, wikiCode, keywords)
                if (snippetCombo != null) return snippetCombo
            }
        }

        val ddgUrl = "https://api.duckduckgo.com/?q=${URLEncoder.encode(keywords, "UTF-8")}&format=json&no_html=1&skip_disambig=1"
        val ddgRes = httpGetBlocking(ddgUrl)
        if (ddgRes.first == 200) {
            val parsedDdg = parseDuckDuckGoJson(ddgRes.second)
            if (parsedDdg != null) return parsedDdg
        }

        val noDirectHitMsg = when (language) {
            VajraLanguage.BENGALI ->
                "লাইভ ওয়েব বিশ্বকোষে ('$keywords')-এর সরাসরি সম্পূর্ণ নিবন্ধ পাওয়া যায়নি।\n\n" +
                    "💡 আপনি যদি গল্প, কবিতা, কোডিং, বিশ্লেষণ বা যেকোনো প্রশ্নের **সম্পূর্ণ ChatGPT/Gemini উত্তর** চান, তবে উপরের **`ONLINE ⇄`** / মডেল পিলে ট্যাপ করে **`🔑 API Keys`** থেকে আপনার ফ্রি **Google Gemini API Key** (`aistudio.google.com`) বা **ChatGPT Key** সেভ করুন—তাহলে আর কোনো বিষয়ই আটকাবে না!"
            VajraLanguage.HINDI ->
                "लाइव वेब विश्वकोश में ('$keywords') पर पूरा लेख नहीं मिला।\n\n" +
                    "💡 कोडिंग, लेखन या हर सवाल का पूरा उत्तर पाने के लिए ऊपर **`🔑 API Keys`** से अपनी मुफ्त **Google Gemini** या **ChatGPT** कुंजी जोड़ें।"
            VajraLanguage.ENGLISH ->
                "No full encyclopedia article was matched on Live Web for '$keywords'.\n\n" +
                    "💡 For creative writing, coding, reasoning, and complete conversational answers on any topic, tap the model pill at the top -> **`🔑 API Keys`** and add your free **Google Gemini** key (`aistudio.google.com`) or **ChatGPT** key."
        }
        return OnlineAiResponse(
            ok = true,
            answer = noDirectHitMsg,
            providerLabel = "Live Web Knowledge",
            sources = listOf(
                OnlineSourceLink("Google Search: $keywords", "https://www.google.com/search?q=${URLEncoder.encode(keywords, "UTF-8")}")
            ),
            leftDevice = true
        )
    }

    private fun httpPostJsonBlocking(
        urlStr: String,
        jsonBody: String,
        extraHeaders: Map<String, String>
    ): Pair<Int, String> {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = HTTP_TIMEOUT_MS
                readTimeout = HTTP_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("User-Agent", WIKI_USER_AGENT)
                extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()
            code to body
        }.getOrElse { ex ->
            0 to JSONObject().put("error", JSONObject().put("message", ex.message ?: "Network unreachable")).toString()
        }
    }

    private fun httpGetBlocking(urlStr: String): Pair<Int, String> {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", WIKI_USER_AGENT)
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }
            conn.disconnect()
            code to body
        }.getOrElse { ex ->
            0 to (ex.message ?: "Network error")
        }
    }
}
