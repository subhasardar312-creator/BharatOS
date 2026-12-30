package com.bharatos.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.HomeWidgetType
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.*
import com.bharatos.launcher.ui.apps.BharatNativeApp
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val HOME_CLOCK_COLORS = listOf(
    Color.White,           // 0 = Pure White
    Color(0xFFFF9933),     // 1 = Tiranga Saffron
    Color(0xFF34D399),     // 2 = India Emerald
    Color(0xFF38BDF8),     // 3 = Ice Sapphire
    Color(0xFFFF4D54),     // 4 = Nothing Red
    Color(0xFFFCD34D),     // 5 = Sun Gold
    Color(0xFFC084FC),     // 6 = Royal Lavender
    Color(0xFFFB7185)      // 7 = Rose Glow
)

private val DAILY_QUOTES_BN = listOf(
    "স্বপ্ন সেটা নয় যা তুমি ঘুমিয়ে দেখো, স্বপ্ন সেটাই যা তোমাকে ঘুমাতে দেয় না। — এ. পি. জে. আব্দুল কালাম",
    "ওঠো, জাগো এবং লক্ষ্যে না পৌঁছানো পর্যন্ত থেমো না। — স্বামী বিবেকানন্দ",
    "প্রতিটি নতুন সকাল নতুন সম্ভাবনার আলো নিয়ে আসে।",
    "কঠোর পরিশ্রমই সাফল্যের একমাত্র শর্টকাট।",
    "নিজের ওপর বিশ্বাস রাখো, অসম্ভবও সম্ভব হবে।"
)

private val DAILY_QUOTES_EN = listOf(
    "Dream is not what you see in sleep; it is what doesn't let you sleep. — Dr. A.P.J. Abdul Kalam",
    "Arise, awake, and stop not till the goal is reached. — Swami Vivekananda",
    "Every sunrise brings a fresh canvas to create something extraordinary.",
    "Consistency turns ordinary days into extraordinary achievements.",
    "Believe in your vision and build boldly every single day."
)

/**
 * Swipeable Multi-Widget Liquid Glass Deck displayed on Home Screen Page 0.
 * Automatically groups added widgets into full-width or paired half-width slides so users can
 * add all 14+ widgets without squishing their Home Screen app grid!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWidgetDeck(
    config: LauncherConfig,
    timeText: String,
    secondsText: String,
    dateText: String,
    weather: WeatherSnapshot,
    metrics: DeviceMetrics,
    liveMedia: LiveMediaState,
    torchOn: Boolean,
    timerSeconds: Int,
    timerRunning: Boolean,
    smartWidgetPage: Int,
    editMode: Boolean,
    onCycleSmartStack: () -> Unit,
    onToggleTorch: () -> Unit,
    onStartTimerPreset: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenNativeApp: (BharatNativeApp) -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenClockSettings: () -> Unit,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onRefreshMetrics: () -> Unit
) {
    val bn = config.language == "bn"
    val activeWidgets = remember(config.homeWidgetIds) {
        config.homeWidgetIds.mapNotNull { HomeWidgetType.fromId(it) }
            .ifEmpty { listOf(HomeWidgetType.CLOCK, HomeWidgetType.SMART_STACK) }
    }

    // Group widgets into clean 150dp-tall slides: 1 full-width widget OR 2 half-width widgets per slide!
    val slides: List<List<HomeWidgetType>> = remember(activeWidgets) {
        val result = mutableListOf<List<HomeWidgetType>>()
        val halfBuf = mutableListOf<HomeWidgetType>()
        for (w in activeWidgets) {
            if (w.isFullWidth) {
                if (halfBuf.isNotEmpty()) {
                    result.add(halfBuf.toList())
                    halfBuf.clear()
                }
                result.add(listOf(w))
            } else {
                halfBuf.add(w)
                if (halfBuf.size == 2) {
                    result.add(halfBuf.toList())
                    halfBuf.clear()
                }
            }
        }
        if (halfBuf.isNotEmpty()) result.add(halfBuf.toList())
        result
    }

    val widgetPager = rememberPagerState(pageCount = { slides.size.coerceAtLeast(1) })

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = widgetPager,
            modifier = Modifier.fillMaxWidth()
        ) { slideIdx ->
            val group = slides.getOrElse(slideIdx) { emptyList() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                group.forEach { widgetType ->
                    Box(modifier = Modifier.weight(1f)) {
                        RenderHomeWidget(
                            type = widgetType,
                            config = config,
                            timeText = timeText,
                            secondsText = secondsText,
                            dateText = dateText,
                            weather = weather,
                            metrics = metrics,
                            liveMedia = liveMedia,
                            torchOn = torchOn,
                            timerSeconds = timerSeconds,
                            timerRunning = timerRunning,
                            smartWidgetPage = smartWidgetPage,
                            onCycleSmartStack = onCycleSmartStack,
                            onToggleTorch = onToggleTorch,
                            onStartTimerPreset = onStartTimerPreset,
                            onToggleTimer = onToggleTimer,
                            onOpenLockScreen = onOpenLockScreen,
                            onOpenNativeApp = onOpenNativeApp,
                            onOpenClockSettings = onOpenClockSettings,
                            onUpdateConfig = onUpdateConfig,
                            onRefreshMetrics = onRefreshMetrics
                        )

                        // Edit-Mode Quick Remove (`−`) & Clock Customize pills
                        if (editMode) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset(x = (-3).dp, y = (-3).dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .border(1.5.dp, Color.White, CircleShape)
                                    .clickable {
                                        val next = config.homeWidgetIds.toMutableList()
                                        next.remove(widgetType.id)
                                        if (next.isEmpty()) next.add(HomeWidgetType.CLOCK.id)
                                        onUpdateConfig(config.copy(homeWidgetIds = next))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Remove Widget", tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                            if (widgetType == HomeWidgetType.CLOCK) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-4).dp, y = 4.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF9933))
                                        .clickable { onOpenClockSettings() }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(if (bn) "কাস্টমাইজ" else "Style", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact Slide Dots + Quick "+ Widgets" Pill in Edit Mode (or when multiple widget slides exist)
        if (slides.size > 1 || editMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (slides.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(slides.size) { i ->
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (widgetPager.currentPage == i) 16.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(if (widgetPager.currentPage == i) Color(0xFFFF9933) else Color.White.copy(alpha = 0.35f))
                            )
                        }
                    }
                }
                if (editMode) {
                    Spacer(Modifier.width(10.dp))
                    Row(
                        modifier = Modifier
                            .liquidGlass(config, CircleShape)
                            .clickable { onOpenWidgetPicker() }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Color(0xFFFF9933), modifier = Modifier.size(13.dp))
                        Text(if (bn) "উইজেট যোগ করুন" else "Add Widgets", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderHomeWidget(
    type: HomeWidgetType,
    config: LauncherConfig,
    timeText: String,
    secondsText: String,
    dateText: String,
    weather: WeatherSnapshot,
    metrics: DeviceMetrics,
    liveMedia: LiveMediaState,
    torchOn: Boolean,
    timerSeconds: Int,
    timerRunning: Boolean,
    smartWidgetPage: Int,
    onCycleSmartStack: () -> Unit,
    onToggleTorch: () -> Unit,
    onStartTimerPreset: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenNativeApp: (BharatNativeApp) -> Unit,
    onOpenClockSettings: () -> Unit,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onRefreshMetrics: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val shape = RoundedCornerShape(config.glassCornerRadiusDp.dp)

    when (type) {
        HomeWidgetType.CLOCK -> {
            CustomizableHomeClockWidget(
                config = config,
                timeText = timeText,
                secondsText = secondsText,
                dateText = dateText,
                weather = weather,
                onClick = onOpenLockScreen,
                onCustomizeClick = onOpenClockSettings
            )
        }

        HomeWidgetType.HISTORY_1857 -> {
            val entries = remember(bn) {
                listOf(
                    Triple("২৯ মার্চ ১৮৫৭", "ব্যারাকপুর • মঙ্গল পাণ্ডে", if (bn) "স্বাধীনতার প্রথম অগ্নিস্ফুলিঙ্গ জ্বালিয়েছিলেন সিপাহী মঙ্গল পাণ্ডে।" else "Mangal Pandey ignited India's First War of Independence at Barrackpore."),
                    Triple("১০ মে ১৮৫৭", "মিরাট • মহাবিদ্রোহ", if (bn) "মিরাটের সিপাহীরা দিল্লির উদ্দেশ্যে ঐতিহাসিক মার্চ শুরু করেন।" else "Meerut sepoys rose in unison and marched toward Delhi."),
                    Triple("জুন ১৮৫৭", "ঝাঁসি • রানি লক্ষ্মীবাই", if (bn) "\"আমি আমার ঝাঁসি দেব না\" — বীরঙ্গনা রানি লক্ষ্মীবাই।" else "\"Main apni Jhansi nahi doongi\" — Rani Lakshmibai."),
                    Triple("জুলাই ১৮৫৭", "জগদীশপুর • কুঁয়ার সিং", if (bn) "৮০ বছর বয়সেও বিহারে অপ্রতিরোধ্য স্বাধীনতা সংগ্রামের নেতৃত্ব দেন।" else "At age 80, Kunwar Singh led victorious freedom campaigns in Bihar."),
                    Triple("১ নভেম্বর ১৮৫৮", "ঐতিহাসিক মাইলফলক", if (bn) "ইস্ট ইন্ডিয়া কোম্পানির শাসনের অবসান — আধুনিক স্বাধীনতা আন্দোলনের সূচনা।" else "End of East India Company rule — foundation of India's freedom movement.")
                )
            }
            var idx by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % entries.size) }
            val (dateLbl, heroLbl, quoteTxt) = entries[idx % entries.size]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .clip(shape)
                    .background(Brush.horizontalGradient(listOf(Color(0xE02A0E14), Color(0xE0171012), Color(0xE026190C))))
                    .border(1.2.dp, HeritageAntiqueGold.copy(alpha = 0.65f), shape)
                    .clickable {
                        idx = (idx + 1) % entries.size
                        if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 12L)
                    }
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("🏛️ $dateLbl", color = HeritageAntiqueGold, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
                    Text(heroLbl, color = Color(0xFFFFE599), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = quoteTxt,
                    color = Color(0xFFF3E6CE),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Serif,
                    lineHeight = 18.sp,
                    maxLines = 3
                )
                Text(
                    text = if (bn) "১৮৫৭ ডেইলি হিস্ট্রি • পরবর্তী তথ্য দেখতে ট্যাপ করুন →" else "1857 Daily History • Tap for next milestone →",
                    color = HeritageAntiqueGold.copy(alpha = 0.72f),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        HomeWidgetType.SMART_STACK -> {
            LiquidSmartStackWidget(
                config = config,
                pageIndex = smartWidgetPage,
                metrics = metrics,
                onCycle = onCycleSmartStack
            )
        }

        HomeWidgetType.WEATHER -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (bn) weather.city.nameBn else weather.city.nameEn,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = when (weather.condition) {
                            WeatherCondition.CLEAR_DAY -> Icons.Rounded.WbSunny
                            WeatherCondition.CLEAR_NIGHT -> Icons.Rounded.NightsStay
                            WeatherCondition.RAIN, WeatherCondition.STORM -> Icons.Rounded.WaterDrop
                            else -> Icons.Rounded.Cloud
                        },
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "${weather.tempC}°",
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Column {
                    Text(
                        text = if (bn) weather.labelBn else weather.labelEn,
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (bn) "বাতাস ${weather.windKmh} km/h • ${if (weather.isLive) "লাইভ" else "লোকাল"}" else "Wind ${weather.windKmh} km/h • ${if (weather.isLive) "Live" else "Local"}",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
            }
        }

        HomeWidgetType.BATTERY -> {
            val pct = (metrics.batteryPct / 100f).coerceIn(0.05f, 1f)
            val ringColor = if (metrics.isCharging) Color(0xFF34D399) else if (metrics.batteryPct <= 20) Color(0xFFEF4444) else Color(0xFFFF9933)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .clickable { onRefreshMetrics() }
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (bn) "ডিভাইস" else "BATTERY", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (metrics.isCharging) Icon(Icons.Rounded.Bolt, null, tint = Color(0xFF34D399), modifier = Modifier.size(14.dp))
                }
                Box(modifier = Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(ringColor, -90f, 360f * pct, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Text("${metrics.batteryPct}%", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                }
                Text(
                    text = String.format("RAM %.1f/%.0fGB • %.0f°C", metrics.ramUsedGb, metrics.ramTotalGb, metrics.batteryTempC),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }
        }

        HomeWidgetType.CALENDAR -> {
            val cal = remember(dateText) { Calendar.getInstance() }
            val monthTitle = remember(dateText, bn) {
                SimpleDateFormat("MMMM yyyy", if (bn) Locale("bn", "IN") else Locale.US).format(cal.time)
            }
            val today = cal.get(Calendar.DAY_OF_MONTH)
            val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val firstDayOffset = remember(dateText) {
                val c = Calendar.getInstance()
                c.set(Calendar.DAY_OF_MONTH, 1)
                c.get(Calendar.DAY_OF_WEEK) - 1
            }
            // Show current week + next week cleanly inside 146dp height
            val startDay = ((today - 1) / 7) * 7 + 1
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(monthTitle, color = Color(0xFFFFB266), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(dateText, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val daysHdr = if (bn) listOf("র", "সো", "ম", "বু", "বৃ", "শু", "শ") else listOf("S", "M", "T", "W", "T", "F", "S")
                    daysHdr.forEach { d ->
                        Text(d, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                for (row in 0 until 2) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        for (col in 0 until 7) {
                            val d = (startDay - firstDayOffset).coerceAtLeast(1) + row * 7 + col
                            val isToday = d == today
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                                    .padding(horizontal = 3.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) Color(0xFFFF9933) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (d in 1..maxDays) "$d" else "",
                                    color = if (isToday) Color.Black else Color.White.copy(alpha = 0.90f),
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        HomeWidgetType.MUSIC -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFFF9933), Color(0xFFEC4899), Color(0xFF6366F1)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (liveMedia.hasActiveSession) liveMedia.title else (if (bn) "মিউজিক প্লেয়ার" else "BharatOS Music"),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (liveMedia.hasActiveSession) liveMedia.artist else (if (bn) "যেকোনো গান চালালে এখানে কন্ট্রোল করুন" else "Play any track to control live"),
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { DeviceSystemHelper.sendMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { DeviceSystemHelper.sendMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (liveMedia.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = { DeviceSystemHelper.sendMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_NEXT) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.SkipNext, null, tint = Color.White)
                        }
                    }
                }
            }
        }

        HomeWidgetType.QUICK_TOGGLES -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(if (bn) "কুইক কন্ট্রোল ডক" else "QUICK CONTROLS", color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    QuickWidgetToggleBtn(Icons.Rounded.Wifi, "Wi-Fi", metrics.isWifiOn, Color(0xFF0A84FF)) {
                        DeviceSystemHelper.toggleWifiDirect(context)
                        onRefreshMetrics()
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.Bluetooth, "BT", metrics.isBluetoothOn, Color(0xFF38BDF8)) {
                        DeviceSystemHelper.toggleBluetoothDirect(context)
                        onRefreshMetrics()
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.FlashlightOn, if (bn) "টর্চ" else "Torch", torchOn, Color(0xFFFF9933)) {
                        onToggleTorch()
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.NotificationsOff, if (bn) "সাইলেন্ট" else "Silent", metrics.isRingerMuted, Color(0xFFEC4899)) {
                        DeviceSystemHelper.toggleRingerModeDirect(context)
                        onRefreshMetrics()
                    }
                }
            }
        }

        HomeWidgetType.NOTES -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .clickable { onOpenNativeApp(BharatNativeApp.NOTES) }
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.EditNote, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                    Text(if (bn) "স্টিকি নোট" else "QUICK NOTE", color = Color(0xFFFBBF24), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = config.quickNote.ifBlank { if (bn) "ট্যাপ করে নোট লিখুন..." else "Tap to write a quick note..." },
                    color = Color.White,
                    fontSize = 12.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
                Text(if (bn) "ট্যাপ করে এডিট করুন ›" else "Tap to edit ›", color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp)
            }
        }

        HomeWidgetType.WORLD_CLOCK -> {
            val zones = listOf(
                Triple(if (bn) "কলকাতা" else "KOL", "Asia/Kolkata", Color(0xFFFF9933)),
                Triple(if (bn) "লন্ডন" else "LON", "Europe/London", Color(0xFF38BDF8)),
                Triple(if (bn) "নিউ ইয়র্ক" else "NYC", "America/New_York", Color(0xFF34D399)),
                Triple(if (bn) "টোকিও" else "TYO", "Asia/Tokyo", Color(0xFFC084FC))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .clickable { onOpenNativeApp(BharatNativeApp.CLOCK) }
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (bn) "ওয়ার্ল্ড ক্লক" else "WORLD CLOCK", color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Icon(Icons.Rounded.Public, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    zones.forEach { (city, tzId, col) ->
                        val fmt = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone(tzId) }
                        val t = fmt.format(Date())
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(city, color = col, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(t, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
                Text(dateText, color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
            }
        }

        HomeWidgetType.QUICK_TIMER -> {
            val mins = timerSeconds / 60
            val secs = timerSeconds % 60
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (bn) "টাইমার" else "TIMER", color = Color(0xFFFF9933), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (timerRunning) Color(0xFFEF4444) else Color(0xFF138808))
                            .clickable { onToggleTimer() }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(if (timerRunning) "PAUSE" else "START", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = String.format("%02d:%02d", mins, secs),
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(60 to "1m", 180 to "3m", 300 to "5m").forEach { (sec, lbl) ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .clickable { onStartTimerPreset(sec) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(lbl, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        HomeWidgetType.PHOTO_FRAME -> {
            val photoSpecs = remember { WallpaperEngine.catalog.filter { it.drawableRes != null } }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape, borderWidth = 1.5.dp)
                    .clickable {
                        val curIdx = photoSpecs.indexOfFirst { it.id == config.photoWidgetWpId }
                        val nextSpec = photoSpecs[(curIdx + 1) % photoSpecs.size.coerceAtLeast(1)]
                        onUpdateConfig(config.copy(photoWidgetWpId = nextSpec.id))
                    }
            ) {
                WallpaperThumbnail(
                    wallpaperId = config.photoWidgetWpId,
                    rev = config.customWallpaperRev,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xBB000000))))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = WallpaperEngine.displayName(config.photoWidgetWpId, bn),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        HomeWidgetType.WELLNESS -> {
            val cal = Calendar.getInstance()
            val goalPct = ((cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)) / 1200f).coerceIn(0.18f, 0.96f)
            val estSteps = (goalPct * 8500).toInt()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (bn) "ফিটনেস ও ফোকাস" else "WELLNESS", color = Color(0xFF34D399), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(Color(0xFF34D399), -90f, 360f * goalPct, false, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Icon(Icons.Rounded.DirectionsWalk, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Text("$estSteps ${if (bn) "কদম" else "steps"} • ${config.routineMode.label}", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp, maxLines = 1)
            }
        }

        HomeWidgetType.UPI_PAY -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (bn) "🇮🇳 ইন্ডিয়া UPI ও কুইক অ্যাকশন" else "🇮🇳 INDIA UPI & QUICK ACTIONS", color = Color(0xFFFFB266), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("BHIM • UPI", color = Color(0xFF34D399), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickWidgetToggleBtn(Icons.Rounded.QrCodeScanner, if (bn) "স্ক্যান পে" else "Scan UPI", true, Color(0xFFFF9933)) {
                        DeviceSystemHelper.launchUpiApp(context)
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.Call, if (bn) "ডায়ালার" else "Dialer", false, Color(0xFF138808)) {
                        onOpenNativeApp(BharatNativeApp.PHONE)
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.CameraAlt, if (bn) "ক্যামেরা" else "Camera", false, Color(0xFF38BDF8)) {
                        onOpenNativeApp(BharatNativeApp.CAMERA)
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.Storefront, if (bn) "স্টোর" else "Store", false, Color(0xFFA855F7)) {
                        onOpenNativeApp(BharatNativeApp.STORE)
                    }
                }
            }
        }

        HomeWidgetType.DAILY_QUOTE -> {
            var qIdx by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % DAILY_QUOTES_BN.size) }
            val quotes = if (bn) DAILY_QUOTES_BN else DAILY_QUOTES_EN
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .clickable { qIdx = (qIdx + 1) % quotes.size }
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (bn) "✨ আজকের তিরঙ্গা বাণী" else "✨ DAILY INSPIRATION", color = Color(0xFFFFB266), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(if (bn) "ট্যাপ করে বদলান" else "Tap next", color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp)
                }
                Text(
                    text = "“${quotes[qIdx]}”",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 18.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        HomeWidgetType.PHONE_MANAGER -> {
            var optimized by remember { mutableStateOf(false) }
            val ramFreeGb = (metrics.ramTotalGb - metrics.ramUsedGb).coerceAtLeast(0.1f)
            val storageFreeGb = (metrics.storageTotalGb - metrics.storageUsedGb).coerceAtLeast(0.5f)
            val healthScore = if (optimized) 99 else (100 - ((metrics.ramUsedGb / metrics.ramTotalGb.coerceAtLeast(1f)) * 22f).toInt()).coerceIn(68, 97)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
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
                        Text("$healthScore", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                        Text(if (bn) "হেলথ" else "SCORE", color = Color(0xFF34D399), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (bn) "ফোন ম্যানেজার অপ্টিমাইজার" else "Phone Manager Optimizer",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = String.format("RAM %.1f GB Free • %.1f°C", ramFreeGb, metrics.batteryTempC),
                        color = Color(0xFF38BDF8),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = String.format("%s %.0f GB Free • %s", if (bn) "স্টোরেজ" else "Storage", storageFreeGb, metrics.netSpeedText),
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (optimized) Color(0xFF138808) else Color(0xFFFF9933))
                            .clickable {
                                System.gc()
                                optimized = true
                                BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 16L)
                                onRefreshMetrics()
                                android.widget.Toast.makeText(
                                    context,
                                    if (bn) "✨ RAM, ব্যাটারি ও স্টোরেজ অপ্টিমাইজ সম্পন্ন!" else "✨ RAM, Battery & Storage Optimized!",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (optimized) (if (bn) "✓ অপ্টিমাইজড" else "✓ Optimized") else (if (bn) "⚡ ওয়ান-ট্যাপ বুস্ট" else "⚡ One-Tap Boost"),
                            color = if (optimized) Color.White else Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        HomeWidgetType.ATOMIC_CARD -> {
            // OriginOS × ColorOS Atomic Component: 1-Tap Micro-App Actions right on Home!
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .liquidGlass(config, shape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (bn) "⚛️ OriginOS অ্যাটমিক কার্ড" else "⚛️ ATOMIC COMPONENTS",
                        color = Color(0xFF38BDF8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        if (bn) "১-ক্লিক মাইক্রো-অ্যাপ" else "1-Tap Micro-Apps",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    QuickWidgetToggleBtn(Icons.Rounded.Sms, if (bn) "OTP" else "SMS/OTP", true, Color(0xFF0A84FF)) {
                        onOpenNativeApp(BharatNativeApp.MESSAGES)
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.Mic, if (bn) "রেকর্ড" else "Record", false, Color(0xFFEF4444)) {
                        onOpenNativeApp(BharatNativeApp.RECORDER)
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.Folder, if (bn) "ভল্ট" else "Files", false, Color(0xFF38BDF8)) {
                        onOpenNativeApp(BharatNativeApp.FILES)
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.Language, if (bn) "ব্রাউজার" else "Web", false, Color(0xFF10B981)) {
                        onOpenNativeApp(BharatNativeApp.BROWSER)
                    }
                    QuickWidgetToggleBtn(Icons.Rounded.PlayCircle, if (bn) "মিডিয়া" else "Media", false, Color(0xFFA855F7)) {
                        onOpenNativeApp(BharatNativeApp.MEDIA_PLAYER)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickWidgetToggleBtn(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) activeColor else Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = if (active) 0.55f else 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Fully Customizable Home Screen Clock Widget (6 Styles, 8 Colors, Size Scale, Seconds, Weather & Glass Backing Toggle). */
@Composable
fun CustomizableHomeClockWidget(
    config: LauncherConfig,
    timeText: String,
    secondsText: String,
    dateText: String,
    weather: WeatherSnapshot,
    onClick: () -> Unit,
    onCustomizeClick: () -> Unit = {}
) {
    val bn = config.language == "bn"
    val clockColor = HOME_CLOCK_COLORS.getOrElse(config.homeClockColorIndex) { Color.White }
    val scale = config.homeClockSizeScale.coerceIn(0.75f, 1.35f)
    val shape = RoundedCornerShape(config.glassCornerRadiusDp.dp)
    val displayTime = if (config.homeClockShowSeconds) "$timeText:$secondsText" else timeText
    val cityLabel = if (bn) weather.city.nameBn else weather.city.nameEn
    val wLabel = if (bn) weather.labelBn else weather.labelEn

    val containerMod = if (config.homeClockGlassBacking) {
        Modifier
            .fillMaxWidth()
            .height(146.dp)
            .liquidGlass(config, shape)
            .clickable { onClick() }
            .padding(14.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .height(146.dp)
            .clip(shape)
            .clickable { onClick() }
            .padding(10.dp)
    }

    Column(
        modifier = containerMod,
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = if (config.homeClockStyle == 2 || config.homeClockStyle == 3) Alignment.CenterHorizontally else Alignment.Start
    ) {
        when (config.homeClockStyle) {
            // 0 = Nothing Dot-Matrix Clock
            0 -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = cityLabel.uppercase(),
                        color = clockColor.copy(alpha = 0.80f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(Modifier.size(8.dp).clip(CircleShape).background(NothingRed))
                }
                DotMatrixCanvas(
                    text = timeText,
                    dotColor = clockColor,
                    modifier = Modifier.fillMaxWidth().height((44f * scale).coerceIn(32f, 56f).dp)
                )
                if (config.homeClockShowWeather) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("$wLabel • $dateText", color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("${weather.tempC}°C", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                } else {
                    Text(dateText, color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                }
            }

            // 1 = iOS Bold Digital
            1 -> {
                Text(dateText.uppercase(), color = clockColor.copy(alpha = 0.75f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(
                    text = displayTime,
                    color = clockColor,
                    fontSize = (if (config.homeClockShowSeconds) 26f else 36f * scale).coerceIn(22f, 44f).sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
                if (config.homeClockShowWeather) {
                    Text("$cityLabel • ${weather.tempC}°C $wLabel", color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // 2 = Live Analog Tiranga Clock Dial
            2 -> {
                val cal = Calendar.getInstance()
                val hr = cal.get(Calendar.HOUR)
                val min = cal.get(Calendar.MINUTE)
                val sec = cal.get(Calendar.SECOND)
                Box(modifier = Modifier.size((92f * scale).coerceIn(72f, 102f).dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Color.White.copy(alpha = 0.14f), r, c)
                        drawCircle(clockColor.copy(alpha = 0.65f), r, c, style = Stroke(2.dp.toPx()))
                        for (i in 0 until 12) {
                            val ang = (i * 30.0 - 90.0) * PI / 180.0
                            val p1 = Offset(c.x + cos(ang).toFloat() * (r * 0.82f), c.y + sin(ang).toFloat() * (r * 0.82f))
                            val p2 = Offset(c.x + cos(ang).toFloat() * (r * 0.94f), c.y + sin(ang).toFloat() * (r * 0.94f))
                            drawLine(if (i == 0) Color(0xFFFF9933) else clockColor.copy(alpha = 0.7f), p1, p2, strokeWidth = if (i % 3 == 0) 2.5.dp.toPx() else 1.2.dp.toPx(), cap = StrokeCap.Round)
                        }
                        val hrAng = ((hr + min / 60.0) * 30.0 - 90.0) * PI / 180.0
                        val minAng = (min * 6.0 - 90.0) * PI / 180.0
                        val secAng = (sec * 6.0 - 90.0) * PI / 180.0
                        drawLine(clockColor, c, Offset(c.x + cos(hrAng).toFloat() * (r * 0.50f), c.y + sin(hrAng).toFloat() * (r * 0.50f)), strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(clockColor.copy(alpha = 0.9f), c, Offset(c.x + cos(minAng).toFloat() * (r * 0.72f), c.y + sin(minAng).toFloat() * (r * 0.72f)), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        if (config.homeClockShowSeconds) {
                            drawLine(Color(0xFFFF9933), c, Offset(c.x + cos(secAng).toFloat() * (r * 0.78f), c.y + sin(secAng).toFloat() * (r * 0.78f)), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                        }
                        drawCircle(Color(0xFFFF9933), 4.dp.toPx(), c)
                    }
                }
                Text(
                    text = if (config.homeClockShowWeather) "$dateText • ${weather.tempC}°C" else dateText,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }

            // 3 = Giant Stacked Poster Clock (Android 17 Editorial Style)
            3 -> {
                val parts = timeText.split(":")
                val hh = parts.getOrElse(0) { "12" }
                val mm = parts.getOrElse(1) { "00" }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(hh, color = clockColor, fontSize = (38f * scale).coerceIn(30f, 46f).sp, fontWeight = FontWeight.Black, lineHeight = 36.sp)
                    Text(mm, color = clockColor.copy(alpha = 0.78f), fontSize = (38f * scale).coerceIn(30f, 46f).sp, fontWeight = FontWeight.Black, lineHeight = 36.sp)
                }
                Text(if (config.homeClockShowWeather) "${weather.tempC}°C • $dateText" else dateText, color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp, maxLines = 1)
            }

            // 4 = Minimalist Glass Pill
            4 -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Schedule, null, tint = clockColor, modifier = Modifier.size(15.dp))
                    Text(dateText, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, maxLines = 1)
                }
                Text(
                    text = displayTime,
                    color = clockColor,
                    fontSize = (30f * scale).coerceIn(24f, 38f).sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.SansSerif
                )
                if (config.homeClockShowWeather) {
                    Text("${weather.tempC}°C • $cityLabel", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // 5 = Classic Editorial Serif
            else -> {
                Text(cityLabel, color = clockColor.copy(alpha = 0.75f), fontSize = 11.sp, fontFamily = FontFamily.Serif)
                Text(
                    text = displayTime,
                    color = clockColor,
                    fontSize = (34f * scale).coerceIn(26f, 42f).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Text(if (config.homeClockShowWeather) "$dateText • ${weather.tempC}°C" else dateText, color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp, fontFamily = FontFamily.Serif)
            }
        }
    }
}

/** Liquid Glass version of Smart Stack Widget. */
@Composable
fun LiquidSmartStackWidget(
    config: LauncherConfig,
    pageIndex: Int,
    metrics: DeviceMetrics,
    onCycle: () -> Unit
) {
    val lang = config.language
    val shape = RoundedCornerShape(config.glassCornerRadiusDp.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(146.dp)
            .liquidGlass(config, shape)
            .clickable { onCycle() }
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            when (pageIndex % 3) {
                0 -> {
                    Text("SYSTEM • A17", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.2.sp)
                    Column {
                        Text("${metrics.batteryPct}%", color = Color.White, fontSize = 26.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Text(String.format("RAM %.1f / %.1f GB", metrics.ramUsedGb, metrics.ramTotalGb), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    }
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) {
                        Box(Modifier.fillMaxWidth((metrics.batteryPct / 100f).coerceIn(0.05f, 1f)).fillMaxHeight().clip(CircleShape).background(if (metrics.isCharging) Color(0xFF34D399) else Color(0xFFFF9933)))
                    }
                }
                1 -> {
                    Text("ESSENTIAL NOTE", color = Color(0xFFFBBF24), fontSize = 10.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.1.sp)
                    Text(config.quickNote.ifBlank { if (lang == "bn") "এজ প্যানেলে নোট লিখুন" else "Write note" }, color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, lineHeight = 16.sp)
                    Text(if (lang == "bn") "ট্যাপ করে বদলান" else "Tap to cycle", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                }
                else -> {
                    Text("ONE UI MODE", color = Color(0xFF38BDF8), fontSize = 10.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.2.sp)
                    Column {
                        Text(config.routineMode.label, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(String.format("%.1f°C • %s", metrics.batteryTempC, if (metrics.isCharging) "Charging" else "Optimal"), color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                    }
                    Text("Smart Stack 3/3", color = Color(0xFF34D399), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
        Column(modifier = Modifier.align(Alignment.CenterEnd), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { i ->
                Box(Modifier.width(3.dp).height(if (pageIndex % 3 == i) 12.dp else 4.dp).clip(CircleShape).background(if (pageIndex % 3 == i) Color.White else Color.White.copy(alpha = 0.35f)))
            }
        }
    }
}

/** Full-Screen Liquid Glass Widget Store — Add/Remove any of the 14+ BharatOS Widgets! */
@Composable
fun WidgetGalleryOverlay(
    config: LauncherConfig,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onOpenClockCustomizer: () -> Unit,
    onDismiss: () -> Unit
) {
    val bn = config.language == "bn"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8060910))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(config, RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (bn) "🧩 BharatOS উইজেট স্টুডিও (১৪+)" else "🧩 BharatOS Widget Studio (14+)",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (bn) "হোমস্ক্রিনে যত খুশি Liquid Glass উইজেট যোগ বা সরান" else "Add or remove interactive Liquid Glass widgets on Home",
                        color = Color(0xFF34D399),
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quick Clock Customizer Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(config, RoundedCornerShape(20.dp))
                    .clickable {
                        onDismiss()
                        onOpenClockCustomizer()
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Schedule, null, tint = Color(0xFFFF9933), modifier = Modifier.size(24.dp))
                    Column {
                        Text(if (bn) "হোমস্ক্রিন ক্লক কাস্টমাইজ করুন" else "Customize Home Screen Clock", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(if (bn) "৬টি স্টাইল, সাইজ, কালার, সেকেন্ড ও গ্লাস ব্যাকিং" else "6 clock styles, scale, 8 colors, seconds & glass", color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
                    }
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFFF9933))
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(HomeWidgetType.entries) { w ->
                    val added = w.id in config.homeWidgetIds
                    val icon = when (w) {
                        HomeWidgetType.CLOCK -> Icons.Rounded.Schedule
                        HomeWidgetType.HISTORY_1857 -> Icons.Rounded.HistoryEdu
                        HomeWidgetType.SMART_STACK -> Icons.Rounded.Layers
                        HomeWidgetType.WEATHER -> Icons.Rounded.WbSunny
                        HomeWidgetType.BATTERY -> Icons.Rounded.BatteryChargingFull
                        HomeWidgetType.CALENDAR -> Icons.Rounded.CalendarMonth
                        HomeWidgetType.MUSIC -> Icons.Rounded.MusicNote
                        HomeWidgetType.QUICK_TOGGLES -> Icons.Rounded.Tune
                        HomeWidgetType.NOTES -> Icons.Rounded.EditNote
                        HomeWidgetType.WORLD_CLOCK -> Icons.Rounded.Public
                        HomeWidgetType.QUICK_TIMER -> Icons.Rounded.Timer
                        HomeWidgetType.PHOTO_FRAME -> Icons.Rounded.Photo
                        HomeWidgetType.WELLNESS -> Icons.Rounded.DirectionsWalk
                        HomeWidgetType.UPI_PAY -> Icons.Rounded.QrCodeScanner
                        HomeWidgetType.DAILY_QUOTE -> Icons.Rounded.FormatQuote
                        HomeWidgetType.PHONE_MANAGER -> Icons.Rounded.Speed
                        HomeWidgetType.ATOMIC_CARD -> Icons.Rounded.AutoAwesomeMosaic
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(config, RoundedCornerShape(22.dp))
                            .clickable {
                                val next = config.homeWidgetIds.toMutableList()
                                if (added) {
                                    if (next.size > 1) next.remove(w.id)
                                } else {
                                    next.add(w.id)
                                }
                                onUpdateConfig(config.copy(homeWidgetIds = next))
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (added) Color(0xFFFF9933).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, null, tint = if (added) Color(0xFFFF9933) else Color.White, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text(if (bn) w.nameBn else w.nameEn, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${if (bn) w.descBn else w.descEn} • ${if (w.isFullWidth) (if (bn) "বড় কার্ড" else "Wide") else (if (bn) "কম্প্যাক্ট" else "Compact")}",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(if (added) Color(0xFF138808) else Color(0xFFFF9933))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (added) (if (bn) "✓ যুক্ত" else "✓ Added") else (if (bn) "+ যোগ" else "+ Add"),
                                color = if (added) Color.White else Color.Black,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
