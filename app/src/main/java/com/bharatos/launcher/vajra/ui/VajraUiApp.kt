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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bharatos.launcher.R
import com.bharatos.launcher.data.AppRepository
import com.bharatos.launcher.data.InstalledApp
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.BharatSystemBridge
import com.bharatos.launcher.system.DeviceMetrics
import com.bharatos.launcher.system.cloud.BharatCloudClient
import com.bharatos.launcher.vajra.actions.VajraActionsEngine
import com.bharatos.launcher.vajra.automation.RoutineExecutionRecord
import com.bharatos.launcher.vajra.automation.RoutineExecutionStatus
import com.bharatos.launcher.vajra.automation.RoutineStepType
import com.bharatos.launcher.vajra.automation.VajraAutomationEngine
import com.bharatos.launcher.vajra.automation.VajraRoutine
import com.bharatos.launcher.vajra.backup.VajraBackupEngine
import com.bharatos.launcher.vajra.bridge.BridgeCapabilityLevel
import com.bharatos.launcher.vajra.cloud.CloudBackupSummary
import com.bharatos.launcher.vajra.cloud.OnlineAiProviderMode
import com.bharatos.launcher.vajra.cloud.OnlineAiSettings
import com.bharatos.launcher.vajra.cloud.OnlineChatTurn
import com.bharatos.launcher.vajra.cloud.OnlineSourceLink
import com.bharatos.launcher.vajra.cloud.VajraCloudClient
import com.bharatos.launcher.vajra.cloud.VajraOnlineAiEngine
import com.bharatos.launcher.vajra.cloud.VajraOnlineKeyVault
import com.bharatos.launcher.vajra.core.VajraBenchmarkResult
import com.bharatos.launcher.vajra.core.VajraHardwareInspector
import com.bharatos.launcher.vajra.core.VajraThermalAndBatteryPolicy
import com.bharatos.launcher.vajra.database.EncryptedChatRow
import com.bharatos.launcher.vajra.database.VajraEncryptedDatabaseHelper
import com.bharatos.launcher.vajra.diagnostics.VajraDiagnosticsEngine
import com.bharatos.launcher.vajra.llm.LocalGgufInspection
import com.bharatos.launcher.vajra.llm.ModelWeightOrigin
import com.bharatos.launcher.vajra.llm.VajraLlmEngine
import com.bharatos.launcher.vajra.llm.VajraModelRegistry
import com.bharatos.launcher.vajra.llm.VajraStructuredPlan
import com.bharatos.launcher.vajra.memory.MemoryCategory
import com.bharatos.launcher.vajra.memory.VajraMemoryRecord
import com.bharatos.launcher.vajra.memory.VajraMemoryStore
import com.bharatos.launcher.vajra.modelmanager.VajraModelManager
import com.bharatos.launcher.vajra.router.VajraHybridRouter
import com.bharatos.launcher.vajra.security.VajraPrivacyPosture
import com.bharatos.launcher.vajra.security.VajraSecurityAuditEntry
import com.bharatos.launcher.vajra.security.VajraSecurityEngine
import com.bharatos.launcher.vajra.sync.VajraSyncEngine
import com.bharatos.launcher.vajra.vision.VajraVisionAnalysis
import com.bharatos.launcher.vajra.vision.VajraVisionEngine
import com.bharatos.launcher.vajra.voice.VajraLanguage
import com.bharatos.launcher.vajra.voice.VajraVoiceBridge
import com.bharatos.launcher.vajra.voice.WakeWordDetector
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import com.bharatos.launcher.vajra.bridge.VajraSystemBridge as VajraCompatBridge

enum class VajraScreen(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val titleHi: String,
    val icon: ImageVector
) {
    HOME("home", "VAJRA Home", "বজ্র হোম", "वज्र होम", Icons.Rounded.Home),
    CHAT("chat", "AI Chat", "AI চ্যাট", "AI चैट", Icons.Rounded.Forum),
    VOICE("voice", "Voice Assistant", "ভয়েস", "आवाज़", Icons.Rounded.GraphicEq),
    MEMORY("memory", "Personal Memory", "পার্সোনাল মেমোরি", "पर्सनल मेमोरी", Icons.Rounded.Psychology),
    AUTOMATION("auto", "Automation Center", "অটোমেশন", "ऑटोमेशन", Icons.Rounded.AutoFixHigh),
    MODELS("models", "Model Manager", "মডেল ম্যানেজার", "मॉडल मैनेजर", Icons.Rounded.Memory),
    CLOUD("cloud", "Online AI & Cloud", "অনলাইন AI ও ক্লাউড", "ऑनलाइन AI व क्लाउड", Icons.Rounded.CloudSync),
    BACKUP("backup", "Backup & Restore", "ব্যাকআপ ও রিস্টোর", "बैकअप और रीस्टोर", Icons.Rounded.Backup),
    PRIVACY("privacy", "Privacy Dashboard", "প্রাইভেসি", "गोपनीयता", Icons.Rounded.VerifiedUser),
    SYSTEM("system", "System Integration", "সিস্টেম ইন্টিগ্রেশন", "सिस्टम इंटीग्रेशन", Icons.Rounded.AdminPanelSettings);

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
    val routeBadge: String? = null,
    val plan: VajraStructuredPlan? = null,
    val visionCard: VajraVisionAnalysis? = null,
    val sourceLinks: List<OnlineSourceLink> = emptyList(),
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
    val scope = rememberCoroutineScope()

    // Screen Navigation & Multilingual Theme State
    var currentScreen by remember { mutableStateOf(VajraScreen.HOME) }
    var darkTheme by remember { mutableStateOf(true) }
    var uiLang by remember { mutableStateOf(VajraLanguage.fromCode(config.language)) }

    // Core Security, Encrypted SQLite DB, Hardware, Memory, Automation, Sync, Backup, Cloud & Models State
    val dbHelper = remember { VajraEncryptedDatabaseHelper(context) }
    var dbIntegrityOk by remember { mutableStateOf(dbHelper.verifyDatabaseIntegrity()) }
    var storedDbChatCount by remember { mutableStateOf(dbHelper.countStoredChatRows()) }
    var posture by remember { mutableStateOf(VajraSecurityEngine.loadPosture(context)) }
    val hardwareProfile = remember(metrics.batteryPct) { VajraHardwareInspector.inspectDevice(context) }
    val runtimeBudget = remember(hardwareProfile) { VajraThermalAndBatteryPolicy.computeBudget(hardwareProfile) }
    val recommendedModel = remember(hardwareProfile) { VajraModelRegistry.selectBestForProfile(hardwareProfile) }
    var bridgePosture by remember { mutableStateOf(VajraCompatBridge.inspectBridge(context)) }
    var memories by remember { mutableStateOf(VajraMemoryStore.loadMemories(context)) }
    var routines by remember { mutableStateOf(VajraAutomationEngine.loadRoutines(context)) }
    var routineHistory by remember { mutableStateOf(VajraAutomationEngine.loadHistory(context)) }
    var auditLog by remember { mutableStateOf(VajraSecurityEngine.loadAuditLog(context)) }
    var scannedGgufs by remember { mutableStateOf(VajraModelRegistry.scanInstalledGgufModels(context)) }
    var importedGgufs by remember { mutableStateOf<List<LocalGgufInspection>>(emptyList()) }
    var installedModels by remember { mutableStateOf(VajraModelManager.loadInstalledRecords(context)) }
    var activeModelId by remember { mutableStateOf(VajraModelRegistry.activeLoadedModelId) }
    var benchmarkResult by remember { mutableStateOf<VajraBenchmarkResult?>(null) }
    var diagSnapshot by remember { mutableStateOf(VajraDiagnosticsEngine.getSnapshot(context)) }

    // Sync, Backup, Online AI & Private Cloud State
    var syncState by remember { mutableStateOf(VajraSyncEngine.loadState(context)) }
    var backupSched by remember { mutableStateOf(VajraBackupEngine.loadSchedule(context)) }
    var localBackupFiles by remember { mutableStateOf(VajraBackupEngine.listLocalBackupFiles(context)) }
    var cloudBackupList by remember { mutableStateOf<List<CloudBackupSummary>>(emptyList()) }
    var cloudUrlInput by remember { mutableStateOf(BharatCloudClient.getServerUrl(context)) }
    var cloudEmailInput by remember { mutableStateOf(BharatCloudClient.getAccountEmail(context)) }
    var cloudPasswordInput by remember { mutableStateOf("") }
    var cloudStatusMsg by remember { mutableStateOf("Offline Local-First Mode") }
    var onlineSettings by remember { mutableStateOf(VajraOnlineKeyVault.loadSettings(context)) }
    var geminiKeyInput by remember { mutableStateOf("") }
    var openAiKeyInput by remember { mutableStateOf("") }
    var onlineAiTestResult by remember { mutableStateOf("") }
    var isOnlineGenerating by remember { mutableStateOf(false) }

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
        VajraLanguage.BENGALI -> "নমস্কার! আমি বজ্র AI (BharatOS Hybrid Intelligence)। অফলাইন লোকাল কমান্ড ছাড়াও এখন ChatGPT, Google Gemini ও লাইভ ইন্টারনেট থেকে যেকোনো প্রশ্নের উত্তর দিতে পারি! উপরে 'ONLINE ⇄' অন করুন।"
        VajraLanguage.HINDI -> "नमस्ते! मैं वज्र AI (BharatOS Hybrid Intelligence) हूँ। अब ऑफ़लाइन कमांड के साथ ChatGPT, Google Gemini और लाइव इंटरनेट से भी उत्तर दे सकता हूँ।"
        VajraLanguage.ENGLISH -> "Namaste! I am VAJRA AI (Hybrid Intelligence). Offline-first for local device control, and now ready for Google Gemini, ChatGPT, and key-free Live Web answers! Toggle 'ONLINE ⇄' above anytime."
    }

    var chatMessages by remember {
        mutableStateOf(listOf(VajraChatItem("init_0", false, initialGreeting, routeBadge = "Hybrid Engine")))
    }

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

    fun refreshAllState() {
        auditLog = VajraSecurityEngine.loadAuditLog(context)
        bridgePosture = VajraCompatBridge.inspectBridge(context)
        dbIntegrityOk = dbHelper.verifyDatabaseIntegrity()
        storedDbChatCount = dbHelper.countStoredChatRows()
        diagSnapshot = VajraDiagnosticsEngine.getSnapshot(context)
        localBackupFiles = VajraBackupEngine.listLocalBackupFiles(context)
        backupSched = VajraBackupEngine.loadSchedule(context)
        syncState = VajraSyncEngine.loadState(context)
        routineHistory = VajraAutomationEngine.loadHistory(context)
        onlineSettings = VajraOnlineKeyVault.loadSettings(context)
    }

    fun speakIfReady(text: String) {
        if (ttsReady && posture.micPrivacyAllowed) {
            runCatching { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vajra_utterance") }
        }
    }

    fun appendAssistantReply(
        text: String,
        routeBadge: String? = "Local Engine",
        plan: VajraStructuredPlan? = null,
        vision: VajraVisionAnalysis? = null,
        sourceLinks: List<OnlineSourceLink> = emptyList(),
        leftDevice: Boolean = false,
        speak: Boolean = false
    ) {
        val id = "ai_${System.currentTimeMillis()}_${chatMessages.size}"
        chatMessages = chatMessages + VajraChatItem(
            id = id,
            fromUser = false,
            text = text,
            routeBadge = routeBadge,
            plan = plan,
            visionCard = vision,
            sourceLinks = sourceLinks,
            leftDevice = leftDevice
        )
        dbHelper.insertEncryptedChat(
            EncryptedChatRow(
                id = id,
                sessionId = "main",
                role = "assistant",
                plaintextJson = JSONObject().put("text", text).put("route", routeBadge ?: "").toString(),
                createdAtMs = System.currentTimeMillis()
            )
        )
        storedDbChatCount = dbHelper.countStoredChatRows()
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
        refreshAllState()
    }

    fun handleUserQuery(raw: String, speakResponse: Boolean = false) {
        val cleaned = if (wakeWordArmed) WakeWordDetector.detectAndStrip(raw).remainingCommand.ifBlank { raw.trim() } else raw.trim()
        if (cleaned.isEmpty()) return

        val startNs = System.nanoTime()
        currentScreen = VajraScreen.CHAT
        val userMsgId = "u_${System.currentTimeMillis()}"
        chatMessages = chatMessages + VajraChatItem(userMsgId, true, cleaned)
        dbHelper.insertEncryptedChat(
            EncryptedChatRow(
                id = userMsgId,
                sessionId = "main",
                role = "user",
                plaintextJson = JSONObject().put("text", cleaned).toString(),
                createdAtMs = System.currentTimeMillis()
            )
        )
        VajraMemoryStore.recordFrequentCommand(context, cleaned)
        memories = VajraMemoryStore.loadMemories(context)

        val appPairs = allApps.map { it.packageName to it.label }
        val networkOn = VajraSyncEngine.isSyncNetworkPermitted(context, wifiOnly = false)
        val onlineCapable = true // Live Web (Wiki/DuckDuckGo/Weather) works zero-key + optional Gemini/ChatGPT/Private Cloud
        val routing = VajraHybridRouter.classifyAndRoute(
            rawQuery = cleaned,
            posture = posture,
            isNetworkAvailable = networkOn,
            isCloudConfigured = onlineCapable,
            appEntries = appPairs
        )

        if (routing.shouldUseCloud) {
            val history = chatMessages.filter { it.id != "init_0" && it.id != userMsgId }
                .takeLast(6)
                .map { OnlineChatTurn(it.fromUser, it.text) }
            isOnlineGenerating = true
            scope.launch {
                try {
                    val onlineRes = VajraOnlineAiEngine.executeOnlineQuery(
                        context = context,
                        rawQuery = cleaned,
                        history = history,
                        posture = posture,
                        language = uiLang
                    )
                    if (onlineRes.ok) {
                        appendAssistantReply(
                            text = onlineRes.answer,
                            routeBadge = onlineRes.providerLabel,
                            sourceLinks = onlineRes.sources,
                            leftDevice = onlineRes.leftDevice,
                            speak = speakResponse
                        )
                    } else {
                        appendAssistantReply(
                            text = "❌ ${onlineRes.providerLabel}: ${onlineRes.errorMessage}",
                            routeBadge = "Online AI Error",
                            leftDevice = onlineRes.leftDevice,
                            speak = speakResponse
                        )
                    }
                } finally {
                    isOnlineGenerating = false
                }
                refreshAllState()
            }
            return
        }

        val ramLabel = String.format("%.1f / %.1f GB", metrics.ramUsedGb, metrics.ramTotalGb)
        val plan = VajraLlmEngine.planAndRespond(
            query = cleaned,
            installedAppPairs = appPairs,
            batteryPct = metrics.batteryPct,
            ramUsedLabel = ramLabel,
            refreshHz = metrics.currentRefreshHz
        )

        val baseReply = when (uiLang) {
            VajraLanguage.BENGALI -> plan.responseBn
            VajraLanguage.HINDI -> plan.responseHi
            VajraLanguage.ENGLISH -> plan.responseEn
        }
        val replyText = if (routing.askCloudConsentBeforeSending) {
            "$baseReply\n\n🌐 ${if (uiLang == VajraLanguage.BENGALI) routing.explanationBn else routing.explanationEn}"
        } else baseReply

        if (routing.askCloudConsentBeforeSending) {
            pendingConfirm = PendingVajraConfirmation(
                title = if (uiLang == VajraLanguage.BENGALI) "🌐 অনলাইন AI (Gemini / ChatGPT / ওয়েব) চালু করবেন?" else "🌐 Enable Online AI (Gemini / ChatGPT / Live Web)?",
                detail = if (uiLang == VajraLanguage.BENGALI) routing.explanationBn else routing.explanationEn,
                onConfirm = {
                    val consented = posture.copy(cloudOptInEnabled = true)
                    posture = consented
                    VajraSecurityEngine.savePosture(context, consented)
                    val history = chatMessages.filter { it.id != "init_0" && it.id != userMsgId }
                        .takeLast(6)
                        .map { OnlineChatTurn(it.fromUser, it.text) }
                    isOnlineGenerating = true
                    scope.launch {
                        try {
                            val r = VajraOnlineAiEngine.executeOnlineQuery(context, cleaned, history, consented, uiLang)
                            if (r.ok) {
                                appendAssistantReply(r.answer, routeBadge = r.providerLabel, sourceLinks = r.sources, leftDevice = r.leftDevice, speak = speakResponse)
                            } else {
                                appendAssistantReply("❌ ${r.providerLabel}: ${r.errorMessage}", routeBadge = "Online AI Error", leftDevice = r.leftDevice, speak = speakResponse)
                            }
                        } finally {
                            isOnlineGenerating = false
                        }
                        refreshAllState()
                    }
                }
            )
        }

        VajraSecurityEngine.appendAudit(context, "VajraRouter", "${routing.routeClass.name}: ${cleaned.take(26)}", leftDevice = false)
        val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        VajraDiagnosticsEngine.recordInferenceMetrics(context, elapsedMs, 420f, metrics.ramUsedGb.toInt() * 1024)

        val badge = if (uiLang == VajraLanguage.BENGALI) routing.routeClass.badgeBn else routing.routeClass.badgeEn
        if (plan.requiresConfirmation) {
            pendingConfirm = PendingVajraConfirmation(
                title = plan.toolName ?: plan.intentType,
                detail = replyText,
                onConfirm = { executeConfirmedPlan(plan) }
            )
            appendAssistantReply(replyText, routeBadge = badge, plan = plan, speak = speakResponse)
        } else {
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
                        appendAssistantReply(replyText, routeBadge = badge, plan = plan)
                        onDismiss()
                        AppRepository.launchApp(context, app)
                    } else {
                        appendAssistantReply("App matching '$target' not found on device.", routeBadge = badge, plan = plan)
                    }
                }
                "OPEN_SETTINGS" -> {
                    onDismiss()
                    onOpenSettingsPage(args.optString("page", "root"))
                }
                "OPEN_CAMERA" -> {
                    appendAssistantReply(replyText, routeBadge = badge, plan = plan)
                    onDismiss()
                    val camApp = allApps.firstOrNull { it.packageName.contains("camera", true) }
                    if (camApp != null) AppRepository.launchApp(context, camApp)
                }
                "SET_VOLUME" -> {
                    val out = VajraActionsEngine.setMediaVolumePercent(context, args.optInt("percent", 50))
                    appendAssistantReply(if (uiLang == VajraLanguage.BENGALI) out.messageBn else out.messageEn, routeBadge = badge, plan = plan, speak = speakResponse)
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
                    appendAssistantReply(replyText, routeBadge = badge, plan = plan, speak = speakResponse)
                }
                else -> appendAssistantReply(replyText, routeBadge = badge, plan = plan, speak = speakResponse)
            }
        }
        refreshAllState()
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
            appendAssistantReply(msg, routeBadge = "Vision Engine", vision = result)
            refreshAllState()
        }
    }

    val ggufPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val info = VajraModelRegistry.inspectSafUri(context, uri)
            importedGgufs = (listOf(info) + importedGgufs).distinctBy { it.storagePathOrUri }
            if (info.isValidGgufMagic) {
                installedModels = VajraModelManager.recordVerifiedModelInstall(
                    context,
                    installedModels,
                    info.displayName.substringBeforeLast("."),
                    "gguf-v${info.ggufFormatVersion}",
                    VajraBackupEngine.computeSha256Hex(info.displayName + info.sizeBytes),
                    info.sizeBytes,
                    userAuthorized = true
                ).getOrDefault(installedModels)
            }
            VajraSecurityEngine.appendAudit(context, "VajraModelManager", "Inspected GGUF '${info.displayName}' (valid=${info.isValidGgufMagic})", false)
            refreshAllState()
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
                                    if (posture.cloudOptInEnabled) Color(0xFFF59E0B).copy(alpha = 0.22f)
                                    else VajraEmerald.copy(alpha = 0.2f)
                                )
                                .border(
                                    1.dp,
                                    if (posture.cloudOptInEnabled) VajraGold.copy(alpha = 0.65f) else VajraEmerald.copy(alpha = 0.45f),
                                    CircleShape
                                )
                                .clickable {
                                    val next = posture.copy(cloudOptInEnabled = !posture.cloudOptInEnabled)
                                    posture = next
                                    VajraSecurityEngine.savePosture(context, next)
                                    VajraSecurityEngine.appendAudit(
                                        context,
                                        "VajraOnlineAI",
                                        "Header pill -> Online ${if (next.cloudOptInEnabled) "ON" else "OFF"}",
                                        leftDevice = false
                                    )
                                    refreshAllState()
                                    Toast.makeText(
                                        context,
                                        if (next.cloudOptInEnabled) "🌐 Online AI Enabled (Gemini / ChatGPT / Web)" else "🔒 Local Offline Mode",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (posture.cloudOptInEnabled) "ONLINE ⇄" else "LOCAL ⇄",
                                color = if (posture.cloudOptInEnabled) VajraGold else VajraEmerald,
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
                        refreshAllState()
                    },
                    onToggleWakeWord = { wakeWordArmed = it },
                    onSelectLanguage = { uiLang = it },
                    onListenNow = { launchVoiceCapture() },
                    onSimulateWakePhrase = { phrase ->
                        lastSpokenTranscript = phrase
                        handleUserQuery(phrase, speakResponse = true)
                    }
                )

                VajraScreen.CHAT -> {
                    val providerSummaryText = when (onlineSettings.providerMode) {
                        OnlineAiProviderMode.GEMINI -> "Gemini (${onlineSettings.geminiModel})"
                        OnlineAiProviderMode.OPENAI_CHATGPT -> "ChatGPT (${onlineSettings.openAiModel})"
                        OnlineAiProviderMode.LIVE_WEB_ONLY -> "Live Web"
                        OnlineAiProviderMode.PRIVATE_CLOUD -> "Private Cloud"
                        OnlineAiProviderMode.AUTO -> when {
                            onlineSettings.hasGeminiKey -> "Auto -> Gemini"
                            onlineSettings.hasOpenAiKey -> "Auto -> ChatGPT"
                            else -> "Auto -> Live Web"
                        }
                    }
                    VajraChatTab(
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
                        onlineModeOn = posture.cloudOptInEnabled,
                        providerSummary = providerSummaryText,
                        isOnlineGenerating = isOnlineGenerating,
                        onInputChange = { chatInput = it },
                        onSend = {
                            val q = chatInput
                            chatInput = ""
                            handleUserQuery(q)
                        },
                        onVoiceClick = { launchVoiceCapture() },
                        onVisionClick = { visionImagePicker.launch("image/*") },
                        onToggleOnlineMode = { enabled ->
                            val next = posture.copy(cloudOptInEnabled = enabled)
                            posture = next
                            VajraSecurityEngine.savePosture(context, next)
                            VajraSecurityEngine.appendAudit(context, "VajraOnlineAI", "Online AI toggled -> ${if (enabled) "ON" else "OFF"}", false)
                            refreshAllState()
                        },
                        onOpenOnlineSettings = { currentScreen = VajraScreen.CLOUD },
                        onOpenSourceUrl = { targetUrl ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }.onFailure {
                                Toast.makeText(context, "Cannot open link: $targetUrl", Toast.LENGTH_SHORT).show()
                            }
                        },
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
                }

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
                        refreshAllState()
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
                        refreshAllState()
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
                        refreshAllState()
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
                            VajraAutomationEngine.recordExecution(context, routine, RoutineExecutionStatus.EXECUTED, "Ran ${routine.steps.size} steps")
                            refreshAllState()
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
                        val bm = VajraHardwareInspector.runDeterministicLatencyBenchmark(
                            "Check battery status and compute 125 * 8"
                        ) {
                            VajraLlmEngine.planAndRespond("125 * 8", emptyList(), metrics.batteryPct, "4GB", metrics.currentRefreshHz).responseEn
                        }
                        benchmarkResult = bm
                        VajraDiagnosticsEngine.recordInferenceMetrics(context, bm.firstTokenLatencyMs, bm.decodeTokensPerSec, (bm.heapDeltaKb / 1024).toInt())
                        refreshAllState()
                    }
                )

                VajraScreen.CLOUD -> VajraCloudSettingsTab(
                    lang = uiLang,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    posture = posture,
                    onlineSettings = onlineSettings,
                    geminiKeyInput = geminiKeyInput,
                    openAiKeyInput = openAiKeyInput,
                    onlineTestStatus = onlineAiTestResult,
                    cloudUrl = cloudUrlInput,
                    email = cloudEmailInput,
                    password = cloudPasswordInput,
                    hasSessionToken = VajraCloudClient.getBearerToken(context).isNotBlank(),
                    statusMsg = cloudStatusMsg,
                    syncState = syncState,
                    onSelectProviderMode = { mode ->
                        VajraOnlineKeyVault.savePreferences(
                            context,
                            mode,
                            onlineSettings.geminiModel,
                            onlineSettings.geminiSearchGrounding,
                            onlineSettings.openAiBaseUrl,
                            onlineSettings.openAiModel
                        )
                        onlineSettings = VajraOnlineKeyVault.loadSettings(context)
                    },
                    onGeminiKeyInputChange = { geminiKeyInput = it },
                    onSaveGeminiConfig = { keyToSave, model, grounding, clearKey ->
                        runCatching {
                            if (clearKey) {
                                VajraOnlineKeyVault.saveGeminiApiKey(context, "")
                                geminiKeyInput = ""
                            } else if (!keyToSave.isNullOrBlank()) {
                                VajraOnlineKeyVault.saveGeminiApiKey(context, keyToSave)
                                geminiKeyInput = ""
                                if (!posture.cloudOptInEnabled) {
                                    posture = posture.copy(cloudOptInEnabled = true)
                                    VajraSecurityEngine.savePosture(context, posture)
                                }
                            }
                            VajraOnlineKeyVault.savePreferences(
                                context,
                                onlineSettings.providerMode,
                                model,
                                grounding,
                                onlineSettings.openAiBaseUrl,
                                onlineSettings.openAiModel
                            )
                            onlineSettings = VajraOnlineKeyVault.loadSettings(context)
                            VajraSecurityEngine.appendAudit(context, "VajraOnlineAI", if (clearKey) "Cleared Gemini key" else "Saved encrypted Gemini config ($model)", false)
                        }
                        Toast.makeText(context, if (clearKey) "Gemini Key Cleared" else "Gemini Config Encrypted & Ready", Toast.LENGTH_SHORT).show()
                        refreshAllState()
                    },
                    onOpenAiKeyInputChange = { openAiKeyInput = it },
                    onSaveOpenAiConfig = { keyToSave, baseUrl, model, clearKey ->
                        runCatching {
                            if (clearKey) {
                                VajraOnlineKeyVault.saveOpenAiApiKey(context, "")
                                openAiKeyInput = ""
                            } else if (!keyToSave.isNullOrBlank()) {
                                VajraOnlineKeyVault.saveOpenAiApiKey(context, keyToSave)
                                openAiKeyInput = ""
                                if (!posture.cloudOptInEnabled) {
                                    posture = posture.copy(cloudOptInEnabled = true)
                                    VajraSecurityEngine.savePosture(context, posture)
                                }
                            }
                            VajraOnlineKeyVault.savePreferences(
                                context,
                                onlineSettings.providerMode,
                                onlineSettings.geminiModel,
                                onlineSettings.geminiSearchGrounding,
                                baseUrl,
                                model
                            )
                            onlineSettings = VajraOnlineKeyVault.loadSettings(context)
                            VajraSecurityEngine.appendAudit(context, "VajraOnlineAI", if (clearKey) "Cleared ChatGPT key" else "Saved encrypted OpenAI/ChatGPT config ($model)", false)
                        }
                        Toast.makeText(context, if (clearKey) "ChatGPT Key Cleared" else "ChatGPT Config Encrypted & Ready", Toast.LENGTH_SHORT).show()
                        refreshAllState()
                    },
                    onTestOnlineAi = {
                        onlineAiTestResult = "Testing live internet / AI..."
                        val consented = if (!posture.cloudOptInEnabled) {
                            posture.copy(cloudOptInEnabled = true).also {
                                posture = it
                                VajraSecurityEngine.savePosture(context, it)
                            }
                        } else posture
                        scope.launch {
                            val res = VajraOnlineAiEngine.executeOnlineQuery(
                                context = context,
                                rawQuery = if (uiLang == VajraLanguage.BENGALI) "আজ ভারতের সময় বা এক লাইনের সাধারণ তথ্য দাও।" else "Say hello and confirm you can access live online knowledge in one short line.",
                                history = emptyList(),
                                posture = consented,
                                language = uiLang
                            )
                            onlineAiTestResult = if (res.ok) {
                                "✅ ${res.providerLabel}: ${res.answer.take(220)}"
                            } else {
                                "❌ ${res.providerLabel}: ${res.errorMessage}"
                            }
                            refreshAllState()
                        }
                    },
                    onOpenWebUrl = { targetUrl ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }.onFailure {
                            Toast.makeText(context, "Unable to open URL: $targetUrl", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onUrlChange = { cloudUrlInput = it },
                    onEmailChange = { cloudEmailInput = it },
                    onPasswordChange = { cloudPasswordInput = it },
                    onSaveUrl = {
                        BharatCloudClient.setServerUrl(context, cloudUrlInput)
                        scope.launch {
                            val health = BharatCloudClient.checkHealth(context)
                            cloudStatusMsg = health.message
                        }
                    },
                    onAuth = { register ->
                        BharatCloudClient.setServerUrl(context, cloudUrlInput)
                        scope.launch {
                            val res = VajraCloudClient.loginOrRegister(context, cloudEmailInput, cloudPasswordInput, register, "BharatOS User")
                            cloudStatusMsg = if (res.ok) "Authenticated as $cloudEmailInput" else "Auth failed: ${res.errorNote}"
                            if (res.ok) {
                                VajraCloudClient.registerDevice(context, syncState.deviceId, hardwareProfile.deviceModel, hardwareProfile.totalRamMb, hardwareProfile.tier.id)
                            }
                            refreshAllState()
                        }
                    },
                    onSignOut = {
                        VajraCloudClient.clearSession(context)
                        cloudStatusMsg = "Signed out (Local AI unaffected)"
                        refreshAllState()
                    },
                    onUpdatePosture = { next ->
                        posture = next
                        VajraSecurityEngine.savePosture(context, next)
                        VajraSecurityEngine.appendAudit(context, "VajraCloud", "Updated cloud consent=${next.cloudOptInEnabled}, minimization=${next.cloudDataMinimization}", leftDevice = false)
                        refreshAllState()
                    },
                    onSyncSettingsChange = { nextSync ->
                        syncState = nextSync
                        VajraSyncEngine.saveState(context, nextSync)
                    }
                )

                VajraScreen.BACKUP -> VajraBackupRestoreTab(
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    memoriesCount = memories.size,
                    dbChatCount = storedDbChatCount,
                    schedule = backupSched,
                    localFiles = localBackupFiles,
                    cloudBackups = cloudBackupList,
                    onCreateEncryptedBackup = { passphrase, uploadCloud ->
                        val env = VajraBackupEngine.createEncryptedSnapshot(
                            memories = memories,
                            settingsJson = VajraSecurityEngine.serializePostureJson(posture),
                            passphrase = passphrase,
                            deviceId = syncState.deviceId
                        )
                        VajraBackupEngine.saveLocalBackupFile(context, env)
                        VajraSecurityEngine.appendAudit(context, "VajraBackup", "Created client-side AES-256-GCM snapshot ${env.backupId}", leftDevice = false)
                        if (uploadCloud) {
                            scope.launch {
                                val up = VajraCloudClient.uploadEncryptedBackup(context, env)
                                cloudStatusMsg = if (up.ok) "Encrypted backup uploaded (${env.backupId})" else "Cloud upload skipped: ${up.errorNote}"
                                VajraCloudClient.listCloudBackups(context).onSuccess { cloudBackupList = it }
                                refreshAllState()
                            }
                        } else {
                            refreshAllState()
                        }
                    },
                    onRestoreLocalFile = { file, passphrase ->
                        val env = VajraBackupEngine.parseEnvelopeJson(file.readText(Charsets.UTF_8))
                        if (env != null) {
                            val restored = VajraBackupEngine.restoreFromEncryptedSnapshot(env, passphrase)
                            restored.onSuccess { (memList, _) ->
                                val merge = VajraSyncEngine.mergeWithLocalSourceOfTruth(memories, memList)
                                memories = merge.mergedLocal
                                VajraMemoryStore.saveMemories(context, memories)
                                Toast.makeText(context, "Restored ${merge.acceptedNewerRemoteCount} newer/missing memories (kept ${merge.skippedOlderRemoteCount} newer local edits).", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                Toast.makeText(context, "Restore failed: ${err.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                        refreshAllState()
                    },
                    onDeleteLocalFile = { f ->
                        VajraBackupEngine.deleteLocalBackupFile(f)
                        refreshAllState()
                    },
                    onRefreshCloudBackups = {
                        scope.launch {
                            VajraCloudClient.listCloudBackups(context).onSuccess { cloudBackupList = it }
                        }
                    },
                    onToggleAutoBackup = { enabled ->
                        val next = backupSched.copy(enabled = enabled)
                        VajraBackupEngine.saveSchedule(context, next)
                        posture = posture.copy(backupEnabled = enabled)
                        VajraSecurityEngine.savePosture(context, posture)
                        refreshAllState()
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
                    dbIntegrityOk = dbIntegrityOk,
                    dbChatRows = storedDbChatCount,
                    memoriesCount = memories.size,
                    activeModelId = activeModelId,
                    backupSched = backupSched,
                    syncState = syncState,
                    cloudUrl = cloudUrlInput,
                    bridgePosture = bridgePosture,
                    onExportAllData = {
                        val json = VajraMemoryStore.serializeToJson(memories)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_TEXT, json)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Export VAJRA Personal Data")) }
                    },
                    onUpdatePosture = { next ->
                        posture = next
                        VajraSecurityEngine.savePosture(context, next)
                        VajraSecurityEngine.appendAudit(context, "VajraPrivacy", "Updated local privacy switches", leftDevice = next.cloudOptInEnabled)
                        refreshAllState()
                    },
                    onWipeAllData = {
                        VajraMemoryStore.clearAll(context)
                        VajraSecurityEngine.wipeAuditAndPrivacy(context)
                        dbHelper.wipeAllTables()
                        memories = emptyList()
                        posture = VajraPrivacyPosture()
                        auditLog = emptyList()
                        refreshAllState()
                        Toast.makeText(context, "All VAJRA SQLite tables, memories & audit logs wiped locally.", Toast.LENGTH_SHORT).show()
                    }
                )

                VajraScreen.SYSTEM -> VajraSystemIntegrationTab(
                    lang = uiLang,
                    darkTheme = darkTheme,
                    cardBg = cardBg,
                    cardBorder = cardBorder,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    posture = posture,
                    budget = runtimeBudget,
                    bridge = bridgePosture,
                    diag = diagSnapshot,
                    routineHistory = routineHistory,
                    onChangeLang = { uiLang = it },
                    onToggleTheme = { darkTheme = it },
                    onToggleEncrypt = { enc ->
                        posture = posture.copy(encryptPersonalMemory = enc)
                        VajraSecurityEngine.savePosture(context, posture)
                    },
                    onRefreshBridge = { refreshAllState() },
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge("Battery ${hardwareProfile.batteryPct}%", VajraEmerald)
                    StatusBadge("Thermal: ${if (lang == VajraLanguage.BENGALI) hardwareProfile.thermalLabelBn else hardwareProfile.thermalLabelEn}", VajraGold)
                    Box(modifier = Modifier.clickable { onNavigate(VajraScreen.AUTOMATION) }) {
                        StatusBadge("$routinesCount Auto", Color(0xFFA855F7))
                    }
                    Box(modifier = Modifier.clickable { onNavigate(VajraScreen.CLOUD) }) {
                        StatusBadge(
                            if (posture.cloudOptInEnabled) "🌐 Online AI ON ⚙" else "🔒 Offline (Tap for Online AI)",
                            if (posture.cloudOptInEnabled) Color(0xFFF59E0B) else VajraCyan
                        )
                    }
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
                ActionGridCard(Icons.Rounded.CloudSync, if (lang == VajraLanguage.BENGALI) "অনলাইন AI" else "Online AI", VajraEmerald, cardBg, cardBorder, textPrimary, Modifier.weight(1f)) {
                    onNavigate(VajraScreen.CLOUD)
                }
                ActionGridCard(Icons.Rounded.DocumentScanner, if (lang == VajraLanguage.BENGALI) "ছবি স্ক্যান" else "AI Vision", Color(0xFFA855F7), cardBg, cardBorder, textPrimary, Modifier.weight(1f)) {
                    onPickVision()
                }
                ActionGridCard(Icons.Rounded.Psychology, "${memoriesCount} Mem", VajraGold, cardBg, cardBorder, textPrimary, Modifier.weight(1f)) {
                    onNavigate(VajraScreen.MEMORY)
                }
            }
        }

        item {
            Text(
                text = if (lang == VajraLanguage.BENGALI) "এক-ট্যাপ কমান্ড (লোকাল ও ইন্টারনেট)" else "One-Tap Local & Live Internet Prompts",
                color = VajraGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "আজ কলকাতার আবহাওয়া",
                        "Battery",
                        "RAM",
                        "ISRO Chandrayaan 3",
                        "Display Hz",
                        "Alarm at 7:00",
                        "Open Camera",
                        "25 USD",
                        "144 * 12",
                        "Torch"
                    )
                ) { chip ->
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
    onlineModeOn: Boolean,
    providerSummary: String,
    isOnlineGenerating: Boolean,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onVoiceClick: () -> Unit,
    onVisionClick: () -> Unit,
    onToggleOnlineMode: (Boolean) -> Unit,
    onOpenOnlineSettings: () -> Unit,
    onOpenSourceUrl: (String) -> Unit,
    onConfirmAction: () -> Unit,
    onCancelAction: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (onlineModeOn) Color(0xFF0C2338) else cardBg)
                .border(1.dp, if (onlineModeOn) VajraCyan.copy(alpha = 0.6f) else cardBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (onlineModeOn) {
                        if (lang == VajraLanguage.BENGALI) "🌐 অনলাইন AI চালু • $providerSummary" else "🌐 Online AI Active • $providerSummary"
                    } else {
                        if (lang == VajraLanguage.BENGALI) "🔒 অফলাইন লোকাল মোড (টগল করে অনলাইন করুন)" else "🔒 Offline Local Mode (Switch ON for Internet AI)"
                    },
                    color = if (onlineModeOn) VajraCyan else textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(VajraGold.copy(alpha = 0.18f))
                        .border(1.dp, VajraGold.copy(alpha = 0.55f), CircleShape)
                        .clickable { onOpenOnlineSettings() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (lang == VajraLanguage.BENGALI) "🔑 API কী" else "🔑 API Keys",
                        color = VajraGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Switch(
                    checked = onlineModeOn,
                    onCheckedChange = onToggleOnlineMode
                )
            }
        }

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
                        if (!msg.fromUser && !msg.routeBadge.isNullOrBlank()) {
                            Text(
                                text = "${msg.routeBadge}${if (msg.leftDevice) " • Live Internet" else " • On-Device"}",
                                color = if (msg.leftDevice) Color(0xFFF59E0B) else VajraCyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = shownText,
                            color = if (msg.fromUser) Color.Black else textPrimary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        if (msg.sourceLinks.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (lang == VajraLanguage.BENGALI) "🌐 ইন্টারনেট সূত্র (ট্যাপ করে দেখুন):" else "🌐 Live Web Sources (Tap to open):",
                                    color = VajraCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                msg.sourceLinks.forEach { src ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(VajraCyan.copy(alpha = 0.14f))
                                            .border(1.dp, VajraCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .clickable { onOpenSourceUrl(src.url) }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "🔗 ${src.title}",
                                            color = VajraCyan,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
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

        if (isOnlineGenerating) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0F2136))
                    .border(1.dp, VajraCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = VajraCyan
                )
                Text(
                    text = if (lang == VajraLanguage.BENGALI) "🌐 ইন্টারনেট / AI ($providerSummary) থেকে উত্তর আনা হচ্ছে..." else "🌐 Thinking & searching live internet ($providerSummary)...",
                    color = VajraCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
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
                            VajraLanguage.BENGALI -> if (onlineModeOn) "অনলাইনে যেকোনো কিছু জিজ্ঞাসা করুন..." else "বজ্র AI-কে জিজ্ঞাসা করুন..."
                            VajraLanguage.HINDI -> if (onlineModeOn) "ऑनलाइन कुछ भी पूछें..." else "वज्र AI से पूछें..."
                            VajraLanguage.ENGLISH -> if (onlineModeOn) "Ask online (Gemini / ChatGPT / Web)..." else "Ask VAJRA AI locally..."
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
private fun VajraSystemIntegrationTab(
    lang: VajraLanguage,
    darkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    posture: VajraPrivacyPosture,
    budget: com.bharatos.launcher.vajra.core.VajraRuntimeBudget,
    bridge: com.bharatos.launcher.vajra.bridge.VajraSystemBridgePosture,
    diag: com.bharatos.launcher.vajra.diagnostics.VajraDiagnosticsSnapshot,
    routineHistory: List<RoutineExecutionRecord>,
    onChangeLang: (VajraLanguage) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleEncrypt: (Boolean) -> Unit,
    onRefreshBridge: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenDndAccess: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SettingsCard("Appearance, Localization & RAM Tier Profile", cardBg, cardBorder, textPrimary) {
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
                Spacer(Modifier.height(6.dp))
                Text("Adaptive Tier: ${budget.tier.titleEn}", color = VajraGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Proposed allocation (${diag.tierStatus.labelEn}) • Threads ${budget.activeThreads} • Ctx ${budget.maxContextTokens}", color = textSecondary, fontSize = 10.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Encrypt Local SQLite Records", color = textPrimary, fontSize = 12.sp)
                    Switch(checked = posture.encryptPersonalMemory, onCheckedChange = onToggleEncrypt)
                }
            }
        }
        item {
            SettingsCard("VajraDiagnostics Performance & Error Telemetry", cardBg, cardBorder, textPrimary) {
                Text(
                    "1st-Token Latency: ${diag.lastFirstTokenLatencyMs}ms • Speed: ${"%.0f".format(diag.lastDecodeTokensPerSec)} tok/s • Peak RAM Delta: ${diag.peakRamMb}MB",
                    color = VajraEmerald, fontSize = 11.sp, fontFamily = FontFamily.Monospace
                )
                Text(
                    "Sync Reliability: ${diag.syncReliabilityPct}% (${diag.syncSuccessCount}/${diag.syncSuccessCount + diag.syncFailureCount}) • Backup Duration: ${diag.lastBackupDurationMs}ms • Crash Count: ${diag.crashCount}",
                    color = textSecondary, fontSize = 10.sp
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${bridge.manufacturer} SDK ${bridge.sdkInt} • ${if (bridge.isPrivilegedRom) "Privileged AOSP" else "Standard App Layer"}", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = onRefreshBridge) { Text("Re-check", color = VajraCyan, fontSize = 11.sp) }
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
        if (routineHistory.isNotEmpty()) {
            item { Text("Automation Execution History", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            items(routineHistory.take(8)) { h ->
                SettingsCard("${h.routineName} • ${h.status.name}", cardBg, cardBorder, textPrimary) {
                    Text(h.summary, color = textSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun VajraCloudSettingsTab(
    lang: VajraLanguage,
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    posture: VajraPrivacyPosture,
    onlineSettings: OnlineAiSettings,
    geminiKeyInput: String,
    openAiKeyInput: String,
    onlineTestStatus: String,
    cloudUrl: String,
    email: String,
    password: String,
    hasSessionToken: Boolean,
    statusMsg: String,
    syncState: com.bharatos.launcher.vajra.sync.VajraSyncState,
    onSelectProviderMode: (OnlineAiProviderMode) -> Unit,
    onGeminiKeyInputChange: (String) -> Unit,
    onSaveGeminiConfig: (keyToSave: String?, model: String, grounding: Boolean, clearKey: Boolean) -> Unit,
    onOpenAiKeyInputChange: (String) -> Unit,
    onSaveOpenAiConfig: (keyToSave: String?, baseUrl: String, model: String, clearKey: Boolean) -> Unit,
    onTestOnlineAi: () -> Unit,
    onOpenWebUrl: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSaveUrl: () -> Unit,
    onAuth: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onUpdatePosture: (VajraPrivacyPosture) -> Unit,
    onSyncSettingsChange: (com.bharatos.launcher.vajra.sync.VajraSyncState) -> Unit
) {
    var gemModelDraft by remember(onlineSettings.geminiModel) { mutableStateOf(onlineSettings.geminiModel) }
    var gemGroundingDraft by remember(onlineSettings.geminiSearchGrounding) { mutableStateOf(onlineSettings.geminiSearchGrounding) }
    var oaiBaseDraft by remember(onlineSettings.openAiBaseUrl) { mutableStateOf(onlineSettings.openAiBaseUrl) }
    var oaiModelDraft by remember(onlineSettings.openAiModel) { mutableStateOf(onlineSettings.openAiModel) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SettingsCard(
                if (lang == VajraLanguage.BENGALI) "🌐 অনলাইন AI ও ইন্টারনেট ইঞ্জিন" else "🌐 Online AI & Live Internet Engine",
                cardBg, cardBorder, textPrimary
            ) {
                PrivacyToggleRow(
                    if (lang == VajraLanguage.BENGALI) "অনলাইন AI চালু করুন (Gemini / ChatGPT / ওয়েব)" else "Enable Online AI (Gemini / ChatGPT / Live Web)",
                    posture.cloudOptInEnabled,
                    textPrimary
                ) {
                    onUpdatePosture(posture.copy(cloudOptInEnabled = it))
                }
                Text(
                    if (lang == VajraLanguage.BENGALI)
                        "• Live Web মোড কোনো API কী ছাড়াই উইকিপিডিয়া, DuckDuckGo ও লাইভ আবহাওয়া জানাতে পারে। সম্পূর্ণ কথোপকথনের জন্য নিচে Gemini বা ChatGPT কী দিন।"
                    else
                        "• Live Web works with zero API keys (Wikipedia, DuckDuckGo, Open-Meteo Weather). Add Gemini or ChatGPT below for full LLM reasoning.",
                    color = VajraCyan,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
                Spacer(Modifier.height(4.dp))
                Text("Active Provider Priority:", color = VajraGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OnlineAiProviderMode.entries.forEach { mode ->
                    val sel = onlineSettings.providerMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) VajraCyan.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.16f))
                            .border(1.dp, if (sel) VajraCyan else cardBorder.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable { onSelectProviderMode(mode) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(mode.titleFor(lang), color = textPrimary, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                        if (sel) StatusBadge("Active", VajraEmerald)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onTestOnlineAi,
                    colors = ButtonDefaults.buttonColors(containerColor = VajraEmerald),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (lang == VajraLanguage.BENGALI) "🚀 লাইভ ইন্টারনেট ও AI পরীক্ষা করুন" else "🚀 Test Online AI / Internet Connection",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
                if (onlineTestStatus.isNotBlank()) {
                    Text(onlineTestStatus, color = VajraGold, fontSize = 10.sp, lineHeight = 14.sp)
                }
            }
        }

        item {
            SettingsCard("✨ Google Gemini API (KeyStore AES-256 Encrypted)", cardBg, cardBorder, textPrimary) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (onlineSettings.hasGeminiKey) "Saved: ${onlineSettings.geminiKeyMasked}" else "No Gemini Key Saved",
                        color = if (onlineSettings.hasGeminiKey) VajraEmerald else VajraGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Get Free Key ↗",
                        color = VajraCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onOpenWebUrl("https://aistudio.google.com/apikey") }
                    )
                }
                OutlinedTextField(
                    value = geminiKeyInput,
                    onValueChange = onGeminiKeyInputChange,
                    placeholder = { Text("Paste Gemini API Key (AIza...)", fontSize = 11.sp) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("gemini-2.5-flash", "gemini-2.5-pro").forEach { m ->
                        val sel = gemModelDraft == m
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (sel) VajraCyan else Color.Black.copy(alpha = 0.2f))
                                .clickable { gemModelDraft = m }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(m, color = if (sel) Color.Black else textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(
                    value = gemModelDraft,
                    onValueChange = { gemModelDraft = it },
                    placeholder = { Text("Model ID (gemini-2.5-flash)", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                PrivacyToggleRow("Live Google Search Grounding (Real-time Web)", gemGroundingDraft, textPrimary) {
                    gemGroundingDraft = it
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { onSaveGeminiConfig(geminiKeyInput.takeIf { it.isNotBlank() }, gemModelDraft, gemGroundingDraft, false) },
                        colors = ButtonDefaults.buttonColors(containerColor = VajraCyan),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Gemini", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    if (onlineSettings.hasGeminiKey) {
                        Button(
                            onClick = { onSaveGeminiConfig(null, gemModelDraft, gemGroundingDraft, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = VajraCrimson),
                            modifier = Modifier.weight(0.7f)
                        ) {
                            Text("Clear Key", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item {
            SettingsCard("💬 ChatGPT / OpenAI API (KeyStore AES-256 Encrypted)", cardBg, cardBorder, textPrimary) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (onlineSettings.hasOpenAiKey) "Saved: ${onlineSettings.openAiKeyMasked}" else "No ChatGPT Key Saved",
                        color = if (onlineSettings.hasOpenAiKey) VajraEmerald else VajraGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "OpenAI Keys ↗",
                        color = VajraCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onOpenWebUrl("https://platform.openai.com/api-keys") }
                    )
                }
                OutlinedTextField(
                    value = openAiKeyInput,
                    onValueChange = onOpenAiKeyInputChange,
                    placeholder = { Text("Paste OpenAI / ChatGPT API Key (sk-...)", fontSize = 11.sp) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("gpt-4o-mini", "gpt-4o").forEach { m ->
                        val sel = oaiModelDraft == m
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (sel) VajraGold else Color.Black.copy(alpha = 0.2f))
                                .clickable { oaiModelDraft = m }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(m, color = if (sel) Color.Black else textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(
                    value = oaiModelDraft,
                    onValueChange = { oaiModelDraft = it },
                    placeholder = { Text("Model (gpt-4o-mini)", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = oaiBaseDraft,
                    onValueChange = { oaiBaseDraft = it },
                    placeholder = { Text("Base URL (https://api.openai.com/v1)", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { onSaveOpenAiConfig(openAiKeyInput.takeIf { it.isNotBlank() }, oaiBaseDraft, oaiModelDraft, false) },
                        colors = ButtonDefaults.buttonColors(containerColor = VajraGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save ChatGPT", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    if (onlineSettings.hasOpenAiKey) {
                        Button(
                            onClick = { onSaveOpenAiConfig(null, oaiBaseDraft, oaiModelDraft, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = VajraCrimson),
                            modifier = Modifier.weight(0.7f)
                        ) {
                            Text("Clear Key", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item {
            SettingsCard("BharatOS Private Cloud Server & Auth", cardBg, cardBorder, textPrimary) {
                Text("Status: $statusMsg", color = if (hasSessionToken) VajraEmerald else VajraCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = cloudUrl,
                    onValueChange = onUrlChange,
                    placeholder = { Text("https://cloud.bharatos.local:8090", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = onSaveUrl, colors = ButtonDefaults.buttonColors(containerColor = VajraCyan), modifier = Modifier.fillMaxWidth()) {
                    Text("Save & Ping /health", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    placeholder = { Text("Account Email", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    placeholder = { Text("Password (min 8 chars)", fontSize = 11.sp) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { onAuth(false) }, colors = ButtonDefaults.buttonColors(containerColor = VajraEmerald), modifier = Modifier.weight(1f)) {
                        Text("Login", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Button(onClick = { onAuth(true) }, colors = ButtonDefaults.buttonColors(containerColor = VajraGold), modifier = Modifier.weight(1f)) {
                        Text("Register", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    if (hasSessionToken) {
                        Button(onClick = onSignOut, colors = ButtonDefaults.buttonColors(containerColor = VajraCrimson), modifier = Modifier.weight(1f)) {
                            Text("Logout", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        item {
            SettingsCard("Online Minimization & Zero-Retention Policy", cardBg, cardBorder, textPrimary) {
                Text(
                    "Note: Online AI (Gemini/ChatGPT/Live Web/Cloud) sends minimized query text only when enabled above. Backup remains Zero-Knowledge encrypted.",
                    color = VajraGold, fontSize = 10.sp
                )
                PrivacyToggleRow("Strip Emails & Phone Numbers (Data Minimization)", posture.cloudDataMinimization, textPrimary) {
                    onUpdatePosture(posture.copy(cloudDataMinimization = it))
                }
                PrivacyToggleRow("Request Zero Server Prompt Retention", posture.cloudZeroRetentionRequested, textPrimary) {
                    onUpdatePosture(posture.copy(cloudZeroRetentionRequested = it))
                }
            }
        }
        item {
            SettingsCard("Incremental Sync Policy (Device Source-of-Truth)", cardBg, cardBorder, textPrimary) {
                Text("Device ID: ${syncState.deviceId} • Last Synced v${syncState.lastSyncedVersion}", color = textSecondary, fontSize = 11.sp)
                PrivacyToggleRow("Automatic Incremental Sync", syncState.autoSyncEnabled, textPrimary) {
                    onSyncSettingsChange(syncState.copy(autoSyncEnabled = it))
                }
                PrivacyToggleRow("Restrict Sync to Unmetered Wi-Fi Only", syncState.wifiOnlySync, textPrimary) {
                    onSyncSettingsChange(syncState.copy(wifiOnlySync = it))
                }
            }
        }
    }
}

@Composable
private fun VajraBackupRestoreTab(
    cardBg: Color,
    cardBorder: Color,
    textPrimary: Color,
    textSecondary: Color,
    memoriesCount: Int,
    dbChatCount: Int,
    schedule: com.bharatos.launcher.vajra.backup.VajraBackupSchedule,
    localFiles: List<File>,
    cloudBackups: List<CloudBackupSummary>,
    onCreateEncryptedBackup: (String, Boolean) -> Unit,
    onRestoreLocalFile: (File, String) -> Unit,
    onDeleteLocalFile: (File) -> Unit,
    onRefreshCloudBackups: () -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var alsoUploadCloud by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SettingsCard("Client-Side Zero-Knowledge Encrypted Backup", cardBg, cardBorder, textPrimary) {
                Text(
                    "Encrypts $memoriesCount personal memories + settings locally using PBKDF2-HMAC-SHA256 & AES-256-GCM. Server NEVER sees your recovery key or plaintext ($dbChatCount encrypted DB chats on device).",
                    color = textSecondary, fontSize = 11.sp
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    placeholder = { Text("Recovery Passphrase (min 6 chars)", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = textPrimary, unfocusedTextColor = textPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                PrivacyToggleRow("Also Upload Ciphertext to BharatOS Cloud", alsoUploadCloud, textPrimary) { alsoUploadCloud = it }
                PrivacyToggleRow("Scheduled Daily Local Backup", schedule.enabled, textPrimary, onToggleAutoBackup)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { if (passphrase.length >= 6) onCreateEncryptedBackup(passphrase, alsoUploadCloud) },
                        enabled = passphrase.length >= 6,
                        colors = ButtonDefaults.buttonColors(containerColor = VajraEmerald),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Create AES-256 Snapshot", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Button(onClick = onRefreshCloudBackups, colors = ButtonDefaults.buttonColors(containerColor = cardBg), modifier = Modifier.weight(1f)) {
                        Text("List Cloud", color = textPrimary, fontSize = 11.sp)
                    }
                }
            }
        }
        if (localFiles.isNotEmpty()) {
            item { Text("Local Encrypted Snapshots (${localFiles.size})", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            items(localFiles) { f ->
                SettingsCard(f.name, cardBg, cardBorder, textPrimary) {
                    Text("${f.length()} bytes • Client-side encrypted .vajra.enc", color = textSecondary, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { if (passphrase.length >= 6) onRestoreLocalFile(f, passphrase) },
                            enabled = passphrase.length >= 6,
                            colors = ButtonDefaults.buttonColors(containerColor = VajraCyan),
                            modifier = Modifier.weight(1f)
                        ) { Text("Restore (Needs Passphrase)", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        IconButton(onClick = { onDeleteLocalFile(f) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete backup", tint = VajraCrimson)
                        }
                    }
                }
            }
        }
        if (cloudBackups.isNotEmpty()) {
            item { Text("Private Server Encrypted Backups (${cloudBackups.size})", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            items(cloudBackups) { cb ->
                SettingsCard(cb.backupId, cardBg, cardBorder, textPrimary) {
                    Text("Cipher chars: ${cb.sizeChars} • SHA256: ${cb.sha256.take(16)}...", color = VajraCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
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
        item { Text("Multi-Role Open-Weight Registry", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        items(VajraModelRegistry.catalog) { m ->
            val installed = m.origin == ModelWeightOrigin.BUNDLED_DETERMINISTIC_NLU
            SettingsCard("${m.displayName} • ${m.role.titleEn}", cardBg, cardBorder, textPrimary) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${m.runtime.label} • ${m.licenseId}", color = VajraCyan, fontSize = 10.sp)
                    StatusBadge(if (installed) "Built-in Ready" else m.minTier.badgeName, if (installed) VajraEmerald else VajraGold)
                }
                Text("${m.paramLabel} • Est RAM ${m.approxRamRequiredMb}MB • ${if (lang == VajraLanguage.BENGALI) m.notesBn else m.notesEn}", color = textSecondary, fontSize = 10.sp)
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
    dbIntegrityOk: Boolean,
    dbChatRows: Int,
    memoriesCount: Int,
    activeModelId: String,
    backupSched: com.bharatos.launcher.vajra.backup.VajraBackupSchedule,
    syncState: com.bharatos.launcher.vajra.sync.VajraSyncState,
    cloudUrl: String,
    bridgePosture: com.bharatos.launcher.vajra.bridge.VajraSystemBridgePosture,
    onExportAllData: () -> Unit,
    onUpdatePosture: (VajraPrivacyPosture) -> Unit,
    onWipeAllData: () -> Unit
) {
    val micGranted = bridgePosture.permissions.firstOrNull { it.permissionName.contains("RECORD_AUDIO") }?.granted == true
    val camGranted = bridgePosture.permissions.firstOrNull { it.permissionName.contains("CAMERA") }?.granted == true
    val networkEvents = audit.count { it.leftDevice }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        item {
            SettingsCard("Local Data Storage, DB Integrity & Models", cardBg, cardBorder, textPrimary) {
                Text("SQLite Integrity: ${if (dbIntegrityOk) "VERIFIED OK" else "Needs Check"} • Encrypted Chat Rows: $dbChatRows", color = if (dbIntegrityOk) VajraEmerald else VajraCrimson, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Encrypted Personal Memories: $memoriesCount • Active Model: $activeModelId", color = textSecondary, fontSize = 11.sp)
                Text("KeyStore Hardware Vault: ${if (keystoreReady) "Active (TEE/StrongBox)" else "Local Key"}", color = VajraCyan, fontSize = 11.sp)
            }
        }
        item {
            SettingsCard("Cloud, Sync & Backup Telemetry", cardBg, cardBorder, textPrimary) {
                Text("Cloud Server: ${cloudUrl.ifBlank { "Disconnected (Offline Local-First)" }}", color = VajraCyan, fontSize = 11.sp)
                Text("Last Sync: ${if (syncState.lastSyncAtMs > 0) "v${syncState.lastSyncedVersion}" else "Never synced"} • Last Backup: ${if (backupSched.lastBackupMs > 0) backupSched.lastBackupSha256.take(12) + "..." else "None yet"}", color = textSecondary, fontSize = 11.sp)
                Text("Outbound Network Events Logged: $networkEvents / ${audit.size} total actions", color = textPrimary, fontSize = 11.sp)
            }
        }
        item {
            SettingsCard(if (lang == VajraLanguage.BENGALI) "জিরো-লিকেজ প্রাইভেসি কন্ট্রোল" else "VAJRA Privacy & Consent Controls", cardBg, cardBorder, textPrimary) {
                Text("Android Mic Permission: ${if (micGranted) "Granted" else "Denied"} • Camera Permission: ${if (camGranted) "Granted" else "Denied"}", color = textSecondary, fontSize = 10.sp)
                PrivacyToggleRow("Allow Microphone Input (Visible Kill-Switch)", posture.micPrivacyAllowed, textPrimary) {
                    onUpdatePosture(posture.copy(micPrivacyAllowed = it))
                }
                PrivacyToggleRow("Allow Camera & Vision Inspection", posture.cameraPrivacyAllowed, textPrimary) {
                    onUpdatePosture(posture.copy(cameraPrivacyAllowed = it))
                }
                PrivacyToggleRow("Optional Cloud AI Consent (Default OFF)", posture.cloudOptInEnabled, textPrimary) {
                    onUpdatePosture(posture.copy(cloudOptInEnabled = it))
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = onExportAllData, colors = ButtonDefaults.buttonColors(containerColor = VajraCyan), modifier = Modifier.weight(1f)) {
                        Text("Export Personal Data", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Button(onClick = onWipeAllData, colors = ButtonDefaults.buttonColors(containerColor = VajraCrimson), modifier = Modifier.weight(1f)) {
                        Text("Wipe DB & Data", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
        item { Text("Transparency Audit Trail (${audit.size} events)", color = VajraGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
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
