package com.bharatos.launcher

import com.bharatos.launcher.data.ControlShortcut
import com.bharatos.launcher.data.HomeWidgetType
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.data.OsLookPreset
import com.bharatos.launcher.system.AiCommandIntent
import com.bharatos.launcher.system.BharatAiCommandEngine
import com.bharatos.launcher.system.BharatThemeStudioManager
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.system.OtaUpdateManager
import com.bharatos.launcher.system.SavedBharatTheme
import com.bharatos.launcher.ui.Strings
import com.bharatos.launcher.ui.apps.BharatNativeApp
import com.bharatos.launcher.ui.apps.BharatNativeAppMatcher
import com.bharatos.launcher.ui.components.OFFLINE_SETTINGS_INDEX
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated JVM unit tests verifying Bharat OS 3.0.2 core engines:
 * - 12-language localization completeness across all 29 Strings keys
 * - All 24 First-Party Bharat System Apps + package router matching
 * - All 25 Offline Settings Search categories & deep-link target uniqueness
 * - Control Center (29 shortcuts) & Home Widgets (17 types) config integrity
 * - Math & Currency offline evaluators
 * - OTA Manifest JSON parser (upgrade, same-version, anti-downgrade, HTTPS check, invalid JSON)
 * - Bharat AI Command Engine (intent classification & mandatory confirmation gates)
 * - Theme Studio JSON export/parse/apply round-trip
 */
class BharatOSCoreUnitTests {

    @Test
    fun strings_allTwelveLanguagesTranslateAllCoreKeys() {
        assertEquals(12, Strings.SUPPORTED_LANGUAGES.size)
        for (langOpt in Strings.SUPPORTED_LANGUAGES) {
            assertEquals(langOpt.nativeLabel, Strings.languageDisplayName(langOpt.code))
            for (key in Strings.ALL_KEYS) {
                val resolved = Strings.get(langOpt.code, key)
                assertTrue("Missing translation for lang=${langOpt.code}, key=$key", resolved.isNotBlank() && resolved != key)
            }
        }
        assertTrue(Strings.get("hi", "settings_title").contains("सेटिंग्स"))
        assertTrue(Strings.get("bn", "settings_title").contains("সেটিংস"))
        assertTrue(Strings.get("ta", "settings_title").contains("அமைப்புகள்"))
        assertTrue(Strings.get("es", "settings_title").contains("Ajustes"))
    }

    @Test
    fun nativeApps_allTwentyFourPresentWithUniqueIdsAndRouterMatching() {
        assertEquals(24, BharatNativeApp.entries.size)
        val ids = BharatNativeApp.entries.map { it.id }.toSet()
        assertEquals(24, ids.size)
        for (app in BharatNativeApp.entries) {
            assertTrue(app.labelEn.isNotBlank())
            assertTrue(app.labelBn.isNotBlank())
        }
        assertEquals(BharatNativeApp.PHONE, BharatNativeAppMatcher.matchPackage("com.google.android.dialer"))
        assertEquals(BharatNativeApp.CAMERA, BharatNativeAppMatcher.matchPackage("com.android.camera2"))
        assertEquals(BharatNativeApp.CALENDAR, BharatNativeAppMatcher.matchPackage("com.google.android.calendar"))
        assertEquals(BharatNativeApp.WEATHER, BharatNativeAppMatcher.matchPackage("com.miui.weather2"))
        assertEquals(BharatNativeApp.COMPASS, BharatNativeAppMatcher.matchPackage("com.sec.android.compass"))
        assertNull(BharatNativeAppMatcher.matchPackage("com.android.settings"))
    }

    @Test
    fun controlShortcutsAndWidgets_allDefaultsValidAndUnique() {
        assertEquals(29, ControlShortcut.entries.size)
        assertEquals(ControlShortcut.entries.size, ControlShortcut.entries.map { it.id }.toSet().size)
        for (id in ControlShortcut.DEFAULT_IDS) {
            assertNotNull("Default ControlShortcut id=$id must resolve", ControlShortcut.fromId(id))
        }

        assertEquals(17, HomeWidgetType.entries.size)
        for (id in HomeWidgetType.DEFAULT_IDS) {
            assertNotNull("Default HomeWidgetType id=$id must resolve", HomeWidgetType.fromId(id))
        }
    }

    @Test
    fun offlineSettingsIndex_coversAllTwentyFiveDistinctCategories() {
        assertEquals(25, OFFLINE_SETTINGS_INDEX.size)
        val targets = OFFLINE_SETTINGS_INDEX.map { it.targetPage }.toSet()
        assertEquals(25, targets.size)
        assertTrue("about" in targets)
        assertTrue("update" in targets)
        assertTrue("passwords" in targets)
        assertTrue("privacy" in targets)
    }

    @Test
    fun evaluators_mathAndCurrencyWorkCorrectlyAndRejectInvalidInput() {
        assertEquals("14", DeviceSystemHelper.evaluateSimpleMath("2+3*4"))
        assertEquals("25", DeviceSystemHelper.evaluateSimpleMath("100 / 4"))
        assertEquals("7.5", DeviceSystemHelper.evaluateSimpleMath("15÷2"))
        assertNull(DeviceSystemHelper.evaluateSimpleMath("10/0"))
        assertNull(DeviceSystemHelper.evaluateSimpleMath("rm -rf /"))

        assertEquals("₹8540.00 INR", DeviceSystemHelper.evaluateCurrencyConversion("100 USD"))
        assertEquals("$10.00 USD", DeviceSystemHelper.evaluateCurrencyConversion("854 inr to usd"))
        assertNull(DeviceSystemHelper.evaluateCurrencyConversion("100 xyz"))
    }

    @Test
    fun otaParser_handlesUpdateCheckAntiDowngradeAndHttpsGuard() {
        val newerJson = """
            {
              "versionCode": 25,
              "versionName": "3.1-Kranti1857",
              "releaseDate": "2027-01-15",
              "apkUrl": "https://raw.githubusercontent.com/subhasardar312-creator/BharatOS/main/releases/BharatOS-v3.1.apk",
              "changelog": "Next build"
            }
        """.trimIndent()
        val resNew = OtaUpdateManager.parseManifestJson(newerJson, currentCode = 21).getOrThrow()
        assertTrue(resNew.isUpdateAvailable)
        assertEquals(25, resNew.versionCode)

        val sameVersion = OtaUpdateManager.parseManifestJson(newerJson, currentCode = 25).getOrThrow()
        assertFalse(sameVersion.isUpdateAvailable)

        val insecureHttpJson = """
            {
              "versionCode": 30,
              "versionName": "3.2",
              "apkUrl": "http://example.com/fake.apk"
            }
        """.trimIndent()
        val resHttp = OtaUpdateManager.parseManifestJson(insecureHttpJson, currentCode = 21).getOrThrow()
        assertFalse("Insecure http:// APK URL must never mark update available", resHttp.isUpdateAvailable)

        assertTrue(OtaUpdateManager.parseManifestJson("{invalid", currentCode = 21).isFailure)
    }

    @Test
    fun aiCommandEngine_enforcesConfirmationForSensitiveActionsAndParsesIntents() {
        assertEquals(AiCommandIntent.ConfirmTorch, BharatAiCommandEngine.parse("Turn on Torch"))
        assertEquals(AiCommandIntent.ConfirmTorch, BharatAiCommandEngine.parse("টর্চ চালাও"))
        assertEquals(AiCommandIntent.ConfirmBluetooth, BharatAiCommandEngine.parse("Toggle Bluetooth"))
        assertEquals(AiCommandIntent.ConfirmLockScreen, BharatAiCommandEngine.parse("Lock phone screen"))
        assertEquals(AiCommandIntent.ConfirmDnd, BharatAiCommandEngine.parse("Enable DND mode"))

        assertEquals(AiCommandIntent.QueryBattery, BharatAiCommandEngine.parse("Check battery health"))
        assertEquals(AiCommandIntent.QueryMemory, BharatAiCommandEngine.parse("How much RAM free"))
        assertEquals(AiCommandIntent.QueryDisplay, BharatAiCommandEngine.parse("Display refresh rate Hz"))
        assertEquals(AiCommandIntent.SaveNote("Buy milk"), BharatAiCommandEngine.parse("note Buy milk"))
        assertEquals(AiCommandIntent.OpenSettings("privacy"), BharatAiCommandEngine.parse("Open privacy dashboard"))

        val apps = listOf("com.whatsapp" to "WhatsApp", "com.android.chrome" to "Chrome")
        assertEquals(AiCommandIntent.LaunchApp("com.whatsapp", "WhatsApp"), BharatAiCommandEngine.parse("open whatsapp", apps))
        assertEquals(AiCommandIntent.Unknown, BharatAiCommandEngine.parse("random gibberish query", apps))
    }

    @Test
    fun themeStudio_exportParseAndApplyRoundTrip() {
        val sample = SavedBharatTheme(
            id = "th_01",
            name = "Heritage Crimson Test",
            createdAt = 1700000000000L,
            presetId = OsLookPreset.HERITAGE_1857_DARK.id,
            wallpaperId = "wp_nature_himalaya",
            accentColorIndex = 2,
            iconThemeMode = 6,
            iconShapeMode = 0,
            appIconSizeDp = 56,
            glassStyle = 2,
            glassOpacity = 0.55f,
            ccBlurDp = 22,
            systemFontStyle = 3,
            lockClockStyleId = "kranti_roman",
            amoledPitchBlack = true
        )
        val json = BharatThemeStudioManager.exportThemeJson(sample)
        assertTrue(json.contains("bharatos.theme.v1"))
        val parsed = BharatThemeStudioManager.parseThemeJson(json)
        assertNotNull(parsed)
        assertEquals(sample.name, parsed!!.name)
        assertEquals(sample.iconThemeMode, parsed.iconThemeMode)
        assertEquals(sample.appIconSizeDp, parsed.appIconSizeDp)
        assertTrue(parsed.amoledPitchBlack)

        val applied = BharatThemeStudioManager.applyToConfig(parsed, LauncherConfig())
        assertEquals(OsLookPreset.HERITAGE_1857_DARK, applied.osLookPreset)
        assertEquals(2, applied.themeColorSchemeMode)
        assertEquals(56, applied.appIconSizeDp)

        assertNull(BharatThemeStudioManager.parseThemeJson("not valid json"))
    }
}
