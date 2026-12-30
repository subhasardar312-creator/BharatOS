package com.bharatos.launcher.ui.apps

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Telephony
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.BharatSoundEngine
import com.bharatos.launcher.ui.components.liquidGlass
import java.text.SimpleDateFormat
import java.util.*

private data class BharatSmsItem(
    val id: String,
    val sender: String,
    val body: String,
    val timestamp: Long,
    val otpCode: String?,
    val isSpam: Boolean
)

private fun extractOtpCode(body: String): String? {
    val low = body.lowercase(Locale.ROOT)
    val looksLikeOtp = listOf("otp", "code", "verification", "verify", "pin", "passcode", "one time", "login").any { low.contains(it) }
    if (!looksLikeOtp) return null
    val match = Regex("""\b(\d{4,8})\b""").find(body)
    return match?.groupValues?.getOrNull(1)
}

private fun isSpamMessage(sender: String, body: String): Boolean {
    val combined = "$sender $body".lowercase(Locale.ROOT)
    val spamWords = listOf("win cash", "lottery", "jackpot", "free bonus", "rummy", "betting", "instant loan", "credit card offer", "claim prize", "limited offer", "unsubscribe", "flat 80% off")
    return spamWords.any { combined.contains(it) }
}

private fun loadDeviceSms(context: Context): List<BharatSmsItem> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    val out = mutableListOf<BharatSmsItem>()
    try {
        val cursor = context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            null,
            null,
            "${Telephony.Sms.DATE} DESC"
        )
        cursor?.use { c ->
            var count = 0
            while (c.moveToNext() && count < 80) {
                val id = c.getString(0) ?: "$count"
                val sender = c.getString(1) ?: "Unknown"
                val body = c.getString(2) ?: ""
                val date = c.getLong(3)
                out.add(
                    BharatSmsItem(
                        id = id,
                        sender = sender,
                        body = body,
                        timestamp = date,
                        otpCode = extractOtpCode(body),
                        isSpam = isSpamMessage(sender, body)
                    )
                )
                count++
            }
        }
    } catch (_: Throwable) {}
    return out
}

private fun sampleIndianSms(): List<BharatSmsItem> {
    val now = System.currentTimeMillis()
    return listOf(
        BharatSmsItem("s1", "VM-SBIUPI", "Your OTP for SBI UPI verification is 482916. Valid for 5 mins. Do not share with anyone.", now - 120_000L, "482916", false),
        BharatSmsItem("s2", "AD-UIDAI", "Aadhaar OTP 739204 is requested for e-KYC authentication.", now - 900_000L, "739204", false),
        BharatSmsItem("s3", "BharatOS", "Welcome to BharatOS Messages! Auto-OTP Copy & Spam Filter are active.", now - 3600_000L, null, false),
        BharatSmsItem("s4", "QP-PRIZEW", "CONGRATS! Claim your instant loan & win cash lottery jackpot bonus today!", now - 7200_000L, null, true)
    )
}

/**
 * Built-In BharatOS Messages (SMS):
 * - Automatic OTP Detection & 1-Tap Copy Pill + dedicated OTP tab
 * - Automatic Spam Filter tab
 * - Chat Bubble Theme Switcher (iOS Blue, Tiranga Saffron, Nothing Mono, Material You)
 * - Direct SMS Compose
 */
@Composable
fun BharatMessagesApp(
    config: LauncherConfig,
    activeAccent: Color = Color(0xFFFF9933),
    onUpdateConfig: (LauncherConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    var hasSmsPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED)
    }
    var messages by remember { mutableStateOf(if (hasSmsPerm) loadDeviceSms(context).ifEmpty { sampleIndianSms() } else sampleIndianSms()) }
    var tab by remember { mutableIntStateOf(0) } // 0=All, 1=OTP, 2=Spam, 3=Compose
    var composeTo by remember { mutableStateOf("") }
    var composeBody by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasSmsPerm = granted
        if (granted) {
            messages = loadDeviceSms(context).ifEmpty { sampleIndianSms() }
        }
    }

    val bubbleColor = when (config.smsBubbleTheme) {
        1 -> Color(0xFFFF9933) // Tiranga Saffron
        2 -> Color(0xFF27272A) // Nothing Mono
        3 -> activeAccent // Material You Dynamic
        else -> Color(0xFF0A84FF) // iOS Blue
    }

    val filtered = remember(messages, tab) {
        when (tab) {
            1 -> messages.filter { it.otpCode != null }
            2 -> messages.filter { it.isSpam }
            else -> messages.filterNot { it.isSpam }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5080B12))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Bubble Theme Switcher
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = onDismiss, modifier = Modifier.liquidGlass(config, CircleShape)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White)
                }
                Column {
                    Text(if (bn) "ভারত মেসেজ (SMS)" else "Bharat Messages", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (bn) "অটো-OTP কপি ও স্প্যাম ফিল্টার সক্রিয়" else "Auto-OTP Copy & Spam Filter Active",
                        color = Color(0xFF34D399),
                        fontSize = 10.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(bubbleColor.copy(alpha = 0.25f))
                    .border(1.dp, bubbleColor, CircleShape)
                    .clickable {
                        val next = (config.smsBubbleTheme + 1) % 4
                        onUpdateConfig(config.copy(smsBubbleTheme = next))
                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                val tName = listOf("iOS", "Tiranga", "Nothing", "MatYou").getOrElse(config.smsBubbleTheme) { "iOS" }
                Text("🎨 $tName", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (!hasSmsPerm) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(config, RoundedCornerShape(18.dp))
                    .clickable { permLauncher.launch(Manifest.permission.READ_SMS) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (bn) "ফোনের আসল SMS ও OTP পড়তে পারমিশন দিন" else "Grant SMS access to read live device SMS & OTPs",
                    color = Color(0xFFFFB266),
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(if (bn) "অনুমতি দিন" else "Allow", color = Color(0xFF34D399), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // 4 Category Tabs
        Row(
            modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(18.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val otpCnt = messages.count { it.otpCode != null }
            val spamCnt = messages.count { it.isSpam }
            listOf(
                if (bn) "ইনবক্স" else "Inbox",
                "OTP ($otpCnt)",
                if (bn) "স্প্যাম ($spamCnt)" else "Spam ($spamCnt)",
                if (bn) "+ নতুন" else "+ New"
            ).forEachIndexed { idx, lbl ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (tab == idx) bubbleColor else Color.Transparent)
                        .clickable { tab = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(lbl, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        if (tab == 3) {
            // Compose SMS Screen
            Column(
                modifier = Modifier.fillMaxWidth().liquidGlass(config, RoundedCornerShape(24.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (bn) "নতুন SMS পাঠান" else "Compose New SMS", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = composeTo,
                    onValueChange = { composeTo = it },
                    label = { Text(if (bn) "ফোন নম্বর" else "Phone Number") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = composeBody,
                    onValueChange = { composeBody = it },
                    label = { Text(if (bn) "মেসেজ লিখুন..." else "Write message...") },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (composeTo.isNotBlank() && composeBody.isNotBlank()) {
                            try {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${composeTo.trim()}")).apply {
                                    putExtra("sms_body", composeBody)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (_: Throwable) {
                                Toast.makeText(context, "SMS app unavailable", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = bubbleColor),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (bn) "SMS পাঠান" else "Send SMS", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                items(filtered, key = { it.id }) { sms ->
                    val timeFmt = remember(sms.timestamp) { SimpleDateFormat("dd MMM, HH:mm", Locale.US).format(Date(sms.timestamp)) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(config, RoundedCornerShape(22.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(CircleShape).background(if (sms.isSpam) Color(0xFFEF4444) else bubbleColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(sms.sender.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                }
                                Column {
                                    Text(sms.sender, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(timeFmt, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                                }
                            }
                            if (sms.isSpam) {
                                Text("🚫 SPAM", color = Color(0xFFEF4444), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(bubbleColor.copy(alpha = 0.16f))
                                .padding(12.dp)
                        ) {
                            Text(sms.body, color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp, lineHeight = 17.sp)
                        }

                        if (sms.otpCode != null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF138808))
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("OTP", sms.otpCode))
                                        BharatSoundEngine.playToggleClick(config.uiSoundEffectsEnabled)
                                        Toast.makeText(context, if (bn) "✓ OTP ${sms.otpCode} কপি হয়েছে!" else "✓ OTP ${sms.otpCode} copied!", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (bn) "OTP কপি করুন: ${sms.otpCode}" else "Copy OTP: ${sms.otpCode}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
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
