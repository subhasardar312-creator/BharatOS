package com.bharatos.launcher.system.privacy

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat
import com.bharatos.launcher.system.telephony.BharatTelephonyEngine
import org.json.JSONObject

data class EmergencyIceCard(
    val fullName: String = "",
    val bloodGroup: String = "",
    val allergies: String = "",
    val medicalNotes: String = "",
    val emergencyContactNumber: String = "112"
)

data class PrivacyAndQuotaPosture(
    val cameraPermGranted: Boolean,
    val micPermGranted: Boolean,
    val fineLocationGranted: Boolean,
    val coarseLocationGranted: Boolean,
    val freeStorageGb: Float,
    val lowStoragePressure: Boolean
)

/**
 * BHARAT OS Modules 53, 54, 86, 87, 103, 121, 123:
 * Consolidates Privacy Permission Transparency, Resource Quota Storage Pressure checks,
 * and optional user-controlled Emergency ICE Medical Card.
 */
object BharatPrivacySafetyEngine {

    private const val PREF_ICE = "bharatos_emergency_ice"
    private const val KEY_JSON = "ice_card_json"

    fun inspectPrivacyAndStorageQuota(context: Context): PrivacyAndQuotaPosture {
        val cam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val mic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        val freeGb = runCatching {
            val sf = StatFs(Environment.getDataDirectory().path)
            (sf.availableBytes / (1024f * 1024f * 1024f)).coerceAtLeast(0f)
        }.getOrDefault(0f)

        return PrivacyAndQuotaPosture(
            cameraPermGranted = cam,
            micPermGranted = mic,
            fineLocationGranted = fine,
            coarseLocationGranted = coarse,
            freeStorageGb = freeGb,
            lowStoragePressure = freeGb in 0.01f..2.0f
        )
    }

    fun saveEmergencyCard(context: Context, card: EmergencyIceCard) {
        val json = serializeIceCard(card)
        context.getSharedPreferences(PREF_ICE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, json)
            .apply()
    }

    fun loadEmergencyCard(context: Context): EmergencyIceCard {
        val raw = context.getSharedPreferences(PREF_ICE, Context.MODE_PRIVATE).getString(KEY_JSON, null)
            ?: return EmergencyIceCard()
        return parseIceCard(raw)
    }

    fun dialEmergencyContact(context: Context, card: EmergencyIceCard) {
        val target = card.emergencyContactNumber.trim().ifBlank { "112" }
        BharatTelephonyEngine.placeCallCompliant(context, target)
    }

    fun serializeIceCard(card: EmergencyIceCard): String = JSONObject()
        .put("fullName", card.fullName)
        .put("bloodGroup", card.bloodGroup)
        .put("allergies", card.allergies)
        .put("medicalNotes", card.medicalNotes)
        .put("emergencyContactNumber", card.emergencyContactNumber)
        .toString()

    fun parseIceCard(raw: String): EmergencyIceCard = runCatching {
        val o = JSONObject(raw)
        EmergencyIceCard(
            fullName = o.optString("fullName", ""),
            bloodGroup = o.optString("bloodGroup", ""),
            allergies = o.optString("allergies", ""),
            medicalNotes = o.optString("medicalNotes", ""),
            emergencyContactNumber = o.optString("emergencyContactNumber", "112")
        )
    }.getOrDefault(EmergencyIceCard())
}
