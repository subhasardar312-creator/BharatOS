package com.bharatos.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.*
import com.bharatos.launcher.system.*
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LOCK_CLOCK_COLORS = listOf(
    Color.White,           // 0 = Pure White
    Color(0xFFFFB266),     // 1 = Saffron Glow
    Color(0xFF4ADE80),     // 2 = India Emerald
    Color(0xFFFF4D54),     // 3 = Nothing Red
    Color(0xFF7DD3FC),     // 4 = Ice Blue
    Color(0xFFFCD34D),     // 5 = Sun Gold
    Color(0xFFD8B4FE),     // 6 = Soft Lavender
    Color(0xFFFDA4AF)      // 7 = Blossom Rose
)

/** HD Gallery Wallpaper (288+ BharatOS styles / own photo) or Animated Live Weather Backdrop for Home & Lock Screen. */
@Composable
fun BharatWallpaperBackdrop(
    wallpaperId: String,
    weather: WeatherSnapshot,
    modifier: Modifier = Modifier,
    rev: Long = 0L
) {
    if (wallpaperId == WallpaperEngine.WEATHER_LIVE) {
        WeatherLiveBackdrop(weather = weather, modifier = modifier)
        return
    }
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val w = dm.widthPixels.coerceIn(480, 1440)
    val h = dm.heightPixels.coerceIn(800, 3200)
    val bitmap by produceState<ImageBitmap?>(
        initialValue = WallpaperEngine.cachedFull(wallpaperId, rev, w, h)?.asImageBitmap(),
        wallpaperId, rev
    ) {
        value = withContext(Dispatchers.Default) {
            WallpaperEngine.renderFullCached(context, wallpaperId, rev, w, h).asImageBitmap()
        }
    }
    val base = remember(wallpaperId) { WallpaperEngine.baseColors(wallpaperId).map { Color(it) } }
    Box(modifier = modifier.background(Brush.verticalGradient(base))) {
        Crossfade(
            targetState = bitmap,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            label = "wp_crossfade"
        ) { bmp ->
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/** Small async thumbnail used by the Wallpaper Gallery grid. */
@Composable
fun WallpaperThumbnail(wallpaperId: String, rev: Long, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(
        initialValue = WallpaperEngine.cachedThumb(wallpaperId, rev)?.asImageBitmap(),
        wallpaperId, rev
    ) {
        value = withContext(Dispatchers.Default) {
            WallpaperEngine.renderThumbCached(context, wallpaperId, rev).asImageBitmap()
        }
    }
    val base = remember(wallpaperId) { WallpaperEngine.baseColors(wallpaperId).map { Color(it) } }
    Box(modifier = modifier.background(Brush.verticalGradient(base))) {
        bitmap?.let {
            Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Animated Live Weather backdrop (rain, stars, sun, clouds) synced with Open-Meteo. */
@Composable
fun WeatherLiveBackdrop(
    weather: WeatherSnapshot,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "wp_anim")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wp_phase"
    )

    val bgBrush = when (weather.condition) {
            WeatherCondition.CLEAR_DAY -> Brush.verticalGradient(listOf(Color(0xFF0B3B66), Color(0xFF13507A), Color(0xFF102A3D)))
            WeatherCondition.CLEAR_NIGHT -> Brush.verticalGradient(listOf(Color(0xFF060B18), Color(0xFF0F1B33), Color(0xFF080D17)))
            WeatherCondition.CLOUDY, WeatherCondition.FOG -> Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF273449), Color(0xFF0F172A)))
            WeatherCondition.RAIN, WeatherCondition.STORM -> Brush.verticalGradient(listOf(Color(0xFF0B1320), Color(0xFF152236), Color(0xFF09101A)))
    }

    Box(modifier = modifier.background(bgBrush)) {
        run {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (weather.condition) {
                    WeatherCondition.RAIN, WeatherCondition.STORM -> {
                        for (i in 0 until 42) {
                            val seedX = ((i * 73) % 100) / 100f
                            val seedY = (((i * 37) % 100) / 100f + phase * (1.2f + (i % 3) * 0.4f)) % 1f
                            val x = seedX * size.width
                            val y = seedY * size.height
                            drawLine(
                                color = Color(0x6693C5FD),
                                start = Offset(x, y),
                                end = Offset(x - 10f, y + 36f),
                                strokeWidth = 2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    WeatherCondition.CLEAR_NIGHT -> {
                        for (i in 0 until 48) {
                            val sx = ((i * 61 + 13) % 100) / 100f * size.width
                            val sy = ((i * 29 + 7) % 65) / 100f * size.height
                            val twinkle = 0.25f + 0.65f * ((sin((phase * 2 * PI + i).toDouble()).toFloat() + 1f) / 2f)
                            drawCircle(
                                color = Color.White.copy(alpha = twinkle),
                                radius = if (i % 5 == 0) 3f else 1.8f,
                                center = Offset(sx, sy)
                            )
                        }
                    }
                    WeatherCondition.CLEAR_DAY -> {
                        val cx = size.width * 0.82f
                        val cy = size.height * 0.14f
                        val pulse = 1f + 0.08f * sin(phase * 2 * PI).toFloat()
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0x66FDE047), Color(0x22FB923C), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = 260f * pulse
                            ),
                            radius = 260f * pulse,
                            center = Offset(cx, cy)
                        )
                    }
                    WeatherCondition.CLOUDY, WeatherCondition.FOG -> {
                        for (i in 0 until 6) {
                            val cx = (((i * 0.24f) + phase * 0.35f) % 1.3f - 0.15f) * size.width
                            val cy = (0.12f + (i % 3) * 0.14f) * size.height
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0x24FFFFFF), Color.Transparent),
                                    center = Offset(cx, cy),
                                    radius = 190f
                                ),
                                radius = 190f,
                                center = Offset(cx, cy)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Depth Effect Foreground Silhouette drawn OVER the bottom edge of the Lock Screen clock (iOS Depth Style). */
@Composable
fun DepthForegroundLayer(scene: DepthScene, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (scene) {
            DepthScene.HIMALAYA -> {
                val p = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.48f)
                    lineTo(w * 0.24f, h * 0.26f)
                    lineTo(w * 0.44f, h * 0.38f)
                    lineTo(w * 0.68f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.32f)
                    lineTo(w, h * 0.22f)
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    p,
                    brush = Brush.verticalGradient(listOf(Color(0xCC1E293B), Color(0xF50B111C)))
                )
            }
            DepthScene.TAJ -> {
                val baseY = h * 0.56f
                // Central Dome Silhouette
                drawArc(
                    color = Color(0xDD141B29),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.28f, h * 0.16f),
                    size = Size(w * 0.44f, h * 0.58f)
                )
                // Side minarets
                drawRect(Color(0xD9111722), topLeft = Offset(w * 0.14f, h * 0.28f), size = Size(w * 0.045f, h * 0.72f))
                drawRect(Color(0xD9111722), topLeft = Offset(w * 0.815f, h * 0.28f), size = Size(w * 0.045f, h * 0.72f))
                drawRect(Color(0xF00B0F17), topLeft = Offset(0f, baseY), size = Size(w, h - baseY))
            }
            DepthScene.TIRANGA_WAVE -> {
                val p1 = Path().apply {
                    moveTo(0f, h * 0.32f)
                    quadraticBezierTo(w * 0.5f, h * 0.12f, w, h * 0.34f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(p1, color = Color(0x44FF9933))
                val p2 = Path().apply {
                    moveTo(0f, h * 0.46f)
                    quadraticBezierTo(w * 0.5f, h * 0.26f, w, h * 0.48f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(p2, color = Color(0x28FFFFFF))
                val p3 = Path().apply {
                    moveTo(0f, h * 0.60f)
                    quadraticBezierTo(w * 0.5f, h * 0.42f, w, h * 0.62f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(p3, color = Color(0x55138808))
            }
            DepthScene.NOTHING_DOME -> {
                val step = 18f
                var y = h * 0.22f
                while (y < h) {
                    var x = 12f
                    while (x < w) {
                        val dx = (x - w / 2f) / (w * 0.5f)
                        val curveTop = h * 0.22f + dx * dx * (h * 0.28f)
                        if (y >= curveTop) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.16f),
                                radius = 2.6f,
                                center = Offset(x, y)
                            )
                        }
                        x += step
                    }
                    y += step
                }
            }
        }
    }
}

/** Full-Screen BharatOS Depth Lock Screen with Real Hardware Fingerprint Verification & Swipe-Up Passcode Lock. */
@Composable
fun BharatLockScreenOverlay(
    config: LauncherConfig,
    timeText: String,
    dateText: String,
    weather: WeatherSnapshot,
    notifications: List<LiveNotificationItem>,
    torchOn: Boolean,
    metrics: DeviceMetrics? = null,
    onToggleTorch: () -> Unit,
    onUnlock: () -> Unit,
    onDoubleTapSleep: () -> Unit = {},
    onOpenCamera: () -> Unit = {},
    onLockShortcutAction: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val latestDoubleTapEnabled by rememberUpdatedState(config.doubleTapToLock)
    val latestOnSleep by rememberUpdatedState(onDoubleTapSleep)
    var fpBurstActive by remember { mutableStateOf(false) }
    var fpVerifiedUnlock by remember { mutableStateOf(false) }
    var showPinPad by remember { mutableStateOf(false) }
    var pullUpY by remember { mutableFloatStateOf(0f) }
    val clockColor = LOCK_CLOCK_COLORS.getOrElse(config.lockClockColorIndex) { Color.White }

    val smoothPullY by animateFloatAsState(
        targetValue = pullUpY,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
        label = "lock_pull"
    )

    LaunchedEffect(fpVerifiedUnlock) {
        if (fpVerifiedUnlock) {
            fpBurstActive = true
            DeviceSystemHelper.vibrateHaptic(context, 32L)
            delay(380L)
            onUnlock()
        }
    }

    fun triggerRealFingerprintAuth() {
        DeviceSystemHelper.vibrateHaptic(context, 16L)
        if (!config.lockScreenRequireAuth) {
            fpVerifiedUnlock = true
            return
        }
        fpBurstActive = true
        DeviceSystemHelper.promptBiometric(
            context = context,
            title = if (bn) "BharatOS আনলক" else "Unlock BharatOS",
            subtitle = if (bn) "ফোন আনলক করতে আপনার ফিঙ্গারপ্রিন্ট ম্যাচ করুন" else "Verify your enrolled fingerprint to unlock",
            onSuccess = { fpVerifiedUnlock = true },
            onFallbackToPin = {
                fpBurstActive = false
                showPinPad = true
            }
        )
    }

    fun invokeShortcut(id: String) {
        when (id) {
            "torch" -> onToggleTorch()
            "camera" -> onOpenCamera()
            "none" -> {}
            else -> {
                onUnlock()
                onLockShortcutAction(id)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(showPinPad) {
                if (showPinPad) return@pointerInput
                detectTapGestures(onDoubleTap = { if (latestDoubleTapEnabled) latestOnSleep() })
            }
            .pointerInput(config.lockScreenRequireAuth, showPinPad) {
                if (showPinPad) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (pullUpY < -90f) {
                            pullUpY = 0f
                            if (config.lockScreenRequireAuth) showPinPad = true else onUnlock()
                        } else {
                            pullUpY = 0f
                        }
                    },
                    onDragCancel = { pullUpY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount < 0f || pullUpY < 0f) {
                            pullUpY = (pullUpY + dragAmount).coerceAtMost(0f)
                        }
                    }
                )
            }
    ) {
        BharatWallpaperBackdrop(
            wallpaperId = config.wallpaperId,
            weather = weather,
            modifier = Modifier.fillMaxSize(),
            rev = config.customWallpaperRev
        )

        // Subtle scrim for crisp white clock legibility over bright nature/flower photography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0x55000000), Color(0x18000000), Color(0x66000000))))
        )

        // Main Depth Lock Screen Content (slides smoothly up with finger!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = smoothPullY * 0.45f
                    alpha = (1f - (-smoothPullY / 480f)).coerceIn(0.45f, 1f)
                }
        ) {
            // Depth Effect Clock Layer (6 Styles + Custom Size + 8 Colors + Lock Widgets Row)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 38.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (fpVerifiedUnlock) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (fpVerifiedUnlock) Color(0xFF34D399) else Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = dateText,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "• ${weather.tempC}°C",
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                RenderLockClockDisplay(
                    style = config.lockClockStyle,
                    timeText = timeText,
                    sizeSp = config.lockClockSizeSp,
                    clockColor = clockColor
                )

                // Customizable Liquid Glass Lock Screen Mini-Widgets Row (up to 3 pills!)
                if (config.lockWidgetIds.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        config.lockWidgetIds.take(3).forEach { wId ->
                            val (wIcon, wVal) = when (wId) {
                                "weather" -> Icons.Rounded.WbSunny to "${weather.tempC}°C ${if (bn) weather.city.nameBn else weather.city.nameEn}"
                                "battery" -> Icons.Rounded.BatteryChargingFull to "${metrics?.batteryPct ?: 100}%"
                                "calendar" -> Icons.Rounded.CalendarToday to dateText
                                "ram" -> Icons.Rounded.Memory to String.format("RAM %.1fG", metrics?.ramUsedGb ?: 4.0f)
                                "focus" -> Icons.Rounded.SelfImprovement to config.routineMode.label
                                else -> Icons.Rounded.DirectionsWalk to "6.4k"
                            }
                            Row(
                                modifier = Modifier
                                    .liquidGlass(config, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(wIcon, null, tint = clockColor, modifier = Modifier.size(13.dp))
                                Text(wVal, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (config.depthEffectEnabled) {
                DepthForegroundLayer(
                    scene = config.depthScene,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.76f)
                        .align(Alignment.BottomCenter)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(210.dp))

                // Owner Info Signature
                if (config.lockScreenOwnerInfo.isNotBlank()) {
                    Text(
                        text = config.lockScreenOwnerInfo,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Liquid Glass Notifications Preview
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (notifications.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (config.lockShowLiquidNotifs) Modifier.liquidGlass(config, RoundedCornerShape(22.dp))
                                    else Modifier.clip(RoundedCornerShape(22.dp)).background(Color(0x99141820)).border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                                )
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TirangaMiniEmblem(size = 30.dp)
                            Column {
                                Text("BharatOS 2.0 • Tiranga Edition", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (bn) "ফিঙ্গারপ্রিন্ট / ওপরে টেনে আনলক • ডাবল ট্যাপে স্ক্রিন অফ" else "Match fingerprint or swipe up • Double-tap to sleep",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    } else {
                        notifications.take(2).forEach { notif ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (config.lockShowLiquidNotifs) Modifier.liquidGlass(config, RoundedCornerShape(22.dp))
                                        else Modifier.clip(RoundedCornerShape(22.dp)).background(Color(0x9E141820)).border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                                    )
                                    .padding(13.dp)
                            ) {
                                Text(notif.appName, color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                if (config.hideLockNotificationContent) {
                                    Text(
                                        text = if (bn) "🔒 নোটিফিকেশন কন্টেন্ট লুকানো আছে" else "🔒 Notification content hidden",
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                } else {
                                    Text(notif.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    if (notif.text.isNotEmpty()) {
                                        Text(notif.text, color = Color.White.copy(alpha = 0.82f), fontSize = 11.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom: In-Display Real Fingerprint Sensor + Customizable Liquid Glass Corner Shortcuts
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    InDisplayFingerprintSensor(
                        style = config.fingerprintStyle,
                        active = fpBurstActive || fpVerifiedUnlock,
                        onTrigger = { triggerRealFingerprintAuth() }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LockCornerShortcutButton(
                            shortcutId = config.lockLeftShortcut,
                            torchOn = torchOn,
                            config = config,
                            onClick = { invokeShortcut(config.lockLeftShortcut) }
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                if (config.lockScreenRequireAuth) showPinPad = true else onUnlock()
                            }
                        ) {
                            Text(
                                text = if (bn) "↑ ওপরে টেনে আনলক / পিন" else "↑ Swipe up to unlock",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.7f))
                            )
                        }

                        LockCornerShortcutButton(
                            shortcutId = config.lockRightShortcut,
                            torchOn = torchOn,
                            config = config,
                            onClick = { invokeShortcut(config.lockRightShortcut) }
                        )
                    }
                }
            }
        }

        // Smooth Swipe-Up PIN Passcode Overlay on Lock Screen
        AnimatedVisibility(
            visible = showPinPad,
            enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            AppLockAuthOverlay(
                title = if (bn) "BharatOS স্ক্রিন লক" else "BharatOS Passcode",
                expectedPin = config.appLockPin,
                useBiometric = false,
                lang = config.language,
                onUnlocked = {
                    showPinPad = false
                    fpVerifiedUnlock = true
                },
                onDismiss = { showPinPad = false }
            )
        }
    }
}

@Composable
fun RenderLockClockDisplay(
    style: LockClockStyle,
    timeText: String,
    sizeSp: Int,
    clockColor: Color
) {
    val sz = sizeSp.coerceIn(36, 108)
    when (style) {
        LockClockStyle.NOTHING_DOT -> {
            DotMatrixCanvas(
                text = timeText,
                dotColor = clockColor,
                modifier = Modifier.width((sz * 2.9f).dp).height((sz * 0.92f).dp)
            )
        }
        LockClockStyle.VINTAGE_ROMAN -> {
            val parts = timeText.split(":")
            val hr = parts.getOrNull(0)?.toIntOrNull() ?: 12
            val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val romanHr = toRomanClockNumeral(if (hr == 0) 12 else if (hr > 12) hr - 12 else hr)
            val displayCol = if (clockColor == Color.White) Color(0xFFFFE08A) else clockColor
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$romanHr : ${String.format("%02d", min)}",
                    color = displayCol,
                    fontSize = (sz * 0.72f).coerceIn(32f, 76f).sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "MDCCCLVII • $timeText",
                    color = HeritageAntiqueGold.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
            }
        }
        LockClockStyle.SERIF_CLASSIC -> {
            Text(
                text = timeText,
                color = clockColor,
                fontSize = sz.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-2).sp
            )
        }
        LockClockStyle.THIN_ELEGANT -> {
            Text(
                text = timeText,
                color = clockColor,
                fontSize = sz.sp,
                fontWeight = FontWeight.ExtraLight,
                letterSpacing = 2.sp
            )
        }
        LockClockStyle.CONDENSED_POSTER -> {
            Text(
                text = timeText,
                color = clockColor,
                fontSize = (sz + 4).sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                letterSpacing = (-4).sp
            )
        }
        LockClockStyle.ROUNDED_BUBBLE -> {
            Text(
                text = timeText,
                color = clockColor,
                fontSize = sz.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Cursive,
                letterSpacing = 1.sp
            )
        }
        LockClockStyle.IOS_BOLD -> {
            Text(
                text = timeText,
                color = clockColor,
                fontSize = sz.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-3).sp
            )
        }
    }
}

private fun toRomanClockNumeral(n: Int): String = when (n) {
    1 -> "I"; 2 -> "II"; 3 -> "III"; 4 -> "IV"; 5 -> "V"; 6 -> "VI"
    7 -> "VII"; 8 -> "VIII"; 9 -> "IX"; 10 -> "X"; 11 -> "XI"; else -> "XII"
}

@Composable
private fun LockCornerShortcutButton(
    shortcutId: String,
    torchOn: Boolean,
    config: LauncherConfig,
    onClick: () -> Unit
) {
    if (shortcutId == "none") {
        Spacer(Modifier.size(48.dp))
        return
    }
    val active = shortcutId == "torch" && torchOn
    val icon = when (shortcutId) {
        "torch" -> Icons.Rounded.FlashlightOn
        "camera" -> Icons.Rounded.CameraAlt
        "phone" -> Icons.Rounded.Call
        "calculator" -> Icons.Rounded.Calculate
        "store" -> Icons.Rounded.Storefront
        "notes" -> Icons.Rounded.EditNote
        else -> Icons.Rounded.CameraAlt
    }
    Box(
        modifier = Modifier
            .size(50.dp)
            .then(
                if (active) Modifier.clip(CircleShape).background(Color.White)
                else Modifier.liquidGlass(config, CircleShape)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = shortcutId, tint = if (active) Color.Black else Color.White, modifier = Modifier.size(22.dp))
    }
}

/** Interactive In-Display Fingerprint Animation Pad (4 Flagship Effects). */
@Composable
fun InDisplayFingerprintSensor(
    style: FingerprintStyle,
    active: Boolean,
    onTrigger: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "fp_idle")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "fp_pulse"
    )
    val burst by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "fp_burst"
    )

    Box(
        modifier = Modifier
            .size(136.dp)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTrigger() }, onPress = { onTrigger() })
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val baseR = size.minDimension * 0.25f
            val waveR = baseR + (size.minDimension * 0.24f) * (if (active) burst else pulse)

            when (style) {
                FingerprintStyle.TIRANGA_RIPPLE -> {
                    drawCircle(Color(0xFFFF9933).copy(alpha = (1f - pulse) * 0.7f), radius = waveR, center = c, style = Stroke(4f))
                    drawCircle(Color.White.copy(alpha = (1f - pulse) * 0.55f), radius = waveR * 0.85f, center = c, style = Stroke(3f))
                    drawCircle(Color(0xFF138808).copy(alpha = (1f - pulse) * 0.7f), radius = waveR * 0.70f, center = c, style = Stroke(4f))
                    if (active) {
                        drawCircle(Color(0x66FF9933), radius = baseR + burst * 55f, center = c)
                    }
                }
                FingerprintStyle.NOTHING_DOT -> {
                    val dots = 16
                    val r = baseR + 14f + (if (active) burst * 30f else pulse * 14f)
                    for (i in 0 until dots) {
                        val a = (2 * PI * i) / dots + pulse * 0.6
                        val px = c.x + (r * cos(a)).toFloat()
                        val py = c.y + (r * sin(a)).toFloat()
                        drawCircle(
                            color = if (i % 4 == 0) NothingRed else Color.White.copy(alpha = 0.85f),
                            radius = if (active) 4.5f else 3f,
                            center = Offset(px, py)
                        )
                    }
                }
                FingerprintStyle.IOS_HALO -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x8838BDF8), Color(0x33FFFFFF), Color.Transparent),
                            center = c,
                            radius = waveR + 12f
                        ),
                        radius = waveR + 12f,
                        center = c
                    )
                    drawCircle(Color.White.copy(alpha = 0.75f), radius = baseR + 6f, center = c, style = Stroke(2.5f))
                }
                FingerprintStyle.QUANTUM -> {
                    drawArc(
                        color = Color(0xFF22D3EE),
                        startAngle = pulse * 360f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(c.x - baseR - 14f, c.y - baseR - 14f),
                        size = Size((baseR + 14f) * 2, (baseR + 14f) * 2),
                        style = Stroke(5f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFF34D399),
                        startAngle = -pulse * 360f + 180f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(c.x - baseR - 22f, c.y - baseR - 22f),
                        size = Size((baseR + 22f) * 2, (baseR + 22f) * 2),
                        style = Stroke(4f, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Color(0x990D1117))
                .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Fingerprint,
                contentDescription = "Unlock",
                tint = if (active) Color(0xFF34D399) else Color.White,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

/** Full-Screen Animated Super-Fast Charging Overlay (Triggers on Charger Plug-In or Preview). */
@Composable
fun ChargingAnimationOverlay(
    style: ChargingStyle,
    metrics: DeviceMetrics,
    lang: String,
    onDismiss: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "charge_anim")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "charge_spin"
    )
    val rise by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "charge_rise"
    )

    // Auto-dismiss after 4.5s unless tapped earlier
    LaunchedEffect(Unit) {
        delay(4500L)
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF505070B))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.33f

            // Rising energy particles from bottom USB port
            for (i in 0 until 20) {
                val px = c.x + (((i % 5) - 2) * 26f) + sin(rise * 2 * PI + i).toFloat() * 14f
                val py = size.height - ((rise + i * 0.08f) % 1f) * (size.height * 0.45f)
                val pColor = when (style) {
                    ChargingStyle.LIQUID_WAVE -> if (i % 3 == 0) Color(0xFF34D399) else if (i % 3 == 1) Color(0xFF38BDF8) else Color(0xFFFF9933)
                    ChargingStyle.TIRANGA_TURBO -> if (i % 3 == 0) Color(0xFFFF9933) else if (i % 3 == 1) Color.White else Color(0xFF22C55E)
                    ChargingStyle.NOTHING_GLYPH -> if (i % 4 == 0) NothingRed else Color.White
                    ChargingStyle.LIQUID_SURGE -> Color(0xFF38BDF8)
                }
                drawCircle(pColor.copy(alpha = 0.72f), radius = 4f, center = Offset(px, py))
            }

            // Main Turbo Ring / Bottom-Up Liquid Wave
            when (style) {
                ChargingStyle.LIQUID_WAVE -> {
                    // Bottom-up rising dual liquid sine waves + concentric ripple rings
                    val waveBaseY = size.height * (0.86f - (metrics.batteryPct / 100f) * 0.28f)
                    val path1 = Path().apply {
                        moveTo(0f, size.height)
                        var x = 0f
                        while (x <= size.width) {
                            val y = waveBaseY + sin((x / size.width) * 4 * PI + rise * 2 * PI).toFloat() * 22f
                            lineTo(x, y)
                            x += 16f
                        }
                        lineTo(size.width, size.height)
                        close()
                    }
                    val path2 = Path().apply {
                        moveTo(0f, size.height)
                        var x = 0f
                        while (x <= size.width) {
                            val y = waveBaseY + 14f + cos((x / size.width) * 3.5 * PI - rise * 2 * PI).toFloat() * 18f
                            lineTo(x, y)
                            x += 16f
                        }
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(
                        path = path1,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x6638BDF8), Color(0x4434D399), Color(0x22FF9933)),
                            startY = waveBaseY - 30f,
                            endY = size.height
                        )
                    )
                    drawPath(
                        path = path2,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x5534D399), Color(0x33138808)),
                            startY = waveBaseY,
                            endY = size.height
                        )
                    )
                    // Expanding concentric ripple rings from bottom USB port
                    for (k in 0..2) {
                        val prog = (rise + k * 0.33f) % 1f
                        val ripR = prog * size.width * 0.65f
                        drawCircle(
                            color = Color(0xFF34D399).copy(alpha = (1f - prog) * 0.52f),
                            radius = ripR,
                            center = Offset(c.x, size.height - 24f),
                            style = Stroke(4f)
                        )
                    }
                    // Center Liquid Turbo Glow Ring
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0x4434D399), Color.Transparent), center = c, radius = r * 1.35f),
                        radius = r * 1.35f,
                        center = c
                    )
                    drawArc(Color(0xFFFF9933), spin, 110f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(10f, cap = StrokeCap.Round))
                    drawArc(Color(0xFF34D399), -spin, 145f, false, Offset(c.x - r + 14f, c.y - r + 14f), Size((r - 14f) * 2, (r - 14f) * 2), style = Stroke(8f, cap = StrokeCap.Round))
                }
                ChargingStyle.TIRANGA_TURBO -> {
                    drawArc(Color(0xFFFF9933), spin, 105f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(12f, cap = StrokeCap.Round))
                    drawArc(Color.White, spin + 120f, 105f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(12f, cap = StrokeCap.Round))
                    drawArc(Color(0xFF138808), spin + 240f, 105f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(12f, cap = StrokeCap.Round))
                }
                ChargingStyle.NOTHING_GLYPH -> {
                    val dots = 32
                    for (i in 0 until dots) {
                        val a = (2 * PI * i) / dots
                        val lit = ((i.toFloat() / dots) <= (metrics.batteryPct / 100f))
                        val dx = c.x + (r * cos(a)).toFloat()
                        val dy = c.y + (r * sin(a)).toFloat()
                        drawCircle(
                            color = if (lit) (if (i == 0) NothingRed else Color.White) else Color.White.copy(alpha = 0.14f),
                            radius = if (lit) 5.5f else 3.5f,
                            center = Offset(dx, dy)
                        )
                    }
                }
                ChargingStyle.LIQUID_SURGE -> {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0x5538BDF8), Color(0x2234D399), Color.Transparent), center = c, radius = r * 1.25f),
                        radius = r * 1.25f,
                        center = c
                    )
                    drawArc(Color(0xFF34D399), -90f, (metrics.batteryPct / 100f) * 360f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(14f, cap = StrokeCap.Round))
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(34.dp))
            Text(
                text = "${metrics.batteryPct}%",
                color = Color.White,
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
            // Live Watts Pill Badge
            val wattsDisplay = if (metrics.chargingWatts >= 0.5f) {
                String.format("%.1f W SuperVOOC", metrics.chargingWatts)
            } else {
                if (lang == "bn") "BharatOS সুপার চার্জিং" else "BharatOS Turbo Charging"
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(Color(0x3334D399))
                    .border(1.dp, Color(0xFF34D399).copy(alpha = 0.65f), RoundedCornerShape(50.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "⚡ $wattsDisplay",
                    color = Color(0xFF34D399),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = String.format("%.1f°C • %s", metrics.batteryTempC, style.label),
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}


/**
 * BharatOS AOD (Always-On) sleep screen: pure-black OLED screen with Dot-Matrix/Light clock,
 * Battery Ring, Custom Owner Text, Notification counter, and Live Music Controls.
 * Double-tap anywhere to wake straight into the BharatOS Lock Screen.
 */
@Composable
fun BharatAodOverlay(
    timeText: String,
    dateText: String,
    batteryPct: Int,
    charging: Boolean,
    showAodClock: Boolean,
    bn: Boolean,
    useDotMatrix: Boolean = false,
    ownerInfo: String = "",
    notifCount: Int = 0,
    liveMedia: LiveMediaState? = null,
    onWake: () -> Unit
) {
    val context = LocalContext.current
    val latestWake by rememberUpdatedState(onWake)
    // Burn-in protection: gently shift the clock every 40s
    var shiftStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(40_000L)
            shiftStep = (shiftStep + 1) % 6
        }
    }
    val offX = listOf(0, 10, -8, 6, -12, 4)[shiftStep]
    val offY = listOf(0, 14, 6, -10, 18, -6)[shiftStep]
    val clockOffsetX by animateDpAsState(offX.dp, tween(1200), label = "aod_x")
    val clockOffsetY by animateDpAsState(offY.dp, tween(1200), label = "aod_y")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { latestWake() })
            }
    ) {
        if (showAodClock) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = clockOffsetX, y = clockOffsetY - 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (useDotMatrix) {
                    DotMatrixCanvas(
                        text = timeText,
                        dotColor = Color.White.copy(alpha = 0.62f),
                        modifier = Modifier.width(210.dp).height(64.dp)
                    )
                } else {
                    Text(
                        text = timeText,
                        color = Color.White.copy(alpha = 0.60f),
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp
                    )
                }
                Text(
                    text = dateText,
                    color = Color.White.copy(alpha = 0.44f),
                    fontSize = 14.sp
                )
                if (ownerInfo.isNotBlank()) {
                    Text(
                        text = ownerInfo,
                        color = Color(0xFFFFB266).copy(alpha = 0.56f),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // OLED Circular Battery Ring + Notification Icon Counter
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val ringColor = if (charging) Color(0xFF34D399) else Color(0xFFFF9933)
                            drawCircle(Color.White.copy(alpha = 0.14f), style = Stroke(3.dp.toPx()))
                            drawArc(
                                color = ringColor.copy(alpha = 0.72f),
                                startAngle = -90f,
                                sweepAngle = (batteryPct.coerceIn(0, 100) / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            "$batteryPct%",
                            color = Color.White.copy(alpha = 0.58f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (notifCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Rounded.Notifications, null, tint = Color(0xFFFFB266).copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
                            Text("$notifCount", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                // AOD Music Player Controls (Play/Pause/Skip right on Always-On Display!)
                if (liveMedia?.hasActiveSession == true) {
                    Column(
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = liveMedia.title.ifBlank { "Now Playing" },
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.SkipPrevious, null, tint = Color.White.copy(alpha = 0.62f),
                                modifier = Modifier.size(22.dp).clickable {
                                    if (!LiveMediaAndNotifBus.skipPrevious()) DeviceSystemHelper.sendMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                                }
                            )
                            Icon(
                                if (liveMedia.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(26.dp).clickable {
                                    if (!LiveMediaAndNotifBus.playPause()) DeviceSystemHelper.sendMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                                }
                            )
                            Icon(
                                Icons.Rounded.SkipNext, null, tint = Color.White.copy(alpha = 0.62f),
                                modifier = Modifier.size(22.dp).clickable {
                                    if (!LiveMediaAndNotifBus.skipNext()) DeviceSystemHelper.sendMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
                                }
                            )
                        }
                    }
                }
            }
            Text(
                text = if (bn) "ডাবল ট্যাপ করে স্ক্রিন অন করুন" else "Double-tap to wake",
                color = Color.White.copy(alpha = 0.24f),
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 28.dp)
            )
        }
    }
}

/**
 * 120Hz Tiranga Liquid Boot Animation Overlay (matches AOSP bootanimation.zip!):
 * Displays on cold boot or 1-tap Preview in Settings.
 */
@Composable
fun BharatBootAnimationOverlay(
    bn: Boolean,
    onFinish: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "boot_ring")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "boot_spin"
    )
    var reveal by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (reveal) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 260f),
        label = "boot_scale"
    )

    LaunchedEffect(Unit) {
        reveal = true
        delay(1750L)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04060B))
            .clickable { onFinish() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
        ) {
            Box(modifier = Modifier.size(156.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 10.dp.toPx()
                    val pad = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    drawArc(Color(0xFFFF9933), startAngle = spin, sweepAngle = 110f, useCenter = false, topLeft = Offset(pad, pad), size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                    drawArc(Color(0xFFF5F7FF), startAngle = spin + 120f, sweepAngle = 110f, useCenter = false, topLeft = Offset(pad, pad), size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                    drawArc(Color(0xFF138808), startAngle = spin + 240f, sweepAngle = 110f, useCenter = false, topLeft = Offset(pad, pad), size = arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))

                    // Inner Ashoka Chakra (24 spokes)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.24f
                    drawCircle(Color(0xFF38BDF8), radius = r, center = Offset(cx, cy), style = Stroke(2.2.dp.toPx()))
                    for (k in 0 until 24) {
                        val a = Math.toRadians((k * 15.0) - (spin * 0.5))
                        drawLine(
                            color = Color(0xFF38BDF8).copy(alpha = 0.85f),
                            start = Offset(cx, cy),
                            end = Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat()),
                            strokeWidth = 1.4.dp.toPx()
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("BHARAT OS", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                Text("2.0 • TIRANGA EDITION", color = Color(0xFFFFB266), fontSize = 11.sp, fontFamily = FontFamily.Monospace, letterSpacing = 2.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    if (bn) "AOSP ARM64 কোর • 120Hz লিকুইড ইঞ্জিন" else "AOSP ARM64 CORE • 120Hz LIQUID ENGINE",
                    color = Color.White.copy(alpha = 0.42f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

/**
 * OnePlus OxygenOS Zen Mode Overlay:
 * Deep distraction-free focus session with breathing pulse, live countdown & emergency call shortcut.
 */
@Composable
fun OxygenZenModeOverlay(
    config: LauncherConfig,
    onOpenEmergencyDialer: () -> Unit,
    onDismiss: () -> Unit
) {
    val bn = config.language == "bn"
    var running by remember { mutableStateOf(false) }
    var selectedMin by remember { mutableIntStateOf(15) }
    var remainingSec by remember { mutableIntStateOf(15 * 60) }

    LaunchedEffect(running) {
        if (running) {
            while (running && remainingSec > 0) {
                delay(1000L)
                remainingSec--
            }
            if (remainingSec == 0) {
                running = false
                onDismiss()
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "zen_breath")
    val breath by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A141D), Color(0xFF060B11), Color(0xFF0F1B1A))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("OXYGEN ZEN MODE", color = Color(0xFF34D399), fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable { onDismiss() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(if (bn) "বের হোন" else "Exit Zen", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .graphicsLayer { scaleX = breath; scaleY = breath }
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0x4434D399), Color(0x110A84FF), Color.Transparent)))
                        .border(1.5.dp, Color(0x6634D399), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val m = remainingSec / 60
                    val s = remainingSec % 60
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            String.format("%02d:%02d", m, s),
                            color = Color.White,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            if (running) (if (bn) "গভীর শ্বাস নিন • ফোকাস থাকুন" else "Breathe slowly • Stay Mindful")
                            else (if (bn) "সময় বেছে নিন" else "Select Focus Duration"),
                            color = Color(0xFF34D399),
                            fontSize = 11.sp
                        )
                    }
                }

                if (!running) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(5, 15, 25, 45).forEach { mins ->
                            val sel = selectedMin == mins
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (sel) Color(0xFF34D399) else Color.White.copy(alpha = 0.10f))
                                    .clickable {
                                        selectedMin = mins
                                        remainingSec = mins * 60
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("${mins}m", color = if (sel) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(if (running) Color(0x33EF4444) else Color(0xFF34D399))
                        .clickable { running = !running }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (running) (if (bn) "⏸ জেন সেশন থামান" else "⏸ Pause Zen Session")
                        else (if (bn) "🧘 জেন মোড শুরু করুন" else "🧘 Start Zen Focus"),
                        color = if (running) Color.White else Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    if (bn) "📞 জরুরি কল (Emergency Call)" else "📞 Emergency Call Only",
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onOpenEmergencyDialer() }.padding(6.dp)
                )
            }
        }
    }
}


