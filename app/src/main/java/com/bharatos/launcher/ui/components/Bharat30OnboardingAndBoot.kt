package com.bharatos.launcher.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.R
import com.bharatos.launcher.data.*
import com.bharatos.launcher.system.*
import kotlinx.coroutines.delay
import kotlin.math.sin

/**
 * Reusable 120Hz Golden Fire Sparks & Warm Vintage Smoke Particle Layer
 * Used across Welcome Cinema, Post-Update Celebration, Boot Sequence & About 3.0 Banner!
 */
@Composable
fun GoldenEmbersCanvas(
    modifier: Modifier = Modifier,
    sparkCount: Int = 34,
    includeSmoke: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "embers_1857")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Restart),
        label = "ember_tick"
    )
    val smokeDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Reverse),
        label = "smoke_drift"
    )

    Canvas(modifier = modifier) {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)

        // Subtle atmospheric warm bronze/sepia drifting haze
        if (includeSmoke) {
            for (s in 0..3) {
                val sx = w * (0.15f + s * 0.25f) + (smokeDrift - 0.5f) * 65f * (if (s % 2 == 0) 1f else -1f)
                val sy = h * (0.58f + (s % 2) * 0.22f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color(0x22D4AF37),
                            Color(0x147A1120),
                            Color.Transparent
                        ),
                        center = Offset(sx, sy),
                        radius = w * 0.42f
                    ),
                    radius = w * 0.42f,
                    center = Offset(sx, sy)
                )
            }
        }

        // Rising golden embers / fire sparks
        for (i in 0 until sparkCount) {
            val seed = (i * 73 + 19) % 100
            val speed = 0.65f + (seed % 5) * 0.18f
            val localT = (progress * speed + seed / 100f) % 1f
            val baseX = ((seed * 37) % 100) / 100f * w
            val sway = sin((localT * 6.283f + i).toDouble()).toFloat() * (14f + (seed % 18))
            val x = (baseX + sway).coerceIn(0f, w)
            val y = h * (1.05f - localT * 1.15f)
            val alpha = when {
                localT < 0.15f -> localT / 0.15f
                localT > 0.78f -> (1f - localT) / 0.22f
                else -> 1f
            }.coerceIn(0f, 1f)
            val radius = (1.6f + (seed % 4) * 1.15f) * (1f - localT * 0.35f)
            val color = when (i % 3) {
                0 -> Color(0xFFFFD97D)
                1 -> Color(0xFFFF9933)
                else -> Color(0xFFD4AF37)
            }
            drawCircle(color = color.copy(alpha = alpha * 0.28f), radius = radius * 3.2f, center = Offset(x, y))
            drawCircle(color = color.copy(alpha = alpha * 0.92f), radius = radius, center = Offset(x, y))
        }
    }
}

/**
 * 0.1 — First-Time Download & Setup Wizard (Bharat OS 3.0 — 1857 Sepoy Mutiny Edition):
 * Step 0: Cinematic 1857 Rebellion Welcome Animation + Golden Sparks
 * Step 1: Language Picker (bn / hi / en / ta)
 * Step 2: 1857 Sepoy Mutiny Intro Slide (with Skip)
 * Step 3: Theme Preset Picker (1857 Heritage Dark / Heritage Light / Hybrid Modern)
 * Step 4: Permissions & 120Hz Quick Setup
 * Step 5: Restore .bharatos Backup OR Start Fresh
 */
@Composable
fun Bharat30FirstTimeSetupWizard(
    config: LauncherConfig,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onComplete: (LauncherConfig) -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var workingCfg by remember(config) { mutableStateOf(config) }
    var bridgeRev by remember { mutableIntStateOf(0) }
    val bn = workingCfg.language == "bn"
    val bridge = remember(bridgeRev) { BharatSystemBridge.readStatus(context) }

    val backupImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val restored = LauncherPrefs(context).importBackupJson(json)
                if (restored != null) {
                    val finalized = restored.copy(
                        firstLaunchCompleted = true,
                        lastSeenVersionCode = OtaUpdateManager.currentVersionCode(context)
                    )
                    onUpdateConfig(finalized)
                    onComplete(finalized)
                    Toast.makeText(context, if (bn) "✓ .bharatos ব্যাকআপ রিস্টোর সম্পন্ন!" else "✓ .bharatos Backup Restored!", Toast.LENGTH_LONG).show()
                }
            } catch (_: Throwable) {
                Toast.makeText(context, if (bn) "ব্যাকআপ ফাইল পড়া যায়নি" else "Could not read backup file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val goldBrush = Brush.horizontalGradient(listOf(Color(0xFFFFE599), HeritageAntiqueGold, Color(0xFFFFB266)))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HeritageDeepCharcoal)
    ) {
        // Subtle 1857 historical cinema backdrop behind wizard
        Image(
            painter = painterResource(id = R.drawable.bg_1857_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (step == 0) 0.56f else 0.22f }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xB8080608),
                            Color(0x9920090E),
                            Color(0xEE090709)
                        )
                    )
                )
        )
        GoldenEmbersCanvas(
            modifier = Modifier.fillMaxSize(),
            sparkCount = if (step == 0) 42 else 22
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top progress indicator + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0..5) {
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(if (i == step) 26.dp else 10.dp)
                                .clip(CircleShape)
                                .background(if (i <= step) HeritageAntiqueGold else Color.White.copy(alpha = 0.22f))
                        )
                    }
                }
                if (step > 0) {
                    Text(
                        text = if (bn) "স্কিপ করুন" else "Skip",
                        color = HeritageAntiqueGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                val done = workingCfg.copy(firstLaunchCompleted = true, lastSeenVersionCode = 18)
                                onUpdateConfig(done)
                                onComplete(done)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Center Step Content
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (slideInHorizontally(tween(320)) { it / 3 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(260)) { -it / 4 } + fadeOut(tween(200)))
                },
                modifier = Modifier.weight(1f),
                label = "wizard_step"
            ) { cur ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (cur) {
                        // STEP 0: Cinematic 1857 Welcome Animation
                        0 -> {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(HeritageRoyalMaroon.copy(alpha = 0.72f))
                                    .border(1.dp, HeritageAntiqueGold.copy(alpha = 0.75f), RoundedCornerShape(50.dp))
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "KRANTI 1857 • FIRST WAR OF INDEPENDENCE",
                                    color = Color(0xFFFFE599),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.4.sp
                                )
                            }
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = "স্বাগতম • Welcome",
                                color = Color(0xFFF3E6CE),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Serif
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Bharat OS 3.0",
                                style = TextStyle(
                                    brush = goldBrush,
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Serif,
                                    letterSpacing = 1.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Kranti 1857\nক্রান্তি ১৮৫৭ এডিশন",
                                color = Color(0xFFFFD97D),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = if (bn) "১৮৫৭ সালের বীর শহীদদের স্মরণে নির্মিত ১২০Hz লিকুইড গ্লাস, ১৪টি নিজস্ব অ্যাপ ও সুপার-এক্সপ্যান্ডেড কন্ট্রোল সেন্টারসহ সম্পূর্ণ নতুন Bharat OS 3.0 — Kranti 1857!"
                                else "Built in tribute to India's 1857 heroes — featuring 120Hz Spring Physics, 14 Native Apps, 11 Hybrid OS Presets & Super-Expanded Control Center.",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )
                        }

                        // STEP 1: Language Picker
                        1 -> {
                            Text(
                                text = "ভাষা নির্বাচন করুন • Select Language",
                                color = HeritageAntiqueGold,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    Triple("bn", "বাংলা (Bengali)", "স্বাগতম ভারত ওএস ৩.০ • Kranti 1857"),
                                    Triple("hi", "हिन्दी (Hindi)", "भारत ओएस 3.0 • क्रांति 1857"),
                                    Triple("en", "English (India)", "Welcome to Bharat OS 3.0 • Kranti 1857"),
                                    Triple("ta", "தமிழ் (Tamil)", "பாரத் ஓஎஸ் 3.0 • Kranti 1857")
                                ).forEach { (code, title, sub) ->
                                    val sel = workingCfg.language == code
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(if (sel) HeritageRoyalMaroon.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.08f))
                                            .border(1.5.dp, if (sel) HeritageAntiqueGold else Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                                            .clickable {
                                                workingCfg = workingCfg.copy(language = code)
                                                onUpdateConfig(workingCfg)
                                            }
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                            Text(sub, color = HeritageAntiqueGold.copy(alpha = 0.85f), fontSize = 12.sp)
                                        }
                                        if (sel) Icon(Icons.Rounded.CheckCircle, null, tint = HeritageAntiqueGold)
                                    }
                                }
                            }
                        }

                        // STEP 2: Kranti 1857 Intro Slide
                        2 -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Color(0xCC170C10))
                                    .border(1.2.dp, HeritageAntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.bg_1857_banner),
                                    contentDescription = "Kranti 1857",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(145.dp).clip(RoundedCornerShape(18.dp))
                                )
                                Text(
                                    text = if (bn) "Kranti 1857 — ভারতের প্রথম স্বাধীনতা সংগ্রাম" else "Kranti 1857 — India's First War of Independence",
                                    color = HeritageAntiqueGold,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Serif
                                )
                                Text(
                                    text = if (bn)
                                        "১৮৫৭ সালের ২৯ মার্চ ব্যারাকপুরে মঙ্গল পাণ্ডের বিদ্রোহ এবং ১০ মে মিরাটের গণঅভ্যুত্থানের মধ্য দিয়ে ভারতের স্বাধীনতা সংগ্রামের সূচনা হয়। রানি লক্ষ্মীবাই, বাহাদুর শাহ জাফর, নানা সাহেব, তাঁতিয়া তোপি ও কুঁয়ার সিং-এর বীরত্ব ১৮৫৮ সালে ইস্ট ইন্ডিয়া কোম্পানির শাসনের অবসান ঘটায়।\n\nBharat OS 3.0 সেই ঐতিহ্য, আত্মমর্যাদা এবং আধুনিক ১২০Hz প্রযুক্তির মেলবন্ধন।"
                                    else
                                        "Sparked by Mangal Pandey in Barrackpore (March 29, 1857) and Meerut (May 10, 1857), the uprising united heroes like Rani Lakshmibai, Bahadur Shah Zafar, Nana Saheb, Tatya Tope & Kunwar Singh—ending East India Company rule in 1858.\n\nBharat OS 3.0 unites this proud heritage with 120Hz flagship craftsmanship.",
                                    color = Color(0xFFF3E6CE).copy(alpha = 0.9f),
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }

                        // STEP 3: Theme Preset Picker (Heritage Dark / Heritage Light / Hybrid Modern)
                        3 -> {
                            Text(
                                text = if (bn) "আপনার পছন্দের থিম বেছে নিন" else "Choose Your Signature Theme",
                                color = HeritageAntiqueGold,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    Triple(OsLookPreset.HERITAGE_1857_DARK, if (bn) "🏛️ ১৮৫৭ হেরিটেজ ডার্ক (প্রস্তাবিত)" else "🏛️ 1857 Heritage Dark (Signature)", if (bn) "চারকোল ব্ল্যাক + অ্যান্টিক গোল্ড + রয়্যাল মেরুন + ব্রোঞ্জ আইকন" else "Deep Charcoal + Antique Gold + Royal Maroon + Bronze Icons"),
                                    Triple(OsLookPreset.HERITAGE_1857_LIGHT, if (bn) "📜 ১৮৫৭ হেরিটেজ লাইট" else "📜 1857 Heritage Light", if (bn) "পুরোনো পার্চমেন্ট ক্রিম + উজ্জ্বল ব্রোঞ্জ + ভিন্টেজ ক্লক" else "Warm Parchment Cream + Burnished Bronze + Vintage Clock"),
                                    Triple(OsLookPreset.HYBRID, if (bn) "🌐 হাইব্রিড মডার্ন (iOS × HyperOS)" else "🌐 Hybrid Modern (iOS × HyperOS)", if (bn) "মডার্ন ফ্রস্টেড লিকুইড গ্লাস ও ভাইব্রেন্ট আইকন" else "Modern Frosted Liquid Glass & Vibrant Flagship Icons")
                                ).forEach { (preset, title, desc) ->
                                    val sel = workingCfg.osLookPreset == preset
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(if (sel) HeritageRoyalMaroon.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.08f))
                                            .border(1.5.dp, if (sel) HeritageAntiqueGold else Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                                            .clickable {
                                                workingCfg = HybridDesignEngine.applyPreset(workingCfg, preset)
                                                onUpdateConfig(workingCfg)
                                            }
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                            if (sel) Icon(Icons.Rounded.CheckCircle, null, tint = HeritageAntiqueGold)
                                        }
                                        Text(desc, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        // STEP 4: Permissions & 120Hz Quick Setup
                        4 -> {
                            Text(
                                text = if (bn) "পারমিশন ও ১২০Hz স্মুথ সেটআপ" else "Permissions & 120Hz Setup",
                                color = HeritageAntiqueGold,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White.copy(alpha = 0.09f))
                                        .border(1.dp, HeritageAntiqueGold.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(if (bn) "⚡ ১২০Hz সুপার স্মুথ রিফ্রেশ রেট" else "⚡ 120Hz Super Smooth Engine", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(if (bn) "স্প্রিং ফিজিক্স ও জিরো-ল্যাগ ব্লার সক্রিয়" else "Spring Physics & Zero-Lag Blur active", color = Color(0xFF34D399), fontSize = 11.sp)
                                    }
                                    Switch(
                                        checked = workingCfg.highRefreshRate120Hz,
                                        onCheckedChange = {
                                            workingCfg = workingCfg.copy(highRefreshRate120Hz = it)
                                            onUpdateConfig(workingCfg)
                                        }
                                    )
                                }
                                listOf(
                                    Triple(if (bn) "Accessibility (ডাবল ট্যাপ লক)" else "Accessibility (Hardware Lock)", bridge.accessibilityActive) { BharatLockAccessibilityService.openAccessibilitySettings(context) },
                                    Triple(if (bn) "Write Settings (ডিরেক্ট ব্রাইটনেস/রোটেট)" else "Write Settings (Direct Bright/Rotate)", bridge.writeSettingsGranted) { BharatSystemBridge.openWriteSettings(context) },
                                    Triple(if (bn) "Notification Listener (মিডিয়া/অ্যালার্ট)" else "Notification Listener (Media/Alerts)", bridge.notifListenerActive) { LiveMediaAndNotifBus.openListenerSettings(context) }
                                ).forEach { (lbl, ok, action) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .clickable { action(); bridgeRev++ }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(lbl, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        Text(
                                            if (ok) "✓ Active" else (if (bn) "চালু করুন" else "Grant"),
                                            color = if (ok) Color(0xFF34D399) else HeritageAntiqueGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // STEP 5: Backup Restore or Start Fresh
                        else -> {
                            Icon(Icons.Rounded.Verified, null, tint = HeritageAntiqueGold, modifier = Modifier.size(58.dp))
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (bn) "Bharat OS 3.0 সম্পূর্ণ প্রস্তুত!" else "Bharat OS 3.0 is Ready!",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (bn) "আপনার আগের .bharatos ব্যাকআপ ফাইল রিস্টোর করতে পারেন, অথবা নতুন করে শুরু করুন।" else "Restore a previous .bharatos backup snapshot or start fresh right now.",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(22.dp))
                            OutlinedButton(
                                onClick = { backupImporter.launch(arrayOf("*/*")) },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Icon(Icons.Rounded.CloudDownload, null, tint = HeritageAntiqueGold)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (bn) ".bharatos ব্যাকআপ রিস্টোর করুন" else "Restore .bharatos Backup",
                                    color = HeritageAntiqueGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step-- },
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(if (bn) "পিছনে" else "Back", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = {
                        if (step < 5) {
                            step++
                        } else {
                            val finalized = workingCfg.copy(
                                firstLaunchCompleted = true,
                                lastSeenVersionCode = OtaUpdateManager.currentVersionCode(context)
                            )
                            onUpdateConfig(finalized)
                            onComplete(finalized)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HeritageAntiqueGold),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Text(
                        text = when (step) {
                            0 -> if (bn) "শুরু করুন • Get Started" else "Get Started"
                            5 -> if (bn) "🚀 নতুন করে শুরু করুন (Start Fresh)" else "🚀 Start Fresh → Home Screen"
                            else -> if (bn) "পরবর্তী →" else "Continue →"
                        },
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * 0.2 — Post-Update Celebration Animation (Runs automatically ONCE after upgrading to v3.0 Kranti 1857!):
 * Replays Kranti 1857 cinema + golden sparks + metallic progress bar -> Home Screen.
 */
@Composable
fun Bharat30PostUpdateCelebration(
    bn: Boolean,
    onDone: () -> Unit
) {
    var progressTarget by remember { mutableFloatStateOf(0f) }
    val smoothProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(2500, easing = FastOutSlowInEasing),
        label = "v3_update_prog"
    )
    val goldBrush = Brush.horizontalGradient(listOf(Color(0xFFFFE599), HeritageAntiqueGold, Color(0xFFFF9933)))

    LaunchedEffect(Unit) {
        progressTarget = 1f
        delay(2900L)
        onDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HeritageDeepCharcoal)
            .clickable { onDone() },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_1857_banner),
            contentDescription = "Kranti 1857",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.52f }
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xB3090608), Color(0x88320A10), Color(0xEE080608)))
            )
        )
        GoldenEmbersCanvas(modifier = Modifier.fillMaxSize(), sparkCount = 46)

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(HeritageRoyalMaroon.copy(alpha = 0.85f))
                    .border(1.2.dp, HeritageAntiqueGold, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text("✨ UPDATE COMPLETE • KRANTI 1857", color = Color(0xFFFFE599), fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                text = "Bharat OS 3.0",
                style = TextStyle(brush = goldBrush, fontSize = 42.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif),
                textAlign = TextAlign.Center
            )
            Text(
                text = if (bn) "Bharat OS 3.0 আপডেট সম্পন্ন হয়েছে — Kranti 1857 (ক্রান্তি ১৮৫৭)"
                else "Bharat OS 3.0 Update Complete — Kranti 1857 Edition",
                color = Color(0xFFF3E6CE),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(smoothProgress.coerceIn(0.02f, 1f))
                        .clip(CircleShape)
                        .background(goldBrush)
                )
            }
            Text(
                text = "${(smoothProgress * 100).toInt()}% • ${if (bn) "১২০Hz Kranti 1857 ইঞ্জিন প্রস্তুত হচ্ছে..." else "Optimizing 120Hz Kranti 1857 Engine..."}",
                color = HeritageAntiqueGold,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

/**
 * 0.3 — Minimal 3.0 Restart / Boot Sequence:
 * Pure dark screen -> glowing Metallic Gold "Bharat OS" with golden fire sparks
 * -> compact smooth 120Hz liquid loading bar directly below -> enters Home/Lock Screen!
 */
@Composable
fun Bharat30RestartBootAnimation(
    bn: Boolean,
    onFinish: () -> Unit
) {
    var loadTarget by remember { mutableFloatStateOf(0f) }
    val loadProg by animateFloatAsState(
        targetValue = loadTarget,
        animationSpec = tween(1550, easing = FastOutSlowInEasing),
        label = "boot30_load"
    )
    val glowPulse by rememberInfiniteTransition(label = "boot30_glow").animateFloat(
        initialValue = 0.85f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "glow_scale"
    )
    val goldBrush = Brush.horizontalGradient(listOf(Color(0xFFFFE599), HeritageAntiqueGold, Color(0xFFFF9933)))

    LaunchedEffect(Unit) {
        loadTarget = 1f
        delay(1750L)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040305))
            .clickable { onFinish() },
        contentAlignment = Alignment.Center
    ) {
        GoldenEmbersCanvas(modifier = Modifier.fillMaxSize(), sparkCount = 28, includeSmoke = false)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Bharat OS",
                style = TextStyle(
                    brush = goldBrush,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.sp
                ),
                modifier = Modifier.graphicsLayer { scaleX = glowPulse; scaleY = glowPulse }
            )
            // Compact 120Hz Liquid Loading Pill directly under "Bharat OS"
            Box(
                modifier = Modifier
                    .width(142.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(loadProg.coerceIn(0.05f, 1f))
                        .clip(CircleShape)
                        .background(goldBrush)
                )
            }
            Text(
                text = if (bn) "৩.০ • KRANTI 1857 (ক্রান্তি ১৮৫৭)" else "3.0 • KRANTI 1857 EDITION",
                color = HeritageAntiqueGold.copy(alpha = 0.72f),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.6.sp
            )
        }
    }
}

/**
 * Interactive Kranti 1857 Mini-Timeline Easter Egg (7 taps on "3.0" in About Bharat OS!)
 */
@Composable
fun SepoyMutiny1857TimelineDialog(
    bn: Boolean,
    onDismiss: () -> Unit
) {
    val events = remember(bn) {
        listOf(
            Triple("২৯ মার্চ ১৮৫৭", "ব্যারাকপুর • মঙ্গল পাণ্ডে", if (bn) "৩৪তম বেঙ্গল নেটিভ ইনফ্যান্ট্রির সিপাহী মঙ্গল পাণ্ডে চর্বিযুক্ত এনফিল্ড কার্তুজের বিরুদ্ধে প্রথম বিদ্রোহ ঘোষণা করেন।" else "Sepoy Mangal Pandey of the 34th Bengal Native Infantry ignites the revolt at Barrackpore against greased cartridges."),
            Triple("১০ মে ১৮৫৭", "মিরাট • গণঅভ্যুত্থান", if (bn) "মিরাট সেনানিবাসে সিপাহীরা বিদ্রোহ করে দিল্লির উদ্দেশ্যে যাত্রা শুরু করেন—সারা উত্তর ভারতে সংগ্রাম ছড়িয়ে পড়ে।" else "Sepoys rise in Meerut and march to Delhi, turning localized defiance into a nationwide uprising."),
            Triple("১১ মে ১৮৫৭", "দিল্লি • বাহাদুর শাহ জাফর", if (bn) "বিদ্রোহীরা দিল্লি দখল করে সম্রাট বাহাদুর শাহ জাফরকে স্বাধীন ভারতের প্রতীকী সম্রাট ঘোষণা করেন।" else "Rebels liberate Delhi and proclaim Emperor Bahadur Shah Zafar as the symbolic leader of India."),
            Triple("জুন ১৮৫৭", "কানপুর • নানা সাহেব ও তাঁতিয়া তোপি", if (bn) "কানপুরে নানা সাহেব ও তাঁর বীর সেনাপতি তাঁতিয়া তোপি প্রবল প্রতিরোধ গড়ে তোলেন।" else "Nana Saheb and brilliant strategist Tatya Tope lead fierce resistance across Kanpur and Central India."),
            Triple("জুন ১৮৫৭ – ১৮৫৮", "ঝাঁসি • রানি লক্ষ্মীবাই", if (bn) "স্বত্ববিলোপ নীতির বিরুদ্ধে 'আমি আমার ঝাঁসি দেব না'—রানি লক্ষ্মীবাইয়ের অসীম সাহসিকতা চিরস্মরণীয় হয়ে ওঠে।" else "Rani Lakshmibai defies the Doctrine of Lapse with legendary valor, becoming an eternal icon of freedom."),
            Triple("জুলাই ১৮৫৭ – ১৮৫৮", "বিহার • বীর কুঁয়ার সিং", if (bn) "৮০ বছর বয়সেও জগদীশপুরের বীর কুঁয়ার সিং বিহার ও পূর্ব ভারতে ব্রিটিশ বাহিনীকে পরাস্ত করেন।" else "At age 80, Kunwar Singh of Jagdishpur leads triumphant campaigns across Bihar."),
            Triple("১ নভেম্বর ১৮৫৮", "ঐতিহাসিক পরিণতি • ক্রাউন শাসন", if (bn) "ইস্ট ইন্ডিয়া কোম্পানির শাসনের অবসান ঘটে এবং ১৮৫৭-এর এই সংগ্রামই ভারতের চূড়ান্ত স্বাধীনতা আন্দোলনের ভিত্তি গড়ে দেয়।" else "East India Company rule ends forever (1858); the 1857 uprising lays the foundation for India's modern freedom movement.")
        )
    }
    var expandedIdx by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9050305))
            .clickable { onDismiss() }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1D0C10), Color(0xFF0E0A0C))))
                .border(1.5.dp, HeritageAntiqueGold.copy(alpha = 0.72f), RoundedCornerShape(30.dp))
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("🏛️ KRANTI 1857 ইস্টার এগ টাইমলাইন", color = HeritageAntiqueGold, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Text(if (bn) "Kranti 1857 — ঐতিহাসিক কালক্রম" else "Kranti 1857 — Interactive Timeline", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, null, tint = Color.White)
                }
            }

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                events.forEachIndexed { idx, (date, title, desc) ->
                    val open = expandedIdx == idx
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (open) HeritageRoyalMaroon.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f))
                            .border(1.dp, if (open) HeritageAntiqueGold else Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                            .clickable { expandedIdx = idx }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(date, color = HeritageAntiqueGold, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            Text(if (open) "▲" else "▼", color = HeritageAntiqueGold, fontSize = 10.sp)
                        }
                        Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        if (open) {
                            Text(desc, color = Color(0xFFF3E6CE).copy(alpha = 0.88f), fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }
                }
            }
        }
    }
}
