package com.bharatos.launcher.system.telephony

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.telephony.euicc.EuiccManager
import androidx.core.content.ContextCompat

data class SimSlotStatus(
    val subscriptionId: Int,
    val slotIndex: Int, // 0 = SIM 1, 1 = SIM 2
    val displayName: String,
    val carrierName: String,
    val isEmbeddedEsim: Boolean,
    val mccMnc: String,
    val countryIso: String,
    val roaming: Boolean
)

data class TelephonySnapshot(
    val hasPhoneStatePermission: Boolean,
    val telephonyHardwarePresent: Boolean,
    val esimSupported: Boolean,
    val activeSims: List<SimSlotStatus>,
    val dataNetworkGen: String,
    val voiceNetworkGen: String,
    val operatorName: String,
    val signalBars: Int, // 0..4, or -1 if unavailable
    val imsAndWifiCallingNote: String
)

/**
 * BHARAT OS V3.0 Telephony & SIM Management Engine (Part 3).
 * Inspects genuine SubscriptionManager SIM 1 / SIM 2 / eSIM profiles, EuiccManager,
 * TelephonyManager 5G/4G/3G generation, SignalStrength, and Emergency Dialer compliance.
 */
object BharatTelephonyEngine {

    private val EMERGENCY_NUMBERS = setOf("112", "100", "101", "102", "108", "911", "999")

    fun isEmergencyNumber(rawNumber: String): Boolean {
        val cleaned = rawNumber.trim().filter { it.isDigit() }
        return cleaned in EMERGENCY_NUMBERS
    }

    fun classifyNetworkGeneration(networkType: Int): String = when (networkType) {
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
        TelephonyManager.NETWORK_TYPE_HSPAP,
        TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_UMTS,
        TelephonyManager.NETWORK_TYPE_EVDO_0,
        TelephonyManager.NETWORK_TYPE_EVDO_A,
        TelephonyManager.NETWORK_TYPE_EVDO_B -> "3G"
        TelephonyManager.NETWORK_TYPE_EDGE,
        TelephonyManager.NETWORK_TYPE_GPRS,
        TelephonyManager.NETWORK_TYPE_CDMA,
        TelephonyManager.NETWORK_TYPE_1xRTT -> "2G"
        TelephonyManager.NETWORK_TYPE_IWLAN -> "VoWiFi (IWLAN)"
        else -> "None / Unknown"
    }

    @SuppressLint("MissingPermission")
    fun readSnapshot(context: Context): TelephonySnapshot {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        val hwPresent = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
        val esimOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { (context.getSystemService(Context.EUICC_SERVICE) as? EuiccManager)?.isEnabled == true }.getOrDefault(false)
        } else false

        if (!hwPresent) {
            return TelephonySnapshot(
                hasPhoneStatePermission = hasPerm,
                telephonyHardwarePresent = false,
                esimSupported = esimOk,
                activeSims = emptyList(),
                dataNetworkGen = "No Telephony Hardware",
                voiceNetworkGen = "No Telephony Hardware",
                operatorName = "Wi-Fi Only",
                signalBars = -1,
                imsAndWifiCallingNote = "Modem/RIL absent on this device"
            )
        }

        if (!hasPerm) {
            return TelephonySnapshot(
                hasPhoneStatePermission = false,
                telephonyHardwarePresent = true,
                esimSupported = esimOk,
                activeSims = emptyList(),
                dataNetworkGen = "Permission Required",
                voiceNetworkGen = "Permission Required",
                operatorName = "Grant READ_PHONE_STATE",
                signalBars = -1,
                imsAndWifiCallingNote = "SIM/VoLTE/VoWiFi status gated on READ_PHONE_STATE"
            )
        }

        val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
        val sims = runCatching {
            sm?.activeSubscriptionInfoList.orEmpty().map { info ->
                val isEsim = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.isEmbedded else false
                val mccMnc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    "${info.mccString.orEmpty()}-${info.mncString.orEmpty()}"
                } else {
                    @Suppress("DEPRECATION")
                    "${info.mcc}-${info.mnc}"
                }
                SimSlotStatus(
                    subscriptionId = info.subscriptionId,
                    slotIndex = info.simSlotIndex,
                    displayName = info.displayName?.toString().orEmpty().ifBlank { "SIM ${info.simSlotIndex + 1}" },
                    carrierName = info.carrierName?.toString().orEmpty().ifBlank { "Carrier" },
                    isEmbeddedEsim = isEsim,
                    mccMnc = mccMnc,
                    countryIso = info.countryIso.orEmpty().uppercase(),
                    roaming = info.dataRoaming == SubscriptionManager.DATA_ROAMING_ENABLE
                )
            }
        }.getOrDefault(emptyList())

        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val dataGen = runCatching { tm?.dataNetworkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN }
            .map { classifyNetworkGeneration(it) }
            .getOrDefault("Unavailable")
        val voiceGen = runCatching { tm?.voiceNetworkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN }
            .map { classifyNetworkGeneration(it) }
            .getOrDefault("Unavailable")
        val opName = runCatching { tm?.networkOperatorName.orEmpty().ifBlank { "No Service" } }.getOrDefault("Unavailable")
        val bars = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { tm?.signalStrength?.level ?: -1 }.getOrDefault(-1)
        } else -1

        val imsNote = if (dataGen == "VoWiFi (IWLAN)" || dataGen == "4G LTE" || dataGen == "5G NR") {
            "Carrier IMS / VoLTE / VoWiFi Managed via System CarrierConfig (AOSP privilege needed to override)"
        } else {
            "Legacy Circuit/Packet Network ($dataGen)"
        }

        return TelephonySnapshot(
            hasPhoneStatePermission = true,
            telephonyHardwarePresent = true,
            esimSupported = esimOk,
            activeSims = sims,
            dataNetworkGen = dataGen,
            voiceNetworkGen = voiceGen,
            operatorName = opName,
            signalBars = bars,
            imsAndWifiCallingNote = imsNote
        )
    }

    /** Complies with Android Emergency guidelines: emergency numbers open ACTION_DIAL confirmation. */
    fun placeCallCompliant(context: Context, rawNumber: String) {
        val number = rawNumber.trim()
        if (number.isEmpty()) return
        val action = if (isEmergencyNumber(number)) {
            Intent.ACTION_DIAL
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            Intent.ACTION_CALL
        } else {
            Intent.ACTION_DIAL
        }
        val i = Intent(action, Uri.parse("tel:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(i) }
    }

    fun openCallSettings(context: Context) {
        val intents = listOf(
            Intent("android.telecom.action.SHOW_CALL_SETTINGS"),
            Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
        )
        for (i in intents) {
            val ok = runCatching {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(i)
                true
            }.getOrDefault(false)
            if (ok) return
        }
    }
}
