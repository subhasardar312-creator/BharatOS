package com.bharatos.launcher

import com.bharatos.launcher.core.governance.BharatOsGovernanceEngine
import com.bharatos.launcher.core.governance.ModuleDevStatus
import com.bharatos.launcher.core.sensors.BharatSensorFusionEngine
import com.bharatos.launcher.data.LauncherConfig
import com.bharatos.launcher.system.documents.BharatDocumentPrintEngine
import com.bharatos.launcher.system.privacy.BharatPrivacySafetyEngine
import com.bharatos.launcher.system.privacy.EmergencyIceCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated JVM tests verifying Bharat OS v3.3.0-Kranti1857 shared gap modules:
 * - Governance 1-130 honest status tracker & CPH2739 compatibility guard
 * - Supply chain SBOM & DPDP privacy-first ledger
 * - LauncherConfig self-repair bounds validation
 * - Multi-sensor tilt-compensated compass & low-pass filter equations
 * - HTML print sanitization (XSS-safe PrintManager payload generation)
 * - Emergency ICE medical card serialization & fallback safety
 */
class BharatV33GovernanceAndFusionTests {

    @Test
    fun governance_coversAll130ModulesAndFlagsUnverifiedCph2739Aosp() {
        assertTrue(BharatOsGovernanceEngine.totalCoveredRangeCheck())
        val catalog = BharatOsGovernanceEngine.unifiedModuleStatusCatalog()
        assertTrue(catalog.isNotEmpty())
        val cphEntry = catalog.firstOrNull { 127 in it.idRange }
        assertEquals(ModuleDevStatus.BLOCKED, cphEntry?.status)
        assertTrue(BharatOsGovernanceEngine.TARGET_CPH2739.verifiedSoc.contains("Dimensity 8450"))
        assertTrue(BharatOsGovernanceEngine.TARGET_CPH2739.bootloaderUnlockStatus.contains("UNVERIFIED"))
        assertTrue(BharatOsGovernanceEngine.TARGET_CPH2739.kernelSourceStatus.contains("UNVERIFIED"))
    }

    @Test
    fun governance_sbomAndDpdpPrivacyAreComplete() {
        val sbom = BharatOsGovernanceEngine.SBOM_ENTRIES
        assertTrue(sbom.size >= 8)
        assertTrue(sbom.all { it.licenseSpdx.isNotBlank() && it.groupArtifact.isNotBlank() })

        val dpdp = BharatOsGovernanceEngine.dpdpPrivacySummary()
        assertTrue(dpdp.zeroSilentTelemetry)
        assertTrue(dpdp.explicitConsentRequiredFor.size >= 4)
    }

    @Test
    fun governance_configValidatorRepairsOutOfBoundsAndAcceptsValidConfig() {
        val (validFixed, validRepairs) = BharatOsGovernanceEngine.validateAndRepairConfig(LauncherConfig())
        assertTrue(validRepairs.isEmpty())
        assertEquals(4, validFixed.gridColumns)
        assertFalse(validFixed.uiSoundEffectsEnabled)

        val broken = LauncherConfig(
            gridColumns = 12,
            appIconSizeDp = 8,
            fontSizeScale = 4.0f,
            glassOpacity = 0.01f,
            iconCornerRadiusDp = 99,
            appLockPin = "abcd"
        )
        val (repaired, repairs) = BharatOsGovernanceEngine.validateAndRepairConfig(broken)
        assertEquals(6, repairs.size)
        assertEquals(6, repaired.gridColumns)
        assertEquals(38, repaired.appIconSizeDp)
        assertEquals(1.25f, repaired.fontSizeScale, 0.001f)
        assertEquals(0.14f, repaired.glassOpacity, 0.001f)
        assertEquals(28, repaired.iconCornerRadiusDp)
        assertEquals("1234", repaired.appLockPin)
    }

    @Test
    fun sensorFusion_lowPassAndTiltCompensatedAzimuthWorkAccurately() {
        val filtered = BharatSensorFusionEngine.lowPassFilter(previous = 10f, current = 20f, alpha = 0.25f)
        assertEquals(12.5f, filtered, 0.001f)

        val flat = BharatSensorFusionEngine.computePitchRollDeg(0f, 0f, 9.81f)
        assertEquals(0f, flat.pitchDeg, 0.1f)
        assertEquals(0f, flat.rollDeg, 0.1f)

        val northAz = BharatSensorFusionEngine.computeTiltCompensatedAzimuthDeg(
            ax = 0f, ay = 0f, az = 9.81f,
            mx = 25f, my = 0f, mz = 40f
        )
        assertEquals(0f, northAz, 0.5f)

        val eastAz = BharatSensorFusionEngine.computeTiltCompensatedAzimuthDeg(
            ax = 0f, ay = 0f, az = 9.81f,
            mx = 0f, my = -25f, mz = 40f
        )
        assertEquals(90f, eastAz, 0.5f)
    }

    @Test
    fun printEngine_buildSafePrintableHtmlEscapesScriptAndLineBreaks() {
        val html = BharatDocumentPrintEngine.buildSafePrintableHtml(
            title = "Diag <Report> & \"Log\"",
            bodyText = "Line1 <script>alert('x')</script>\nLine2"
        )
        assertTrue(html.contains("&lt;Report&gt; &amp; &quot;Log&quot;"))
        assertTrue(html.contains("Line1 &lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt;<br/>Line2"))
        assertFalse(html.contains("<script>alert"))
    }

    @Test
    fun privacySafety_iceCardSerializationRoundTripAndInvalidJsonFallback() {
        val card = EmergencyIceCard(
            fullName = "Arjun Sen",
            bloodGroup = "O+",
            allergies = "None",
            medicalNotes = "Mild asthma inhaler",
            emergencyContactNumber = "+919830011223"
        )
        val json = BharatPrivacySafetyEngine.serializeIceCard(card)
        val decoded = BharatPrivacySafetyEngine.parseIceCard(json)
        assertEquals(card, decoded)

        val fallback = BharatPrivacySafetyEngine.parseIceCard("{not-valid-json")
        assertEquals("112", fallback.emergencyContactNumber)
    }
}
