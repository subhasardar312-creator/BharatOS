package com.bharatos.launcher.ui.apps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.DeviceSystemHelper
import com.bharatos.launcher.ui.components.liquidGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class PhoneContactItem(val name: String, val number: String)
data class CallLogEntry(val name: String, val number: String, val type: Int, val dateMs: Long, val durationSec: Long)

/**
 * BharatOS Native Phone & Contacts App:
 * - Real T9 Liquid Glass Keypad with DTMF tones & direct calling
 * - Real Call Log History (Incoming / Outgoing / Missed)
 * - Real Phonebook Contacts with search, 1-tap Call / SMS, and Add Contact
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BharatPhoneContactsApp(
    config: LauncherConfig,
    initialTab: Int = 0, // 0=Keypad, 1=Recents, 2=Contacts
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bn = config.language == "bn"
    BackHandler(enabled = true) { onDismiss() }

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var dialedNumber by remember { mutableStateOf("") }
    var contactSearch by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf<List<PhoneContactItem>>(emptyList()) }
    var callLogs by remember { mutableStateOf<List<CallLogEntry>>(emptyList()) }
    var permRefresh by remember { mutableIntStateOf(0) }

    val hasCallPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
    val hasContactsPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
    val hasCallLogPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permRefresh++
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!hasCallPerm) add(Manifest.permission.CALL_PHONE)
            if (!hasContactsPerm) add(Manifest.permission.READ_CONTACTS)
            if (!hasCallLogPerm) add(Manifest.permission.READ_CALL_LOG)
        }
        if (needed.isNotEmpty()) permLauncher.launch(needed.toTypedArray())
    }

    val toneGen = remember {
        try { ToneGenerator(AudioManager.STREAM_DTMF, 65) } catch (_: Throwable) { null }
    }
    DisposableEffect(Unit) {
        onDispose { try { toneGen?.release() } catch (_: Throwable) {} }
    }

    LaunchedEffect(permRefresh, activeTab) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            contacts = withContext(Dispatchers.IO) { loadDeviceContacts(context) }
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED) {
            callLogs = withContext(Dispatchers.IO) { loadDeviceCallLogs(context) }
        }
    }

    fun placeCall(rawNumber: String) {
        val clean = rawNumber.trim()
        if (clean.isEmpty()) return
        if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 22L)
        try {
            val canDirectCall = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
            val action = if (canDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
            val intent = Intent(action, Uri.parse("tel:${Uri.encode(clean)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(context, if (bn) "কল করা সম্ভব হয়নি" else "Cannot place call", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendSms(number: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {}
    }

    fun openAddContact(prefillPhone: String = "") {
        try {
            val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                if (prefillPhone.isNotBlank()) putExtra(ContactsContract.Intents.Insert.PHONE, prefillPhone)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {}
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0F18), Color(0xFF06090F))))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF138808)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (activeTab == 2) Icons.Rounded.Contacts else Icons.Rounded.Call,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = when (activeTab) {
                                1 -> if (bn) "BharatOS রিসেন্ট কল" else "BharatOS Recents"
                                2 -> if (bn) "BharatOS কন্টাক্টস" else "BharatOS Contacts"
                                else -> if (bn) "BharatOS ফোন" else "BharatOS Phone"
                            },
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Tiranga Telecom Suite", color = Color(0xFF34D399), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { openAddContact(dialedNumber) }) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "Add Contact", tint = Color(0xFFFF9933))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }

            // Tab Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    // 0. KEYPAD
                    0 -> {
                        val quickMatches = remember(dialedNumber, contacts) {
                            if (dialedNumber.length < 2) emptyList()
                            else contacts.filter {
                                it.number.replace(" ", "").replace("-", "").contains(dialedNumber) ||
                                    it.name.lowercase().contains(dialedNumber.lowercase())
                            }.take(2)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 22.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Matched Contacts Preview
                            Column(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                quickMatches.forEach { c ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .liquidGlass(config, RoundedCornerShape(16.dp))
                                            .clickable { placeCall(c.number) }
                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(c.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            Text(c.number, color = Color(0xFF34D399), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        }
                                        Icon(Icons.Rounded.Call, null, tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            // Dialed Number Readout
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = dialedNumber.ifEmpty { if (bn) "নম্বর ডায়াল করুন" else "Enter number" },
                                    color = if (dialedNumber.isEmpty()) Color.White.copy(alpha = 0.32f) else Color.White,
                                    fontSize = if (dialedNumber.length > 12) 26.sp else 36.sp,
                                    fontWeight = FontWeight.Light,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1
                                )
                                if (dialedNumber.isNotEmpty()) {
                                    Text(
                                        text = if (bn) "+ নতুন কন্টাক্ট সেভ করুন" else "+ Save as Contact",
                                        color = Color(0xFFFF9933),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .clickable { openAddContact(dialedNumber) }
                                    )
                                }
                            }

                            // iOS Liquid Glass Circular Keypad
                            val rows = listOf(
                                listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                                listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                                listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
                                listOf("*" to "", "0" to "+", "#" to "")
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                rows.forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        row.forEach { (digit, letters) ->
                                            Box(
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .liquidGlass(config, CircleShape)
                                                    .combinedClickable(
                                                        onClick = {
                                                            dialedNumber += digit
                                                            if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 10L)
                                                            playDtmf(toneGen, digit)
                                                        },
                                                        onLongClick = {
                                                            if (digit == "0") {
                                                                dialedNumber += "+"
                                                                if (config.hapticFeedbackEnabled) DeviceSystemHelper.vibrateHaptic(context, 16L)
                                                            }
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(digit, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                                                    if (letters.isNotEmpty()) {
                                                        Text(letters, color = Color.White.copy(alpha = 0.5f), fontSize = 9.sp, letterSpacing = 1.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Call + Backspace + SMS Row
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { if (dialedNumber.isNotEmpty()) sendSms(dialedNumber) },
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    Icon(Icons.Rounded.Sms, contentDescription = "SMS", tint = if (dialedNumber.isNotEmpty()) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.25f))
                                }

                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Color(0xFF22C55E), Color(0xFF138808))))
                                        .clickable { placeCall(dialedNumber) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call", tint = Color.White, modifier = Modifier.size(30.dp))
                                }

                                IconButton(
                                    onClick = { if (dialedNumber.isNotEmpty()) dialedNumber = dialedNumber.dropLast(1) },
                                    modifier = Modifier
                                        .size(54.dp)
                                        .combinedClickable(
                                            onClick = { if (dialedNumber.isNotEmpty()) dialedNumber = dialedNumber.dropLast(1) },
                                            onLongClick = { dialedNumber = "" }
                                        )
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete", tint = Color.White.copy(alpha = 0.8f))
                                }
                            }
                        }
                    }

                    // 1. RECENTS
                    1 -> {
                        if (!hasCallLogPerm && callLogs.isEmpty()) {
                            PermissionCard(
                                config = config,
                                title = if (bn) "কল হিস্ট্রি পারমিশন দিন" else "Allow Call History",
                                desc = if (bn) "BharatOS ফোন অ্যাপে সাম্প্রতিক কল দেখতে অনুমতি দিন।" else "Grant Call Log access to see recent calls here.",
                                btnText = if (bn) "অনুমতি দিন" else "Allow"
                            ) { permLauncher.launch(arrayOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.CALL_PHONE)) }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(callLogs) { log ->
                                    val (icon, tint) = when (log.type) {
                                        CallLog.Calls.MISSED_TYPE -> Icons.Rounded.CallMissed to Color(0xFFEF4444)
                                        CallLog.Calls.OUTGOING_TYPE -> Icons.Rounded.CallMade to Color(0xFF38BDF8)
                                        else -> Icons.Rounded.CallReceived to Color(0xFF34D399)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .liquidGlass(config, RoundedCornerShape(20.dp))
                                            .clickable { placeCall(log.number) }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(CircleShape).background(tint.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = log.name.ifBlank { log.number },
                                                color = if (log.type == CallLog.Calls.MISSED_TYPE) Color(0xFFF87171) else Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${log.number} • ${formatCallTime(log.dateMs)}",
                                                color = Color.White.copy(alpha = 0.55f),
                                                fontSize = 11.sp
                                            )
                                        }
                                        IconButton(onClick = { placeCall(log.number) }) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Call", tint = Color(0xFF34D399))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. CONTACTS
                    else -> {
                        if (!hasContactsPerm && contacts.isEmpty()) {
                            PermissionCard(
                                config = config,
                                title = if (bn) "কন্টাক্টস পারমিশন দিন" else "Allow Contacts Access",
                                desc = if (bn) "আপনার সব ফোনের কন্টাক্ট BharatOS-এ দেখার জন্য অনুমতি দিন।" else "Grant Contacts access to browse and call your contacts inside BharatOS.",
                                btnText = if (bn) "অনুমতি দিন" else "Allow"
                            ) { permLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)) }
                        } else {
                            val filtered = remember(contacts, contactSearch) {
                                val q = contactSearch.trim().lowercase()
                                if (q.isEmpty()) contacts else contacts.filter {
                                    it.name.lowercase().contains(q) || it.number.contains(q)
                                }
                            }
                            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                                OutlinedTextField(
                                    value = contactSearch,
                                    onValueChange = { contactSearch = it },
                                    placeholder = { Text(if (bn) "কন্টাক্ট খুঁজুন (${contacts.size})..." else "Search ${contacts.size} contacts...", color = Color.White.copy(alpha = 0.45f), fontSize = 13.sp) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.6f)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedContainerColor = Color(0xFF141925),
                                        unfocusedContainerColor = Color(0xFF141925)
                                    ),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                                )
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 12.dp)
                                ) {
                                    items(filtered) { person ->
                                        val initials = person.name.take(1).uppercase()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .liquidGlass(config, RoundedCornerShape(20.dp))
                                                .clickable { placeCall(person.number) }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(CircleShape)
                                                    .background(Brush.linearGradient(listOf(Color(0xFFFF9933), Color(0xFF0A84FF)))),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(person.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(person.number, color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                            }
                                            IconButton(onClick = { sendSms(person.number) }) {
                                                Icon(Icons.Rounded.Sms, contentDescription = "SMS", tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                                            }
                                            IconButton(onClick = { placeCall(person.number) }) {
                                                Icon(Icons.Rounded.Call, contentDescription = "Call", tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Liquid Glass Tab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .liquidGlass(config, RoundedCornerShape(50.dp))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    Triple(0, Icons.Rounded.Dialpad, if (bn) "কীপ্যাড" else "Keypad"),
                    Triple(1, Icons.Rounded.History, if (bn) "রিসেন্ট" else "Recents"),
                    Triple(2, Icons.Rounded.Contacts, if (bn) "কন্টাক্টস" else "Contacts")
                ).forEach { (idx, icon, label) ->
                    val selected = activeTab == idx
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50.dp))
                            .background(if (selected) Color(0xFFFF9933) else Color.Transparent)
                            .clickable { activeTab = idx }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, null, tint = if (selected) Color.Black else Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(label, color = if (selected) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(config: LauncherConfig, title: String, desc: String, btnText: String, onGrant: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .padding(28.dp)
                .liquidGlass(config, RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Rounded.LockOpen, null, tint = Color(0xFFFF9933), modifier = Modifier.size(40.dp))
            Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
            Button(
                onClick = onGrant,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9933)),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(btnText, color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun playDtmf(tg: ToneGenerator?, digit: String) {
    val tone = when (digit) {
        "0" -> ToneGenerator.TONE_DTMF_0
        "1" -> ToneGenerator.TONE_DTMF_1
        "2" -> ToneGenerator.TONE_DTMF_2
        "3" -> ToneGenerator.TONE_DTMF_3
        "4" -> ToneGenerator.TONE_DTMF_4
        "5" -> ToneGenerator.TONE_DTMF_5
        "6" -> ToneGenerator.TONE_DTMF_6
        "7" -> ToneGenerator.TONE_DTMF_7
        "8" -> ToneGenerator.TONE_DTMF_8
        "9" -> ToneGenerator.TONE_DTMF_9
        "*" -> ToneGenerator.TONE_DTMF_S
        "#" -> ToneGenerator.TONE_DTMF_P
        else -> return
    }
    try { tg?.startTone(tone, 90) } catch (_: Throwable) {}
}

private fun formatCallTime(ms: Long): String {
    return try {
        SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(ms))
    } catch (_: Throwable) {
        ""
    }
}

@SuppressLint("Range")
private fun loadDeviceContacts(context: Context): List<PhoneContactItem> {
    val list = mutableListOf<PhoneContactItem>()
    val seen = HashSet<String>()
    try {
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )
        cursor?.use {
            while (it.moveToNext() && list.size < 400) {
                val name = it.getString(0)?.trim().orEmpty()
                val num = it.getString(1)?.trim().orEmpty()
                val key = "$name|$num"
                if (name.isNotEmpty() && num.isNotEmpty() && seen.add(key)) {
                    list.add(PhoneContactItem(name, num))
                }
            }
        }
    } catch (_: Throwable) {}
    return list
}

@SuppressLint("Range")
private fun loadDeviceCallLogs(context: Context): List<CallLogEntry> {
    val list = mutableListOf<CallLogEntry>()
    try {
        val cursor = context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.NUMBER,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
            ),
            null,
            null,
            "${CallLog.Calls.DATE} DESC"
        )
        cursor?.use {
            while (it.moveToNext() && list.size < 80) {
                val name = it.getString(0)?.trim().orEmpty()
                val num = it.getString(1)?.trim().orEmpty()
                val type = it.getInt(2)
                val date = it.getLong(3)
                val dur = it.getLong(4)
                if (num.isNotEmpty()) list.add(CallLogEntry(name, num, type, date, dur))
            }
        }
    } catch (_: Throwable) {}
    return list
}
