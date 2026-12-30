package com.bharatos.launcher

import com.bharatos.launcher.core.multidevice.BharatMultiDeviceEngine
import com.bharatos.launcher.core.multidevice.CertificationGateId
import com.bharatos.launcher.core.multidevice.ChipsetPlatform
import com.bharatos.launcher.core.multidevice.DeviceSupportStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated JVM tests verifying the Universal Multi-Device Smartphone OS architecture:
 * - 10 Architecture layers & Target OEM brand registry (not pre-marked compatible)
 * - Chipset platform detection (Qualcomm, MediaTek, Tensor, Exynos, ARM64)
 * - Strict 20-gate Certification barrier before Fully Tested / Officially Supported promotion
 * - Strict ROM vs App-Suite OTA gating
 * - Duplicate/conflict resolution ledger & Stage-1 CPH2739 / Stage-4 Pixel GKI database entries
 */
class BharatMultiDeviceEngineTests {

    @Test
    fun architecture_layersBrandsAndConflictsAreDefinedCleanly() {
        assertEquals(10, BharatMultiDeviceEngine.ARCHITECTURE_LAYERS.size)
        assertTrue(BharatMultiDeviceEngine.TARGET_MANUFACTURER_BRANDS.containsAll(listOf("OPPO", "Samsung", "Xiaomi", "Google Pixel", "Nothing")))
        assertTrue(BharatMultiDeviceEngine.CONFLICT_RESOLUTION_LEDGER.size >= 4)
    }

    @Test
    fun hardwareAdaptation_classifiesAllMajorMobileChipsetPlatforms() {
        assertEquals(ChipsetPlatform.QUALCOMM_SNAPDRAGON, BharatMultiDeviceEngine.classifyHardwarePlatform("qcom sm8650"))
        assertEquals(ChipsetPlatform.MEDIATEK, BharatMultiDeviceEngine.classifyHardwarePlatform("mt6899 dimensity 8450"))
        assertEquals(ChipsetPlatform.GOOGLE_TENSOR, BharatMultiDeviceEngine.classifyHardwarePlatform("google tensor zuma"))
        assertEquals(ChipsetPlatform.SAMSUNG_EXYNOS, BharatMultiDeviceEngine.classifyHardwarePlatform("exynos s5e9945"))
        assertEquals(ChipsetPlatform.OTHER_ARM64, BharatMultiDeviceEngine.classifyHardwarePlatform("generic-arm64-board"))
    }

    @Test
    fun certificationAndOta_blockUncertifiedRomWhileAllowingSdk26AppSuite() {
        val db = BharatMultiDeviceEngine.DEVICE_DATABASE.associateBy { it.modelCode }
        val cph = db.getValue("CPH2739")
        assertEquals(DeviceSupportStatus.PARTIALLY_SUPPORTED, cph.appLayerStatus)
        assertEquals(DeviceSupportStatus.UNDER_RESEARCH, cph.romPortStatus)
        assertFalse(BharatMultiDeviceEngine.canPromoteToFullyTestedOrOfficial(cph))

        val romOtaCph = BharatMultiDeviceEngine.evaluateOtaEligibility(cph, isFullSystemRomPackage = true)
        assertFalse(romOtaCph.allowed)

        val appOtaCph = BharatMultiDeviceEngine.evaluateOtaEligibility(cph, isFullSystemRomPackage = false)
        assertTrue(appOtaCph.allowed)

        val pixelRef = db.getValue("PIXEL_GKI_STAGE4_REF")
        assertEquals(DeviceSupportStatus.PLANNED, pixelRef.romPortStatus)
        assertEquals(4, pixelRef.developmentStage)

        // Missing even 1 gate out of 20 MUST block promotion & ROM OTA
        val almostDone = pixelRef.copy(
            kernelSourceAvailable = true,
            vendorInterfaceReady = true,
            romPortStatus = DeviceSupportStatus.FULLY_TESTED,
            certifiedGates = CertificationGateId.entries.drop(1).toSet()
        )
        assertFalse(BharatMultiDeviceEngine.canPromoteToFullyTestedOrOfficial(almostDone))
        assertFalse(BharatMultiDeviceEngine.evaluateOtaEligibility(almostDone, isFullSystemRomPackage = true).allowed)

        // Passing all 20 gates + kernel + vendor enables promotion & ROM OTA
        val allPassed = almostDone.copy(certifiedGates = CertificationGateId.entries.toSet())
        assertTrue(BharatMultiDeviceEngine.canPromoteToFullyTestedOrOfficial(allPassed))
        assertTrue(BharatMultiDeviceEngine.evaluateOtaEligibility(allPassed, isFullSystemRomPackage = true).allowed)
    }
}
