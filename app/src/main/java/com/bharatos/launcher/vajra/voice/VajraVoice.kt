package com.bharatos.launcher.vajra.voice

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * VAJRA Voice Intelligence
 *
 * Multilingual STT / TTS voice bridge (Bengali, Hindi, English),
 * wake-word phrase detector ("Hey Vajra" / "হেই বজ্র" / "हे वज्र"),
 * and user-controlled microphone privacy switch enforcement.
 */
enum class VajraLanguage(
    val code: String,
    val localeTag: String,
    val labelNative: String,
    val locale: Locale
) {
    ENGLISH("en", "en-IN", "English", Locale("en", "IN")),
    BENGALI("bn", "bn-IN", "বাংলা", Locale("bn", "IN")),
    HINDI("hi", "hi-IN", "हिन्दी", Locale("hi", "IN"));

    companion object {
        fun fromCode(code: String): VajraLanguage = when (code.lowercase()) {
            "bn", "bn-in", "bengali" -> BENGALI
            "hi", "hi-in", "hindi" -> HINDI
            else -> ENGLISH
        }
    }
}

data class WakeWordMatch(
    val matched: Boolean,
    val matchedPhrase: String,
    val remainingCommand: String
)

data class VajraVoiceStatus(
    val micPrivacyEnabled: Boolean, // true = mic allowed by user; false = hard software kill-switch muted
    val wakeWordArmed: Boolean,
    val activeLanguage: VajraLanguage,
    val sttAvailableOnDevice: Boolean,
    val ttsInitialized: Boolean,
    val offlineTtsVoiceInstalled: Boolean
)

object WakeWordDetector {

    private val WAKE_PHRASES = listOf(
        "hey vajra",
        "ok vajra",
        "hi vajra",
        "vajra ai",
        "vajra",
        "হেই বজ্র",
        "বজ্র এআই",
        "বজ্র",
        "জয় বজ্র",
        "হে वज्र",
        "हे वज्र",
        "वज्र"
    )

    fun detectAndStrip(transcript: String): WakeWordMatch {
        val cleaned = transcript.trim()
        val low = cleaned.lowercase()
        for (phrase in WAKE_PHRASES) {
            if (low == phrase) {
                return WakeWordMatch(true, phrase, "")
            }
            if (low.startsWith("$phrase ")) {
                val remainder = cleaned.substring(phrase.length).trim().trimStart(',', ':', '।')
                return WakeWordMatch(true, phrase, remainder.trim())
            }
            if (low.startsWith("$phrase,")) {
                val remainder = cleaned.substring(phrase.length + 1).trim()
                return WakeWordMatch(true, phrase, remainder)
            }
        }
        return WakeWordMatch(false, "", cleaned)
    }
}

object VajraVoiceBridge {

    fun isSpeechRecognitionAvailable(context: Context): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    /**
     * Builds an Android SpeechRecognizer intent. Returns null if the user's Microphone Privacy
     * Switch is muted (hard software kill-switch) so mic capture never starts silently.
     */
    fun createRecognizerIntent(
        micPrivacyAllowed: Boolean,
        language: VajraLanguage,
        preferOffline: Boolean = true
    ): Intent? {
        if (!micPrivacyAllowed) return null
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
            putExtra(RecognizerIntent.EXTRA_PROMPT, when (language) {
                VajraLanguage.BENGALI -> "বজ্র AI শুনছে (${language.labelNative})..."
                VajraLanguage.HINDI -> "वज्र AI सुन रहा है (${language.labelNative})..."
                VajraLanguage.ENGLISH -> "Vajra AI Listening (${language.labelNative})..."
            })
        }
    }

    fun isOfflineVoiceAvailable(tts: TextToSpeech?, language: VajraLanguage): Boolean {
        if (tts == null) return false
        return runCatching {
            val res = tts.isLanguageAvailable(language.locale)
            res >= TextToSpeech.LANG_AVAILABLE
        }.getOrDefault(false)
    }

    fun applyTtsLanguage(tts: TextToSpeech?, language: VajraLanguage): Boolean {
        if (tts == null) return false
        return runCatching {
            val result = tts.setLanguage(language.locale)
            result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED
        }.getOrDefault(false)
    }
}
