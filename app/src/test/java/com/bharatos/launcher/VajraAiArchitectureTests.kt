package com.bharatos.launcher

import android.content.ComponentCallbacks2
import com.bharatos.launcher.vajra.automation.RoutineExecutionStatus
import com.bharatos.launcher.vajra.automation.RoutineStepType
import com.bharatos.launcher.vajra.automation.RoutineTriggerKind
import com.bharatos.launcher.vajra.automation.VajraAutomationEngine
import com.bharatos.launcher.vajra.backup.VajraBackupEngine
import com.bharatos.launcher.vajra.core.VajraContextCompressor
import com.bharatos.launcher.vajra.core.VajraHardwareInspector
import com.bharatos.launcher.vajra.core.VajraHardwareProfile
import com.bharatos.launcher.vajra.core.VajraRamTier
import com.bharatos.launcher.vajra.core.VajraThermalAction
import com.bharatos.launcher.vajra.core.VajraThermalAndBatteryPolicy
import com.bharatos.launcher.vajra.core.VajraTurnText
import com.bharatos.launcher.vajra.database.VajraDatabaseCrypto
import com.bharatos.launcher.vajra.database.VajraDatabaseSchema
import com.bharatos.launcher.vajra.diagnostics.TierCertificationState
import com.bharatos.launcher.vajra.diagnostics.VajraDiagnosticsEngine
import com.bharatos.launcher.vajra.llm.ModelRuntimeBackend
import com.bharatos.launcher.vajra.llm.QuantizationType
import com.bharatos.launcher.vajra.llm.VajraLlmEngine
import com.bharatos.launcher.vajra.llm.VajraModelRegistry
import com.bharatos.launcher.vajra.llm.VajraModelRole
import com.bharatos.launcher.vajra.memory.MemoryCategory
import com.bharatos.launcher.vajra.memory.VajraMemoryRecord
import com.bharatos.launcher.vajra.memory.VajraMemoryStore
import com.bharatos.launcher.vajra.modelmanager.VajraModelManager
import com.bharatos.launcher.vajra.router.VajraHybridRouter
import com.bharatos.launcher.vajra.router.VajraRouteClass
import com.bharatos.launcher.vajra.security.VajraPrivacyPosture
import com.bharatos.launcher.vajra.security.VajraSecurityEngine
import com.bharatos.launcher.vajra.sync.VajraSyncEngine
import com.bharatos.launcher.vajra.ui.VajraScreen
import com.bharatos.launcher.vajra.vision.VajraVisionEngine
import com.bharatos.launcher.vajra.voice.VajraLanguage
import com.bharatos.launcher.vajra.voice.WakeWordDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exhaustive Unit, Security, Compatibility, Backup/Sync & Hybrid Routing Test Suite
 * Covering ALL 15 VAJRA AI Modules + 5 RAM Tiers + 10 Native UI Screens.
 */
class VajraAiArchitectureTests {

    private fun sampleHardware(ramMb: Int, battery: Int = 82, charging: Boolean = false, thermal: Int = 0, availRamMb: Int = 2400) =
        VajraHardwareProfile(
            deviceModel = "Test-ARM64",
            manufacturer = "OPPO",
            totalRamMb = ramMb,
            availableRamMb = availRamMb,
            freeStorageMb = 42000L,
            abiPrimary = "arm64-v8a",
            isArm64 = true,
            cpuCores = 8,
            batteryPct = battery,
            isCharging = charging,
            thermalSeverity = thermal,
            isBatterySaverOn = false,
            sdkInt = 35
        )

    @Test
    fun fiveTierAdaptiveRamProfilesAndLowMemoryTrimWorkAcross4To16Gb() {
        assertEquals(VajraRamTier.ULTRA_LOW_MEM, VajraRamTier.forRamMb(2048))
        assertEquals(VajraRamTier.NANO_4GB, VajraRamTier.forRamMb(4096))
        assertEquals(VajraRamTier.LITE_6GB, VajraRamTier.forRamMb(6144))
        assertEquals(VajraRamTier.STANDARD_8GB, VajraRamTier.forRamMb(8192))
        assertEquals(VajraRamTier.ADVANCED_12GB, VajraRamTier.forRamMb(12288))
        assertEquals(VajraRamTier.PRO_16GB_PLUS, VajraRamTier.forRamMb(16384))

        assertTrue(VajraRamTier.NANO_4GB.sequentialModelLoading)
        assertEquals(1, VajraRamTier.NANO_4GB.maxConcurrentModules)
        assertEquals(4, VajraRamTier.PRO_16GB_PLUS.maxConcurrentModules)

        val std8g = VajraThermalAndBatteryPolicy.computeBudget(sampleHardware(8192))
        assertEquals(VajraThermalAction.NORMAL, std8g.thermalAction)
        assertTrue(std8g.heavyInferenceAllowed)
        assertEquals(4096, std8g.maxContextTokens)

        val lowBat = VajraThermalAndBatteryPolicy.computeBudget(sampleHardware(12288, battery = 11))
        assertEquals(VajraThermalAction.DEFER_HEAVY_LLM, lowBat.thermalAction)
        assertFalse(lowBat.heavyInferenceAllowed)

        val hot = VajraThermalAndBatteryPolicy.computeBudget(sampleHardware(16384, thermal = 3))
        assertEquals(VajraThermalAction.DEFER_HEAVY_LLM, hot.thermalAction)
        assertEquals(1, hot.activeThreads)

        assertTrue(VajraThermalAndBatteryPolicy.shouldUnloadNeuralModelsOnTrim(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW))
        assertFalse(VajraThermalAndBatteryPolicy.shouldUnloadNeuralModelsOnTrim(ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE))
    }

    @Test
    fun hybridRouterFiveClassificationsOfflineFallbackAndCloudMinimization() {
        val defaultOff = VajraPrivacyPosture(cloudOptInEnabled = false, cloudDataMinimization = true)
        val cloudOn = VajraPrivacyPosture(cloudOptInEnabled = true, cloudDataMinimization = true)

        // A. Local-only
        val rLocal = VajraHybridRouter.classifyAndRoute("hello vajra", defaultOff, isNetworkAvailable = false, isCloudConfigured = false)
        assertEquals(VajraRouteClass.LOCAL_ONLY, rLocal.routeClass)
        assertFalse(rLocal.shouldUseCloud)

        // B. Optional Cloud: asks consent when OFF & online; falls back to LOCAL_ONLY when offline
        val rOffline = VajraHybridRouter.classifyAndRoute("explain in detail quantum computing", cloudOn, isNetworkAvailable = false, isCloudConfigured = true)
        assertEquals(VajraRouteClass.LOCAL_ONLY, rOffline.routeClass)
        assertFalse(rOffline.shouldUseCloud)

        val rAsk = VajraHybridRouter.classifyAndRoute("explain in detail quantum computing", defaultOff, isNetworkAvailable = true, isCloudConfigured = true)
        assertEquals(VajraRouteClass.OPTIONAL_CLOUD, rAsk.routeClass)
        assertTrue(rAsk.askCloudConsentBeforeSending)
        assertFalse(rAsk.shouldUseCloud)

        val rAllow = VajraHybridRouter.classifyAndRoute("explain in detail quantum computing", cloudOn, isNetworkAvailable = true, isCloudConfigured = true)
        assertEquals(VajraRouteClass.OPTIONAL_CLOUD, rAllow.routeClass)
        assertTrue(rAllow.shouldUseCloud)

        // C. Sensitive
        val rSens = VajraHybridRouter.classifyAndRoute("Call Maa now", cloudOn, isNetworkAvailable = true, isCloudConfigured = true)
        assertEquals(VajraRouteClass.SENSITIVE_ACTION, rSens.routeClass)
        assertFalse(rSens.shouldUseCloud)

        // D. System action
        val rSys = VajraHybridRouter.classifyAndRoute("battery status", cloudOn, isNetworkAvailable = true, isCloudConfigured = true)
        assertEquals(VajraRouteClass.SYSTEM_ACTION, rSys.routeClass)

        // E. Unsupported
        val rUnsup = VajraHybridRouter.classifyAndRoute("unlock bootloader and flash rom", cloudOn, isNetworkAvailable = true, isCloudConfigured = true)
        assertEquals(VajraRouteClass.UNSUPPORTED, rUnsup.routeClass)

        // Security minimization strips emails and phone numbers before cloud egress
        val clean = VajraSecurityEngine.minimizePromptForCloud("Send note to test@bharatos.in or +91 9876543210", enabled = true)
        assertFalse(clean.contains("test@bharatos.in"))
        assertFalse(clean.contains("9876543210"))
        assertTrue(clean.contains("[EMAIL_REDACTED]"))
        assertTrue(clean.contains("[NUMBER_REDACTED]"))
    }

    @Test
    fun clientSideZeroKnowledgeBackupAesGcmIntegrityAndTamperRejection() {
        val sampleMemories = listOf(
            VajraMemoryRecord("id1", "Home", "Kolkata WB", MemoryCategory.USER_FACT, useCount = 2, version = 3),
            VajraMemoryRecord("id2", "Theme", "Dark Liquid Glass", MemoryCategory.PREFERENCE, useCount = 5, version = 2)
        )
        val envelope = VajraBackupEngine.createEncryptedSnapshot(sampleMemories, "{\"lang\":\"bn\"}", "StrongRecoveryKey1857!", "dev_arm64_01")
        // Server sees ONLY base64 ciphertext — never plaintext words!
        assertFalse(envelope.cipherB64.contains("Kolkata"))
        assertFalse(envelope.cipherB64.contains("Dark Liquid Glass"))
        assertEquals(2, envelope.recordCount)

        // Correct passphrase restores records identically
        val okRestore = VajraBackupEngine.restoreFromEncryptedSnapshot(envelope, "StrongRecoveryKey1857!")
        assertTrue(okRestore.isSuccess)
        val (restoredList, restoredSettings) = okRestore.getOrThrow()
        assertEquals(2, restoredList.size)
        assertEquals("Kolkata WB", restoredList.first().content)
        assertTrue(restoredSettings.contains("bn"))

        // Wrong passphrase MUST fail GCM authentication
        val wrongPass = VajraBackupEngine.restoreFromEncryptedSnapshot(envelope, "WrongKey123")
        assertTrue(wrongPass.isFailure)

        // Tampered payload SHA-256 mismatch MUST fail integrity verification
        val tampered = envelope.copy(cipherB64 = envelope.cipherB64.replaceRange(0, 4, "AAAA"))
        assertTrue(VajraBackupEngine.restoreFromEncryptedSnapshot(tampered, "StrongRecoveryKey1857!").isFailure)
    }

    @Test
    fun syncConflictResolutionNeverOverwritesNewerLocalDataWithOlderBackup() {
        val local = listOf(
            VajraMemoryRecord("rec_shared", "City", "New Delhi Updated", MemoryCategory.USER_FACT, version = 4, updatedAtMs = 5000L),
            VajraMemoryRecord("rec_local_only", "Note", "Local private draft", MemoryCategory.CONVERSATION_SUMMARY, version = 1, updatedAtMs = 2000L)
        )
        val olderBackup = listOf(
            VajraMemoryRecord("rec_shared", "City", "Older Stale City", MemoryCategory.USER_FACT, version = 2, updatedAtMs = 1000L),
            VajraMemoryRecord("rec_missing_on_phone", "Restored Pref", "Hindi Voice", MemoryCategory.PREFERENCE, version = 2, updatedAtMs = 3000L)
        )
        val outcome = VajraSyncEngine.mergeWithLocalSourceOfTruth(local, olderBackup)
        assertEquals(1, outcome.skippedOlderRemoteCount)
        assertEquals(1, outcome.acceptedNewerRemoteCount)
        val sharedAfter = outcome.mergedLocal.first { it.id == "rec_shared" }
        assertEquals("New Delhi Updated", sharedAfter.content)
        assertEquals(4, sharedAfter.version)
        assertEquals(3, outcome.mergedLocal.size)
    }

    @Test
    fun multiModelManagerLicenseCompatibilityRollbackAndLifecycle() {
        val roles = VajraModelRegistry.catalog.map { it.role }.toSet()
        assertTrue(roles.containsAll(listOf(VajraModelRole.SMALL_LLM, VajraModelRole.ADVANCED_LLM, VajraModelRole.EMBEDDING, VajraModelRole.SPEECH_STT, VajraModelRole.VISION)))
        val runtimes = VajraModelRegistry.catalog.map { it.runtime }.toSet()
        assertTrue(runtimes.containsAll(listOf(ModelRuntimeBackend.LLAMA_CPP, ModelRuntimeBackend.LITERT, ModelRuntimeBackend.ONNX_RUNTIME)))

        // 4GB phone rejects 8B Pro model cleanly while accepting 1.5B Nano slot
        val model8b = VajraModelRegistry.catalog.first { it.id == "llama3.1-8b-q4_k_m" }
        val model1b = VajraModelRegistry.catalog.first { it.id == "qwen2.5-1.5b-q4_k_m" }
        assertFalse(VajraModelManager.evaluateCompatibilityAndLicense(model8b, sampleHardware(4096)).compatible)
        assertTrue(VajraModelManager.evaluateCompatibilityAndLicense(model1b, sampleHardware(4096)).compatible)
        assertTrue(VajraModelRegistry.loadModelSlot("llama3.1-8b-q4_k_m", sampleHardware(4096)).isFailure)
        assertTrue(VajraModelRegistry.loadModelSlot("qwen2.5-1.5b-q4_k_m", sampleHardware(4096)).isSuccess)
        assertEquals("vajra-nlu-deterministic", VajraModelRegistry.unloadToBaseline())

        // Install requires user authorization; versioning + rollback restores previous version cleanly
        assertTrue(VajraModelManager.recordVerifiedModelInstall(null, emptyList(), "qwen", "v1", "abc", 100L, userAuthorized = false).isFailure)
        val v1 = VajraModelManager.recordVerifiedModelInstall(null, emptyList(), "qwen", "v1", "abc", 100L, userAuthorized = true).getOrThrow()
        val v2 = VajraModelManager.recordVerifiedModelInstall(null, v1, "qwen", "v2", "def", 120L, userAuthorized = true).getOrThrow()
        assertEquals("v2", v2.first().versionTag)
        val rolledBack = VajraModelManager.rollbackModelVersion(null, v2, "qwen").getOrThrow()
        assertEquals("v1", rolledBack.first().versionTag)

        // GGUF binary signature validation
        val validHeader = byteArrayOf('G'.code.toByte(), 'G'.code.toByte(), 'U'.code.toByte(), 'F'.code.toByte(), 3, 0, 0, 0)
        assertTrue(VajraModelRegistry.inspectGgufHeaderBytes("model.gguf", 1024L * 1024, validHeader, "/sdcard/m.gguf").isValidGgufMagic)
        assertFalse(VajraModelRegistry.inspectGgufHeaderBytes("bad.gguf", 4L, byteArrayOf(1, 2), "/bad").isValidGgufMagic)
    }

    @Test
    fun memoryCategoriesDatabaseSchemaDiagnosticsTenUiScreensAndVoice() {
        assertEquals(7, MemoryCategory.entries.size)
        val records = listOf(
            VajraMemoryRecord("1", "City", "Kolkata", MemoryCategory.USER_FACT, retentionDays = 30, updatedAtMs = 10_000_000_000L),
            VajraMemoryRecord("2", "Temp Note", "Expired draft", MemoryCategory.CONTEXTUAL_INFO, retentionDays = 1, updatedAtMs = 1000L)
        )
        val pruned = VajraMemoryStore.pruneExpired(records, nowMs = 10_000_100_000L)
        assertEquals(1, pruned.size)
        assertEquals("1", pruned.first().id)

        // SQLite schema definitions & deterministic digest check
        assertTrue(VajraDatabaseSchema.CREATE_CHAT_TABLE.contains("cipher_payload"))
        assertTrue(VajraDatabaseSchema.CREATE_MEMORY_TABLE.contains("retention_days"))
        assertNotEquals(VajraDatabaseCrypto.sha256Hex("hello"), VajraDatabaseCrypto.sha256Hex("hello2"))

        // Context compression keeps pinned facts
        val compressed = VajraContextCompressor.compressTurns(
            listOf(
                VajraTurnText("system", "Pinned core", pinned = true),
                VajraTurnText("user", "Filler ".repeat(35)),
                VajraTurnText("user", "Latest question")
            ),
            tokenLimit = 45
        )
        assertTrue(compressed.any { it.pinned } && compressed.any { it.text == "Latest question" })

        // Diagnostics telemetry & honest unverified-4GB default
        VajraDiagnosticsEngine.resetMetrics()
        VajraDiagnosticsEngine.recordInferenceMetrics(null, 12L, 380f, 92)
        VajraDiagnosticsEngine.recordSyncAttempt(null, true)
        VajraDiagnosticsEngine.recordSyncAttempt(null, false, "Network timeout")
        val snap = VajraDiagnosticsEngine.getSnapshot()
        assertEquals(12L, snap.lastFirstTokenLatencyMs)
        assertEquals(50, snap.syncReliabilityPct)
        assertNotEquals(TierCertificationState.DEVICE_VERIFIED, snap.tierStatus)

        // Automation history + Vision classifier + Wake-word + All 10 UI Screens
        val routine = VajraAutomationEngine.compileNaturalLanguageRoutine("Enable DND at 22:30 and set alarm 06:30")
        assertEquals(RoutineTriggerKind.SCHEDULED, routine.triggerKind)
        assertTrue(routine.hasSensitiveSteps)
        assertTrue(routine.steps.any { it.type == RoutineStepType.ENABLE_DND })
        val hist = VajraAutomationEngine.recordExecution(null, routine, RoutineExecutionStatus.EXECUTED, "OK")
        assertEquals(1, hist.size)

        val (docScene, _) = VajraVisionEngine.classifyLuminanceAndContrast(1080, 2400, 210, 48, 65, 0)
        assertEquals(com.bharatos.launcher.vajra.vision.VisionSceneClass.DOCUMENT_OR_SCREENSHOT, docScene)

        val wakeBn = WakeWordDetector.detectAndStrip("হেই বজ্র ব্যাটারি কত")
        assertTrue(wakeBn.matched && wakeBn.remainingCommand == "ব্যাটারি কত")
        assertTrue(VajraLanguage.entries.map { it.code }.containsAll(listOf("en", "bn", "hi")))

        // Exactly 10 Required Screens per Module 18
        assertEquals(10, VajraScreen.entries.size)
        assertTrue(
            VajraScreen.entries.map { it.titleEn }.containsAll(
                listOf("VAJRA Home", "AI Chat", "Voice Assistant", "Personal Memory", "Automation Center", "Model Manager", "Cloud Settings", "Backup & Restore", "Privacy Dashboard", "System Integration")
            )
        )
        val bm = VajraHardwareInspector.runDeterministicLatencyBenchmark("battery") {
            VajraLlmEngine.planAndRespond("battery", emptyList(), 80, "4/8GB", 120).responseEn
        }
        assertTrue(bm.firstTokenLatencyMs >= 1L)
    }
}
