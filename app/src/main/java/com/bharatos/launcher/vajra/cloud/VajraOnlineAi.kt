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
    private const val WIKI_USER_AGENT = "BharatOS-VajraAI/3.7 (Android; BharatOS)"
    private const val HTTP_TIMEOUT_MS = 18000

    fun buildSystemInstruction(language: VajraLanguage): String {
        val preferred = when (language) {
            VajraLanguage.BENGALI -> "Respond in natural, clear Bengali unless the user writes in another language."
            VajraLanguage.HINDI -> "Respond in natural, clear Hindi unless the user writes in another language."
            VajraLanguage.ENGLISH -> "Respond clearly in the user's language (English, Bengali, or Hindi)."
        }
        return "You are VAJRA AI, the official intelligent assistant of BharatOS (Kranti 1857 Edition). " +
            "$preferred Be accurate, concise, structured with bullet points when helpful, and transparent if real-time information is uncertain."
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
        val recent = history.takeLast(6).filter { it.text.isNotBlank() }
        var lastRole: String? = null
        recent.forEach { turn ->
            val role = if (turn.fromUser) "user" else "model"
            val text = turn.text.take(1500)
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
                .put("temperature", 0.65)
                .put("maxOutputTokens", 1200)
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
        history.takeLast(6).filter { it.text.isNotBlank() }.forEach { turn ->
            messages.put(
                JSONObject()
                    .put("role", if (turn.fromUser) "user" else "assistant")
                    .put("content", turn.text.take(1500))
            )
        }
        messages.put(JSONObject().put("role", "user").put("content", userPrompt))
        return JSONObject()
            .put("model", model.trim().ifBlank { DEFAULT_OPENAI_MODEL })
            .put("messages", messages)
            .put("temperature", 0.65)
            .put("max_tokens", 1200)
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
            .replace(Regex("\\b(what is|who is|where is|tell me about|explain|define|search for|latest news about|news about|please)\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("(কী|কি|কে ছিলেন|কে|কাকে বলে|সম্পর্কে বলো|সম্পর্কে জানাও|বিস্তারিত বলো|জানাও|বলো তো|খবর|তথ্য দাও)"), " ")
            .replace(Regex("(क्या है|कौन है|के बारे में बताओ|जानकारी दो)"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.ifBlank { rawQuery.trim() }
    }

    fun isWeatherQuery(rawQuery: String): Boolean {
        val low = rawQuery.lowercase()
        return low.contains("weather") || low.contains("forecast") || low.contains("temperature") ||
            low.contains("আবহাওয়া") || low.contains("তাপমাত্রা") || low.contains("বৃষ্টি") ||
            low.contains("मौसम") || low.contains("तापमान")
    }

    fun extractWeatherCity(rawQuery: String): String {
        val stripped = rawQuery.trim()
            .replace(Regex("[?।!,]+"), " ")
            .replace(Regex("\\b(weather|forecast|temperature|rain|today|now|in|of|at|for|how is|what is|the)\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("(আজকের|আজ|এখনকার|এখন|আবহাওয়া|তাপমাত্রা|বৃষ্টি|কেমন|এর)"), " ")
            .replace(Regex("(आज|मौसम|तापमान|कैसा है|में|का)"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return stripped.ifBlank { "Kolkata" }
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
            val place = if (country.isNotBlank()) "$cityDisplay, $country" else cityDisplay
            val body = when (lang) {
                VajraLanguage.BENGALI ->
                    "🌤️ লাইভ আবহাওয়া ($place):\n• তাপমাত্রা: ${String.format("%.1f", temp)}°C (অনুভূত: ${String.format("%.1f", feels)}°C)\n• আর্দ্রতা: ${if (humidity >= 0) "$humidity%" else "N/A"}\n• বাতাসের গতি: ${String.format("%.1f", wind)} km/h"
                VajraLanguage.HINDI ->
                    "🌤️ लाइव मौसम ($place):\n• तापमान: ${String.format("%.1f", temp)}°C (महसूस: ${String.format("%.1f", feels)}°C)\n• नमी: ${if (humidity >= 0) "$humidity%" else "N/A"}\n• हवा की गति: ${String.format("%.1f", wind)} km/h"
                VajraLanguage.ENGLISH ->
                    "🌤️ Live Weather ($place):\n• Temperature: ${String.format("%.1f", temp)}°C (Feels like ${String.format("%.1f", feels)}°C)\n• Humidity: ${if (humidity >= 0) "$humidity%" else "N/A"}\n• Wind: ${String.format("%.1f", wind)} km/h"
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

    fun parseWikipediaSearchTopTitle(rawJson: String): String? = runCatching {
        val search = JSONObject(rawJson).optJSONObject("query")?.optJSONArray("search") ?: return null
        if (search.length() == 0) return null
        search.getJSONObject(0).optString("title", "").trim().takeIf { it.isNotEmpty() }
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
                        val forecastUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,weather_code&timezone=auto"
                        val fc = httpGetBlocking(forecastUrl)
                        if (fc.first == 200) {
                            val weatherResp = parseOpenMeteoWeatherJson(place, country, fc.second, language)
                            if (weatherResp.ok) return weatherResp
                        }
                    }
                }
            }
        }

        val keywords = extractSearchKeywords(rawQuery)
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

        for (wikiCode in langChain) {
            val searchUrl = "https://$wikiCode.wikipedia.org/w/api.php?action=query&list=search&srsearch=${URLEncoder.encode(keywords, "UTF-8")}&utf8=&format=json&srlimit=2"
            val searchRes = httpGetBlocking(searchUrl)
            if (searchRes.first == 200) {
                val topTitle = parseWikipediaSearchTopTitle(searchRes.second)
                if (!topTitle.isNullOrBlank()) {
                    val encodedTitle = URLEncoder.encode(topTitle.replace(' ', '_'), "UTF-8").replace("+", "%20")
                    val sumUrl = "https://$wikiCode.wikipedia.org/api/rest_v1/page/summary/$encodedTitle"
                    val sumRes = httpGetBlocking(sumUrl)
                    if (sumRes.first == 200) {
                        val parsedWiki = parseWikipediaSummaryJson(sumRes.second)
                        if (parsedWiki != null) return parsedWiki
                    }
                }
            }
        }

        val ddgUrl = "https://api.duckduckgo.com/?q=${URLEncoder.encode(keywords, "UTF-8")}&format=json&no_html=1&skip_disambig=1"
        val ddgRes = httpGetBlocking(ddgUrl)
        if (ddgRes.first == 200) {
            val parsedDdg = parseDuckDuckGoJson(ddgRes.second)
            if (parsedDdg != null) return parsedDdg
        }

        val searchLink = OnlineSourceLink(
            title = "Google Search: $keywords",
            url = "https://www.google.com/search?q=${URLEncoder.encode(keywords, "UTF-8")}"
        )
        val noDirectHitMsg = when (language) {
            VajraLanguage.BENGALI ->
                "ইন্টারনেট সার্চে সরাসরি সংক্ষিপ্ত উত্তর পাওয়া যায়নি ('$keywords')। নিচের লিঙ্কে ট্যাপ করে গুগল সার্চ দেখতে পারেন, অথবা আরও স্মার্ট কথোপকথনের জন্য 'Cloud & Online AI' ট্যাবে আপনার বিনামূল্যের Google Gemini / ChatGPT API কী যোগ করুন।"
            VajraLanguage.HINDI ->
                "लाइव वेब पर सीधा सारांश नहीं मिला ('$keywords')। नीचे दिए गए लिंक से खोजें या 'Cloud & Online AI' टैब में Google Gemini / ChatGPT API कुंजी जोड़ें।"
            VajraLanguage.ENGLISH ->
                "No direct instant summary found on live web for '$keywords'. Tap the search link below or add a Google Gemini / ChatGPT API key in 'Cloud & Online AI' for full conversational AI."
        }
        return OnlineAiResponse(
            ok = true,
            answer = noDirectHitMsg,
            providerLabel = "Live Web Search",
            sources = listOf(searchLink),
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
