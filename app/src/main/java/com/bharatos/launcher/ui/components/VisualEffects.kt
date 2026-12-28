package com.bharatos.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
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
    Color.White,
    Color(0xFFFFB266), // Saffron Glow
    Color(0xFF4ADE80), // Emerald
    Color(0xFFFF4D54), // Nothing Red
    Color(0xFF7DD3FC)  // Ice Blue
)

/** Animated Live Weather + Curated Wallpaper Backdrop for Home & Lock Screen. */
@Composable
fun BharatWallpaperBackdrop(
    style: WallpaperStyle,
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

    val bgBrush = when (style) {
        WallpaperStyle.SYSTEM -> Brush.verticalGradient(listOf(Color(0x38000000), Color(0x52000000)))
        WallpaperStyle.TIRANGA -> Brush.verticalGradient(listOf(Color(0xFF331C0F), Color(0xFF101926), Color(0xFF0A2418)))
        WallpaperStyle.NOTHING -> Brush.verticalGradient(listOf(Color(0xFF141519), Color(0xFF0A0B0D), Color(0xFF1B0B0E)))
        WallpaperStyle.HIMALAYA -> Brush.verticalGradient(listOf(Color(0xFF0D2842), Color(0xFF13243B), Color(0xFF081B22)))
        WallpaperStyle.JAIPUR -> Brush.verticalGradient(listOf(Color(0xFF3B1D12), Color(0xFF23140E), Color(0xFF130D0B)))
        WallpaperStyle.WEATHER_LIVE -> when (weather.condition) {
            WeatherCondition.CLEAR_DAY -> Brush.verticalGradient(listOf(Color(0xFF0B3B66), Color(0xFF13507A), Color(0xFF102A3D)))
            WeatherCondition.CLEAR_NIGHT -> Brush.verticalGradient(listOf(Color(0xFF060B18), Color(0xFF0F1B33), Color(0xFF080D17)))
            WeatherCondition.CLOUDY, WeatherCondition.FOG -> Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF273449), Color(0xFF0F172A)))
            WeatherCondition.RAIN, WeatherCondition.STORM -> Brush.verticalGradient(listOf(Color(0xFF0B1320), Color(0xFF152236), Color(0xFF09101A)))
        }
    }

    Box(modifier = modifier.background(bgBrush)) {
        if (style == WallpaperStyle.WEATHER_LIVE) {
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
    onToggleTorch: () -> Unit,
    onUnlock: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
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
            onSuccess = {
                fpVerifiedUnlock = true
            },
            onFallbackToPin = {
                fpBurstActive = false
                showPinPad = true
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(config.lockScreenRequireAuth, showPinPad) {
                if (showPinPad) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (pullUpY < -90f) {
                            pullUpY = 0f
                            if (config.lockScreenRequireAuth) {
                                showPinPad = true
                            } else {
                                onUnlock()
                            }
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
            style = config.wallpaperStyle,
            weather = weather,
            modifier = Modifier.fillMaxSize()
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
            // Depth Effect Clock Layer (Clock rendered BEFORE foreground depth silhouette!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (fpVerifiedUnlock) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (fpVerifiedUnlock) Color(0xFF34D399) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = dateText,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "• ${weather.tempC}°C",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                when (config.lockClockStyle) {
                    LockClockStyle.NOTHING_DOT -> {
                        DotMatrixCanvas(
                            text = timeText,
                            modifier = Modifier.width(240.dp).height(78.dp)
                        )
                    }
                    LockClockStyle.SERIF_CLASSIC -> {
                        Text(
                            text = timeText,
                            color = clockColor,
                            fontSize = 86.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-2).sp
                        )
                    }
                    LockClockStyle.IOS_BOLD -> {
                        Text(
                            text = timeText,
                            color = clockColor,
                            fontSize = 90.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-3).sp
                        )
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
                Spacer(modifier = Modifier.height(180.dp))

                // Notifications Preview
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (notifications.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0x99141820))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TirangaMiniEmblem(size = 30.dp)
                            Column {
                                Text("BharatOS 2.0 • Tiranga Edition", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (bn) "ফিঙ্গারপ্রিন্ট ম্যাচ করুন বা ওপরে টেনে পিন দিন" else "Match fingerprint or swipe up for passcode",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    } else {
                        notifications.take(2).forEach { notif ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color(0x9E141820))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                                    .padding(13.dp)
                            ) {
                                Text(notif.appName, color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Text(notif.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                if (notif.text.isNotEmpty()) {
                                    Text(notif.text, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Bottom: In-Display Real Fingerprint Sensor + Corner Shortcuts + Swipe Up Hint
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
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (torchOn) Color.White else Color.White.copy(alpha = 0.16f))
                                .clickable { onToggleTorch() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.FlashlightOn,
                                contentDescription = "Torch",
                                tint = if (torchOn) Color.Black else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                if (config.lockScreenRequireAuth) showPinPad = true else onUnlock()
                            }
                        ) {
                            Text(
                                text = if (bn) "↑ ওপরে টেনে আনলক / পিন" else "↑ Swipe up to unlock",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.65f))
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable {
                                    DeviceSystemHelper.openCamera(context)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = "Camera", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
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
                useBiometric = false, // User explicitly swiped up for PIN; FP button inside pad can still trigger Biometric!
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
                    ChargingStyle.TIRANGA_TURBO -> if (i % 3 == 0) Color(0xFFFF9933) else if (i % 3 == 1) Color.White else Color(0xFF22C55E)
                    ChargingStyle.NOTHING_GLYPH -> if (i % 4 == 0) NothingRed else Color.White
                    ChargingStyle.LIQUID_SURGE -> Color(0xFF38BDF8)
                }
                drawCircle(pColor.copy(alpha = 0.72f), radius = 4f, center = Offset(px, py))
            }

            // Main Turbo Ring
            when (style) {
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
            Text(
                text = if (lang == "bn") "BharatOS সুপার চার্জিং" else "BharatOS Turbo Charging",
                color = Color(0xFF34D399),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = String.format("%.1f°C • %s", metrics.batteryTempC, style.label),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
