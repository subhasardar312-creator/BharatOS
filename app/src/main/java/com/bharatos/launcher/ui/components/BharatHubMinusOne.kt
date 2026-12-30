package com.bharatos.launcher.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.BharatSoundEngine
import com.bharatos.launcher.system.DeviceMetrics
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.system.WeatherSnapshot
import com.bharatos.launcher.ui.Strings
import java.text.SimpleDateFormat
import java.util.*

private data class HubHeadline(
    val tag: String,
    val titleEn: String,
    val titleBn: String,
    val sub: String,
    val url: String
)

private val CRICKET_HEADLINES = listOf(
    HubHeadline("LIVE", "IND vs AUS • Border-Gavaskar Test", "ভারত বনাম অস্ট্রেলিয়া • টেস্ট আপডেট", "IND 342/6 • Day 3 Session 2 • Tap for Live Score", "https://www.espncricinfo.com"),
    HubHeadline("IPL", "IPL 2027 Mega Squad & Schedule", "আইপিএল ২০২৭ • টিম আপডেট ও সূচি", "KKR • MI • CSK • RCB • Latest Fixtures", "https://www.iplt20.com"),
    HubHeadline("T20", "Team India T20I Ranking #1", "টি-টোয়েন্টি র‍্যাঙ্কিংয়ে শীর্ষে ভারত", "Suryakumar, Bumrah & Jaiswal lead ICC charts", "https://www.icc-cricket.com")
)

private val NEWS_HEADLINES = listOf(
    HubHeadline("INDIA", "ISRO Gaganyaan Orbital Milestones", "ইসরো গগনযান মিশনে নতুন সাফল্য", "Indigenous crew module tests complete", "https://www.isro.gov.in"),
    HubHeadline("TECH", "UPI Crosses 18 Billion Monthly Txns", "ইউপিআই-তে মাসে ১৮ বিলিয়ন লেনদেন", "Instant offline UPI Lite X expanding nationwide", "https://www.npci.org.in"),
    HubHeadline("AI", "Made-in-India Mobile OS Innovation", "মেড-ইন-ইন্ডিয়া মোবাইল ওএস বিপ্লব", "BharatOS 2.0 Tiranga Edition • Android 17 Ready", "https://news.google.com/topstories?hl=en-IN&gl=IN&ceid=IN:en")
)

/**
 * Minus-One (-1) Screen: Bharat Hub (Left Swipe from Home Screen 1).
 * Includes: One-Tap RAM/Storage Optimizer, Step Counter & Screen Time Tracker,
 * Live India Cricket & News Cards, Quick Notes, Clipboard/Pocket, OCR & Bharat Game Mode!
 */
@Composable
fun BharatHubMinusOneScreen(
    config: LauncherConfig,
    metrics: DeviceMetrics,
    weather: WeatherSnapshot,
    pocketCount: Int,
    onUpdateNote: (String) -> Unit,
    onToggleGrayscaleFocus: () -> Unit,
    onOpenGameMode: () -> Unit,
    onOpenFilePocket: () -> Unit,
    onOpenOcr: () -> Unit,
    onOpenMiniWindow: () -> Unit,
    onOpenSettings: (String?) -> Unit,
    onRefreshMetrics: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val shape = RoundedCornerShape(config.glassCornerRadiusDp.dp)

    var steps by remember { mutableIntStateOf(DailyUsageTracker.getSteps(context)) }
    val screenMins = remember(metrics.batteryPct) { DailyUsageTracker.getTotalScreenMinutes(context) }
    var optimized by remember { mutableStateOf(false) }
    var hubNewsTab by remember { mutableIntStateOf(0) } // 0 = Cricket, 1 = India News
    var noteDraft by remember(config.quickNote) { mutableStateOf(config.quickNote) }

    val ramFreeGb = (metrics.ramTotalGb - metrics.ramUsedGb).coerceAtLeast(0.1f)
    val storageFreeGb = (metrics.storageTotalGb - metrics.storageUsedGb).coerceAtLeast(0.5f)
    val healthScore = if (optimized) 99 else (100 - ((metrics.ramUsedGb / metrics.ramTotalGb.coerceAtLeast(1f)) * 24f).toInt()).coerceIn(66, 96)
    val dateHeader = remember { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "🏛️ ${if (bn) "ভারত হেরিটেজ হাব • ১৮৫৭" else "Bharat Heritage Hub • 1857"}",
                    color = HeritageAntiqueGold,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Serif
                )
                Text(
                    text = "$dateHeader • ${if (bn) weather.city.nameBn else weather.city.nameEn} ${weather.tempC}°C",
                    color = Color(0xFFF3E6CE).copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .liquidGlass(config, CircleShape)
                        .clickable { onOpenSettings("modes") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Tune, null, tint = HeritageAntiqueGold, modifier = Modifier.size(19.dp))
                }
            }
        }

        // 0. 🏛️ 1857 SEPOY MUTINY ANALYTICAL & INTERACTIVE HERITAGE HUB CARD
        var heritageTab by remember { mutableIntStateOf(0) } // 0=Causes, 1=Leaders, 2=Outcomes
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xE6260E14), Color(0xE6140C0E))))
                .border(1.2.dp, HeritageAntiqueGold.copy(alpha = 0.62f), shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(
                        text = if (bn) "Kranti 1857 (ক্রান্তি ১৮৫৭) — বিশ্লেষণ ও ইতিহাস" else "Kranti 1857 — Analysis & History",
                        color = HeritageAntiqueGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        text = if (bn) "ভারতের প্রথম স্বাধীনতা সংগ্রাম (Bharat OS 3.0)" else "India's First War of Independence (Bharat OS 3.0)",
                        color = Color(0xFFF3E6CE).copy(alpha = 0.7f),
                        fontSize = 10.sp
                    )
                }
                Text("১৮৫৭", color = HeritageAntiqueGold, fontSize = 14.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            }

            // 3 Interactive Tabs: Causes | Leaders | Outcomes
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    0 to (if (bn) "মূল কারণ" else "Causes"),
                    1 to (if (bn) "নেতৃত্ব ও কেন্দ্র" else "Leaders"),
                    2 to (if (bn) "ফলাফল" else "Outcomes")
                ).forEach { (idx, lbl) ->
                    val sel = heritageTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (sel) HeritageAntiqueGold else Color.White.copy(alpha = 0.08f))
                            .clickable {
                                BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                heritageTab = idx
                            }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lbl, color = if (sel) Color.Black else Color(0xFFF3E6CE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            when (heritageTab) {
                // Tab 0: Core Causes
                0 -> {
                    listOf(
                        Triple("👑 " + (if (bn) "রাজনৈতিক কারণ" else "Political Cause"), if (bn) "লর্ড ডালহৌসির স্বত্ববিলোপ নীতি (Doctrine of Lapse) ও দেশীয় রাজ্য দখল।" else "Lord Dalhousie's Doctrine of Lapse & annexation of princely states.", Color(0xFFFFD97D)),
                        Triple("🌾 " + (if (bn) "অর্থনৈতিক কারণ" else "Economic Cause"), if (bn) "অতিরিক্ত খাজনা ও কর আরোপ, কৃষকদের চরম দুর্দশা এবং স্থানীয় হস্তশিল্পের ধ্বংস।" else "Heavy land taxation, agrarian distress, and ruin of traditional Indian handicrafts.", Color(0xFFFFB266)),
                        Triple("🕌 " + (if (bn) "সামাজিক ও ধর্মীয় কারণ" else "Social & Cultural Cause"), if (bn) "ভারতীয় ঐতিহ্য, রীতিনীতি ও সংস্কৃতিতে ঔপনিবেশিক হস্তক্ষেপের আশঙ্কা।" else "Widespread fear of interference with Indian customs, traditions & heritage.", Color(0xFF38BDF8)),
                        Triple("🔥 " + (if (bn) "সামরিক ও তাৎক্ষণিক কারণ" else "Military Spark"), if (bn) "নতুন এনফিল্ড রাইফেলের চর্বিযুক্ত কার্তুজ ব্যবহারের বিরুদ্ধে সিপাহীদের বিদ্রোহ।" else "Introduction of greased cartridges for the new Enfield rifle triggering mutiny.", Color(0xFFF87171))
                    ).forEach { (title, body, col) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(title, color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(body, color = Color(0xFFF3E6CE).copy(alpha = 0.88f), fontSize = 11.sp, lineHeight = 15.sp)
                        }
                    }
                }
                // Tab 1: Key Leaders & Centers
                1 -> {
                    listOf(
                        Triple("ব্যারাকপুর ও মিরাট", if (bn) "মঙ্গল পাণ্ডে" else "Mangal Pandey", if (bn) "২৯ মার্চ ১৮৫৭ — বিদ্রোহের প্রথম অগ্নিস্ফুলিঙ্গ" else "29 Mar 1857 — First spark of the uprising"),
                        Triple("ঝাঁসি", if (bn) "রানি লক্ষ্মীবাই" else "Rani Lakshmibai", if (bn) "'আমি আমার ঝাঁসি দেব না' — অদম্য বীরত্ব" else "Legendary commander & eternal icon of courage"),
                        Triple("দিল্লি", if (bn) "বাহাদুর শাহ জাফর" else "Bahadur Shah Zafar", if (bn) "ঐক্যবদ্ধ ভারতের প্রতীকী সম্রাট" else "Symbolic Emperor of unified Indian resistance"),
                        Triple("কানপুর", if (bn) "নানা সাহেব ও তাঁতিয়া তোপি" else "Nana Saheb & Tatya Tope", if (bn) "কানপুর ও মধ্য ভারতে রণকৌশলী প্রতিরোধ" else "Brilliant guerrilla leadership across Central India"),
                        Triple("বিহার (জগদীশপুর)", if (bn) "বীর কুঁয়ার সিং" else "Kunwar Singh", if (bn) "৮০ বছর বয়সেও পূর্ব ভারতে অজেয় নেতৃত্ব" else "Undefeated octogenarian hero of Bihar")
                    ).forEach { (center, leader, note) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(leader, color = HeritageAntiqueGold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                Text(note, color = Color(0xFFF3E6CE).copy(alpha = 0.78f), fontSize = 10.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(HeritageRoyalMaroon.copy(alpha = 0.75f))
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(center, color = Color(0xFFFFE599), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                // Tab 2: Historical Outcomes & Legacy
                else -> {
                    listOf(
                        "📜 " + (if (bn) "১৮৫৮ সালে ইস্ট ইন্ডিয়া কোম্পানির শাসনের চিরস্থায়ী অবসান ঘটে এবং ব্রিটিশ ক্রাউনের সরাসরি শাসন শুরু হয়।" else "Ended East India Company rule forever in 1858, transferring governance directly to the British Crown."),
                        "🇮🇳 " + (if (bn) "হিন্দু-মুসলিম ঐক্য ও সম্মিলিত জাতীয়তাবাদের প্রথম ঐতিহাসিক নিদর্শন হিসেবে ১৮৫৭-এর বিদ্রোহ ভারতের বৃহত্তর স্বাধীনতা আন্দোলনের দৃঢ় ভিত্তি গড়ে দিয়েছিল।" else "Laid the enduring moral & nationalist foundation for India's unified 20th-century independence movement."),
                        "⚔️ " + (if (bn) "মঙ্গল পাণ্ডে, রানি লক্ষ্মীবাই ও বীর শহীদদের আত্মত্যাগ আজও প্রতিটি ভারতীয়র অনুপ্রেরণা।" else "The sacrifice of Mangal Pandey, Rani Lakshmibai & countless martyrs continues to inspire every generation.")
                    ).forEach { point ->
                        Text(
                            text = point,
                            color = Color(0xFFF3E6CE).copy(alpha = 0.90f),
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(10.dp)
                        )
                    }
                }
            }
        }

        // 1. One-Tap Storage & RAM Cleaner Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(config, shape)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.size(74.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, style = stroke)
                    drawArc(
                        brush = Brush.sweepGradient(listOf(Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFFF9933), Color(0xFF34D399))),
                        startAngle = -90f,
                        sweepAngle = (healthScore / 100f) * 360f,
                        useCenter = false,
                        style = stroke
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$healthScore%", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                    Text("RAM", color = Color(0xFF34D399), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (bn) "স্টোরেজ ও RAM ক্লিনার" else "Storage & RAM Cleaner",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    String.format("RAM %.1f/%.0f GB • %.1f°C", ramFreeGb, metrics.ramTotalGb, metrics.batteryTempC),
                    color = Color(0xFF38BDF8),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    String.format("%s: %.0f GB Free • %s", if (bn) "স্টোরেজ" else "Storage", storageFreeGb, metrics.netSpeedText),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (optimized) Color(0xFF138808) else Color(0xFFFF9933))
                    .clickable {
                        System.gc()
                        optimized = true
                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                        if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 16L)
                        onRefreshMetrics()
                        Toast.makeText(context, if (bn) "✨ RAM ও স্টোরেজ ক্লিন সম্পন্ন!" else "✨ RAM & Storage Boosted!", Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    if (optimized) "✓" else (if (bn) "ক্লিন" else "Boost"),
                    color = if (optimized) Color.White else Color.Black,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // 2. Step Counter + Screen Time Tracker (Side-by-Side)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Step Counter
            Column(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlass(config, shape)
                    .clickable {
                        DailyUsageTracker.addSteps(context, 250)
                        steps = DailyUsageTracker.getSteps(context)
                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                    }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Icon(Icons.Rounded.DirectionsWalk, null, tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
                    Text("+250", color = Color(0xFF34D399), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text("$steps", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                Text(if (bn) "আজকের স্টেপস (লক্ষ্য ৬,০০০)" else "Daily Steps (Goal 6k)", color = Color.White.copy(alpha = 0.68f), fontSize = 10.sp)
                LinearProgressIndicator(
                    progress = { (steps / 6000f).coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = Color(0xFF34D399),
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
            }

            // Screen Time & Focus Grayscale
            Column(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlass(config, shape)
                    .clickable { onToggleGrayscaleFocus() }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Icon(Icons.Rounded.HourglassTop, null, tint = Color(0xFFFFB266), modifier = Modifier.size(20.dp))
                    Text(
                        if (config.grayscaleFocusEnabled) "FOCUS" else "NORMAL",
                        color = if (config.grayscaleFocusEnabled) Color(0xFF34D399) else Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                val hrs = screenMins / 60
                val remM = screenMins % 60
                Text(
                    if (hrs > 0) "${hrs}h ${remM}m" else "${remM}m",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    if (bn) "স্ক্রিন টাইম • ট্যাপে গ্রে-স্কেল" else "Screen Time • Tap Focus",
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { (screenMins / 180f).coerceIn(0.08f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                    color = Color(0xFFFF9933),
                    trackColor = Color.White.copy(alpha = 0.14f)
                )
            }
        }

        // 3. Quick Productivity & Gaming Tools Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HubQuickChip(Icons.Rounded.SportsEsports, if (bn) "গেম মোড" else "Game", Color(0xFFFF9933), config, Modifier.weight(1f), onOpenGameMode)
            HubQuickChip(Icons.Rounded.Inventory2, if (bn) "পকেট ($pocketCount)" else "Pocket ($pocketCount)", Color(0xFF38BDF8), config, Modifier.weight(1f), onOpenFilePocket)
            HubQuickChip(Icons.Rounded.DocumentScanner, "OCR", Color(0xFF34D399), config, Modifier.weight(1f), onOpenOcr)
            HubQuickChip(Icons.Rounded.PictureInPictureAlt, if (bn) "মিনি" else "Mini", Color(0xFFC084FC), config, Modifier.weight(1f), onOpenMiniWindow)
        }

        // 4. Live India Cricket & Tech Headlines Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(config, shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (bn) "🏏 লাইভ ক্রিকেট ও নিউজ" else "🏏 LIVE CRICKET & INDIA NEWS",
                    color = Color(0xFFFFB266),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(if (bn) "ক্রিকেট" else "Cricket", if (bn) "নিউজ" else "News").forEachIndexed { idx, label ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (hubNewsTab == idx) Color(0xFFFF9933) else Color.Transparent)
                                .clickable { hubNewsTab = idx }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                label,
                                color = if (hubNewsTab == idx) Color.Black else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            val list = if (hubNewsTab == 0) CRICKET_HEADLINES else NEWS_HEADLINES
            list.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } catch (_: Throwable) {}
                        }
                        .padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (item.tag == "LIVE") Color(0xFFEF4444) else Color(0xFF38BDF8).copy(alpha = 0.25f))
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(item.tag, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (bn) item.titleBn else item.titleEn, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.sub, color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.OpenInNew, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(15.dp))
                }
            }
        }

        // 5. Quick Notes Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(config, shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (bn) "📝 কুইক নোটস" else "📝 QUICK NOTES",
                    color = Color(0xFFFCD34D),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    if (bn) "অটো-সেভ" else "Auto-saved",
                    color = Color(0xFF34D399),
                    fontSize = 10.sp
                )
            }
            OutlinedTextField(
                value = noteDraft,
                onValueChange = {
                    noteDraft = it
                    onUpdateNote(it)
                },
                placeholder = { Text(if (bn) "এখানে দ্রুত নোট লিখুন..." else "Jot down a quick note...", fontSize = 12.sp, color = Color.White.copy(alpha = 0.45f)) },
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFFFCD34D),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(100.dp))
    }
}

@Composable
private fun HubQuickChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    config: LauncherConfig,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .liquidGlass(config, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(vertical = 11.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
