package com.bharatos.launcher.ui

data class BharatLanguageOption(
    val code: String,
    val nativeLabel: String,
    val englishLabel: String,
    val region: String
)

object Strings {
    val SUPPORTED_LANGUAGES = listOf(
        BharatLanguageOption("en", "English", "English", "IN"),
        BharatLanguageOption("bn", "বাংলা", "Bengali", "IN"),
        BharatLanguageOption("hi", "हिन्दी", "Hindi", "IN"),
        BharatLanguageOption("ta", "தமிழ்", "Tamil", "IN"),
        BharatLanguageOption("te", "తెలుగు", "Telugu", "IN"),
        BharatLanguageOption("ml", "മലയാളം", "Malayalam", "IN"),
        BharatLanguageOption("kn", "ಕನ್ನಡ", "Kannada", "IN"),
        BharatLanguageOption("mr", "मराठी", "Marathi", "IN"),
        BharatLanguageOption("gu", "ગુજરાતી", "Gujarati", "IN"),
        BharatLanguageOption("pa", "ਪੰਜਾਬੀ", "Punjabi", "IN"),
        BharatLanguageOption("ur", "اردو", "Urdu", "IN"),
        BharatLanguageOption("es", "Español", "Spanish", "ES")
    )

    fun languageDisplayName(code: String): String =
        SUPPORTED_LANGUAGES.firstOrNull { it.code == code }?.nativeLabel ?: "English"

    fun get(lang: String, key: String): String {
        return when (lang) {
            "bn" -> when (key) {
                "search_hint" -> "অ্যাপ, সেটিংস, অঙ্ক (24*7) বা কারেন্সি (100 usd)..."
                "all_apps" -> "অ্যাপ লাইব্রেরি"
                "home_label" -> "হোম"
                "control_center" -> "কন্ট্রোল সেন্টার"
                "edge_panel" -> "স্মার্ট সাইডবার"
                "settings_title" -> "সেটিংস"
                "nothing_mono" -> "Nothing মনোক্রোম আইকন"
                "set_default_home" -> "ডিফল্ট সিস্টেম হোম সেট করুন"
                "torch" -> "টর্চ"
                "internet" -> "ইন্টারনেট"
                "bluetooth" -> "ব্লুটুথ"
                "volume" -> "ভলিউম"
                "display" -> "ডিসপ্লে"
                "upi_pay" -> "UPI পে"
                "system_settings" -> "সিস্টেম"
                "modes_title" -> "মোডস ও রুটিন"
                "wallpaper_title" -> "ওয়ালপেপার স্টাইল"
                "quick_note_title" -> "এসেনশিয়াল নোটস"
                "pin_home" -> "হোমে পিন করুন"
                "unpin_home" -> "হোম থেকে সরান"
                "app_info" -> "অ্যাপ ইনফো"
                "uninstall" -> "আনইনস্টল"
                "close" -> "বন্ধ করুন"
                "timer_label" -> "ডাইনামিক টাইমার"
                "charging" -> "চার্জিং"
                "grid_cols" -> "হোম গ্রিড কলাম"
                "lang_label" -> "ভাষা (১২টি ভাষা সাপোর্ট)"
                "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
                "loading_apps" -> "আপনার ফোনের অ্যাপ লোড হচ্ছে..."
                else -> getEn(key)
            }
            "hi" -> when (key) {
                "search_hint" -> "ऐप्स, सेटिंग्स, गणित (24*7) या करेंसी (100 usd)..."
                "all_apps" -> "ऐप लाइब्रेरी"
                "home_label" -> "होम"
                "control_center" -> "कंट्रोल सेंटर"
                "edge_panel" -> "स्मार्ट साइडबार"
                "settings_title" -> "सेटिंग्स"
                "set_default_home" -> "डिफ़ॉल्ट होम सेट करें"
                "close" -> "बंद करें"
                "lang_label" -> "भाषा (12 भाषाएँ)"
                "about_os" -> "Bharat OS 3.0.1 • क्रांति 1857"
                "loading_apps" -> "ऐप्स लोड हो रहे हैं..."
                else -> getEn(key)
            }
            "ta" -> when (key) {
                "search_hint" -> "ஆப்ஸ், அமைப்புகள், கணக்கு (24*7)..."
                "all_apps" -> "ஆப்ஸ் நூலகம்"
                "home_label" -> "முகப்பு"
                "control_center" -> "கட்டுப்பாட்டு மையம்"
                "settings_title" -> "அமைப்புகள்"
                "close" -> "மூடு"
                "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
                "loading_apps" -> "ஆப்ஸ் ஏற்றப்படுகிறது..."
                else -> getEn(key)
            }
            "te" -> when (key) {
                "search_hint" -> "యాప్స్, సెట్టింగ్స్, గణితం (24*7)..."
                "all_apps" -> "యాప్ లైబ్రరీ"
                "home_label" -> "హోమ్"
                "control_center" -> "కంట్రోల్ సెంటర్"
                "settings_title" -> "సెట్టింగ్స్"
                "close" -> "మూసివేయి"
                "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
                "loading_apps" -> "యాప్స్ లోడ్ అవుతున్నాయి..."
                else -> getEn(key)
            }
            "ml" -> when (key) {
                "search_hint" -> "ആപ്പുകൾ, ക്രമീകരണങ്ങൾ തിരയുക..."
                "all_apps" -> "ആപ്പ് ലൈബ്രറി"
                "home_label" -> "ഹോം"
                "control_center" -> "കൺട്രോൾ സെന്റർ"
                "settings_title" -> "ക്രമീകരണങ്ങൾ"
                "close" -> "അടയ്ക്കുക"
                "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
                "loading_apps" -> "ആപ്പുകൾ ലോഡ് ചെയ്യുന്നു..."
                else -> getEn(key)
            }
            "kn" -> when (key) {
                "search_hint" -> "ಆ್ಯಪ್ಸ್, ಸೆಟ್ಟಿಂಗ್ಸ್ ಹುಡುಕಿ..."
                "all_apps" -> "ಆ್ಯಪ್ ಲೈಬ್ರರಿ"
                "home_label" -> "ಹೋಮ್"
                "control_center" -> "ಕಂಟ್ರೋಲ್ ಸೆಂಟರ್"
                "settings_title" -> "ಸೆಟ್ಟಿಂಗ್ಸ್"
                "close" -> "ಮುಚ್ಚಿ"
                "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
                "loading_apps" -> "ಆ್ಯಪ್ಸ್ ಲೋಡ್ ಆಗುತ್ತಿವೆ..."
                else -> getEn(key)
            }
            "mr" -> when (key) {
                "search_hint" -> "ॲप्स, सेटिंग्ज, गणित (24*7)..."
                "all_apps" -> "ॲप लायब्ररी"
                "home_label" -> "होम"
                "control_center" -> "कंट्रोल सेंटर"
                "settings_title" -> "सेटिंग्ज"
                "close" -> "बंद करा"
                "about_os" -> "Bharat OS 3.0.1 • क्रांती 1857"
                "loading_apps" -> "ॲप्स लोड होत आहेत..."
                else -> getEn(key)
            }
            "gu" -> when (key) {
                "search_hint" -> "એપ્સ, સેટિંગ્સ શોધો..."
                "all_apps" -> "એપ લાઇબ્રેરી"
                "home_label" -> "હોમ"
                "control_center" -> "કંટ્રોલ સેન્ટર"
                "settings_title" -> "સેટિંગ્સ"
                "close" -> "બંધ કરો"
                "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
                "loading_apps" -> "એપ્સ લોડ થઈ રહી છે..."
                else -> getEn(key)
            }
            "pa" -> when (key) {
                "search_hint" -> "ਐਪਸ, ਸੈਟਿੰਗਾਂ ਖੋਜੋ..."
                "all_apps" -> "ਐਪ ਲਾਇਬ੍ਰੇਰੀ"
                "home_label" -> "ਹੋਮ"
                "control_center" -> "ਕੰਟਰੋਲ ਸੈਂਟਰ"
                "settings_title" -> "ਸੈਟਿੰਗਾਂ"
                "close" -> "ਬੰਦ ਕਰੋ"
                "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
                "loading_apps" -> "ਐਪਸ ਲੋਡ ਹੋ ਰਹੀਆਂ ਹਨ..."
                else -> getEn(key)
            }
            "ur" -> when (key) {
                "search_hint" -> "ایپس اور سیٹنگز تلاش کریں..."
                "all_apps" -> "ایپ لائبریری"
                "home_label" -> "ہوم"
                "control_center" -> "کنٹرول سینٹر"
                "settings_title" -> "سیٹنگز"
                "close" -> "بند کریں"
                "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
                "loading_apps" -> "ایپس لوڈ ہو رہی ہیں..."
                else -> getEn(key)
            }
            "es" -> when (key) {
                "search_hint" -> "Buscar apps, ajustes o cálculos (24*7)..."
                "all_apps" -> "Biblioteca de Apps"
                "home_label" -> "Inicio"
                "control_center" -> "Centro de Control"
                "settings_title" -> "Ajustes"
                "close" -> "Cerrar"
                "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
                "loading_apps" -> "Cargando aplicaciones..."
                else -> getEn(key)
            }
            else -> getEn(key)
        }
    }

    private fun getEn(key: String): String = when (key) {
        "search_hint" -> "Search apps, settings, math (24*7) or currency (100 usd)..."
        "all_apps" -> "App Library"
        "home_label" -> "Home"
        "control_center" -> "Control Center"
        "edge_panel" -> "Smart Sidebar"
        "settings_title" -> "Settings"
        "nothing_mono" -> "Nothing Monochrome Icons"
        "set_default_home" -> "Set as Default System Home"
        "torch" -> "Torch"
        "internet" -> "Internet"
        "bluetooth" -> "Bluetooth"
        "volume" -> "Volume"
        "display" -> "Display"
        "upi_pay" -> "UPI Pay"
        "system_settings" -> "System"
        "modes_title" -> "Modes & Routines"
        "wallpaper_title" -> "Wallpaper Backdrop"
        "quick_note_title" -> "Essential Notes"
        "pin_home" -> "Pin to Home"
        "unpin_home" -> "Unpin from Home"
        "app_info" -> "App Info"
        "uninstall" -> "Uninstall"
        "close" -> "Close"
        "timer_label" -> "Dynamic Timer"
        "charging" -> "Charging"
        "grid_cols" -> "Home Grid Columns"
        "lang_label" -> "Language (12 Supported Languages)"
        "about_os" -> "Bharat OS 3.0.1 • Kranti 1857"
        "loading_apps" -> "Loading installed apps..."
        else -> key
    }
}
