package com.bharatos.launcher.vajra.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.R
import com.bharatos.launcher.data.AppRepository
import com.bharatos.launcher.data.InstalledApp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.BharatSystemBridge
import com.bharatos.launcher.system.DeviceMetrics
import com.bharatos.launcher.vajra.actions.VajraActionsEngine
import com.bharatos.launcher.vajra.automation.RoutineStepType
import com.bharatos.launcher.vajra.automation.VajraAutomationEngine
import com.bharatos.launcher.vajra.automation.VajraRoutine
import com.bharatos.launcher.vajra.bridge.BridgeCapabilityLevel
import com.bharatos.launcher.vajra.core.VajraBenchmarkResult
import com.bharatos.launcher.vajra.core.VajraHardwareInspector
import com.bharatos.launcher.vajra.core.VajraThermalAndBatteryPolicy
import com.bharatos.launcher.vajra.llm.LocalGgufInspection
import com.bharatos.launcher.vajra.llm.ModelWeightOrigin
import com.bharatos.launcher.vajra.llm.VajraLlmEngine
import com.bharatos.launcher.vajra.llm.VajraModelRegistry
import com.bharatos.launcher.vajra.llm.VajraStructuredPlan
import com.bharatos.launcher.vajra.memory.MemoryCategory
import com.bharatos.launcher.vajra.memory.VajraMemoryRecord
import com.bharatos.launcher.vajra.memory.VajraMemoryStore
import com.bharatos.launcher.vajra.security.VajraPrivacyPosture
import com.bharatos.launcher.vajra.security.VajraSecurityAuditEntry
import com.bharatos.launcher.vajra.security.VajraSecurityEngine
import com.bharatos.launcher.vajra.vision.VajraVisionAnalysis
import com.bharatos.launcher.vajra.vision.VajraVisionEngine
import com.bharatos.launcher.vajra.voice.VajraLanguage
import com.bharatos.launcher.vajra.voice.VajraVoiceBridge
import com.bharatos.launcher.vajra.voice.WakeWordDetector
import kotlinx.coroutines.delay
import org.json.JSONObject
import com.bharatos.launcher.vajra.bridge.VajraSystemBridge as VajraCompatBridge

enum class VajraScreen(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val titleHi: String,
    val icon: ImageVector
) {
    HOME("home", "AI Home", "হোম", "होम", Icons.Rounded.Home),
    VOICE("voice", "Voice", "ভয়েস", "आवाज़", Icons.Rounded.GraphicEq),
    CHAT("chat", "AI Chat", "চ্যাট", "चैट", Icons.Rounded.Forum),
    MEMORY("memory", "Memory", "মেমোরি", "मेमोरी", Icons.Rounded.Psychology),
    SETTINGS("settings", "Settings", "সেটিংস", "सेटिंग्स", Icons.Rounded.Tune),
    PERMISSIONS("perms", "Permissions", "পারমিশন", "अनुमतियाँ", Icons.Rounded.AdminPanelSettings),
    AUTOMATION("auto", "Automations", "অটোমেশন", "ऑटोमेशन", Icons.Rounded.AutoFixHigh),
    MODELS("models", "Models", "মডেল", "मॉडल", Icons.Rounded.Memory),
    PRIVACY("privacy", "Privacy", "প্রাইভেসি", "गोपनीयता", Icons.Rounded.VerifiedUser);

    fun titleFor(lang: VajraLanguage): String = when (lang) {
        VajraLanguage.BENGALI -> titleBn
        VajraLanguage.HINDI -> titleHi
        VajraLanguage.ENGLISH -> titleEn
    }
}

private data class VajraChatItem(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val plan: VajraStructuredPlan? = null,
    val visionCard: VajraVisionAnalysis? = null,
    val leftDevice: Boolean = false
)

private data class PendingVajraConfirmation(
    val title: String,
    val detail: String,
    val onConfirm: () -> Unit
)

private val VajraCyan = Color(0xFF06B6D4)
private val VajraGold = Color(0xFFD4AF37)
private val VajraEmerald = Color(0xFF10B981)
private val VajraCrimson = Color(0xFFEF4444)

@Composable
fun VajraUiApp(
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

    // Screen Navigation & Multilingual Theme State
    var currentScreen by remember { mutableStateOf(VajraScreen.HOME) }
    var darkTheme by remember { mutableStateOf(true) }
    var uiLang by remember { mutableStateOf(VajraLanguage.fromCode(config.language)) }

    // Core Security, Hardware, Memory, Automation, and Models State
    var posture by remember { mutableStateOf(VajraSecurityEngine.loadPosture(context)) }
    val hardwareProfile = remember(metrics.batteryPct) { VajraHardwareInspector.inspectDevice(context) }
    val runtimeBudget = remember(hardwareProfile) { VajraThermalAndBatteryPolicy.computeBudget(hardwareProfile) }
    val recommendedModel = remember(hardwareProfile) { VajraModelRegistry.selectBestForProfile(hardwareProfile) }
    var bridgePosture by remember { mutableStateOf(VajraCompatBridge.inspectBridge(context)) }
    var memories by remember { mutableStateOf(VajraMemoryStore.loadMemories(context)) }
    var routines by remember { mutableStateOf(VajraAutomationEngine.loadRoutines(context)) }
    var auditLog by remember { mutableStateOf(VajraSecurityEngine.loadAuditLog(context)) }
    var scannedGgufs by remember { mutableStateOf(VajraModelRegistry.scanInstalledGgufModels(context)) }
    var importedGgufs by remember { mutableStateOf<List<LocalGgufInspection>>(emptyList()) }
    var benchmarkResult by remember { mutableStateOf<VajraBenchmarkResult?>(null) }

    // Voice & TTS Pipeline
    var wakeWordArmed by remember { mutableStateOf(true) }
    var lastSpokenTranscript by remember { mutableStateOf("") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        tts = engine
        onDispose { engine.stop(); engine.shutdown() }
    }

    LaunchedEffect(uiLang, ttsReady) {
        if (ttsReady) {
            VajraVoiceBridge.applyTtsLanguage(tts, uiLang)
        }
    }

    // Chat State & Confirmation Gate
    var chatInput by remember { mutableStateOf("") }
    var streamingMessageId by remember { mutableStateOf<String?>(null) }
    var streamedTextPreview by remember { mutableStateOf("") }
    var pendingConfirm by remember { mutableStateOf<PendingVajraConfirmation?>(null) }

    val initialGreeting = when (uiLang) {
        VajraLanguage.BENGALI -> "নমস্কার! আমি বজ্র AI (BharatOS Vajra Intelligence)। আমি আপনার ডিভাইসে সম্পূর্ণ অফলাইনে ও এনক্রিপ্টেড অবস্থায় কাজ করি।"
        VajraLanguage.HINDI -> "नमस्ते! मैं वज्र AI (BharatOS Vajra Intelligence) हूँ। मैं आपके डिवाइस पर पूरी तरह ऑफ़लाइन और सुरक्षित रूप से काम करता हूँ।"
        VajraLanguage.ENGLISH -> "Namaste! I am VAJRA AI (BharatOS Vajra Intelligence) — private, local-first on-device intelligence with zero unauthorized cloud uploads."
    }

    var chatMessages by remember {
        mutableStateOf(listOf(VajraChatItem("init_0", false, initialGreeting)))
    }

    // Progressive Token Streaming Animator
    LaunchedEffect(streamingMessageId) {
        val id = streamingMessageId ?: return@LaunchedEffect
        val msg = chatMessages.firstOrNull { it.id == id } ?: return@LaunchedEffect
        val words = msg.text.split(" ")
        val sb = StringBuilder()
        for (i in words.indices) {
            if (i > 0) sb.append(' ')
            sb.append(words[i])
            streamedTextPreview = sb.toString()
            delay(18L)
        }
        streamingMessageId = null
    }

    fun refreshAuditAndPerms() {
        auditLog = VajraSecurityEngine.loadAuditLog(context)
        bridgePosture = VajraCompatBridge.inspectBridge(context)
    }

    fun speakIfReady(text: String) {
        if (ttsReady && posture.micPrivacyAllowed) {
            runCatching { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vajra_utterance") }
        }
    }

    fun appendAssistantReply(text: String, plan: VajraStructuredPlan? = null, vision: VajraVisionAnalysis? = null, speak: Boolean = false) {
        val id = "ai_${System.currentTimeMillis()}_${chatMessages.size}"
        chatMessages = chatMessages + VajraChatItem(id = id, fromUser = false, text = text, plan = plan, visionCard = vision, leftDevice = false)
        streamingMessageId = id
        streamedTextPreview = ""
        if (speak) speakIfReady(text)
    }

    fun executeConfirmedPlan(plan: VajraStructuredPlan) {
        val args = runCatching { JSONObject(plan.jsonPayload) }.getOrDefault(JSONObject())
        when (plan.intentType) {
            "SET_ALARM" -> {
                val res = VajraActionsEngine.setAlarm(context, args.optInt("hour", 7), args.optInt("minute", 0))
                appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) res.messageBn else res.messageEn)
            }
            "SET_TIMER" -> {
                val res = VajraActionsEngine.startTimer(context, args.optInt("minutes", 5))
                appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) res.messageBn else res.messageEn)
            }
            "ACTION_DIAL" -> {
                val res = VajraActionsEngine.openDialerConfirmed(context, args.optString("target"))
                appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) res.messageBn else res.messageEn)
            }
            "COMPOSE_SMS" -> {
                val res = VajraActionsEngine.openSmsComposerConfirmed(context, args.optString("target"))
                appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) res.messageBn else res.messageEn)
            }
            "CALENDAR_EVENT" -> {
                val res = VajraActionsEngine.createCalendarEvent(context, args.optString("title", "Vajra Reminder"))
                appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) res.messageBn else res.messageEn)
            }
            "SET_BRIGHTNESS" -> {
                val res = VajraActionsEngine.setScreenBrightnessPercent(context, args.optInt("percent", 60))
                appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) res.messageBn else res.messageEn)
                if (res.requiresPermissionHint != null) {
                    runCatching {
                        context.startActivity(
                            Intent(res.requiresPermissionHint, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            }
            "CONFIRM_TORCH" -> {
                onToggleTorch()
                VajraSecurityEngine.appendAudit(context, "VajraActions", "User-confirmed Flashlight toggle", false)
                appendAssistantReply("Flashlight toggled.")
            }
            "CONFIRM_BLUETOOTH" -> {
                val out = BharatSystemBridge.toggleBluetoothInPlace(context)
                appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) out.messageBn else out.messageEn)
            }
            "CONFIRM_LOCK" -> {
                onDismiss()
                onLockScreen()
            }
            "CONFIRM_DND" -> {
                val out = BharatSystemBridge.toggleDndInPlace(context)
                appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) out.messageBn else out.messageEn)
            }
        }
        refreshAuditAndPerms()
    }

    fun handleUserQuery(raw: String, speakResponse: Boolean = false) {
        val cleaned = if (wakeWordArmed) WakeWordDetector.detectAndStrip(raw).remainingCommand.ifBlank { raw.trim() } else raw.trim()
        if (cleaned.isEmpty()) return

        currentScreen = VajraScreen.CHAT
        chatMessages = chatMessages + VajraChatItem("u_${System.currentTimeMillis()}", true, cleaned)
        VajraMemoryStore.recordFrequentCommand(context, cleaned)
        memories = VajraMemoryStore.loadMemories(context)
        VajraSecurityEngine.appendAudit(context, "VajraLLM", "Processed offline prompt (${cleaned.take(28)})", leftDevice = false)

        val appPairs = allApps.map { it.packageName to it.label }
        val ramLabel = String.format("%.1f / %.1f GB", metrics.ramUsedGb, metrics.ramTotalGb)
        val plan = VajraLlmEngine.planAndRespond(
            query = cleaned,
            installedAppPairs = appPairs,
            batteryPct = metrics.batteryPct,
            ramUsedLabel = ramLabel,
            refreshHz = metrics.currentRefreshHz
        )

        val replyText = when (uiLang) {
            VajraLanguage.BENGALI -> plan.responseBn
            VajraLanguage.HINDI -> plan.responseHi
            VajraLanguage.ENGLISH -> plan.responseEn
        }

        if (plan.requiresConfirmation) {
            pendingConfirm = PendingVajraConfirmation(
                title = plan.toolName ?: plan.intentType,
                detail = replyText,
                onConfirm = { executeConfirmedPlan(plan) }
            )
            appendAssistantReply(replyText, plan = plan, speak = speakResponse)
        } else {
            // Execute safe direct intents cleanly
            val args = runCatching { JSONObject(plan.jsonPayload) }.getOrDefault(JSONObject())
            when (plan.intentType) {
                "LAUNCH_APP" -> {
                    val pkg = args.optString("package_name")
                    val target = args.optString("app_query").lowercase()
                    val app = allApps.firstOrNull {
                        (pkg.isNotBlank() && it.packageName == pkg) ||
                            it.label.lowercase().contains(target) ||
                            it.packageName.lowercase().contains(target)
                    }
                    if (app != null) {
                        appendAssistantReply(replyText, plan = plan)
                        onDismiss()
                        AppRepository.launchApp(context, app)
                    } else {
                        appendAssistantReply("App matching '$target' not found on device.", plan = plan)
                    }
                }
                "OPEN_SETTINGS" -> {
                    onDismiss()
                    onOpenSettingsPage(args.optString("page", "root"))
                }
                "OPEN_CAMERA" -> {
                    appendAssistantReply(replyText, plan = plan)
                    onDismiss()
                    val camApp = allApps.firstOrNull { it.packageName.contains("camera", true) }
                    if (camApp != null) AppRepository.launchApp(context, camApp)
                }
                "SET_VOLUME" -> {
                    val out = VajraActionsEngine.setMediaVolumePercent(context, args.optInt("percent", 50))
                    appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) out.messageBn else out.messageEn, plan = plan, speak = speakResponse)
                }
                "SAVE_NOTE" -> {
                    val noteBody = args.optString("note")
                    if (noteBody.isNotBlank()) {
                        onUpdateConfig(config.copy(quickNote = noteBody))
                        memories = VajraMemoryStore.addOrUpdate(
                            context,
                            VajraMemoryRecord(title = "Quick Note", content = noteBody, category = MemoryCategory.USER_FACT)
                        )
                    }
                    appendAssistantReply(replyText, plan = plan, speak = speakResponse)
                }
                else -> appendAssistantReply(replyText, plan = plan, speak = speakResponse)
            }
        }
        refreshAuditAndPerms()
    }

    // Activity Launchers: STT, Vision Image Picker, GGUF File Picker
    val sttLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                lastSpokenTranscript = spoken
                handleUserQuery(spoken, speakResponse = true)
            }
        }
    }

    val visionImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val result = VajraVisionEngine.inspectImageUri(context, uri, posture.cameraPrivacyAllowed)
            currentScreen = VajraScreen.CHAT
            val msg = if (uiLang == VajraLanguage.BENGALI) result.ocrNoteBn else result.ocrNoteEn
            appendAssistantReply(msg, vision = result)
            refreshAuditAndPerms()
        }
    }

    val ggufPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val info = VajraModelRegistry.inspectSafUri(context, uri)
            importedGgufs = (listOf(info) + importedGgufs).distinctBy { it.storagePathOrUri }
            VajraSecurityEngine.appendAudit(context, "VajraLLM", "Inspected GGUF '${info.displayName}' (valid=${info.isValidGgufMagic})", false)
            refreshAuditAndPerms()
        }
    }

    fun launchVoiceCapture() {
        val intent = VajraVoiceBridge.createRecognizerIntent(posture.micPrivacyAllowed, uiLang, preferOffline = true)
        if (intent == null) {
            Toast.makeText(
                context,
                if (uiLang == VajraLanguage.BENGALI) "মাইক্রোফোন প্রাইভেসি সুইচ বন্ধ আছে" else "Microphone blocked by VAJRA Privacy Switch",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        runCatching { sttLauncher.launch(intent) }.onFailure {
            Toast.makeText(context, "Speech Recognizer unavailable on this ROM", Toast.LENGTH_SHORT).show()
        }
    }

    // Adaptive Dark/Light Surface Palette
    val bgBrush = if (darkTheme) {
        Brush.verticalGradient(listOf(Color(0xFF070B12), Color(0xFF0C1220), Color(0xFF05070B)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF3F7FA), Color(0xFFE7EFF7), Color(0xFFFDFBF6)))
    }
    val cardBg = if (darkTheme) Color(0xFF121A28).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.92f)
    val cardBorder = if (darkTheme) VajraCyan.copy(alpha = 0.28f) else Color(0xFFCBD5E1)
    val textPrimary = if (darkTheme) Color.White else Color(0xFF0F172A)
    val textSecondary = if (darkTheme) Color(0xFF94A3B8) else Color(0xFF475569)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // ---- Top App Header ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(cardBg)
                        .border(1.dp, cardBorder, CircleShape)
                        .semantics { contentDescription = "Close Vajra AI" }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = textPrimary)
                }
                Image(
                    painter = painterResource(id = R.drawable.ic_vajra_ai),
                    contentDescription = "Vajra AI Lotus Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, VajraGold, CircleShape)
                )
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (uiLang == VajraLanguage.BENGALI) "বজ্র AI" else "VAJRA AI",
                            color = textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (posture.cloudOptInEnabled) Color(0xFFF59E0B).copy(alpha = 0.2f)
                                    else VajraEmerald.copy(alpha = 0.2f)
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (posture.cloudOptInEnabled) "HYBRID" else "LOCAL",
                                color = if (posture.cloudOptInEnabled) Color(0xFFF59E0B) else VajraEmerald,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "BharatOS Vajra Intelligence • ${hardwareProfile.tier.id.uppercase()}",
                        color = textSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                // Language Cycle Pill (EN / বাংলা / हिन्दी)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cardBg)
                        .border(1.dp, VajraGold.copy(alpha = 0.5f), CircleShape)
                        .clickable {
                            uiLang = when (uiLang) {
                                VajraLanguage.ENGLISH -> VajraLanguage.BENGALI
                                VajraLanguage.BENGALI -> VajraLanguage.HINDI
                                VajraLanguage.HINDI -> VajraLanguage.ENGLISH
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(uiLang.labelNative, color = VajraGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                // Dark / Light Theme Pill
                IconButton(
                    onClick = { darkTheme = !darkTheme },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(cardBg)
                        .border(1.dp, cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle AI Dark or Light Theme",
                        tint = VajraCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // ---- Top 9-Screen Navigation Rail ----
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VajraScreen.entries.forEach { scr ->
                val selected = currentScreen == scr
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) Brush.horizontalGradient(listOf(VajraCyan, Color(0xFF0284C7)))
                            else Brush.horizontalGradient(listOf(cardBg, cardBg))
                        )
                        .border(1.dp, if (selected) VajraGold else cardBorder, CircleShape)
                        .clickable { currentScreen = scr }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = scr.icon,
                        contentDescription = scr.titleFor(uiLang),
                        tint = if (selected) Color.Black else textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = scr.titleFor(uiLang),
                        color = if (selected) Color.Black else textPrimary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // ---- Main Screen Body ----
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            when (currentScreen) {
                VajraScreen.HOME -> VajraHomeTab(
                    lang = uiLang,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    hardwareProfile = hardwareProfile,
                    runtimeBudget = runtimeBudget,
                    recommendedModel = recommendedModel,
                    posture = posture,
                    memoriesCount = memories.size,
                    routinesCount = routines.count { it.enabled },
                    onNavigate = { currentScreen = it },
                    onQuickPrompt = { handleUserQuery(it) },
                    onLaunchVoice = { launchVoiceCapture() },
                    onPickVision = { visionImagePicker.launch("image/*") }
                )

                VajraScreen.VOICE -> VajraVoiceTab(
                    lang = uiLang,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    posture = posture,
                    wakeWordArmed = wakeWordArmed,
                    sttAvailable = VajraVoiceBridge.isSpeechRecognitionAvailable(context),
                    offlineTtsAvailable = VajraVoiceBridge.isOfflineVoiceAvailable(tts, uiLang),
                    lastTranscript = lastSpokenTranscript,
                    onToggleMicPrivacy = { allowed ->
                        posture = posture.copy(micPrivacyAllowed = allowed)
                        VajraSecurityEngine.savePosture(context, posture)
                        VajraSecurityEngine.appendAudit(context, "VajraVoice", "Mic Privacy Switch -> ${if (allowed) "UNMUTED" else "LOCKED"}", false)
                        refreshAuditAndPerms()
                    },
                    onToggleWakeWord = { wakeWordArmed = it },
                    onSelectLanguage = { uiLang = it },
                    onListenNow = { launchVoiceCapture() },
                    onSimulateWakePhrase = { phrase ->
                        lastSpokenTranscript = phrase
                        handleUserQuery(phrase, speakResponse = true)
                    }
                )

                VajraScreen.CHAT -> VajraChatTab(
                    lang = uiLang,
                    darkTheme = darkTheme,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    messages = chatMessages,
                    streamingId = streamingMessageId,
                    streamingPreview = streamedTextPreview,
                    pendingConfirm = pendingConfirm,
                    input = chatInput,
                    micAllowed = posture.micPrivacyAllowed,
                    onInputChange = { chatInput = it },
                    onSend = {
                        val q = chatInput
                        chatInput = ""
                        handleUserQuery(q)
                    },
                    onVoiceClick = { launchVoiceCapture() },
                    onVisionClick = { visionImagePicker.launch("image/*") },
                    onConfirmAction = {
                        val act = pendingConfirm
                        pendingConfirm = null
                        act?.onConfirm?.invoke()
                    },
                    onCancelAction = {
                        pendingConfirm = null
                        appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) "অ্যাকশন বাতিল করা হয়েছে।" else "Cancelled action.")
                    }
                )

                VajraScreen.MEMORY -> VajraMemoryTab(
                    lang = uiLang,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    memories = memories,
                    keystoreReady = VajraMemoryStore.isHardwareKeystoreReady(),
                    onAddMemory = { title, content, cat ->
                        memories = VajraMemoryStore.addOrUpdate(
                            context,
                            VajraMemoryRecord(title = title, content = content, category = cat)
                        )
                        VajraSecurityEngine.appendAudit(context, "VajraMemory", "Encrypted new memory '$title'", false)
                        refreshAuditAndPerms()
                    },
                    onEditMemory = { updated ->
                        memories = VajraMemoryStore.addOrUpdate(context, updated)
                    },
                    onDeleteMemory = { id ->
                        memories = VajraMemoryStore.deleteById(context, id)
                    },
                    onExportJson = {
                        val json = VajraMemoryStore.serializeToJson(memories)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_TEXT, json)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Export VAJRA Memory JSON")) }
                    },
                    onClearAll = {
                        VajraMemoryStore.clearAll(context)
                        memories = emptyList()
                        VajraSecurityEngine.appendAudit(context, "VajraMemory", "Wiped all encrypted memory entries", false)
                        refreshAuditAndPerms()
                    }
                )

                VajraScreen.SETTINGS -> VajraSettingsTab(
                    lang = uiLang,
                    darkTheme = darkTheme,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    posture = posture,
                    budget = runtimeBudget,
                    onChangeLang = { uiLang = it },
                    onToggleTheme = { darkTheme = it },
                    onToggleCloudOptIn = { opt ->
                        posture = posture.copy(cloudOptInEnabled = opt)
                        VajraSecurityEngine.savePosture(context, posture)
                        VajraSecurityEngine.appendAudit(context, "VajraSecurity", "Optional Cloud toggle -> ${if (opt) "ENABLED BY USER" else "DISABLED"}", leftDevice = opt)
                        refreshAuditAndPerms()
                    },
                    onToggleEncrypt = { enc ->
                        posture = posture.copy(encryptPersonalMemory = enc)
                        VajraSecurityEngine.savePosture(context, posture)
                    }
                )

                VajraScreen.PERMISSIONS -> VajraPermissionsTab(
                    lang = uiLang,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    bridge = bridgePosture,
                    onRefresh = { refreshAuditAndPerms() },
                    onOpenAppSettings = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    onOpenWriteSettings = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    onOpenDndAccess = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )

                VajraScreen.AUTOMATION -> VajraAutomationTab(
                    lang = uiLang,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    routines = routines,
                    onCreateNaturalRoutine = { nl ->
                        val compiled = VajraAutomationEngine.compileNaturalLanguageRoutine(nl)
                        routines = listOf(compiled) + routines
                        VajraAutomationEngine.saveRoutines(context, routines)
                        VajraSecurityEngine.appendAudit(context, "VajraAutomation", "Compiled routine '${compiled.name}'", false)
                        refreshAuditAndPerms()
                    },
                    onToggleRoutine = { id, enabled ->
                        routines = routines.map { if (it.id == id) it.copy(enabled = enabled) else it }
                        VajraAutomationEngine.saveRoutines(context, routines)
                    },
                    onDeleteRoutine = { id ->
                        routines = routines.filterNot { it.id == id }
                        VajraAutomationEngine.saveRoutines(context, routines)
                    },
                    onRunRoutine = { routine ->
                        val runner = {
                            routine.steps.forEach { step ->
                                when (step.type) {
                                    RoutineStepType.ENABLE_DND -> BharatSystemBridge.toggleDndInPlace(context)
                                    RoutineStepType.SET_ALARM -> {
                                        val parts = step.parameter.split(":")
                                        VajraActionsEngine.setAlarm(context, parts.getOrNull(0)?.toIntOrNull() ?: 7, parts.getOrNull(1)?.toIntOrNull() ?: 0)
                                    }
                                    RoutineStepType.TOGGLE_TORCH -> onToggleTorch()
                                    RoutineStepType.LAUNCH_CAMERA -> {
                                        onDismiss()
                                        allApps.firstOrNull { it.packageName.contains("camera", true) }?.let { AppRepository.launchApp(context, it) }
                                    }
                                    RoutineStepType.OPEN_APP -> {
                                        allApps.firstOrNull { it.label.contains(step.parameter, true) }?.let {
                                            onDismiss()
                                            AppRepository.launchApp(context, it)
                                        }
                                    }
                                    RoutineStepType.READ_BATTERY_STATUS -> {
                                        handleUserQuery("battery")
                                    }
                                }
                            }
                            Toast.makeText(context, "Routine '${routine.name}' executed.", Toast.LENGTH_SHORT).show()
                        }
                        if (routine.hasSensitiveSteps) {
                            currentScreen = VajraScreen.CHAT
                            pendingConfirm = PendingVajraConfirmation(
                                title = "Execute Routine: ${routine.name}",
                                detail = "Includes sensitive steps (${routine.steps.filter { it.requiresExplicitConfirm }.joinToString { it.type.labelEn }}). Confirm?",
                                onConfirm = runner
                            )
                        } else {
                            runner()
                        }
                    }
                )

                VajraScreen.MODELS -> VajraModelsTab(
                    lang = uiLang,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    hardwareProfile = hardwareProfile,
                    runtimeBudget = runtimeBudget,
                    recommended = recommendedModel,
                    localFiles = scannedGgufs + importedGgufs,
                    benchmark = benchmarkResult,
                    onPickGguf = { ggufPicker.launch(arrayOf("*/*")) },
                    onRescan = { scannedGgufs = VajraModelRegistry.scanInstalledGgufModels(context) },
                    onRunBenchmark = {
                        benchmarkResult = VajraHardwareInspector.runDeterministicLatencyBenchmark(
                            "Check battery status and compute 125 * 8"
                        ) {
                            VajraLlmEngine.planAndRespond("125 * 8", emptyList(), metrics.batteryPct, "4GB", metrics.currentRefreshHz).responseEn
                        }
                    }
                )

                VajraScreen.PRIVACY -> VajraPrivacyTab(
                    lang = uiLang,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    posture = posture,
                    audit = auditLog,
                    keystoreReady = VajraMemoryStore.isHardwareKeystoreReady(),
                    onUpdatePosture = { next ->
                        posture = next
                        VajraSecurityEngine.savePosture(context, next)
                        VajraSecurityEngine.appendAudit(context, "VajraPrivacy", "Updated local privacy switches", leftDevice = next.cloudOptInEnabled)
                        refreshAuditAndPerms()
                    },
                    onWipeAllData = {
                        VajraMemoryStore.clearAll(context)
                        VajraSecurityEngine.wipeAuditAndPrivacy(context)
                        memories = emptyList()
                        posture = VajraPrivacyPosture()
                        auditLog = emptyList()
                        Toast.makeText(context, "All VAJRA personal data & audit logs wiped locally.", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
private fun VajraHomeTab(
    lang: VajraLanguage,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    hardwareProfile: com.bharatos.launcher.vajra.core.VajraHardwareProfile,
    runtimeBudget: com.bharatos.launcher.vajra.core.VajraRuntimeBudget,
    recommendedModel: com.bharatos.launcher.vajra.llm.VajraModelSpec,
    posture: VajraPrivacyPosture,
    memoriesCount: Int,
    routinesCount: Int,
    onNavigate: (VajraScreen) -> Unit,
    onQuickPrompt: (String) -> Unit,
    onLaunchVoice: () -> Unit,
    onPickVision: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF0A1628), Color(0xFF132238), Color(0xFF1A150E))))
                    .border(1.2.dp, VajraGold.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_vajra_ai),
                        contentDescription = "Vajra AI Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp).clip(CircleShape).border(1.5.dp, VajraGold, CircleShape)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (lang == VajraLanguage.BENGALI) "বজ্র AI • লোকাল-ফার্স্ট ইন্টেলিজেন্স" else "VAJRA AI • BharatOS Intelligence",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${hardwareProfile.deviceModel} • ${hardwareProfile.totalRamMb}MB RAM (${hardwareProfile.abiPrimary})",
                            color = VajraCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${recommendedModel.displayName} • ${runtimeBudget.policyReason}",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.sp
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge("Battery ${hardwareProfile.batteryPct}%", VajraEmerald)
                    StatusBadge("Thermal: ${if (lang == VajraLanguage.BENGALI) hardwareProfile.thermalLabelBn else hardwareProfile.thermalLabelEn}", VajraGold)
                    StatusBadge(if (posture.cloudOptInEnabled) "Cloud ON" else "100% Offline", if (posture.cloudOptInEnabled) Color(0xFFF59E0B) else VajraCyan)
                }
            }
        }

        item {
            Text(
                text = if (lang == VajraLanguage.BENGALI) "দ্রুত অ্যাকশন" else "Quick Intelligence",
                color = VajraGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionGridCard(Icons.Rounded.Mic, if (lang == VajraLanguage.BENGALI) "ভয়েস মোড" else "Speak", VajraCyan, cardBg, cardBorder, textPrimary, Modifier.weight(1f)) {
                    onLaunchVoice()
                }
                ActionGridCard(Icons.Rounded.DocumentScanner, if (lang == VajraLanguage.BENGALI) "ছবি স্ক্যান" else "AI Vision", Color(0xFFA855F7), cardBg, cardBorder, textPrimary, Modifier.weight(1f)) {
                    onPickVision()
                }
                ActionGridCard(Icons.Rounded.Psychology, "${memoriesCount} Mem", VajraGold, cardBg, cardBorder, textPrimary, Modifier.weight(1f)) {
                    onNavigate(VajraScreen.MEMORY)
                }
                ActionGridCard(Icons.Rounded.AutoFixHigh, "${routinesCount} Auto", VajraEmerald, cardBg, cardBorder, textPrimary, Modifier.weight(1f)) {
                    onNavigate(VajraScreen.AUTOMATION)
                }
            }
        }

        item {
            Text(
                text = if (lang == VajraLanguage.BENGALI) "এক-ট্যাপ কমান্ড" else "One-Tap On-Device Commands",
                color = VajraGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Battery", "RAM", "Display Hz", "Alarm at 7:00", "Timer 5 min", "Open Camera", "25 USD", "144 * 12", "Torch")) { chip ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cardBg)
                            .border(1.dp, VajraCyan.copy(alpha = 0.45f), CircleShape)
                            .clickable { onQuickPrompt(chip) }
                            .padding(horizontal = 13.dp, vertical = 8.dp)
                    ) {
                        Text(chip, color = VajraCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (lang == VajraLanguage.BENGALI) "গোপনীয়তা ও সুরক্ষা গ্যারান্টি" else "Privacy Architecture Status",
                    color = textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• Encrypted Memory Vault: ${if (posture.encryptPersonalMemory) "AES-256-GCM Active" else "Standard"}\n• Microphone Kill-Switch: ${if (posture.micPrivacyAllowed) "User Allowed" else "MUTED"}\n• Cloud Uploads: ${if (posture.cloudOptInEnabled) "User Opted-In" else "Disabled by Default"}",
                    color = textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun VajraVoiceTab(
    lang: VajraLanguage,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    posture: VajraPrivacyPosture,
    wakeWordArmed: Boolean,
    sttAvailable: Boolean,
    offlineTtsAvailable: Boolean,
    lastTranscript: String,
    onToggleMicPrivacy: (Boolean) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onSelectLanguage: (VajraLanguage) -> Unit,
    onListenNow: () -> Unit,
    onSimulateWakePhrase: (String) -> Unit
) {
    val pulse by rememberInfiniteTransition(label = "orb").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "pulse"
    )
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .size(134.dp)
                .scale(if (posture.micPrivacyAllowed) pulse else 1f)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(VajraCyan.copy(alpha = 0.35f), Color.Transparent)))
                .border(2.dp, if (posture.micPrivacyAllowed) VajraGold else VajraCrimson, CircleShape)
                .clickable(enabled = posture.micPrivacyAllowed) { onListenNow() },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_vajra_ai),
                contentDescription = "Tap to Speak",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(104.dp).clip(CircleShape)
            )
        }
        Text(
            text = when {
                !posture.micPrivacyAllowed -> if (lang == VajraLanguage.BENGALI) "মাইক্রোফোন প্রাইভেসি সুইচ লক করা আছে" else "Microphone Muted by Privacy Switch"
                lang == VajraLanguage.BENGALI -> "কথা বলতে ট্যাপ করুন • 'হেই বজ্র'"
                lang == VajraLanguage.HINDI -> "बोलने के लिए टैप करें • 'हे वज्र'"
                else -> "Tap Emblem to Speak • 'Hey Vajra'"
            },
            color = if (posture.micPrivacyAllowed) textPrimary else VajraCrimson,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "STT Engine: ${if (sttAvailable) "Available" else "Needs Google/Android Speech"} • Offline TTS (${lang.localeTag}): ${if (offlineTtsAvailable) "Ready" else "System Fallback"}",
            color = textSecondary,
            fontSize = 11.sp
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VajraLanguage.entries.forEach { l ->
                val sel = l == lang
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (sel) VajraCyan else cardBg)
                        .border(1.dp, if (sel) VajraGold else cardBorder, CircleShape)
                        .clickable { onSelectLanguage(l) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(l.labelNative, color = if (sel) Color.Black else textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Microphone Privacy Switch", color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Blocks all speech intents when OFF", color = textSecondary, fontSize = 11.sp)
                }
                Switch(checked = posture.micPrivacyAllowed, onCheckedChange = onToggleMicPrivacy)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Wake Phrase Stripping ('Hey Vajra')", color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Detects 'Hey Vajra', 'হেই বজ্র', 'हे वज्र'", color = textSecondary, fontSize = 11.sp)
                }
                Switch(checked = wakeWordArmed, onCheckedChange = onToggleWakeWord)
            }
            if (lastTranscript.isNotBlank()) {
                Text("Last Recognized: \"$lastTranscript\"", color = VajraGold, fontSize = 11.sp)
            }
            Button(
                onClick = { onSimulateWakePhrase("Hey Vajra battery status") },
                colors = ButtonDefaults.buttonColors(containerColor = VajraCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Test Wake Phrase: 'Hey Vajra battery status'", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun VajraChatTab(
    lang: VajraLanguage,
    darkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    messages: List<VajraChatItem>,
    streamingId: String?,
    streamingPreview: String,
    pendingConfirm: PendingVajraConfirmation?,
    input: String,
    micAllowed: Boolean,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onVoiceClick: () -> Unit,
    onVisionClick: () -> Unit,
    onConfirmAction: () -> Unit,
    onCancelAction: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages, key = { it.id }) { msg ->
                val shownText = if (msg.id == streamingId && streamingPreview.isNotBlank()) streamingPreview else msg.text
                var showJson by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (msg.fromUser) VajraCyan
                                else if (darkTheme) Color(0xFF172030) else Color.White
                            )
                            .border(1.dp, if (msg.fromUser) VajraGold else cardBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = shownText,
                            color = if (msg.fromUser) Color.Black else textPrimary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        msg.visionCard?.let { vc ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .padding(8.dp)
                            ) {
                                Text("Vision: ${vc.fileName} (${vc.sceneClass.labelEn})", color = VajraGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text("${vc.dominantHueNote} • Edge Contrast ${vc.edgeContrastScore}", color = textSecondary, fontSize = 10.sp)
                            }
                        }
                        if (msg.plan != null) {
                            Row(
                                modifier = Modifier.clickable { showJson = !showJson },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (showJson) "▾ Hide JSON Tool Plan" else "▸ Tool: ${msg.plan.toolName ?: msg.plan.intentType}",
                                    color = if (msg.fromUser) Color.Black else VajraGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            AnimatedVisibility(visible = showJson) {
                                Text(
                                    text = "${msg.plan.reasoningTrace}\n${msg.plan.jsonPayload}",
                                    color = VajraEmerald,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        pendingConfirm?.let { conf ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1F160A))
                    .border(1.2.dp, VajraGold, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("⚠️ Confirmation Required: ${conf.title}", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(conf.detail, color = Color.White, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onConfirmAction,
                        colors = ButtonDefaults.buttonColors(containerColor = VajraEmerald),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (lang == VajraLanguage.BENGALI) "নিশ্চিত করুন" else "Confirm", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onCancelAction,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (lang == VajraLanguage.BENGALI) "বাতিল" else "Cancel", color = Color.White)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVisionClick) {
                Icon(Icons.Rounded.ImageSearch, contentDescription = "Analyze local image", tint = VajraGold)
            }
            IconButton(onClick = onVoiceClick) {
                Icon(Icons.Rounded.Mic, contentDescription = "Voice prompt", tint = if (micAllowed) VajraCyan else VajraCrimson)
            }
            TextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        when (lang) {
                            VajraLanguage.BENGALI -> "বজ্র AI-কে জিজ্ঞাসা করুন..."
                            VajraLanguage.HINDI -> "वज्र AI से पूछें..."
                            VajraLanguage.ENGLISH -> "Ask VAJRA AI locally..."
                        },
                        color = textSecondary,
                        fontSize = 12.sp
                    )
                },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSend) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send prompt", tint = VajraEmerald)
            }
        }
    }
}

@Composable
private fun VajraMemoryTab(
    lang: VajraLanguage,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    memories: List<VajraMemoryRecord>,
    keystoreReady: Boolean,
    onAddMemory: (String, String, MemoryCategory) -> Unit,
    onEditMemory: (VajraMemoryRecord) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onExportJson: () -> Unit,
    onClearAll: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<VajraMemoryRecord?>(null) }

    val filtered = remember(memories, search) {
        VajraMemoryStore.searchRelevant(memories, search, limit = 50)
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            StatusBadge(if (keystoreReady) "AES-256-GCM Encrypted" else "Local Sandbox Vault", VajraEmerald)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onExportJson) { Text("Export JSON", color = VajraCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                TextButton(onClick = onClearAll) { Text("Wipe All", color = VajraCrimson, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    placeholder = { Text("Title", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.weight(0.4f)
                )
                OutlinedTextField(
                    value = newContent,
                    onValueChange = { newContent = it },
                    placeholder = { Text("Personal fact or preference...", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.weight(0.6f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filter memories...", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (newContent.isNotBlank()) {
                            onAddMemory(newTitle.ifBlank { "Saved Fact" }, newContent.trim(), MemoryCategory.USER_FACT)
                            newTitle = ""; newContent = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VajraGold)
                ) {
                    Text(if (lang == VajraLanguage.BENGALI) "সেভ" else "Save", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }

        editing?.let { rec ->
            var editBody by remember(rec.id) { mutableStateOf(rec.content) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBg)
                    .border(1.dp, VajraGold, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = editBody,
                    onValueChange = { editBody = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onEditMemory(rec.copy(content = editBody)); editing = null }) { Text("OK", color = VajraEmerald) }
                TextButton(onClick = { editing = null }) { Text("X", color = textSecondary) }
            }
        }

        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.id }) { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${m.title} • ${m.category.labelEn}", color = VajraCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(m.content, color = textPrimary, fontSize = 12.sp)
                    }
                    IconButton(onClick = { editing = m }) { Icon(Icons.Rounded.Edit, "Edit memory", tint = VajraGold, modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = { onDeleteMemory(m.id) }) { Icon(Icons.Rounded.DeleteOutline, "Delete memory", tint = VajraCrimson, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}

@Composable
private fun VajraSettingsTab(
    lang: VajraLanguage,
    darkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    posture: VajraPrivacyPosture,
    budget: com.bharatos.launcher.vajra.core.VajraRuntimeBudget,
    onChangeLang: (VajraLanguage) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleCloudOptIn: (Boolean) -> Unit,
    onToggleEncrypt: (Boolean) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SettingsCard("Appearance & Multilingual UI", cardBg, cardBorder, textPrimary) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Dark Liquid Glass Theme", color = textPrimary, fontSize = 13.sp)
                    Switch(checked = darkTheme, onCheckedChange = onToggleTheme)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VajraLanguage.entries.forEach { l ->
                        Button(
                            onClick = { onChangeLang(l) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (l == lang) VajraCyan else cardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(l.labelNative, color = if (l == lang) Color.Black else textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        item {
            SettingsCard("Thermal & Performance Guardrails", cardBg, cardBorder, textPrimary) {
                Text("RAM Tier: ${budget.tier.titleEn}", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Active Thread Cap: ${budget.activeThreads} • Max Context: ${budget.maxContextTokens} tokens • KV Cache Cap: ${budget.maxKvCacheMb}MB", color = textSecondary, fontSize = 11.sp)
                Text("Policy: ${budget.policyReason}", color = textPrimary, fontSize = 11.sp)
            }
        }
        item {
            SettingsCard("Data Residence & Encryption", cardBg, cardBorder, textPrimary) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Hardware AES-256-GCM Memory Lock", color = textPrimary, fontSize = 13.sp)
                        Text("All personal preferences stay encrypted locally.", color = textSecondary, fontSize = 11.sp)
                    }
                    Switch(checked = posture.encryptPersonalMemory, onCheckedChange = onToggleEncrypt)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Optional Cloud Processing (Off by Default)", color = if (posture.cloudOptInEnabled) Color(0xFFF59E0B) else textPrimary, fontSize = 13.sp)
                        Text("Strict opt-in only. Warning badge shows whenever external egress is enabled.", color = textSecondary, fontSize = 11.sp)
                    }
                    Switch(checked = posture.cloudOptInEnabled, onCheckedChange = onToggleCloudOptIn)
                }
            }
        }
    }
}

@Composable
private fun VajraPermissionsTab(
    lang: VajraLanguage,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    bridge: com.bharatos.launcher.vajra.bridge.VajraSystemBridgePosture,
    onRefresh: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenDndAccess: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${bridge.manufacturer} SDK ${bridge.sdkInt} • ${if (bridge.isPrivilegedRom) "Privileged AOSP" else "Standard App Layer"}", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onRefresh) { Text("Re-check", color = VajraCyan, fontSize = 11.sp) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onOpenAppSettings, colors = ButtonDefaults.buttonColors(containerColor = VajraCyan), modifier = Modifier.weight(1f)) {
                    Text("App Perms", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(onClick = onOpenWriteSettings, colors = ButtonDefaults.buttonColors(containerColor = cardBg), modifier = Modifier.weight(1f)) {
                    Text(if (bridge.canWriteSystemSettings) "Write: OK" else "Brightness Perm", color = textPrimary, fontSize = 11.sp)
                }
                Button(onClick = onOpenDndAccess, colors = ButtonDefaults.buttonColors(containerColor = cardBg), modifier = Modifier.weight(1f)) {
                    Text(if (bridge.canManageDnd) "DND: OK" else "DND Access", color = textPrimary, fontSize = 11.sp)
                }
            }
        }
        items(bridge.permissions) { p ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cardBg).border(1.dp, cardBorder, RoundedCornerShape(14.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(if (lang == VajraLanguage.BENGALI) p.labelBn else p.labelEn, color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(p.purposeEn, color = textSecondary, fontSize = 10.sp)
                }
                StatusBadge(if (p.granted) "Granted" else "Needed", if (p.granted) VajraEmerald else Color(0xFFF59E0B))
            }
        }
        item {
            SettingsCard("OS vs App-Layer Capability Boundaries", cardBg, cardBorder, textPrimary) {
                bridge.capabilityMatrix.forEach { (feature, cap) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(feature, color = textPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text(if (lang == VajraLanguage.BENGALI) cap.badgeBn else cap.badgeEn, color = VajraCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VajraAutomationTab(
    lang: VajraLanguage,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    routines: List<VajraRoutine>,
    onCreateNaturalRoutine: (String) -> Unit,
    onToggleRoutine: (String, Boolean) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onRunRoutine: (VajraRoutine) -> Unit
) {
    var nlInput by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cardBg).border(1.dp, cardBorder, RoundedCornerShape(16.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                if (lang == VajraLanguage.BENGALI) "ন্যাচারাল-ল্যাঙ্গুয়েজ রুটিন তৈরি করুন" else "Natural-Language Automation Builder",
                color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = nlInput,
                    onValueChange = { nlInput = it },
                    placeholder = { Text("e.g. Enable DND at 22:30 and set alarm 06:30", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (nlInput.isNotBlank()) {
                            onCreateNaturalRoutine(nlInput)
                            nlInput = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VajraCyan)
                ) { Text("Create", color = Color.Black, fontWeight = FontWeight.Bold) }
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(routines, key = { it.id }) { r ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cardBg).border(1.dp, cardBorder, RoundedCornerShape(16.dp)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.name, color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Trigger: ${r.triggerKind.labelEn} (${r.triggerValue})", color = VajraCyan, fontSize = 11.sp)
                        }
                        Switch(checked = r.enabled, onCheckedChange = { onToggleRoutine(r.id, it) })
                    }
                    Text("Steps: ${r.steps.joinToString(" -> ") { it.type.labelEn }}", color = textSecondary, fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onRunRoutine(r) }, colors = ButtonDefaults.buttonColors(containerColor = VajraEmerald), modifier = Modifier.weight(1f)) {
                            Text(if (r.hasSensitiveSteps) "Run (Confirm)" else "Run Now", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { onDeleteRoutine(r.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete routine", tint = VajraCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VajraModelsTab(
    lang: VajraLanguage,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    hardwareProfile: com.bharatos.launcher.vajra.core.VajraHardwareProfile,
    runtimeBudget: com.bharatos.launcher.vajra.core.VajraRuntimeBudget,
    recommended: com.bharatos.launcher.vajra.llm.VajraModelSpec,
    localFiles: List<LocalGgufInspection>,
    benchmark: VajraBenchmarkResult?,
    onPickGguf: () -> Unit,
    onRescan: () -> Unit,
    onRunBenchmark: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SettingsCard("Dynamic Hardware Selector (${hardwareProfile.totalRamMb}MB RAM)", cardBg, cardBorder, textPrimary) {
                Text("Detected Tier: ${runtimeBudget.tier.titleEn}", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Recommended Slot: ${recommended.displayName}", color = VajraCyan, fontSize = 11.sp)
                Text("Free Storage: ${hardwareProfile.freeStorageMb} MB • ARM64: ${hardwareProfile.isArm64}", color = textSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = onPickGguf, colors = ButtonDefaults.buttonColors(containerColor = VajraCyan), modifier = Modifier.weight(1f)) {
                        Text("Import .gguf", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = onRescan, colors = ButtonDefaults.buttonColors(containerColor = cardBg), modifier = Modifier.weight(1f)) {
                        Text("Scan Folder", color = textPrimary, fontSize = 11.sp)
                    }
                    Button(onClick = onRunBenchmark, colors = ButtonDefaults.buttonColors(containerColor = VajraGold), modifier = Modifier.weight(1f)) {
                        Text("Benchmark", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                benchmark?.let { bm ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Live Benchmark (${bm.engineId}): ${bm.firstTokenLatencyMs}ms latency • ${"%.0f".format(bm.decodeTokensPerSec)} tok/s • ΔHeap ${bm.heapDeltaKb}KB",
                        color = VajraEmerald, fontSize = 11.sp, fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
        if (localFiles.isNotEmpty()) {
            item { Text("Detected Local .gguf Files", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            items(localFiles) { f ->
                SettingsCard(f.displayName, cardBg, cardBorder, textPrimary) {
                    Text("GGUF Magic: ${if (f.isValidGgufMagic) "VALID v${f.ggufFormatVersion}" else "INVALID"}", color = if (f.isValidGgufMagic) VajraEmerald else VajraCrimson, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(f.statusNote, color = textSecondary, fontSize = 10.sp)
                }
            }
        }
        item { Text("Open-Weight Quantized Registry", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        items(VajraModelRegistry.catalog) { m ->
            val installed = m.origin == ModelWeightOrigin.BUNDLED_DETERMINISTIC_NLU
            SettingsCard("${m.displayName} (${m.quantization.label})", cardBg, cardBorder, textPrimary) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${m.paramLabel} • Est RAM ${m.approxRamRequiredMb}MB", color = VajraCyan, fontSize = 11.sp)
                    StatusBadge(if (installed) "Built-in Ready" else "Import Slot", if (installed) VajraEmerald else VajraGold)
                }
                Text(if (lang == VajraLanguage.BENGALI) m.notesBn else m.notesEn, color = textSecondary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun VajraPrivacyTab(
    lang: VajraLanguage,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    posture: VajraPrivacyPosture,
    audit: List<VajraSecurityAuditEntry>,
    keystoreReady: Boolean,
    onUpdatePosture: (VajraPrivacyPosture) -> Unit,
    onWipeAllData: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SettingsCard(if (lang == VajraLanguage.BENGALI) "জিরো-লিকেজ প্রাইভেসি কন্ট্রোল" else "VAJRA Zero-Leakage Shield", cardBg, cardBorder, textPrimary) {
                Text("KeyStore Hardware Vault: ${if (keystoreReady) "Active" else "Software"} • No Hidden Mic/Camera • No Silent Uploads", color = VajraEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                PrivacyToggleRow("Allow Microphone Input", posture.micPrivacyAllowed, textPrimary) {
                    onUpdatePosture(posture.copy(micPrivacyAllowed = it))
                }
                PrivacyToggleRow("Allow Camera & Vision Inspection", posture.cameraPrivacyAllowed, textPrimary) {
                    onUpdatePosture(posture.copy(cameraPrivacyAllowed = it))
                }
                PrivacyToggleRow("Optional Cloud Inference (Default OFF)", posture.cloudOptInEnabled, textPrimary) {
                    onUpdatePosture(posture.copy(cloudOptInEnabled = it))
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = onWipeAllData, colors = ButtonDefaults.buttonColors(containerColor = VajraCrimson), modifier = Modifier.fillMaxWidth()) {
                    Text("Wipe All Local Memory, Routines & Audit Logs", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
        item { Text("Transparency Audit Trail (${audit.size} local events)", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        items(audit.take(25)) { e ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cardBg).border(1.dp, cardBorder, RoundedCornerShape(12.dp)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("${e.module}: ${e.actionSummary}", color = textPrimary, fontSize = 11.sp)
                }
                StatusBadge(if (e.leftDevice) "Left Device" else "On-Device", if (e.leftDevice) Color(0xFFF59E0B) else VajraEmerald)
            }
        }
    }
}

@Composable
private fun StatusBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.55f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ActionGridCard(
    icon: ImageVector,
    label: String,
    accent: Color,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
        Text(label, color = textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SettingsCard(
    title: String,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(title, color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun PrivacyToggleRow(label: String, checked: Boolean, textPrimary: Color, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = textPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
