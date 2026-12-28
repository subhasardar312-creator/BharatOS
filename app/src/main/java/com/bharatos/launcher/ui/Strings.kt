package com.bharatos.launcher.ui

object Strings {
    fun get(lang: String, key: String): String {
        val bn = lang == "bn"
        return when (key) {
            "search_hint" -> if (bn) "অ্যাপ খুঁজুন বা অঙ্ক (24*7)..." else "Search apps or math (24*7)..."
            "all_apps" -> if (bn) "অ্যাপ লাইব্রেরি" else "App Library"
            "home_label" -> if (bn) "হোম" else "Home"
            "control_center" -> if (bn) "কন্ট্রোল সেন্টার" else "Control Center"
            "edge_panel" -> if (bn) "এজ প্যানেল (One UI)" else "Edge Panel (One UI)"
            "settings_title" -> if (bn) "সেটিংস" else "Settings"
            "nothing_mono" -> if (bn) "Nothing মনোক্রোম আইকন" else "Nothing Monochrome Icons"
            "set_default_home" -> if (bn) "ডিফল্ট সিস্টেম হোম সেট করুন" else "Set as Default System Home"
            "torch" -> if (bn) "টর্চ" else "Torch"
            "internet" -> if (bn) "ইন্টারনেট" else "Internet"
            "bluetooth" -> if (bn) "ব্লুটুথ" else "Bluetooth"
            "volume" -> if (bn) "ভলিউম" else "Volume"
            "display" -> if (bn) "ডিসপ্লে" else "Display"
            "upi_pay" -> if (bn) "UPI পে" else "UPI Pay"
            "system_settings" -> if (bn) "সিস্টেম" else "System"
            "modes_title" -> if (bn) "One UI মোডস ও রুটিন" else "One UI Modes & Routines"
            "wallpaper_title" -> if (bn) "ওয়ালপেপার স্টাইল" else "Wallpaper Backdrop"
            "quick_note_title" -> if (bn) "এসেনশিয়াল নোটস" else "Essential Notes"
            "pin_home" -> if (bn) "হোমে পিন করুন" else "Pin to Home"
            "unpin_home" -> if (bn) "হোম থেকে সরান" else "Unpin from Home"
            "app_info" -> if (bn) "অ্যাপ ইনফো" else "App Info"
            "uninstall" -> if (bn) "আনইনস্টল" else "Uninstall"
            "close" -> if (bn) "বন্ধ করুন" else "Close"
            "timer_label" -> if (bn) "ডাইনামিক টাইমার" else "Dynamic Timer"
            "charging" -> if (bn) "চার্জিং" else "Charging"
            "grid_cols" -> if (bn) "হোম গ্রিড কলাম" else "Home Grid Columns"
            "lang_label" -> if (bn) "ভাষা (বাংলা / English)" else "Language (English / বাংলা)"
            "about_os" -> if (bn) "BharatOS 1.0 • Android 17 UI ফিউশন" else "BharatOS 1.0 • Android 17 UI Fusion"
            "loading_apps" -> if (bn) "আপনার ফোনের অ্যাপ লোড হচ্ছে..." else "Loading installed apps..."
            else -> key
        }
    }
}
