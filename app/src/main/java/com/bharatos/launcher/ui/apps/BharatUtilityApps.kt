package com.bharatos.launcher.ui.apps

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.ui.components.liquidGlass
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sqrt

// =========================================================================
// 1. BHARATOS NATIVE CALCULATOR (iOS / Nothing Liquid Glass)
// =========================================================================
@Composable
fun BharatCalculatorApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    BackHandler(enabled = true) { onDismiss() }

    var expr by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }
    var history by remember { mutableStateOf<List<String>>(emptyList()) }
    var calcTab by remember { mutableIntStateOf(0) } // 0=Calc, 1=Currency, 2=Units
    var convInput by remember { mutableStateOf("100") }
    var unitKind by remember { mutableIntStateOf(0) } // 0=Length, 1=Weight, 2=Temp, 3=Data

    fun evaluate(raw: String): String? {
        val cleaned = raw.replace("×", "*").replace("÷", "/").replace("−", "-")
        return DeviceSystemHelper.evaluateSimpleMath(cleaned)
    }

    fun onPressKey(key: String) {
        if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 10L)
        when (key) {
            "AC" -> { expr = ""; resultText = "0" }
            "⌫" -> {
                if (expr.isNotEmpty()) expr = expr.dropLast(1)
                resultText = evaluate(expr) ?: expr.ifEmpty { "0" }
            }
            "=" -> {
                val res = evaluate(expr)
                if (res != null) {
                    history = (listOf("$expr = $res") + history).take(12)
                    resultText = res
                    expr = res
                }
            }
            "√" -> {
                val v = (evaluate(expr) ?: expr).toDoubleOrNull()
                if (v != null && v >= 0.0) {
                    val r = sqrt(v)
                    val s = if (r == r.toLong().toDouble()) r.toLong().toString() else String.format("%.4f", r).trimEnd('0').trimEnd('.')
                    history = (listOf("√$v = $s") + history).take(12)
                    expr = s; resultText = s
                }
            }
            "x²" -> {
                val v = (evaluate(expr) ?: expr).toDoubleOrNull()
                if (v != null) {
                    val r = v * v
                    val s = if (r == r.toLong().toDouble()) r.toLong().toString() else String.format("%.4f", r).trimEnd('0').trimEnd('.')
                    history = (listOf("$v² = $s") + history).take(12)
                    expr = s; resultText = s
                }
            }
            "%" -> {
                val v = (evaluate(expr) ?: expr).toDoubleOrNull()
                if (v != null) {
                    val s = (v / 100.0).toString()
                    expr = s; resultText = s
                }
            }
            else -> {
                expr += key
                resultText = evaluate(expr) ?: resultText
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B0E16), Color(0xFF05070B))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFFF9933)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Calculate, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                        }
                        Text(if (bn) "BharatOS ক্যালকুলেটর" else "BharatOS Calculator", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(16.dp)).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(if (bn) "ক্যালক" else "Calc", if (bn) "💱 কারেন্সি" else "💱 Currency", if (bn) "📏 ইউনিট" else "📏 Units").forEachIndexed { idx, lbl ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (calcTab == idx) Color(0xFFFF9933) else Color.Transparent)
                                .clickable { calcTab = idx }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(lbl, color = if (calcTab == idx) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (calcTab == 1) {
                val amt = convInput.toDoubleOrNull() ?: 0.0
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = convInput,
                        onValueChange = { convInput = it },
                        label = { Text(if (bn) "পরিমাণ (Amount)" else "Enter Amount") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    listOf(
                        "USD → INR" to String.format("₹ %.2f", amt * 84.5),
                        "EUR → INR" to String.format("₹ %.2f", amt * 91.2),
                        "GBP → INR" to String.format("₹ %.2f", amt * 107.4),
                        "AED → INR" to String.format("₹ %.2f", amt * 23.0),
                        "INR → BDT" to String.format("৳ %.2f", amt * 1.42),
                        "INR → USD" to String.format("$ %.2f", amt / 84.5)
                    ).forEach { (pair, out) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(pair, color = Color(0xFFFFB266), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(out, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            } else if (calcTab == 2) {
                val v = convInput.toDoubleOrNull() ?: 0.0
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("km/mi", "kg/lb", "°C/°F", "GB/MB").forEachIndexed { idx, l ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (unitKind == idx) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.1f))
                                    .clickable { unitKind = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(l, color = if (unitKind == idx) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                    OutlinedTextField(
                        value = convInput,
                        onValueChange = { convInput = it },
                        label = { Text(if (bn) "মান লিখুন" else "Enter Value") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    val rows = when (unitKind) {
                        0 -> listOf("$v km → miles" to String.format("%.3f mi", v * 0.621371), "$v m → feet" to String.format("%.2f ft", v * 3.28084), "$v cm → inch" to String.format("%.2f in", v / 2.54))
                        1 -> listOf("$v kg → lbs" to String.format("%.2f lb", v * 2.20462), "$v kg → grams" to String.format("%.0f g", v * 1000.0), "$v lb → kg" to String.format("%.2f kg", v / 2.20462))
                        2 -> listOf("$v °C → °F" to String.format("%.1f °F", v * 9.0 / 5.0 + 32.0), "$v °F → °C" to String.format("%.1f °C", (v - 32.0) * 5.0 / 9.0), "$v °C → K" to String.format("%.1f K", v + 273.15))
                        else -> listOf("$v GB → MB" to String.format("%.0f MB", v * 1024.0), "$v MB → KB" to String.format("%.0f KB", v * 1024.0), "$v TB → GB" to String.format("%.0f GB", v * 1024.0))
                    }
                    rows.forEach { (lbl, res) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(lbl, color = Color(0xFF7DD3FC), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(res, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            } else {
            // History + Display
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .liquidGlass(config, RoundedCornerShape(28.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    reverseLayout = true
                ) {
                    items(history) { item ->
                        Text(
                            text = item,
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = expr.ifEmpty { "0" },
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 22.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2
                    )
                    Text(
                        text = resultText,
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            val pad = listOf(
                listOf("AC", "⌫", "√", "x²"),
                listOf("7", "8", "9", "÷"),
                listOf("4", "5", "6", "×"),
                listOf("1", "2", "3", "−"),
                listOf("%", "0", ".", "+")
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pad.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { key ->
                            val isOp = key in listOf("÷", "×", "−", "+")
                            val isFunc = key in listOf("AC", "⌫", "√", "x²", "%")
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(62.dp)
                                    .then(
                                        if (isOp) Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFFFF9933))
                                        else Modifier.liquidGlass(config, RoundedCornerShape(20.dp), opacityBoost = if (isFunc) 0.12f else 0f)
                                    )
                                    .clickable { onPressKey(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    color = if (isOp) Color.Black else if (key == "AC") Color(0xFFFF453A) else Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFFF9933), Color(0xFF138808))))
                        .clickable { onPressKey("=") },
                    contentAlignment = Alignment.Center
                ) {
                    Text("=", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            }
        }
    }
}

// =========================================================================
// 2. BHARATOS NATIVE CLOCK & DOT-MATRIX CALENDAR (World + Stopwatch + Timer + Calendar)
// =========================================================================
@Composable
fun BharatClockApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    BackHandler(enabled = true) { onDismiss() }

    var tab by remember { mutableIntStateOf(0) } // 0=World Clock, 1=Stopwatch, 2=Timer, 3=Dot-Matrix Calendar
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Stopwatch
    var swRunning by remember { mutableStateOf(false) }
    var swMs by remember { mutableLongStateOf(0L) }
    var laps by remember { mutableStateOf<List<String>>(emptyList()) }

    // Timer
    var timerTotalSec by remember { mutableIntStateOf(180) }
    var timerLeftSec by remember { mutableIntStateOf(180) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(50L)
            swMs += 50L
        }
    }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerLeftSec > 0) {
            delay(1000L)
            timerLeftSec--
            if (timerLeftSec == 0) {
                timerRunning = false
                DeviceSystemHelper.vibrateHaptic(context, 400L)
                Toast.makeText(context, if (bn) "⏰ BharatOS টাইমার শেষ!" else "⏰ BharatOS Timer Complete!", Toast.LENGTH_LONG).show()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0F1A), Color(0xFF05070C))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFF0A84FF)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Schedule, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Text(if (bn) "BharatOS ঘড়ি ও ক্যালেন্ডার" else "BharatOS Clock & Calendar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp)) {
                when (tab) {
                    0 -> {
                        val cities = listOf(
                            Triple(if (bn) "কলকাতা / ভারত (IST)" else "Kolkata / India (IST)", "Asia/Kolkata", "🇮🇳"),
                            Triple(if (bn) "দুবাই (GST)" else "Dubai (GST)", "Asia/Dubai", "🇦🇪"),
                            Triple(if (bn) "লন্ডন (GMT)" else "London (GMT)", "Europe/London", "🇬🇧"),
                            Triple(if (bn) "নিউ ইয়র্ক (EST)" else "New York (EST)", "America/New_York", "🇺🇸"),
                            Triple(if (bn) "টোকিও (JST)" else "Tokyo (JST)", "Asia/Tokyo", "🇯🇵"),
                            Triple(if (bn) "সিঙ্গাপুর (SGT)" else "Singapore (SGT)", "Asia/Singapore", "🇸🇬")
                        )
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(cities) { (name, tz, flag) ->
                                val sdf = SimpleDateFormat(if (config.use24HourClock) "HH:mm:ss" else "hh:mm:ss a", Locale.US).apply {
                                    timeZone = TimeZone.getTimeZone(tz)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .liquidGlass(config, RoundedCornerShape(22.dp))
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(flag, fontSize = 22.sp)
                                        Text(name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text(sdf.format(Date(nowMs)), color = Color(0xFFFF9933), fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }

                    1 -> {
                        val min = (swMs / 60000) % 60
                        val sec = (swMs / 1000) % 60
                        val cs = (swMs / 10) % 100
                        val formatted = String.format("%02d:%02d.%02d", min, sec, cs)
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(config, RoundedCornerShape(28.dp))
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(formatted, color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(
                                    onClick = { swRunning = !swRunning },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (swRunning) Color(0xFFEF4444) else Color(0xFF138808)),
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(if (swRunning) (if (bn) "থামান" else "Pause") else (if (bn) "শুরু করুন" else "Start"), color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { if (swMs > 0) laps = listOf("#${laps.size + 1}  $formatted") + laps },
                                    shape = RoundedCornerShape(50.dp)
                                ) { Text(if (bn) "ল্যাপ" else "Lap", color = Color.White) }
                                OutlinedButton(
                                    onClick = { swRunning = false; swMs = 0L; laps = emptyList() },
                                    shape = RoundedCornerShape(50.dp)
                                ) { Text(if (bn) "রিসেট" else "Reset", color = Color.White) }
                            }
                            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(laps) { lap ->
                                    Text(lap, color = Color.White.copy(alpha = 0.8f), fontFamily = FontFamily.Monospace, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }

                    2 -> {
                        val m = timerLeftSec / 60
                        val s = timerLeftSec % 60
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(config, RoundedCornerShape(28.dp))
                                    .padding(vertical = 38.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(String.format("%02d:%02d", m, s), color = Color(0xFFFF9933), fontSize = 58.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(60 to "1m", 180 to "3m", 300 to "5m", 600 to "10m", 1500 to "25m").forEach { (sec, lbl) ->
                                    Box(
                                        modifier = Modifier
                                            .liquidGlass(config, RoundedCornerShape(50.dp))
                                            .clickable { timerRunning = false; timerTotalSec = sec; timerLeftSec = sec }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(lbl, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(
                                    onClick = { if (timerLeftSec == 0) timerLeftSec = timerTotalSec; timerRunning = !timerRunning },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (timerRunning) Color(0xFFEF4444) else Color(0xFFFF9933)),
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(if (timerRunning) (if (bn) "থামান" else "Pause") else (if (bn) "চালু করুন" else "Start"), color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { timerRunning = false; timerLeftSec = timerTotalSec },
                                    shape = RoundedCornerShape(50.dp)
                                ) { Text(if (bn) "রিসেট" else "Reset", color = Color.White) }
                            }
                        }
                    }

                    else -> {
                        // Nothing OS Dot-Matrix Live Month Calendar
                        val cal = remember { Calendar.getInstance() }
                        val todayDay = cal.get(Calendar.DAY_OF_MONTH)
                        val monthTitle = remember { SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time).uppercase() }
                        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                        val firstDow = remember {
                            (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }.get(Calendar.DAY_OF_WEEK) - 1
                        }
                        val cells = remember(maxDays, firstDow) { List(firstDow) { 0 } + (1..maxDays).toList() }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(config, RoundedCornerShape(28.dp))
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(monthTitle, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, letterSpacing = 2.sp)
                                Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFD71921)))
                            }
                            Row(Modifier.fillMaxWidth()) {
                                listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                                    Text(d, color = Color(0xFFFF9933), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                }
                            }
                            cells.chunked(7).forEach { week ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    for (i in 0 until 7) {
                                        val day = week.getOrElse(i) { 0 }
                                        val isToday = day == todayDay
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(vertical = 4.dp)
                                                .height(36.dp)
                                                .clip(CircleShape)
                                                .background(if (isToday) Color(0xFFD71921) else Color.Transparent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (day > 0) {
                                                Text(
                                                    text = "$day",
                                                    color = if (isToday) Color.White else Color.White.copy(alpha = 0.85f),
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isToday) FontWeight.Black else FontWeight.Medium,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(50.dp)).padding(6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    0 to (if (bn) "ঘড়ি" else "World"),
                    1 to (if (bn) "স্টপওয়াচ" else "Stop"),
                    2 to (if (bn) "টাইমার" else "Timer"),
                    3 to (if (bn) "ক্যালেন্ডার" else "Cal")
                ).forEach { (idx, lbl) ->
                    val sel = tab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (sel) Color(0xFF0A84FF) else Color.Transparent)
                            .clickable { tab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lbl, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. BHARATOS NATIVE NOTES & CHECKLIST APP (Persistent Local Storage)
// =========================================================================
data class BharatNoteItem(val id: Long, val title: String, val body: String, val updatedMs: Long)

@Composable
fun BharatNotesApp(
    config: LauncherConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var notes by remember { mutableStateOf(loadBharatNotes(context)) }
    var editingNote by remember { mutableStateOf<BharatNoteItem?>(null) }
    var creatingNew by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (editingNote != null || creatingNew) {
            editingNote = null
            creatingNew = false
        } else {
            onDismiss()
        }
    }

    fun persist(next: List<BharatNoteItem>) {
        notes = next
        saveBharatNotes(context, next)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF10131C), Color(0xFF07090F))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (editingNote != null || creatingNew) {
            var titleDraft by remember(editingNote, creatingNew) { mutableStateOf(editingNote?.title ?: "") }
            var bodyDraft by remember(editingNote, creatingNew) { mutableStateOf(editingNote?.body ?: "") }
            var checklistMode by remember(editingNote, creatingNew) {
                mutableStateOf((editingNote?.body ?: "").contains("☐ ") || (editingNote?.body ?: "").contains("☑ "))
            }
            var newTaskDraft by remember { mutableStateOf("") }

            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { editingNote = null; creatingNew = false }) {
                        Icon(Icons.Rounded.Close, "Cancel", tint = Color.White)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (checklistMode) Color(0xFF138808) else Color.White.copy(alpha = 0.12f))
                                .clickable { checklistMode = !checklistMode }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(if (checklistMode) "☑ Checklist" else "📝 Text", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (titleDraft.isNotBlank() || bodyDraft.isNotBlank()) {
                                    val item = BharatNoteItem(
                                        id = editingNote?.id ?: System.currentTimeMillis(),
                                        title = titleDraft.trim().ifBlank { if (bn) "নতুন নোট" else "Untitled Note" },
                                        body = bodyDraft.trim(),
                                        updatedMs = System.currentTimeMillis()
                                    )
                                    persist(listOf(item) + notes.filterNot { it.id == item.id })
                                }
                                editingNote = null
                                creatingNew = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(if (bn) "সেভ" else "Save", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    placeholder = { Text(if (bn) "শিরোনাম..." else "Title...", color = Color.White.copy(alpha = 0.45f)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (checklistMode) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newTaskDraft,
                            onValueChange = { newTaskDraft = it },
                            placeholder = { Text(if (bn) "নতুন কাজ যোগ করুন..." else "Add checklist task...", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newTaskDraft.isNotBlank()) {
                                    bodyDraft = (bodyDraft.trim() + "\n☐ ${newTaskDraft.trim()}").trim()
                                    newTaskDraft = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF138808)),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("+", color = Color.White, fontWeight = FontWeight.Black) }
                    }
                    val lines = bodyDraft.split("\n").filter { it.isNotBlank() }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(lines.indices.toList()) { idx ->
                            val line = lines[idx]
                            val done = line.startsWith("☑")
                            val clean = line.removePrefix("☑").removePrefix("☐").trim()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(config, RoundedCornerShape(16.dp))
                                    .clickable {
                                        val mutable = lines.toMutableList()
                                        mutable[idx] = if (done) "☐ $clean" else "☑ $clean"
                                        bodyDraft = mutable.joinToString("\n")
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    null,
                                    tint = if (done) Color(0xFF34D399) else Color(0xFFFFB266),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(clean, color = if (done) Color.White.copy(alpha = 0.45f) else Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = bodyDraft,
                        onValueChange = { bodyDraft = it },
                        placeholder = { Text(if (bn) "এখানে আপনার নোট লিখুন..." else "Write your note here...", color = Color.White.copy(alpha = 0.45f)) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFF59E0B)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.EditNote, null, tint = Color.Black, modifier = Modifier.size(20.dp))
                        }
                        Text(if (bn) "BharatOS নোটস (${notes.size})" else "BharatOS Notes (${notes.size})", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Row {
                        IconButton(onClick = { creatingNew = true }) {
                            Icon(Icons.Rounded.AddCircle, "New Note", tint = Color(0xFFFF9933))
                        }
                        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (notes.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Button(
                            onClick = { creatingNew = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = Color.Black)
                            Spacer(Modifier.width(6.dp))
                            Text(if (bn) "নতুন নোট তৈরি করুন" else "Create First Note", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(notes, key = { it.id }) { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(config, RoundedCornerShape(20.dp))
                                    .clickable { editingNote = note }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(note.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (note.body.isNotEmpty()) {
                                        Text(note.body, color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                IconButton(onClick = { persist(notes.filterNot { it.id == note.id }) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun loadBharatNotes(context: Context): List<BharatNoteItem> {
    return try {
        val raw = context.getSharedPreferences("bharatos_notes_db", Context.MODE_PRIVATE).getString("notes_json", null)
        if (raw.isNullOrBlank()) {
            listOf(
                BharatNoteItem(1L, "BharatOS 2.0 • Tiranga Edition", "স্বাগতম! এখানে আপনার জরুরি নোট ও চেকলিস্ট সেভ করে রাখতে পারবেন।", System.currentTimeMillis())
            )
        } else {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                BharatNoteItem(o.getLong("id"), o.getString("title"), o.getString("body"), o.optLong("ts", 0L))
            }
        }
    } catch (_: Throwable) {
        emptyList()
    }
}

private fun saveBharatNotes(context: Context, list: List<BharatNoteItem>) {
    try {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id); put("title", n.title); put("body", n.body); put("ts", n.updatedMs)
            })
        }
        context.getSharedPreferences("bharatos_notes_db", Context.MODE_PRIVATE).edit().putString("notes_json", arr.toString()).apply()
    } catch (_: Throwable) {}
}
