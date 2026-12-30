package com.bharatos.launcher.ui.apps

import android.Manifest
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.bharatos.launcher.data.IndianCity
import com.bharatos.launcher.data.InstalledApp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.data.LauncherPrefs
import com.bharatos.launcher.data.OsLookPreset
import com.bharatos.launcher.system.*
import com.bharatos.launcher.ui.components.HybridDesignEngine
import com.bharatos.launcher.ui.components.liquidGlass
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val GoldAccent = Color(0xFFD4AF37)
private val SaffronAccent = Color(0xFFFF9933)
private val MaroonAccent = Color(0xFF7B1122)

@Composable
private fun BharatAppScaffold(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    config: LauncherConfig,
    onDismiss: () -> Unit,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(enabled = true) { onDismiss() }
    val bgBrush = when (config.themeColorSchemeMode) {
        2 -> Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF050505)))
        1 -> Brush.verticalGradient(listOf(Color(0xFF231D18), Color(0xFF15110E)))
        else -> Brush.verticalGradient(listOf(Color(0xFF0D111A), Color(0xFF07090F)))
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(config, RoundedCornerShape(22.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
                Column {
                    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
        content()
    }
}

// =========================================================================
// 1. BHARAT CALENDAR (Events persisted + Indian national/Kranti 1857 dates)
// =========================================================================
@Composable
fun BharatCalendarApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val prefs = remember { context.getSharedPreferences("bharatos_calendar_events", Context.MODE_PRIVATE) }

    var calMonth by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MONTH)) }
    var calYear by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    var selectedDay by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) }
    var eventInput by remember { mutableStateOf("") }

    fun loadEvents(): Map<String, List<String>> {
        val raw = prefs.getString("events_json", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, MutableList<String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val arr = obj.optJSONArray(k) ?: continue
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) list.add(arr.optString(i))
                out[k] = list
            }
            out
        }.getOrDefault(emptyMap())
    }

    var eventsMap by remember { mutableStateOf(loadEvents()) }

    fun persistEvents(next: Map<String, List<String>>) {
        eventsMap = next
        val obj = JSONObject()
        next.forEach { (k, list) ->
            val arr = JSONArray()
            list.forEach { arr.put(it) }
            obj.put(k, arr)
        }
        prefs.edit().putString("events_json", obj.toString()).apply()
    }

    val nationalDates = remember {
        mapOf(
            "0-26" to "🇮🇳 Republic Day (গণতন্ত্র দিবস)",
            "4-10" to "🔥 Kranti Diwas 1857 (সিপাহী বিদ্রোহ)",
            "7-15" to "🇮🇳 Independence Day (স্বাধীনতা দিবস)",
            "9-2" to "🕊️ Gandhi Jayanti (গান্ধী জয়ন্তী)",
            "0-23" to "⭐ Netaji Jayanti (নেতাজি জয়ন্তী)"
        )
    }

    val monthCal = remember(calYear, calMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, calYear)
            set(Calendar.MONTH, calMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val monthTitle = remember(calYear, calMonth) { SimpleDateFormat("MMMM yyyy", Locale.US).format(monthCal.time) }
    val firstDayOffset = (monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    val maxDays = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val todayCal = Calendar.getInstance()
    val dateKey = "$calYear-$calMonth-$selectedDay"
    val dayEvents = eventsMap[dateKey].orEmpty()
    val nationalHoliday = nationalDates["$calMonth-$selectedDay"]

    BharatAppScaffold(
        title = if (bn) "Bharat ক্যালেন্ডার" else "Bharat Calendar",
        subtitle = if (bn) "ইভেন্ট ও ভারতীয় বিশেষ দিনসমূহ" else "Events & Indian Heritage Dates",
        icon = Icons.Rounded.CalendarMonth,
        accent = Color(0xFFEF4444),
        config = config,
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                if (calMonth == 0) { calMonth = 11; calYear-- } else calMonth--
                selectedDay = 1
            }) { Icon(Icons.Rounded.ChevronLeft, null, tint = Color.White) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(monthTitle, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (bn) "আজকে যেতে ট্যাপ করুন" else "Tap for Today",
                    color = GoldAccent,
                    fontSize = 10.sp,
                    modifier = Modifier.clickable {
                        calYear = todayCal.get(Calendar.YEAR)
                        calMonth = todayCal.get(Calendar.MONTH)
                        selectedDay = todayCal.get(Calendar.DAY_OF_MONTH)
                    }
                )
            }
            IconButton(onClick = {
                if (calMonth == 11) { calMonth = 0; calYear++ } else calMonth++
                selectedDay = 1
            }) { Icon(Icons.Rounded.ChevronRight, null, tint = Color.White) }
        }

        Column(
            modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(24.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { d ->
                    Text(d, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            val totalCells = ((firstDayOffset + maxDays + 6) / 7) * 7
            for (week in 0 until totalCells / 7) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (dow in 0 until 7) {
                        val dayNum = week * 7 + dow - firstDayOffset + 1
                        if (dayNum in 1..maxDays) {
                            val isToday = calYear == todayCal.get(Calendar.YEAR) && calMonth == todayCal.get(Calendar.MONTH) && dayNum == todayCal.get(Calendar.DAY_OF_MONTH)
                            val isSel = dayNum == selectedDay
                            val hasEv = !eventsMap["$calYear-$calMonth-$dayNum"].isNullOrEmpty() || nationalDates.containsKey("$calMonth-$dayNum")
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(when {
                                        isSel -> SaffronAccent
                                        isToday -> Color(0xFF0A84FF).copy(alpha = 0.35f)
                                        else -> Color.White.copy(alpha = 0.04f)
                                    })
                                    .clickable { selectedDay = dayNum },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text("$dayNum", color = if (isSel) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                if (hasEv) {
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(if (isSel) Color.Black else GoldAccent))
                                }
                            }
                        } else {
                            Spacer(Modifier.weight(1f).height(42.dp))
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).liquidGlass(config, RoundedCornerShape(24.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (bn) "$selectedDay তারিখের ইভেন্ট" else "Events on $selectedDay $monthTitle",
                color = GoldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            nationalHoliday?.let { hol ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaroonAccent.copy(alpha = 0.55f)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(hol, color = Color(0xFFFFE599), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = eventInput,
                    onValueChange = { eventInput = it },
                    placeholder = { Text(if (bn) "নতুন ইভেন্ট লিখুন..." else "Add event note...", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val txt = eventInput.trim()
                        if (txt.isNotEmpty()) {
                            val next = eventsMap.toMutableMap()
                            next[dateKey] = next[dateKey].orEmpty() + txt
                            persistEvents(next)
                            eventInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronAccent),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (bn) "যোগ" else "Add", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                if (dayEvents.isEmpty() && nationalHoliday == null) {
                    item {
                        Text(if (bn) "এই দিনে কোনো ইভেন্ট নেই।" else "No custom events saved for this date.", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                    }
                }
                items(dayEvents.indices.toList()) { idx ->
                    val txt = dayEvents[idx]
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(txt, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            val next = eventsMap.toMutableMap()
                            val updated = dayEvents.toMutableList().apply { removeAt(idx) }
                            if (updated.isEmpty()) next.remove(dateKey) else next[dateKey] = updated
                            persistEvents(next)
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. BHARAT WEATHER (Live Open-Meteo API with honest Live/Offline badge)
// =========================================================================
@Composable
fun BharatWeatherApp(
    config: LauncherConfig,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val bn = config.language == "bn"
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf(WeatherRepository.fallbackFor(config.city)) }
    var loading by remember { mutableStateOf(false) }

    fun refresh(city: IndianCity) {
        loading = true
        scope.launch {
            snapshot = WeatherRepository.fetchLiveWeather(city)
            loading = false
        }
    }

    LaunchedEffect(config.city) { refresh(config.city) }

    BharatAppScaffold(
        title = if (bn) "Bharat আবহাওয়া" else "Bharat Weather",
        subtitle = if (snapshot.isLive) (if (bn) "লাইভ Open-Meteo ডেটা" else "Live Open-Meteo Data") else (if (bn) "অফলাইন/ক্যাশড অনুমান" else "Offline Estimate (No Network)"),
        icon = Icons.Rounded.WbSunny,
        accent = Color(0xFF38BDF8),
        config = config,
        onDismiss = onDismiss,
        trailing = {
            IconButton(onClick = { refresh(config.city) }) {
                Icon(Icons.Rounded.Refresh, null, tint = Color.White)
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(30.dp)).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (snapshot.isLive) Color(0x3330D158) else Color(0x33FF9F0A))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    if (loading) (if (bn) "আপডেট হচ্ছে..." else "Fetching Live Data...")
                    else if (snapshot.isLive) "● LIVE"
                    else "● OFFLINE ESTIMATE",
                    color = if (snapshot.isLive) Color(0xFF34D399) else SaffronAccent,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(if (bn) config.city.nameBn else config.city.nameEn, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("${snapshot.tempC}°C", color = GoldAccent, fontSize = 68.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Serif)
            Text(if (bn) snapshot.labelBn else snapshot.labelEn, color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("💨 ${snapshot.windKmh} km/h", color = Color(0xFF38BDF8), fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                Text("📍 ${String.format("%.2f, %.2f", config.city.lat, config.city.lon)}", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }

        Text(if (bn) "শহর পরিবর্তন করুন:" else "Switch Indian City:", color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(IndianCity.entries) { city ->
                val active = config.city == city
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) SaffronAccent else Color.White.copy(alpha = 0.1f))
                        .clickable { onUpdateConfig(config.copy(city = city)) }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(if (bn) city.nameBn else city.nameEn, color = if (active) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// =========================================================================
// 3. BHARAT COMPASS (Real Accelerometer + Magnetometer sensor fusion)
// =========================================================================
@Composable
fun BharatCompassApp(
    config: LauncherConfig,
    metrics: DeviceMetrics,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var pitchDeg by remember { mutableFloatStateOf(0f) }
    var rollDeg by remember { mutableFloatStateOf(0f) }
    var magUt by remember { mutableFloatStateOf(0f) }
    var sensorAvailable by remember { mutableStateOf(metrics.hasCompassSensor) }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (sm == null || accel == null || mag == null) {
            sensorAvailable = false
            return@DisposableEffect onDispose {}
        }
        sensorAvailable = true
        val gravity = FloatArray(3)
        val geomag = FloatArray(3)
        val rot = FloatArray(9)
        val orient = FloatArray(3)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> System.arraycopy(event.values, 0, gravity, 0, 3)
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomag, 0, 3)
                        magUt = sqrt(geomag[0] * geomag[0] + geomag[1] * geomag[1] + geomag[2] * geomag[2])
                    }
                }
                if (SensorManager.getRotationMatrix(rot, null, gravity, geomag)) {
                    SensorManager.getOrientation(rot, orient)
                    azimuthDeg = ((Math.toDegrees(orient[0].toDouble()) + 360.0) % 360.0).toFloat()
                    pitchDeg = Math.toDegrees(orient[1].toDouble()).toFloat()
                    rollDeg = Math.toDegrees(orient[2].toDouble()).toFloat()
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        sm.registerListener(listener, mag, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    val cardinal = when (((azimuthDeg + 22.5f) % 360f).toInt() / 45) {
        0 -> "N"
        1 -> "NE"
        2 -> "E"
        3 -> "SE"
        4 -> "S"
        5 -> "SW"
        6 -> "W"
        else -> "NW"
    }

    BharatAppScaffold(
        title = if (bn) "Bharat কম্পাস" else "Bharat Compass",
        subtitle = if (sensorAvailable) (if (bn) "লাইভ ম্যাগনেটোমিটার সেন্সর" else "Live Hardware Magnetometer") else "Unavailable on this device",
        icon = Icons.Rounded.Explore,
        accent = GoldAccent,
        config = config,
        onDismiss = onDismiss
    ) {
        if (!sensorAvailable) {
            Column(
                modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(28.dp)).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.SensorOccupied, null, tint = Color(0xFFEF4444), modifier = Modifier.size(48.dp))
                Text(
                    if (bn) "এই ডিভাইসে ম্যাগনেটোমিটার কম্পাস সেন্সর নেই (Unavailable)" else "Magnetometer Sensor Unavailable on this device",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).liquidGlass(config, RoundedCornerShape(30.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("${azimuthDeg.roundToInt()}° $cardinal", color = GoldAccent, fontSize = 44.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif)
                Spacer(Modifier.height(18.dp))
                Canvas(modifier = Modifier.size(250.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.46f
                    drawCircle(color = GoldAccent.copy(alpha = 0.25f), radius = r, style = Stroke(width = 4f))
                    rotate(-azimuthDeg, pivot = Offset(cx, cy)) {
                        for (deg in 0 until 360 step 15) {
                            val rad = Math.toRadians(deg.toDouble())
                            val inner = if (deg % 90 == 0) r * 0.78f else if (deg % 45 == 0) r * 0.85f else r * 0.90f
                            val col = if (deg == 0) Color(0xFFEF4444) else GoldAccent
                            drawLine(
                                color = col,
                                start = Offset(cx + (inner * sin(rad)).toFloat(), cy - (inner * cos(rad)).toFloat()),
                                end = Offset(cx + (r * sin(rad)).toFloat(), cy - (r * cos(rad)).toFloat()),
                                strokeWidth = if (deg % 90 == 0) 5f else 2f,
                                cap = StrokeCap.Round
                            )
                        }
                        val north = Path().apply {
                            moveTo(cx, cy - r * 0.72f)
                            lineTo(cx - 14f, cy)
                            lineTo(cx + 14f, cy)
                            close()
                        }
                        drawPath(north, color = Color(0xFFEF4444))
                        val south = Path().apply {
                            moveTo(cx, cy + r * 0.72f)
                            lineTo(cx - 14f, cy)
                            lineTo(cx + 14f, cy)
                            close()
                        }
                        drawPath(south, color = Color(0xFF94A3B8))
                    }
                    drawCircle(color = GoldAccent, radius = 9f, center = Offset(cx, cy))
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Text("Pitch: ${pitchDeg.roundToInt()}°", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    Text("Roll: ${rollDeg.roundToInt()}°", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    Text("${magUt.roundToInt()} µT", color = Color(0xFF34D399), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

// =========================================================================
// 4. BHARAT VIDEO (Real MediaStore Video Library + Inline VideoView Player)
// =========================================================================
private data class VideoEntry(val id: Long, val title: String, val durationMs: Long, val sizeMb: Float, val uri: Uri)

@Composable
fun BharatVideoApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    var hasPerm by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPerm = it }
    var activeVideo by remember { mutableStateOf<VideoEntry?>(null) }

    val videos = remember(hasPerm) {
        if (!hasPerm) return@remember emptyList()
        val list = mutableListOf<VideoEntry>()
        runCatching {
            val cols = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.SIZE)
            context.contentResolver.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cols, null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC")?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val title = c.getString(1) ?: "Video $id"
                    val dur = c.getLong(2)
                    val sz = c.getLong(3) / (1024f * 1024f)
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    list.add(VideoEntry(id, title, dur, sz, uri))
                    if (list.size >= 80) break
                }
            }
        }
        list
    }

    BharatAppScaffold(
        title = if (bn) "Bharat ভিডিও প্লেয়ার" else "Bharat Video",
        subtitle = if (hasPerm) "${videos.size} ${if (bn) "টি ভিডিও" else "videos found"}" else (if (bn) "মিডিয়া অনুমতি প্রয়োজন" else "Storage Permission Needed"),
        icon = Icons.Rounded.VideoLibrary,
        accent = Color(0xFFEC4899),
        config = config,
        onDismiss = { if (activeVideo != null) activeVideo = null else onDismiss() }
    ) {
        if (!hasPerm) {
            Column(
                modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(26.dp)).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.VideoLibrary, null, tint = Color(0xFFEC4899), modifier = Modifier.size(44.dp))
                Text(if (bn) "ভিডিও চালাতে মিডিয়া পারমিশন দিন" else "Grant video permission to browse device videos", color = Color.White, textAlign = TextAlign.Center)
                Button(onClick = { permLauncher.launch(perm) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899))) {
                    Text(if (bn) "অনুমতি দিন" else "Allow Video Access", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        } else if (activeVideo != null) {
            val vid = activeVideo!!
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setVideoURI(vid.uri)
                            start()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(22.dp)).background(Color.Black)
                )
                Text(vid.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { activeVideo = null }, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f))) {
                        Text(if (bn) "তালিকায় ফিরুন" else "Back to List", color = Color.White)
                    }
                    Button(onClick = {
                        runCatching {
                            val share = Intent(Intent.ACTION_SEND).apply { type = "video/*"; putExtra(Intent.EXTRA_STREAM, vid.uri) }
                            context.startActivity(Intent.createChooser(share, "Share Video").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899))) {
                        Text(if (bn) "শেয়ার" else "Share", color = Color.White)
                    }
                }
            }
        } else if (videos.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (bn) "ফোনে কোনো ভিডিও পাওয়া যায়নি।" else "No videos found on this device.", color = Color.White.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                items(videos, key = { it.id }) { v ->
                    val mins = (v.durationMs / 60000L)
                    val secs = (v.durationMs / 1000L) % 60L
                    Row(
                        modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).clickable { activeVideo = v }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.PlayCircle, null, tint = Color(0xFFEC4899), modifier = Modifier.size(34.dp))
                        Column(Modifier.weight(1f)) {
                            Text(v.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(String.format("%d:%02d • %.1f MB", mins, secs, v.sizeMb), color = Color.White.copy(alpha = 0.58f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. BHARAT SECURITY (Real Encryption, SELinux, Permission Auditor)
// =========================================================================
@Composable
fun BharatSecurityApp(
    config: LauncherConfig,
    allApps: List<InstalledApp>,
    onOpenHiddenVault: () -> Unit,
    onOpenPasswordVault: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val dpm = remember { context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager }
    val encStatus = remember {
        when (dpm?.storageEncryptionStatus) {
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE, DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER -> "Encrypted (Active)"
            DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_DEFAULT_KEY -> "Encrypted (Default Key)"
            DevicePolicyManager.ENCRYPTION_STATUS_INACTIVE -> "Not Encrypted"
            else -> "Unavailable"
        }
    }
    val selinuxMode = remember {
        runCatching {
            val p = Runtime.getRuntime().exec("getenforce")
            val out = p.inputStream.bufferedReader().readText().trim()
            if (out.isNotBlank()) out
            else if (bn) "সীমাবদ্ধ (অ্যাপ স্যান্ডবক্স — kernel পড়তে AOSP/shell প্রয়োজন)"
            else "Restricted (App Sandbox — read requires AOSP/shell)"
        }.getOrElse {
            if (bn) "অপ্রাপ্য (অ্যান্ড্রয়েড স্যান্ডবক্স)"
            else "Unavailable (Restricted by Android Sandbox)"
        }
    }
    val keyStoreOk = remember { BharatEncryptedVault.isEncryptionAvailable() }

    val permSummary = remember(allApps) {
        val pm = context.packageManager
        val targets = listOf(
            "Camera" to Manifest.permission.CAMERA,
            "Microphone" to Manifest.permission.RECORD_AUDIO,
            "Location" to Manifest.permission.ACCESS_FINE_LOCATION,
            "Contacts" to Manifest.permission.READ_CONTACTS,
            "SMS" to Manifest.permission.READ_SMS
        )
        targets.map { (label, perm) ->
            val grantedPkgs = allApps.filter { app ->
                runCatching { pm.checkPermission(perm, app.packageName) == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)
            }
            Triple(label, grantedPkgs.size, grantedPkgs.take(5).joinToString(", ") { it.label })
        }
    }

    BharatAppScaffold(
        title = if (bn) "Bharat সিকিউরিটি সেন্টার" else "Bharat Security",
        subtitle = if (bn) "এনক্রিপশন, পারমিশন অডিট ও প্রাইভেট স্পেস" else "Encryption, Permission Audit & Privacy",
        icon = Icons.Rounded.Shield,
        accent = Color(0xFF10B981),
        config = config,
        onDismiss = onDismiss
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            item {
                Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(24.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (bn) "সিস্টেম সুরক্ষা অবস্থা (Real-Time)" else "Real-Time Protection Status", color = Color(0xFF34D399), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Storage Encryption: $encStatus", color = Color.White, fontSize = 12.sp)
                    Text("SELinux Status: $selinuxMode", color = Color.White, fontSize = 12.sp)
                    Text("AndroidKeyStore AES-256: ${if (keyStoreOk) "Active ✓" else "Unavailable"}", color = if (keyStoreOk) Color(0xFF34D399) else SaffronAccent, fontSize = 12.sp)
                    Text("App Lock Protected: ${config.lockedPackages.size} apps • Hidden Vault: ${config.hiddenPackages.size} apps", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onOpenPasswordVault, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)), modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Text(if (bn) "পাসওয়ার্ড ভল্ট" else "Password Vault", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = onOpenHiddenVault, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) {
                        Text(if (bn) "হাইডেন স্পেস" else "Private Space", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Text(if (bn) "ইনস্টলড অ্যাপ পারমিশন অডিট:" else "Granted Permissions Audit (${allApps.size} apps):", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            items(permSummary) { (label, count, sample) ->
                Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("$count apps", color = SaffronAccent, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                    if (sample.isNotBlank()) {
                        Text(sample, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            item {
                Button(onClick = { DeviceSystemHelper.openPrivacySettings(context) }, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f)), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Text(if (bn) "সিস্টেম প্রাইভেসি ড্যাশবোর্ড খুলুন" else "Open System Privacy Dashboard", color = Color.White)
                }
            }
        }
    }
}

// =========================================================================
// 6. BHARAT THEMES STUDIO (Create, Save, Apply, Export & Import JSON)
// =========================================================================
@Composable
fun BharatThemesApp(
    config: LauncherConfig,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var themeName by remember { mutableStateOf("") }
    var savedThemes by remember { mutableStateOf(BharatThemeStudioManager.listThemes(context)) }
    var pendingExportJson by remember { mutableStateOf("") }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && pendingExportJson.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingExportJson.toByteArray(Charsets.UTF_8)) }
                Toast.makeText(context, if (bn) "✓ থিম এক্সপোর্ট সম্পন্ন!" else "✓ Theme JSON exported!", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val imported = BharatThemeStudioManager.importThemeJson(context, txt)
                if (imported != null) {
                    savedThemes = BharatThemeStudioManager.listThemes(context)
                    onUpdateConfig(BharatThemeStudioManager.applyToConfig(imported, config))
                    Toast.makeText(context, "✓ Imported & applied: ${imported.name}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Invalid theme JSON file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    BharatAppScaffold(
        title = if (bn) "Bharat থিম স্টুডিও" else "Bharat Theme Studio",
        subtitle = if (bn) "তৈরি, সেভ, এক্সপোর্ট ও ইমপোর্ট (.json)" else "Create, Save, Export & Import Themes",
        icon = Icons.Rounded.Palette,
        accent = Color(0xFFA855F7),
        config = config,
        onDismiss = onDismiss
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            item {
                Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(22.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (bn) "বর্তমান সেটআপ নতুন থিম হিসেবে সেভ করুন:" else "Save Current Setup as Custom Theme:", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = themeName,
                            onValueChange = { themeName = it },
                            placeholder = { Text(if (bn) "থিমের নাম লিখুন..." else "e.g. Royal Gold AMOLED", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            BharatThemeStudioManager.saveFromConfig(context, themeName.ifBlank { "My Bharat Theme" }, config)
                            savedThemes = BharatThemeStudioManager.listThemes(context)
                            themeName = ""
                            Toast.makeText(context, if (bn) "✓ থিম সেভ হয়েছে!" else "✓ Theme saved!", Toast.LENGTH_SHORT).show()
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7))) {
                            Text(if (bn) "সেভ" else "Save", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(onClick = { importer.launch(arrayOf("application/json", "*/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f)), modifier = Modifier.fillMaxWidth()) {
                        Text(if (bn) "📂 JSON থিম ইমপোর্ট করুন" else "📂 Import .bharattheme.json", color = Color.White)
                    }
                }
            }
            item {
                Text(if (bn) "১-ক্লিক OS প্রিসেট:" else "1-Click OS Presets:", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OsLookPreset.entries) { preset ->
                        val active = config.osLookPreset == preset
                        Column(
                            modifier = Modifier
                                .width(138.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) SaffronAccent else Color.White.copy(alpha = 0.08f))
                                .clickable { onUpdateConfig(HybridDesignEngine.applyPreset(config, preset)) }
                                .padding(12.dp)
                        ) {
                            Text(if (bn) preset.nameBn else preset.nameEn, color = if (active) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(if (bn) preset.tagBn else preset.tagEn, color = if (active) Color.Black.copy(0.75f) else Color.White.copy(0.6f), fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }
            item {
                Text(if (bn) "সেভ করা থিমসমূহ (${savedThemes.size}):" else "Saved Custom Themes (${savedThemes.size}):", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            if (savedThemes.isEmpty()) {
                item {
                    Text(if (bn) "এখনও কোনো কাস্টম থিম সেভ করা হয়নি।" else "No custom themes saved yet. Save one above!", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
                }
            } else {
                items(savedThemes, key = { it.id }) { t ->
                    Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(t.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("Preset: ${t.presetId} • Icon ${t.appIconSizeDp}dp • Blur ${t.ccBlurDp}dp", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { onUpdateConfig(BharatThemeStudioManager.applyToConfig(t, config)); Toast.makeText(context, "✓ Applied ${t.name}", Toast.LENGTH_SHORT).show() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)), modifier = Modifier.weight(1f)) {
                                Text("Apply", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(onClick = {
                                pendingExportJson = BharatThemeStudioManager.exportThemeJson(t)
                                exporter.launch("${t.name.replace(" ", "_")}.bharattheme.json")
                            }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF)), modifier = Modifier.weight(1f)) {
                                Text("Export", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = {
                                BharatThemeStudioManager.deleteTheme(context, t.id)
                                savedThemes = BharatThemeStudioManager.listThemes(context)
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444))
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 7. BHARAT CLOUD (Honest Local Snapshots + Android SAF Cloud Drive Sync)
// =========================================================================
@Composable
fun BharatCloudApp(
    config: LauncherConfig,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val prefs = remember { LauncherPrefs(context) }
    val backupDir = remember { File(context.filesDir, "backups").apply { mkdirs() } }
    var rev by remember { mutableIntStateOf(0) }
    val snapshots = remember(rev) { backupDir.listFiles()?.filter { it.name.endsWith(".bharatos") }?.sortedByDescending { it.lastModified() }.orEmpty() }

    val safExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            runCatching {
                val json = prefs.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                Toast.makeText(context, if (bn) "✓ ক্লাউড ড্রাইভ / ফাইলে ব্যাকআপ সেভ হয়েছে!" else "✓ Saved to Cloud/Document Provider!", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val safImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val restored = prefs.importBackupJson(raw)
                if (restored != null) {
                    onUpdateConfig(restored)
                    Toast.makeText(context, if (bn) "✓ রিস্টোর সম্পন্ন!" else "✓ Backup Restored!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    BharatAppScaffold(
        title = if (bn) "Bharat ক্লাউড ও ব্যাকআপ" else "Bharat Cloud",
        subtitle = "Uses Android SAF / Drive Provider (No proprietary lock-in)",
        icon = Icons.Rounded.CloudSync,
        accent = Color(0xFF06B6D4),
        config = config,
        onDismiss = onDismiss
    ) {
        Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(22.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val scope = rememberCoroutineScope()
            var serverUrlInput by remember { mutableStateOf(com.bharatos.launcher.system.cloud.BharatCloudClient.getServerUrl(context)) }
            var cloudStatusMsg by remember { mutableStateOf<String?>(null) }

            Text(
                if (bn) "সিস্টেমের সব লেআউট, উইজেট ও সেটিংস লোকাল এনক্রিপ্টেড স্ন্যাপশট (.bharatos.enc), Google Drive/SAF অথবা Bharat Cloud সার্ভারে ব্যাকআপ রাখুন।"
                else "Save full .bharatos / AES-GCM encrypted (.bharatos.enc) snapshots locally, to Google Drive via SAF, or to your self-hosted Bharat Cloud Server.",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp
            )
            OutlinedTextField(
                value = serverUrlInput,
                onValueChange = { serverUrlInput = it },
                placeholder = { Text("Self-hosted Cloud URL (e.g. https://cloud.local:8090)", fontSize = 11.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (cloudStatusMsg != null) {
                Text(cloudStatusMsg!!, color = Color(0xFF38BDF8), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val res = com.bharatos.launcher.system.backup.BharatBackupEngine.createLocalEncryptedSnapshot(context, prefs, config)
                    rev++
                    Toast.makeText(
                        context,
                        if (res.isSuccess) (if (bn) "🔐 এনক্রিপ্টেড স্ন্যাপশট সেভ হয়েছে" else "🔐 Encrypted .bharatos.enc saved") else "Backup error",
                        Toast.LENGTH_SHORT
                    ).show()
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF06B6D4)), modifier = Modifier.weight(1f)) {
                    Text(if (bn) "এনক্রিপ্টেড সেভ" else "AES Snapshot", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(onClick = {
                    com.bharatos.launcher.system.cloud.BharatCloudClient.setServerUrl(context, serverUrlInput)
                    scope.launch {
                        cloudStatusMsg = com.bharatos.launcher.system.cloud.BharatCloudClient.checkHealth(context).message
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)), modifier = Modifier.weight(1f)) {
                    Text(if (bn) "ক্লাউড চেক" else "Check Cloud", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { safExport.launch("BharatOS-v3.4.1.bharatos") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), modifier = Modifier.weight(1f)) {
                    Text(if (bn) "ড্রাইভে পাঠান" else "Save to Drive", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { safImport.launch(arrayOf("*/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f)), modifier = Modifier.weight(1f)) {
                    Text(if (bn) "ফাইল রিস্টোর" else "Restore File", color = Color.White, fontSize = 11.sp)
                }
            }
        }
        Text(if (bn) "লোকাল ব্যাকআপ স্ন্যাপশট (${snapshots.size}):" else "Local Snapshots (${snapshots.size}):", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            items(snapshots, key = { it.name }) { file ->
                Row(
                    Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(16.dp)).padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(file.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${(file.length() / 1024L).coerceAtLeast(1L)} KB", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            val restored = prefs.importBackupJson(file.readText())
                            if (restored != null) {
                                onUpdateConfig(restored)
                                Toast.makeText(context, "✓ Restored ${file.name}", Toast.LENGTH_SHORT).show()
                            }
                        }) { Text("Restore", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        IconButton(onClick = { file.delete(); rev++ }) { Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 8. BHARAT AI ASSISTANT (On-Device NLP + Voice/TTS + Confirmation Gate)
// =========================================================================
private data class AiChatEntry(val fromUser: Boolean, val text: String)
private data class PendingAiAction(val title: String, val execute: () -> Unit)

@Composable
fun BharatAiAssistantApp(
    config: LauncherConfig,
    metrics: DeviceMetrics,
    allApps: List<InstalledApp>,
    onOpenSettingsPage: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onLockScreen: () -> Unit,
    onUpdateConfig: (LauncherConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var input by remember { mutableStateOf("") }
    var messages by remember {
        mutableStateOf(
            listOf(
                AiChatEntry(
                    false,
                    if (bn) "নমস্কার! আমি ভারত AI (অন-ডিভাইস অ্যাসিস্ট্যান্ট)। আপনি অ্যাপ খুলতে, সেটিংস খুঁজতে, অঙ্ক/কারেন্সি হিসাব করতে, ব্যাটারি/RAM/রিফ্রেশ রেট জানতে বা টর্চ/DND/লক করতে বলতে পারেন।"
                    else "Namaste! I'm Bharat AI (On-Device Assistant). Ask me to open apps, search settings, calculate math/currency, check live battery/RAM/Hz, save notes, or confirm sensitive actions like Torch/Bluetooth/Lock."
                )
            )
        )
    }
    var pendingAction by remember { mutableStateOf<PendingAiAction?>(null) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = if (bn) Locale("bn", "IN") else Locale("en", "IN")
            }
        }
        tts = engine
        onDispose { engine.stop(); engine.shutdown() }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) input = spoken
        }
    }

    fun reply(text: String, speak: Boolean = false) {
        messages = messages + AiChatEntry(false, text)
        if (speak) runCatching { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "bharat_ai") }
    }

    fun processCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        messages = messages + AiChatEntry(true, cmd)
        val appPairs = allApps.map { it.packageName to it.label }
        when (val intent = BharatAiCommandEngine.parse(cmd, appPairs)) {
            is AiCommandIntent.Currency -> reply("💱 $cmd = ${intent.converted}", speak = true)
            is AiCommandIntent.Math -> reply("🧮 $cmd = ${intent.result}", speak = true)
            AiCommandIntent.ConfirmTorch -> {
                pendingAction = PendingAiAction(if (bn) "ফ্ল্যাশলাইট টগল করবেন?" else "Toggle hardware Flashlight?") {
                    onToggleTorch()
                    reply("✓ Flashlight toggled.")
                }
                reply(if (bn) "নিরাপত্তার জন্য নিচে নিশ্চিত করুন (Confirm)।" else "Please confirm below before toggling Flashlight.")
            }
            AiCommandIntent.ConfirmBluetooth -> {
                pendingAction = PendingAiAction(if (bn) "ব্লুটুথ টগল/প্যানেল খুলবেন?" else "Toggle Bluetooth / open system dialog?") {
                    val out = BharatSystemBridge.toggleBluetoothInPlace(context)
                    reply(if (bn) out.messageBn else out.messageEn)
                }
                reply(if (bn) "ব্লুটুথ অ্যাকশন কনফার্ম করুন:" else "Please confirm Bluetooth action below:")
            }
            AiCommandIntent.ConfirmLockScreen -> {
                pendingAction = PendingAiAction(if (bn) "স্ক্রিন লক করবেন?" else "Lock device screen now?") {
                    onDismiss()
                    onLockScreen()
                }
                reply(if (bn) "স্ক্রিন লক করার আগে নিশ্চিত করুন:" else "Confirm before locking the screen:")
            }
            AiCommandIntent.ConfirmDnd -> {
                pendingAction = PendingAiAction(if (bn) "DND টগল করবেন?" else "Toggle Do Not Disturb?") {
                    val out = BharatSystemBridge.toggleDndInPlace(context)
                    reply(if (bn) out.messageBn else out.messageEn)
                }
                reply(if (bn) "DND পরিবর্তনের আগে নিশ্চিত করুন:" else "Please confirm DND change below:")
            }
            AiCommandIntent.QueryBattery -> reply(
                "🔋 Battery: ${metrics.batteryPct}% (${metrics.batteryHealthEn}) • ${String.format("%.1f°C", metrics.batteryTempC)} • ${metrics.batteryPlugType} • ${metrics.batteryVoltageMv}mV",
                speak = true
            )
            AiCommandIntent.QueryMemory -> reply(
                String.format("💾 RAM: %.1f / %.1f GB • Storage: %.1f / %.0f GB", metrics.ramUsedGb, metrics.ramTotalGb, metrics.storageUsedGb, metrics.storageTotalGb),
                speak = true
            )
            AiCommandIntent.QueryDisplay -> reply(
                "🖥️ Display: ${metrics.currentRefreshHz}Hz live (Hardware Max: ${metrics.maxSupportedRefreshHz}Hz, Modes: ${metrics.supportedRefreshRates.joinToString("/")}Hz) • ${metrics.screenResolutionText}",
                speak = true
            )
            is AiCommandIntent.SaveNote -> {
                onUpdateConfig(config.copy(quickNote = intent.noteText))
                reply("📝 Quick Note updated: \"${intent.noteText}\"")
            }
            is AiCommandIntent.OpenSettings -> {
                onDismiss()
                onOpenSettingsPage(intent.pageKey)
            }
            is AiCommandIntent.LaunchApp -> {
                val app = allApps.firstOrNull { it.packageName == intent.packageName }
                if (app != null) {
                    reply("🚀 Opening ${app.label}...")
                    onDismiss()
                    com.bharatos.launcher.data.AppRepository.launchApp(context, app)
                } else {
                    reply("App unavailable: ${intent.label}")
                }
            }
            AiCommandIntent.Unknown -> reply(
                if (bn) "আমি অন-ডিভাইস কমান্ড বুঝি। চেষ্টা করুন: \"battery\", \"ram\", \"refresh rate\", \"100 USD\", \"25*8\", \"note hello\", বা \"torch\"।"
                else "Try on-device commands like: \"battery\", \"ram\", \"display hz\", \"100 USD\", \"45*12\", \"note Buy milk\", \"torch\", or an app name!"
            )
        }
    }

    BharatAppScaffold(
        title = if (bn) "ভারত AI অ্যাসিস্ট্যান্ট" else "Bharat AI Assistant",
        subtitle = "Privacy-First On-Device Engine (Zero Cloud Upload)",
        icon = Icons.Rounded.AutoAwesome,
        accent = SaffronAccent,
        config = config,
        onDismiss = onDismiss
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Battery", "RAM", "Display Hz", "100 USD", "Torch", "Wi-Fi")) { chip ->
                Box(
                    Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).clickable { processCommand(chip) }.padding(horizontal = 12.dp, vertical = 7.dp)
                ) { Text(chip, color = GoldAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { msg ->
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = if (msg.fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
                    Text(
                        text = msg.text,
                        color = if (msg.fromUser) Color.Black else Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .widthIn(max = 290.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (msg.fromUser) SaffronAccent else Color.White.copy(alpha = 0.10f))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        pendingAction?.let { act ->
            Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("⚠️ ${act.title}", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { act.execute(); pendingAction = null }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), modifier = Modifier.weight(1f)) {
                        Text(if (bn) "নিশ্চিত (Confirm)" else "Confirm", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { pendingAction = null; reply("Cancelled.") }, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.16f)), modifier = Modifier.weight(1f)) {
                        Text(if (bn) "বাতিল" else "Cancel", color = Color.White)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(onClick = {
                runCatching {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (bn) "bn-IN" else "en-IN")
                    }
                    speechLauncher.launch(intent)
                }.onFailure { Toast.makeText(context, "Voice input unavailable", Toast.LENGTH_SHORT).show() }
            }) { Icon(Icons.Rounded.Mic, null, tint = SaffronAccent) }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(if (bn) "ভারত AI-কে জিজ্ঞাসা করুন..." else "Ask Bharat AI...", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                val txt = input
                input = ""
                processCommand(txt)
            }) { Icon(Icons.AutoMirrored.Rounded.Send, null, tint = Color(0xFF34D399)) }
        }
    }
}

// =========================================================================
// 9. BHARAT PASSWORD MANAGER (AndroidKeyStore AES-256-GCM + Biometric/PIN Gate)
// =========================================================================
@Composable
fun BharatPasswordManagerApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var unlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var creds by remember { mutableStateOf<List<VaultCredential>>(emptyList()) }
    var vaultSearch by remember { mutableStateOf("") }
    var revealedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var newTitle by remember { mutableStateOf("") }
    var newUser by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }

    val filteredCreds = remember(creds, vaultSearch) {
        val q = vaultSearch.trim()
        if (q.isEmpty()) creds
        else creds.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.username.contains(q, ignoreCase = true) ||
                it.siteUrl.contains(q, ignoreCase = true)
        }
    }

    fun unlockAndLoad() {
        unlocked = true
        creds = BharatEncryptedVault.loadCredentials(context)
    }

    LaunchedEffect(Unit) {
        if (config.useBiometricLock) {
            DeviceSystemHelper.promptBiometric(
                context = context,
                title = "Bharat Password Vault",
                subtitle = "Unlock AES-256 encrypted credentials",
                onSuccess = { unlockAndLoad() },
                onFallbackToPin = {}
            )
        }
    }

    BharatAppScaffold(
        title = if (bn) "Bharat পাসওয়ার্ড ভল্ট" else "Bharat Password Vault",
        subtitle = "AndroidKeyStore AES-256-GCM Encrypted",
        icon = Icons.Rounded.VpnKey,
        accent = Color(0xFF6366F1),
        config = config,
        onDismiss = onDismiss,
        trailing = {
            if (unlocked) {
                IconButton(onClick = { showAddForm = !showAddForm }) {
                    Icon(if (showAddForm) Icons.Rounded.Close else Icons.Rounded.Add, null, tint = Color.White)
                }
            }
        }
    ) {
        if (!unlocked) {
            Column(
                modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(26.dp)).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Lock, null, tint = Color(0xFF6366F1), modifier = Modifier.size(44.dp))
                Text(if (bn) "পিন দিয়ে ভল্ট খুলুন" else "Enter BharatOS PIN to unlock Vault", color = Color.White, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = {
                        if (pinInput == config.appLockPin) unlockAndLoad()
                        else Toast.makeText(context, if (bn) "ভুল পিন" else "Wrong PIN", Toast.LENGTH_SHORT).show()
                    }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1))) {
                        Text(if (bn) "আনলক" else "Unlock", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    if (config.useBiometricLock) {
                        Button(onClick = {
                            DeviceSystemHelper.promptBiometric(context, "Password Vault", "Verify identity", { unlockAndLoad() }, {})
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f))) {
                            Icon(Icons.Rounded.Fingerprint, null, tint = GoldAccent)
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = vaultSearch,
                onValueChange = { vaultSearch = it },
                placeholder = { Text(if (bn) "সেভ করা পাসওয়ার্ড খুঁজুন..." else "Search saved credentials...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.6f)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            )
            if (showAddForm) {
                Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(20.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, label = { Text(if (bn) "সার্ভিস / অ্যাপ" else "Service / App") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newUser, onValueChange = { newUser = it }, label = { Text(if (bn) "ইউজারনেম / ইমেইল" else "Username / Email") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text(if (bn) "পাসওয়ার্ড" else "Password") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White), modifier = Modifier.weight(1f))
                        TextButton(onClick = { newPass = BharatEncryptedVault.generateStrongPassword() }) { Text("Gen", color = GoldAccent, fontWeight = FontWeight.Bold) }
                    }
                    Button(onClick = {
                        if (newTitle.isNotBlank() && newPass.isNotBlank()) {
                            val next = listOf(
                                VaultCredential(UUID.randomUUID().toString().take(8), newTitle.trim(), newUser.trim(), newPass, "", "", System.currentTimeMillis())
                            ) + creds
                            if (BharatEncryptedVault.saveCredentials(context, next)) {
                                creds = next
                                newTitle = ""; newUser = ""; newPass = ""; showAddForm = false
                            } else {
                                Toast.makeText(context, if (bn) "এনক্রিপশন ত্রুটি — সংরক্ষণ করা যায়নি" else "AndroidKeyStore encryption failed — could not save", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, if (bn) "অ্যাপ ও পাসওয়ার্ড লিখুন" else "Enter title and password", Toast.LENGTH_SHORT).show()
                        }
                    }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30D158)), modifier = Modifier.fillMaxWidth()) {
                        Text(if (bn) "এনক্রিপ্ট ও সেভ করুন" else "Encrypt & Save", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                if (filteredCreds.isEmpty()) {
                    item {
                        Text(
                            if (creds.isEmpty()) {
                                if (bn) "কোনো পাসওয়ার্ড সেভ নেই। উপরে + চেপে যোগ করুন।" else "Vault is empty. Tap + to add an AES-256 encrypted credential."
                            } else {
                                if (bn) "কোনো মিল পাওয়া যায়নি।" else "No matching credentials."
                            },
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                }
                items(filteredCreds, key = { it.id }) { c ->
                    val shown = c.id in revealedIds
                    Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(c.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(c.username.ifBlank { "—" }, color = Color.White.copy(alpha = 0.62f), fontSize = 11.sp)
                            }
                            Row {
                                IconButton(onClick = { revealedIds = if (shown) revealedIds - c.id else revealedIds + c.id }) {
                                    Icon(if (shown) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText(c.title, c.password))
                                    Toast.makeText(context, if (bn) "কপি হয়েছে" else "Password copied", Toast.LENGTH_SHORT).show()
                                }) { Icon(Icons.Rounded.ContentCopy, null, tint = Color(0xFF34D399), modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = {
                                    val next = creds.filterNot { it.id == c.id }
                                    if (BharatEncryptedVault.saveCredentials(context, next)) creds = next
                                }) { Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp)) }
                            }
                        }
                        Text(if (shown) c.password else "••••••••••••", color = GoldAccent, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 10. BHARAT DEVICE MANAGER (100% Real Hardware, Thermal, Sensors & Ping)
// =========================================================================
@Composable
fun BharatDeviceManagerApp(
    config: LauncherConfig,
    metrics: DeviceMetrics,
    onRefreshMetrics: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    val scope = rememberCoroutineScope()
    var pingMs by remember { mutableIntStateOf(-2) } // -2 = idle, -1 = offline
    var cleanedMsg by remember { mutableStateOf<String?>(null) }
    val sensors = remember {
        runCatching {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            sm?.getSensorList(Sensor.TYPE_ALL).orEmpty().map { it.name }.distinct()
        }.getOrDefault(emptyList())
    }

    LaunchedEffect(Unit) {
        onRefreshMetrics()
        pingMs = BharatAudioEffectsEngine.measureNetworkLatencyMs()
    }

    BharatAppScaffold(
        title = if (bn) "Bharat ডিভাইস ম্যানেজার" else "Bharat Device Manager",
        subtitle = "${metrics.deviceModel} • Android ${metrics.androidRelease}",
        icon = Icons.Rounded.Memory,
        accent = Color(0xFF14B8A6),
        config = config,
        onDismiss = onDismiss,
        trailing = {
            IconButton(onClick = {
                onRefreshMetrics()
                scope.launch { pingMs = BharatAudioEffectsEngine.measureNetworkLatencyMs() }
            }) { Icon(Icons.Rounded.Refresh, null, tint = Color.White) }
        }
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            item {
                Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(22.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Display & Refresh Hardware", color = Color(0xFF34D399), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Active Refresh: ${metrics.currentRefreshHz}Hz  |  Panel Max: ${metrics.maxSupportedRefreshHz}Hz", color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    Text("Supported Modes: ${metrics.supportedRefreshRates.joinToString(", ") { "${it}Hz" }}", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                    Text("Resolution: ${metrics.screenResolutionText}", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                }
            }
            item {
                Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(22.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SoC, RAM, Storage & Thermal", color = SaffronAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("CPU: ${metrics.hardwareName.uppercase()} (${metrics.cpuAbi}, ${metrics.cpuCores} cores)", color = Color.White, fontSize = 12.sp)
                    Text("Kernel: ${metrics.kernelVersion}", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text(String.format("RAM: %.2f / %.2f GB  |  Storage: %.1f / %.0f GB", metrics.ramUsedGb, metrics.ramTotalGb, metrics.storageUsedGb, metrics.storageTotalGb), color = Color.White, fontSize = 12.sp)
                    Text("Thermal Status: ${metrics.thermalStatusLabel}", color = GoldAccent, fontSize = 12.sp)
                    Text("Network Ping: ${when (pingMs) { -2 -> "Measuring..."; -1 -> "Offline / Unreachable"; else -> "${pingMs} ms" }}", color = Color(0xFF38BDF8), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            }
            item {
                Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(22.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Battery Telemetry (Real BatteryManager)", color = Color(0xFF30D158), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Level: ${metrics.batteryPct}% • ${metrics.batteryPlugType} • Health: ${metrics.batteryHealthEn}", color = Color.White, fontSize = 12.sp)
                    Text("Voltage: ${if (metrics.batteryVoltageMv > 0) "${metrics.batteryVoltageMv} mV" else "Unavailable"} • Temp: ${String.format("%.1f°C", metrics.batteryTempC)}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    Text("Tech: ${metrics.batteryTech} • Cycles: ${if (metrics.batteryCycleCount >= 0) metrics.batteryCycleCount.toString() else "Unavailable"}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    Text("NFC Hardware: ${if (metrics.hasNfcHardware) "Available" else "Unavailable"} • Step Sensor: ${if (metrics.hasStepSensor) "Available" else "Unavailable"} • Compass: ${if (metrics.hasCompassSensor) "Available" else "Unavailable"}", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                    Text("App Privilege: ${if (metrics.isPrivilegedSystemApp) "System / Privileged" else "Standard User App (Launcher Mode)"}", color = GoldAccent, fontSize = 11.sp)
                }
            }
            item {
                Button(onClick = {
                    val freed = BharatSystemBridge.cleanJunkCacheKb(context)
                    onRefreshMetrics()
                    cleanedMsg = if (freed > 0) "✓ Freed ${freed} KB temp cache" else "Cache already clean (0 KB removed)"
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF14B8A6)), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Text(cleanedMsg ?: "Clean App Cache (Real)", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
            item {
                val inv = remember { com.bharatos.launcher.core.hardware.BharatHardwareManager.collectInventory(context) }
                val netSnap = remember { com.bharatos.launcher.system.network.BharatNetworkEngine.readSnapshot(context) }
                val devConn = remember { com.bharatos.launcher.system.connectivity.BharatDeviceConnectivityEngine.inspectConnectivity(context) }
                val crashes = remember { com.bharatos.launcher.diagnostics.BharatDiagnosticsEngine.readCrashReports(context) }
                val exits = remember { com.bharatos.launcher.diagnostics.BharatDiagnosticsEngine.readHistoricalExitReasons(context) }
                val memSample = remember { com.bharatos.launcher.diagnostics.BharatDiagnosticsEngine.readMemoryTelemetry() }
                val powerAssess = remember(metrics.batteryTempC, metrics.isCharging) {
                    com.bharatos.launcher.system.power.BharatPowerEngine.assessThermalRisk(metrics.batteryTempC, metrics.isCharging)
                }
                val rotVecOk = remember { com.bharatos.launcher.core.sensors.BharatSensorFusionEngine.hasHardwareRotationVector(context) }
                val privQuota = remember { com.bharatos.launcher.system.privacy.BharatPrivacySafetyEngine.inspectPrivacyAndStorageQuota(context) }
                val iceCard = remember { com.bharatos.launcher.system.privacy.BharatPrivacySafetyEngine.loadEmergencyCard(context) }
                Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(22.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("BHARAT Diagnostics V3.0 (Hardware, Boot & Quality)", color = SaffronAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Boot Slot: ${inv.bootStatus.activeSlot} • AVB: ${inv.bootStatus.verifiedBootState}", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text("Cameras: ${inv.cameras.size} (${inv.cameras.joinToString { it.facingLabel }}) • RotVector: $rotVecOk • Vib: ${inv.hasVibrator} (Amp:${inv.vibratorAmplitudeControl})", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                    Text("Biometric HAL: ${inv.biometricCapability}", color = Color(0xFF34D399), fontSize = 11.sp)
                    Text("Network: ${netSnap.activeTransport} • Validated:${netSnap.isValidatedInternet} • PrivateDNS:${netSnap.privateDnsMode}", color = Color(0xFF38BDF8), fontSize = 11.sp)
                    Text("Data (30d): Wi-Fi ${com.bharatos.launcher.system.network.BharatNetworkEngine.formatBytesReadable(netSnap.wifiMonthlyBytes)} | Mobile ${com.bharatos.launcher.system.network.BharatNetworkEngine.formatBytesReadable(netSnap.mobileMonthlyBytes)} (Perm:${netSnap.usageAccessGranted})", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    Text("Privacy Perms: Cam=${privQuota.cameraPermGranted}, Mic=${privQuota.micPermGranted}, Loc=${privQuota.fineLocationGranted} • Free Storage: ${String.format("%.1f GB", privQuota.freeStorageGb)}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    Text("Peripherals: KB=${devConn.hasKeyboard}, Mouse=${devConn.hasMouse}, Pad=${devConn.hasGamepad}, Stylus=${devConn.hasStylus}, ExtDisp=${devConn.externalDisplayCount}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    Text("Thermal Guard: ${powerAssess.severityLabel} • ${powerAssess.recommendedProfile}", color = GoldAccent, fontSize = 11.sp)
                    Text(String.format("Heap Telemetry: %.1f / %.0f MB (Native: %.1f MB)", memSample.jvmUsedMb, memSample.jvmMaxMb, memSample.nativeHeapAllocatedMb), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text("Recorded Crashes: ${crashes.size} • OS Exits/ANR Logs: ${exits.size}", color = if (crashes.isEmpty()) Color(0xFF34D399) else Color(0xFFEF4444), fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val json = com.bharatos.launcher.diagnostics.BharatDiagnosticsEngine.exportDiagnosticBundleJson(context, metrics, inv)
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "BharatOS V3.0 Diagnostic Report")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(Intent.createChooser(send, "Share Diagnostic Report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A84FF)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(if (bn) "JSON শেয়ার" else "Share JSON", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val json = com.bharatos.launcher.diagnostics.BharatDiagnosticsEngine.exportDiagnosticBundleJson(context, metrics, inv)
                                val ok = com.bharatos.launcher.system.documents.BharatDocumentPrintEngine.printTextDocument(
                                    context = context,
                                    jobName = "BharatOS_Diagnostics",
                                    title = "Bharat OS System Diagnostic Report (${metrics.deviceModel})",
                                    bodyText = json
                                )
                                if (!ok) Toast.makeText(context, "Print service unavailable", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(if (bn) "প্রিন্ট রিপোর্ট" else "Print PDF", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = { com.bharatos.launcher.system.privacy.BharatPrivacySafetyEngine.dialEmergencyContact(context, iceCard) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = if (bn) "🆘 জরুরি ICE কল (${iceCard.emergencyContactNumber})" else "🆘 Emergency ICE Dialer (${iceCard.emergencyContactNumber})",
                            color = Color(0xFFEF4444),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            item {
                Column(Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(22.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Detected Hardware Sensors (${sensors.size})", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    sensors.take(15).forEach { s ->
                        Text("• $s", color = Color.White.copy(alpha = 0.74f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (sensors.size > 15) {
                        Text("...and ${sensors.size - 15} more", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
