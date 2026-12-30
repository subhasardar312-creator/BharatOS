package com.bharatos.launcher.ui.components

import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.os.Build
import android.view.Choreographer
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.BharatSoundEngine
import com.bharatos.launcher.system.DeviceMetrics
import com.bharatos.launcher.system.DeviceSystemHelper
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

/**
 * Digital Wellbeing Daily App Usage & Step Counter Store (resets cleanly every calendar day).
 */
object DailyUsageTracker {
    private const val PREF_NAME = "bharatos_wellbeing_daily"

    private fun todayKey(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    private fun prefs(context: Context) = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun ensureToday(context: Context) {
        val p = prefs(context)
        val today = todayKey()
        if (p.getString("day_key", "") != today) {
            p.edit().clear().putString("day_key", today).apply()
        }
    }

    /** Records an app open (+3 estimated active minutes if not recently counted, or at least +1). */
    fun recordAppSessionStart(context: Context, packageName: String) {
        ensureToday(context)
        val p = prefs(context)
        val key = "min_$packageName"
        val current = p.getInt(key, 0)
        val total = p.getInt("total_screen_min", 0)
        p.edit()
            .putInt(key, current + 2)
            .putInt("total_screen_min", total + 2)
            .apply()
    }

    fun addActiveMinutes(context: Context, packageName: String?, minutes: Int = 1) {
        if (minutes <= 0) return
        ensureToday(context)
        val p = prefs(context)
        val editor = p.edit()
        editor.putInt("total_screen_min", p.getInt("total_screen_min", 0) + minutes)
        if (!packageName.isNullOrBlank()) {
            val key = "min_$packageName"
            editor.putInt(key, p.getInt(key, 0) + minutes)
        }
        editor.apply()
    }

    fun getUsedMinutes(context: Context, packageName: String): Int {
        ensureToday(context)
        return prefs(context).getInt("min_$packageName", 0)
    }

    fun getTotalScreenMinutes(context: Context): Int {
        ensureToday(context)
        val local = prefs(context).getInt("total_screen_min", 0)
        if (local > 0) return local
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager ?: return@runCatching 0
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
            }
            val stats = usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, System.currentTimeMillis())
            val totalMs = stats.orEmpty().sumOf { it.totalTimeInForeground }
            (totalMs / 60_000L).toInt()
        }.getOrDefault(0)
    }

    fun getBonusMinutes(context: Context, packageName: String): Int {
        ensureToday(context)
        return prefs(context).getInt("bonus_$packageName", 0)
    }

    fun grantBonusMinutes(context: Context, packageName: String, extraMinutes: Int = 5) {
        ensureToday(context)
        val p = prefs(context)
        p.edit().putInt("bonus_$packageName", p.getInt("bonus_$packageName", 0) + extraMinutes).apply()
    }

    fun isLimitReached(context: Context, packageName: String, config: LauncherConfig): Boolean {
        val limit = config.appTimersMinutes[packageName] ?: return false
        if (limit <= 0) return false
        val used = getUsedMinutes(context, packageName)
        val bonus = getBonusMinutes(context, packageName)
        return used >= (limit + bonus)
    }

    fun getAllUsageSnapshot(context: Context): Map<String, Int> {
        ensureToday(context)
        val out = LinkedHashMap<String, Int>()
        prefs(context).all.forEach { (k, v) ->
            if (k.startsWith("min_") && v is Int && v > 0) {
                out[k.removePrefix("min_")] = v
            }
        }
        return out
    }

    fun getSteps(context: Context): Int {
        ensureToday(context)
        return prefs(context).getInt("daily_steps", 0)
    }

    fun addSteps(context: Context, delta: Int) {
        ensureToday(context)
        val p = prefs(context)
        p.edit().putInt("daily_steps", (p.getInt("daily_steps", 0) + delta).coerceAtLeast(0)).apply()
    }
}

/** Detects whether an installed package is a Game (user-selected or known mobile game identifier). */
fun isKnownGamePackage(packageName: String, config: LauncherConfig): Boolean {
    if (packageName in config.gameModePackages) return true
    val low = packageName.lowercase(Locale.ROOT)
    val hints = listOf(
        "pubg", "imobile", "bgmi", "freefire", "garena", "codm", "activision",
        "supercell", "clash", "brawl", "minecraft", "mojang", "roblox",
        "genshin", "mihoyo", "hoyoverse", "ludo", "candycrush", "king.",
        "subwaysurf", "kiloo", "sybo", "asphalt", "gameloft", "chess",
        "efootball", "konami", "ea.gp", "fifa", "mobile.legends", "tencent.ig",
        "dream11", "mpl", "carrom", "miniclip", "stumble", "amongus", "innersloth"
    )
    return hints.any { low.contains(it) }
}

/** Applies hardware-accelerated RenderEffect grayscale on Android 12+ when Focus Grayscale is ON. */
fun Modifier.bharatGrayscaleFilter(enabled: Boolean): Modifier {
    if (!enabled) return this
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.graphicsLayer {
            val matrix = ColorMatrix().apply { setSaturation(0f) }
            renderEffect = android.graphics.RenderEffect
                .createColorFilterEffect(ColorMatrixColorFilter(matrix))
                .asComposeRenderEffect()
        }
    } else {
        this
    }
}

/** Digital Wellbeing Shield Dialog shown when an app hits its daily usage timer limit. */
@Composable
fun AppTimerLimitDialog(
    appName: String,
    packageName: String,
    limitMinutes: Int,
    usedMinutes: Int,
    config: LauncherConfig,
    onDismiss: () -> Unit,
    onGrantFiveMinutes: () -> Unit
) {
    val bn = config.language == "bn"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD805070B))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .liquidGlass(config, RoundedCornerShape(30.dp))
                .clickable(enabled = false) {}
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color(0x33FF9933))
                    .border(1.5.dp, Color(0xFFFF9933), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.HourglassDisabled, null, tint = Color(0xFFFFB266), modifier = Modifier.size(30.dp))
            }

            Text(
                text = if (bn) "অ্যাপ টাইমার শেষ হয়েছে" else "Daily App Timer Reached",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (bn)
                    "$appName আজকের $limitMinutes মিনিটের লিমিট পার করেছে (ব্যবহৃত: $usedMinutes মি.)। ফোকাস ধরে রাখতে এটি গ্রে-স্কেল ও লক করা হয়েছে।"
                else
                    "$appName reached its $limitMinutes min daily limit (Used: $usedMinutes min). It is paused & grayscaled to protect your focus.",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                        .clickable { onGrantFiveMinutes() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (bn) "+৫ মি. আনলক" else "+5m Unlock",
                        color = Color(0xFFFFB266),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF138808))
                        .clickable { onDismiss() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (bn) "ফোকাস রাখুন" else "Stay Focused",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Bharat Game Mode Floating HUD Overlay:
 * - Real live Choreographer FPS Meter (60/90/120 FPS!)
 * - Battery temperature (°C) & live RAM usage %
 * - Auto-mutes notifications/banners while active, 1-tap RAM Boost, Screenshot & Exit Game Space
 * - Draggable anywhere along the screen edge!
 */
@Composable
fun BharatGameModeHud(
    active: Boolean,
    gameTitle: String,
    config: LauncherConfig,
    metrics: DeviceMetrics,
    onUpdateConfig: (LauncherConfig) -> Unit = {},
    onRamBoost: () -> Unit,
    onCaptureScreenshot: () -> Unit,
    onExitGameMode: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var expanded by remember { mutableStateOf(true) }
    var mutedNotifs by remember { mutableStateOf(true) }
    var liveFps by remember { mutableIntStateOf(60) }
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(160f) }
    var livePingMs by remember { mutableIntStateOf(-2) }
    var activeEqPreset by remember { mutableStateOf(com.bharatos.launcher.system.BharatAudioEffectsEngine.getPresetNames().getOrElse(com.bharatos.launcher.system.BharatAudioEffectsEngine.getSelectedPresetIndex(context)) { "Normal" }) }
    val bypassSupported = remember { com.bharatos.launcher.system.BharatSystemBridge.isBypassChargingSupported() }

    LaunchedEffect(active) {
        if (active) {
            while (true) {
                livePingMs = com.bharatos.launcher.system.BharatAudioEffectsEngine.measureNetworkLatencyMs()
                kotlinx.coroutines.delay(5000L)
            }
        }
    }

    // Live Choreographer FPS monitor while Game Mode is active
    DisposableEffect(active) {
        if (!active) return@DisposableEffect onDispose {}
        var frameCount = 0
        var windowStartNs = 0L
        val choreographer = Choreographer.getInstance()
        val cb = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (windowStartNs == 0L) windowStartNs = frameTimeNanos
                frameCount++
                val elapsedMs = (frameTimeNanos - windowStartNs) / 1_000_000L
                if (elapsedMs >= 500L) {
                    liveFps = ((frameCount * 1000f) / elapsedMs).roundToInt().coerceIn(24, 144)
                    frameCount = 0
                    windowStartNs = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(cb)
        onDispose { choreographer.removeFrameCallback(cb) }
    }

    AnimatedVisibility(
        visible = active,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        val fpsColor = when {
            liveFps >= 85 -> Color(0xFF34D399)
            liveFps >= 55 -> Color(0xFF38BDF8)
            else -> Color(0xFFFF9933)
        }
        val ramPct = ((metrics.ramUsedGb / metrics.ramTotalGb.coerceAtLeast(1f)) * 100).roundToInt()

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX = (offsetX + dragAmount.x).coerceIn(8f, 700f)
                            offsetY = (offsetY + dragAmount.y).coerceIn(80f, 1600f)
                        }
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xEE101624), Color(0xEE090D16))
                        )
                    )
                    .border(
                        1.2.dp,
                        Brush.horizontalGradient(listOf(Color(0xFFFF9933), Color(0xFF34D399))),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable {
                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                        expanded = !expanded
                    }
                ) {
                    Icon(Icons.Rounded.SportsEsports, null, tint = Color(0xFFFF9933), modifier = Modifier.size(16.dp))
                    Text(
                        text = "$liveFps FPS",
                        color = fpsColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = when (livePingMs) {
                            -2 -> "..."
                            -1 -> "Off"
                            else -> "${livePingMs}ms"
                        },
                        color = if (livePingMs in 1..60) Color(0xFF34D399) else if (livePingMs > 60) Color(0xFFFF9933) else Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = String.format("%.1f°C", metrics.batteryTempC),
                        color = if (metrics.batteryTempC >= 40f) Color(0xFFEF4444) else Color.White.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    if (bypassSupported && config.gameBypassCharging) {
                        Text("⚡BP", color = Color(0xFF34D399), fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    Icon(
                        if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        null,
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (expanded) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${if (bn) "ভারত গেম স্পেস" else "Bharat Game Space"} • ${gameTitle.ifBlank { "Monitor" }} • RAM $ramPct%",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GameHudBtn(
                            icon = if (mutedNotifs) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
                            label = if (mutedNotifs) (if (bn) "মিউট" else "Muted") else (if (bn) "অ্যালার্ট" else "Alerts"),
                            active = mutedNotifs,
                            activeColor = Color(0xFFFF9933)
                        ) {
                            mutedNotifs = !mutedNotifs
                            if (mutedNotifs) {
                                DeviceSystemHelper.setRingerModeDirect(context, android.media.AudioManager.RINGER_MODE_SILENT)
                            }
                            BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                        }
                        GameHudBtn(
                            icon = Icons.Rounded.RocketLaunch,
                            label = if (bn) "বুস্ট" else "Boost",
                            active = true,
                            activeColor = Color(0xFF34D399)
                        ) {
                            System.gc()
                            BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                            onRamBoost()
                            Toast.makeText(context, if (bn) "গেম RAM বুস্ট ও ক্যাশ ক্লিয়ার হয়েছে" else "Game RAM Boosted & Cache Cleared", Toast.LENGTH_SHORT).show()
                        }
                        GameHudBtn(
                            icon = Icons.Rounded.GraphicEq,
                            label = "EQ:${activeEqPreset.take(4)}",
                            active = com.bharatos.launcher.system.BharatAudioEffectsEngine.isEnabled(context),
                            activeColor = Color(0xFFA855F7)
                        ) {
                            activeEqPreset = com.bharatos.launcher.system.BharatAudioEffectsEngine.cyclePreset(context)
                            BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                            Toast.makeText(context, "🎧 Audio EQ Preset: $activeEqPreset", Toast.LENGTH_SHORT).show()
                        }
                        GameHudBtn(
                            icon = Icons.Rounded.ElectricBolt,
                            label = if (bn) "বাইপাস" else "Bypass",
                            active = bypassSupported && config.gameBypassCharging,
                            activeColor = Color(0xFF38BDF8)
                        ) {
                            if (!bypassSupported) {
                                Toast.makeText(
                                    context,
                                    if (bn) "বাইপাস চার্জিং আনঅ্যাভেইলেবল (প্রিভিলেজড কার্নেল HAL প্রয়োজন)" else "Bypass Charging unavailable (requires privileged kernel HAL)",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                val next = !config.gameBypassCharging
                                onUpdateConfig(config.copy(gameBypassCharging = next))
                                BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                            }
                        }
                        GameHudBtn(
                            icon = Icons.Rounded.Screenshot,
                            label = if (bn) "শট" else "Shot",
                            active = false,
                            activeColor = Color(0xFF38BDF8)
                        ) {
                            onCaptureScreenshot()
                        }
                        GameHudBtn(
                            icon = Icons.Rounded.Close,
                            label = if (bn) "বন্ধ" else "Exit",
                            active = false,
                            activeColor = Color(0xFFEF4444)
                        ) {
                            onExitGameMode()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameHudBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) activeColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
            .border(1.dp, if (active) activeColor else Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(icon, null, tint = if (active) activeColor else Color.White, modifier = Modifier.size(16.dp))
        Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
    }
}
