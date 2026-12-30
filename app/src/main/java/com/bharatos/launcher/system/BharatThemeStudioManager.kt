package com.bharatos.launcher.system

import android.content.Context
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.data.LockClockStyle
import com.bharatos.launcher.data.OsLookPreset
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SavedBharatTheme(
    val id: String,
    val name: String,
    val createdAt: Long,
    val presetId: String,
    val wallpaperId: String,
    val accentColorIndex: Int,
    val iconThemeMode: Int,
    val iconShapeMode: Int,
    val appIconSizeDp: Int,
    val glassStyle: Int,
    val glassOpacity: Float,
    val ccBlurDp: Int,
    val systemFontStyle: Int,
    val lockClockStyleId: String,
    val amoledPitchBlack: Boolean
)

/**
 * Bharat OS Theme Studio Manager:
 * Create, save, delete, apply, export (.bharattheme.json), and import custom themes.
 */
object BharatThemeStudioManager {
    private const val PREF_NAME = "bharatos_theme_studio"
    private const val KEY_LIST = "saved_themes_json"

    fun listThemes(context: Context): List<SavedBharatTheme> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_LIST, null)
            ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                fromJsonObject(arr.optJSONObject(idx))
            }
        }.getOrDefault(emptyList())
    }

    private fun saveList(context: Context, list: List<SavedBharatTheme>) {
        val arr = JSONArray()
        list.forEach { arr.put(toJsonObject(it)) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }

    fun saveFromConfig(context: Context, name: String, config: LauncherConfig): SavedBharatTheme {
        val cleanName = name.trim().ifBlank { "Bharat Theme" }
        val theme = SavedBharatTheme(
            id = UUID.randomUUID().toString().take(8),
            name = cleanName,
            createdAt = System.currentTimeMillis(),
            presetId = config.osLookPreset.id,
            wallpaperId = config.wallpaperId,
            accentColorIndex = config.accentColorIndex,
            iconThemeMode = config.iconThemeMode,
            iconShapeMode = config.iconShapeMode,
            appIconSizeDp = config.appIconSizeDp,
            glassStyle = config.glassStyle,
            glassOpacity = config.glassOpacity,
            ccBlurDp = config.ccBlurDp,
            systemFontStyle = config.systemFontStyle,
            lockClockStyleId = config.lockClockStyle.id,
            amoledPitchBlack = config.themeColorSchemeMode == 2
        )
        val current = listThemes(context).toMutableList()
        current.add(0, theme)
        saveList(context, current.take(30))
        return theme
    }

    fun deleteTheme(context: Context, id: String) {
        val next = listThemes(context).filterNot { it.id == id }
        saveList(context, next)
    }

    fun applyToConfig(theme: SavedBharatTheme, config: LauncherConfig): LauncherConfig {
        return config.copy(
            osLookPreset = OsLookPreset.fromId(theme.presetId),
            wallpaperId = WallpaperEngine.normalizeId(theme.wallpaperId),
            accentColorIndex = theme.accentColorIndex.coerceIn(0, 7),
            iconThemeMode = theme.iconThemeMode.coerceIn(0, 6),
            iconShapeMode = theme.iconShapeMode.coerceIn(0, 5),
            appIconSizeDp = theme.appIconSizeDp.coerceIn(38, 72),
            glassStyle = theme.glassStyle.coerceIn(0, 5),
            glassOpacity = theme.glassOpacity.coerceIn(0.14f, 0.85f),
            ccBlurDp = theme.ccBlurDp.coerceIn(0, 28),
            systemFontStyle = theme.systemFontStyle.coerceIn(0, 4),
            lockClockStyle = LockClockStyle.fromId(theme.lockClockStyleId),
            themeColorSchemeMode = if (theme.amoledPitchBlack) 2 else config.themeColorSchemeMode
        )
    }

    fun exportThemeJson(theme: SavedBharatTheme): String {
        val wrapper = toJsonObject(theme)
        wrapper.put("schema", "bharatos.theme.v1")
        return wrapper.toString(2)
    }

    fun parseThemeJson(rawJson: String): SavedBharatTheme? {
        return runCatching {
            val obj = JSONObject(rawJson)
            fromJsonObject(obj)
        }.getOrNull()
    }

    fun importThemeJson(context: Context, rawJson: String): SavedBharatTheme? {
        val parsed = parseThemeJson(rawJson) ?: return null
        val imported = parsed.copy(id = UUID.randomUUID().toString().take(8), createdAt = System.currentTimeMillis())
        val current = listThemes(context).toMutableList()
        current.add(0, imported)
        saveList(context, current.take(30))
        return imported
    }

    private fun toJsonObject(t: SavedBharatTheme): JSONObject = JSONObject()
        .put("id", t.id)
        .put("name", t.name)
        .put("createdAt", t.createdAt)
        .put("presetId", t.presetId)
        .put("wallpaperId", t.wallpaperId)
        .put("accentColorIndex", t.accentColorIndex)
        .put("iconThemeMode", t.iconThemeMode)
        .put("iconShapeMode", t.iconShapeMode)
        .put("appIconSizeDp", t.appIconSizeDp)
        .put("glassStyle", t.glassStyle)
        .put("glassOpacity", t.glassOpacity.toDouble())
        .put("ccBlurDp", t.ccBlurDp)
        .put("systemFontStyle", t.systemFontStyle)
        .put("lockClockStyleId", t.lockClockStyleId)
        .put("amoledPitchBlack", t.amoledPitchBlack)

    private fun fromJsonObject(o: JSONObject?): SavedBharatTheme? {
        if (o == null) return null
        return SavedBharatTheme(
            id = o.optString("id", UUID.randomUUID().toString().take(8)),
            name = o.optString("name", "Imported Theme").ifBlank { "Imported Theme" },
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            presetId = o.optString("presetId", OsLookPreset.HERITAGE_1857_DARK.id),
            wallpaperId = o.optString("wallpaperId", WallpaperEngine.DEFAULT_ID),
            accentColorIndex = o.optInt("accentColorIndex", 0),
            iconThemeMode = o.optInt("iconThemeMode", 0),
            iconShapeMode = o.optInt("iconShapeMode", 0),
            appIconSizeDp = o.optInt("appIconSizeDp", 54),
            glassStyle = o.optInt("glassStyle", 0),
            glassOpacity = o.optDouble("glassOpacity", 0.44).toFloat(),
            ccBlurDp = o.optInt("ccBlurDp", 18),
            systemFontStyle = o.optInt("systemFontStyle", 0),
            lockClockStyleId = o.optString("lockClockStyleId", LockClockStyle.IOS_BOLD.id),
            amoledPitchBlack = o.optBoolean("amoledPitchBlack", false)
        )
    }
}
