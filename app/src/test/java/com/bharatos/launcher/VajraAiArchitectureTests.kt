package com.bharatos.launcher

import com.bharatos.launcher.vajra.automation.RoutineStepType
import com.bharatos.launcher.vajra.automation.RoutineTriggerKind
import com.bharatos.launcher.vajra.automation.VajraAutomationEngine
import com.bharatos.launcher.vajra.core.VajraContextCompressor
import com.bharatos.launcher.vajra.core.VajraHardwareInspector
import com.bharatos.launcher.vajra.core.VajraHardwareProfile
import com.bharatos.launcher.vajra.core.VajraRamTier
import com.bharatos.launcher.vajra.core.VajraThermalAction
import com.bharatos.launcher.vajra.core.VajraThermalAndBatteryPolicy
import com.bharatos.launcher.vajra.core.VajraTurnText
import com.bharatos.launcher.vajra.llm.QuantizationType
import com.bharatos.launcher.vajra.llm.VajraLlmEngine
import com.bharatos.launcher.vajra.llm.VajraModelRegistry
import com.bharatos.launcher.vajra.memory.MemoryCategory
import com.bharatos.launcher.vajra.memory.VajraMemoryRecord
import com.bharatos.launcher.vajra.memory.VajraMemoryStore
import com.bharatos.launcher.vajra.security.VajraPrivacyPosture
import com.bharatos.launcher.vajra.security.VajraSecurityEngine
import com.bharatos.launcher.vajra.ui.VajraScreen
import com.bharatos.launcher.vajra.vision.VajraVisionEngine
import com.bharatos.launcher.vajra.vision.VisionSceneClass
import com.bharatos.launcher.vajra.voice.VajraLanguage
import com.bharatos.launcher.vajra.voice.WakeWordDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Modular Unit & Integration Verification Suite for VAJRA AI (BharatOS Vajra Intelligence)
 * Covering all 10 packages: VajraCore, VajraLLM, VajraVoice, VajraMemory, VajraVision,
 * VajraActions (planner routes), VajraAutomation, VajraSecurity, VajraSystemBridge, VajraUI (9 screens).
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
    fun coreHardwareTieringAndThermalBatteryPoliciesWorkDeterministically() {
        assertEquals(VajraRamTier.ULTRA_LOW_MEM, VajraRamTier.forRamMb(2048))
        assertEquals(VajraRamTier.MIN_4GB, VajraRamTier.forRamMb(4096))
        assertEquals(VajraRamTier.RECOMMENDED_6_8GB, VajraRamTier.forRamMb(8192))
        assertEquals(VajraRamTier.ADVANCED_12_16GB, VajraRamTier.forRamMb(16384))

        val normal8g = VajraThermalAndBatteryPolicy.computeBudget(sampleHardware(ramMb = 8192))
        assertEquals(VajraThermalAction.NORMAL, normal8g.thermalAction)
        assertTrue(normal8g.heavyInferenceAllowed)
        assertEquals(4096, normal8g.maxContextTokens)

        // Low battery (<15% unplugged) must pause heavy neural model inference cleanly
        val lowBat = VajraThermalAndBatteryPolicy.computeBudget(sampleHardware(ramMb = 12288, battery = 11, charging = false))
        assertEquals(VajraThermalAction.DEFER_HEAVY_LLM, lowBat.thermalAction)
        assertFalse(lowBat.heavyInferenceAllowed)

        // Severe thermal overload must clamp threads to 1 and defer heavy LLM
        val hot = VajraThermalAndBatteryPolicy.computeBudget(sampleHardware(ramMb = 16384, thermal = 3))
        assertEquals(VajraThermalAction.DEFER_HEAVY_LLM, hot.thermalAction)
        assertEquals(1, hot.activeThreads)
    }

    @Test
    fun contextCompressorPreservesPinnedFactsWithinBudget() {
        val turns = listOf(
            VajraTurnText("system", "Pinned system persona", pinned = true),
            VajraTurnText("user", "Old message ".repeat(40), pinned = false),
            VajraTurnText("assistant", "Old reply ".repeat(40), pinned = false),
            VajraTurnText("user", "Recent query", pinned = false)
        )
        val compressed = VajraContextCompressor.compressTurns(turns, tokenLimit = 60)
        assertTrue(compressed.any { it.pinned && it.text == "Pinned system persona" })
        assertTrue(compressed.any { it.text == "Recent query" })
        assertTrue(compressed.size < turns.size)
    }

    @Test
    fun llmRegistryGgufBinaryValidationAndStructuredToolPlannerAreAccurate() {
        val catalog = VajraModelRegistry.catalog
        assertTrue(catalog.any { it.quantization == QuantizationType.INT4_Q4_K_M })
        assertTrue(catalog.any { it.quantization == QuantizationType.INT8_Q8_0 })

        // Dynamic selection chooses 3B class for 8GB flagship and 8B for 16GB when thermal nominal
        assertEquals("qwen2.5-3b-q8_0", VajraModelRegistry.selectBestForProfile(sampleHardware(8192)).id)
        assertEquals("llama3.1-8b-q4_k_m", VajraModelRegistry.selectBestForProfile(sampleHardware(16384)).id)

        // Valid GGUF header ('G','G','U','F' + LE uint32 version 3)
        val validHeader = byteArrayOf('G'.code.toByte(), 'G'.code.toByte(), 'U'.code.toByte(), 'F'.code.toByte(), 3, 0, 0, 0)
        val validInfo = VajraModelRegistry.inspectGgufHeaderBytes("qwen2.5-3b.gguf", 2048L * 1024 * 1024, validHeader, "/sdcard/qwen.gguf")
        assertTrue(validInfo.isValidGgufMagic)
        assertEquals(3, validInfo.ggufFormatVersion)

        // Invalid fake binary rejected cleanly
        val fakeHeader = byteArrayOf('F'.code.toByte(), 'A'.code.toByte(), 'K'.code.toByte(), 'E'.code.toByte(), 1, 0, 0, 0)
        assertFalse(VajraModelRegistry.inspectGgufHeaderBytes("fake.gguf", 50000L, fakeHeader, "/tmp/fake").isValidGgufMagic)

        // Sensitive actions ALWAYS require confirmation
        val callPlan = VajraLlmEngine.planAndRespond("Call Maa", emptyList(), 80, "4/8GB", 120)
        assertTrue(callPlan.requiresConfirmation)
        assertEquals("dial_call", callPlan.toolName)

        val alarmPlan = VajraLlmEngine.planAndRespond("alarm at 6:30", emptyList(), 80, "4/8GB", 120)
        assertTrue(alarmPlan.requiresConfirmation)
        assertTrue(alarmPlan.jsonPayload.contains("\"hour\":6"))
        assertTrue(alarmPlan.jsonPayload.contains("\"minute\":30"))

        val cameraPlan = VajraLlmEngine.planAndRespond("open camera", emptyList(), 80, "4/8GB", 120)
        assertFalse(cameraPlan.requiresConfirmation)
        assertEquals("open_camera", cameraPlan.toolName)
    }

    @Test
    fun voiceWakeWordAndPrivacyPostureDefaultsEnforceLocalFirst() {
        val m1 = WakeWordDetector.detectAndStrip("Hey Vajra open camera")
        assertTrue(m1.matched)
        assertEquals("open camera", m1.remainingCommand)

        val mBn = WakeWordDetector.detectAndStrip("হেই বজ্র ব্যাটারি কত")
        assertTrue(mBn.matched)
        assertEquals("ব্যাটারি কত", mBn.remainingCommand)

        val mHi = WakeWordDetector.detectAndStrip("हे वज्र कॉल करो")
        assertTrue(mHi.matched)
        assertEquals("कॉल करो", mHi.remainingCommand)

        // Privacy default: Cloud inference strictly OFF by default
        val defaultPosture = VajraPrivacyPosture()
        assertFalse(defaultPosture.cloudOptInEnabled)
        assertFalse(VajraSecurityEngine.canSendRemoteInference(defaultPosture))
        assertTrue(defaultPosture.localFirstMode)
        assertTrue(VajraLanguage.entries.map { it.code }.containsAll(listOf("en", "bn", "hi")))
    }

    @Test
    fun memoryVisionAutomationAndUiScreenCompleteness() {
        val records = listOf(
            VajraMemoryRecord(id = "m1", title = "Home City", content = "Kolkata West Bengal", category = MemoryCategory.USER_FACT, useCount = 2),
            VajraMemoryRecord(id = "m2", title = "Theme Pref", content = "Dark Liquid Glass", category = MemoryCategory.PREFERENCE, useCount = 4)
        )
        val json = VajraMemoryStore.serializeToJson(records)
        val parsed = VajraMemoryStore.parseFromJson(json)
        assertEquals(2, parsed.size)
        val recalled = VajraMemoryStore.searchRelevant(parsed, "kolkata")
        assertEquals("m1", recalled.first().id)

        // Vision scene classifier distinguishes white document/screenshot from dark low-light photo
        val (docScene, _) = VajraVisionEngine.classifyLuminanceAndContrast(1080, 2400, 210, 48, 65, 0)
        assertEquals(VisionSceneClass.DOCUMENT_OR_SCREENSHOT, docScene)
        val (nightScene, _) = VajraVisionEngine.classifyLuminanceAndContrast(4000, 3000, 32, 12, 5, -24)
        assertEquals(VisionSceneClass.DARK_LOW_KEY_SCENE, nightScene)

        // Natural language automation parser compiles triggers + sensitive confirmation flags
        val routine = VajraAutomationEngine.compileNaturalLanguageRoutine("Enable DND at 22:30 and set alarm 06:30")
        assertEquals(RoutineTriggerKind.SCHEDULED, routine.triggerKind)
        assertEquals("22:30", routine.triggerValue)
        assertTrue(routine.hasSensitiveSteps)
        assertTrue(routine.steps.any { it.type == RoutineStepType.ENABLE_DND })
        assertTrue(routine.steps.any { it.type == RoutineStepType.SET_ALARM })

        // Verify exact 9 required UI screens per Master Specification Section 10
        assertEquals(9, VajraScreen.entries.size)
        assertTrue(VajraScreen.entries.map { it.titleEn }.containsAll(
            listOf("AI Home", "Voice", "AI Chat", "Memory", "Settings", "Permissions", "Automations", "Models", "Privacy")
        ))

        // Verify deterministic local benchmark runner produces valid latency & token throughput
        val bm = VajraHardwareInspector.runDeterministicLatencyBenchmark("test query") { "deterministic response ok" }
        assertTrue(bm.firstTokenLatencyMs >= 1L)
        assertTrue(bm.decodeTokensPerSec > 0f)
    }
}
