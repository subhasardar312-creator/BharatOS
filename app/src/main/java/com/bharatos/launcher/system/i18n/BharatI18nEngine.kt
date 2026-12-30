package com.bharatos.launcher.system.i18n

import android.content.Context
import android.view.inputmethod.InputMethodManager
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

data class RegionalLocaleProfile(
    val code: String,
    val displayName: String,
    val locale: Locale,
    val usesIndianNumbering: Boolean
)

/**
 * BHARAT OS V3.0 Internationalization & Localization Engine (Part 14).
 * Provides authentic regional Number/Currency formatting (including Indian Lakh/Crore grouping),
 * date formatting across 12+ languages, and system Keyboard/IME switcher hooks.
 */
object BharatI18nEngine {

    val REGIONAL_PROFILES = listOf(
        RegionalLocaleProfile("bn", "বাংলা (ভারত)", Locale("bn", "IN"), true),
        RegionalLocaleProfile("hi", "हिन्दी (भारत)", Locale("hi", "IN"), true),
        RegionalLocaleProfile("en", "English (India)", Locale("en", "IN"), true),
        RegionalLocaleProfile("ta", "தமிழ் (இந்தியா)", Locale("ta", "IN"), true),
        RegionalLocaleProfile("te", "తెలుగు (భారతదేశం)", Locale("te", "IN"), true),
        RegionalLocaleProfile("ml", "മലയാളം (ഇന്ത്യ)", Locale("ml", "IN"), true),
        RegionalLocaleProfile("kn", "ಕನ್ನಡ (ಭಾರತ)", Locale("kn", "IN"), true),
        RegionalLocaleProfile("mr", "मराठी (भारत)", Locale("mr", "IN"), true),
        RegionalLocaleProfile("gu", "ગુજરાતી (ભારત)", Locale("gu", "IN"), true),
        RegionalLocaleProfile("pa", "ਪੰਜਾਬੀ (ਭਾਰਤ)", Locale("pa", "IN"), true),
        RegionalLocaleProfile("ur", "اردو (بھارت)", Locale("ur", "IN"), true),
        RegionalLocaleProfile("es", "Español (Internacional)", Locale("es", "ES"), false)
    )

    fun profileForLanguage(code: String): RegionalLocaleProfile =
        REGIONAL_PROFILES.firstOrNull { it.code == code } ?: REGIONAL_PROFILES[2]

    fun formatRegionalNumber(value: Long, languageCode: String): String {
        val profile = profileForLanguage(languageCode)
        if (!profile.usesIndianNumbering) {
            return NumberFormat.getNumberInstance(profile.locale).format(value)
        }
        val sign = if (value < 0L) "-" else ""
        val digits = kotlin.math.abs(value).toString()
        if (digits.length <= 3) return "$sign$digits"
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$sign$groupedRest,$lastThree"
    }

    fun formatRegionalCurrency(amount: Double, languageCode: String): String {
        val profile = profileForLanguage(languageCode)
        if (!profile.usesIndianNumbering) {
            return NumberFormat.getCurrencyInstance(profile.locale).format(amount)
        }
        val negative = amount < 0.0
        val absVal = kotlin.math.abs(amount)
        var whole = absVal.toLong()
        var paise = kotlin.math.round((absVal - whole) * 100.0).toInt()
        if (paise >= 100) {
            whole += 1
            paise -= 100
        }
        val formattedWhole = formatRegionalNumber(whole, languageCode)
        val dec = String.format(Locale.US, "%02d", paise.coerceIn(0, 99))
        return "${if (negative) "-" else ""}₹$formattedWhole.$dec"
    }

    fun formatRegionalDate(timestampMs: Long, languageCode: String): String {
        val profile = profileForLanguage(languageCode)
        return DateFormat.getDateInstance(DateFormat.MEDIUM, profile.locale).format(Date(timestampMs))
    }

    fun openKeyboardPicker(context: Context): Boolean {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
        return runCatching {
            imm.showInputMethodPicker()
            true
        }.getOrDefault(false)
    }
}
