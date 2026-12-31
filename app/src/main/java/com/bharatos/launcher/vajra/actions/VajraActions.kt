package com.bharatos.launcher.vajra.actions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.media.AudioManager
import android.net.Uri
import android.os.Environment
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import com.bharatos.launcher.core.hardware.BharatBrightnessController
import com.bharatos.launcher.vajra.security.VajraSecurityEngine
import java.io.File

/**
 * VAJRA Phone System Control Actions
 *
 * Executes authorized phone controls strictly via official Android APIs and user confirmations:
 * - Alarms, Timers, Calendar Events
 * - Media Volume, Display Brightness (with explicit WRITE_SETTINGS check)
 * - Contacts Search & Local Device Files Search
 * - Confirmation-gated Call Dialer, SMS Composer, Connectivity Panels, and Accessibility Settings
 */
data class VajraActionOutcome(
    val executed: Boolean,
    val messageEn: String,
    val messageBn: String,
    val requiresPermissionHint: String? = null
)

data class VajraContactMatch(
    val displayName: String,
    val phoneNumber: String
)

object VajraActionsEngine {

    fun setMediaVolumePercent(context: Context, percent: Int): VajraActionOutcome {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt().coerceIn(0, max)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            VajraSecurityEngine.appendAudit(context, "VajraActions", "Set media volume to $percent%", leftDevice = false)
            VajraActionOutcome(true, "Media volume set to $percent%.", "মিডিয়া ভলিউম $percent%-এ সেট হয়েছে।")
        }.getOrElse {
            VajraActionOutcome(false, "Unable to modify audio stream.", "অডিও ভলিউম পরিবর্তন করা যায়নি।")
        }
    }

    fun setScreenBrightnessPercent(context: Context, percent: Int): VajraActionOutcome {
        val fraction = percent.coerceIn(5, 100) / 100f
        val res = BharatBrightnessController.updateSystemBrightness(context, fraction)
        return if (res.isSuccess) {
            VajraSecurityEngine.appendAudit(context, "VajraActions", "Set system brightness to $percent%", leftDevice = false)
            VajraActionOutcome(true, "Brightness adjusted to $percent%.", "ব্রাইটনেস $percent% করা হয়েছে।")
        } else {
            VajraActionOutcome(
                false,
                "Grant 'Modify system settings' permission to change system brightness directly.",
                "ব্রাইটনেস বদলাতে 'Modify system settings' অনুমতি দিন।",
                requiresPermissionHint = Settings.ACTION_MANAGE_WRITE_SETTINGS
            )
        }
    }

    fun setAlarm(context: Context, hour24: Int, minute: Int, label: String = "Vajra Alarm"): VajraActionOutcome {
        return runCatching {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour24.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            VajraSecurityEngine.appendAudit(context, "VajraActions", "Created alarm for %02d:%02d".format(hour24, minute), false)
            VajraActionOutcome(
                true,
                "Alarm created for %02d:%02d.".format(hour24, minute),
                "%02d:%02d-এ অ্যালার্ম খোলা হয়েছে।".format(hour24, minute)
            )
        }.getOrElse {
            VajraActionOutcome(false, "No compatible Alarm Clock handler found.", "অ্যালার্ম অ্যাপ পাওয়া যায়নি।")
        }
    }

    fun startTimer(context: Context, minutes: Int, label: String = "Vajra Timer"): VajraActionOutcome {
        return runCatching {
            val secs = minutes.coerceIn(1, 300) * 60
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, secs)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            VajraSecurityEngine.appendAudit(context, "VajraActions", "Started timer ($minutes min)", false)
            VajraActionOutcome(true, "Timer opened for $minutes min.", "$minutes মিনিটের টাইমার খোলা হয়েছে।")
        }.getOrElse {
            VajraActionOutcome(false, "No compatible Timer app found.", "টাইমার অ্যাপ পাওয়া যায়নি।")
        }
    }

    fun createCalendarEvent(context: Context, title: String): VajraActionOutcome {
        return runCatching {
            val now = System.currentTimeMillis()
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title.ifBlank { "Vajra Event" })
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, now + 3_600_000L)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, now + 7_200_000L)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            VajraSecurityEngine.appendAudit(context, "VajraActions", "Opened Calendar event draft '$title'", false)
            VajraActionOutcome(true, "Calendar draft opened for '$title'.", "ক্যালেন্ডারে '$title' ইভেন্ট খোলা হয়েছে।")
        }.getOrElse {
            VajraActionOutcome(false, "No Calendar editor installed.", "ক্যালেন্ডার অ্যাপ পাওয়া যায়নি।")
        }
    }

    fun openDialerConfirmed(context: Context, targetPhoneOrName: String): VajraActionOutcome {
        val number = resolveNumberOrSearchContact(context, targetPhoneOrName) ?: targetPhoneOrName.filter { it.isDigit() || it == '+' }
        if (number.isBlank()) {
            return VajraActionOutcome(
                false,
                "Could not find a phone number for '$targetPhoneOrName' (grant Contacts permission if searching by name).",
                "'$targetPhoneOrName'-এর নম্বর পাওয়া যায়নি।"
            )
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            VajraSecurityEngine.appendAudit(context, "VajraActions", "User-confirmed Dialer launch -> $number", false)
            VajraActionOutcome(true, "Opened Dialer for $number (confirm call inside Dialer).", "$number নম্বরে ডায়ালার খোলা হয়েছে।")
        }.getOrElse {
            VajraActionOutcome(false, "Dialer launch failed.", "ডায়ালার খোলা যায়নি।")
        }
    }

    fun openSmsComposerConfirmed(context: Context, target: String, body: String = ""): VajraActionOutcome {
        val number = resolveNumberOrSearchContact(context, target) ?: target
        return runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}")).apply {
                if (body.isNotBlank()) putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            VajraSecurityEngine.appendAudit(context, "VajraActions", "User-confirmed SMS composer -> $number", false)
            VajraActionOutcome(true, "Opened Messages composer for $number.", "$number-এ SMS স্ক্রিন খোলা হয়েছে।")
        }.getOrElse {
            VajraActionOutcome(false, "SMS composer unavailable.", "SMS অ্যাপ খোলা যায়নি।")
        }
    }

    fun searchContactsLocal(context: Context, query: String): List<VajraContactMatch> {
        if (!VajraSecurityEngine.isPermissionGranted(context, Manifest.permission.READ_CONTACTS)) {
            return emptyList()
        }
        val out = mutableListOf<VajraContactMatch>()
        var cursor: Cursor? = null
        runCatching {
            val filter = if (query.isBlank()) null else "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val args = if (query.isBlank()) null else arrayOf("%$query%")
            cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                filter,
                args,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )
            cursor?.use { c ->
                while (c.moveToNext() && out.size < 12) {
                    val name = c.getString(0) ?: continue
                    val num = c.getString(1) ?: continue
                    out.add(VajraContactMatch(name, num))
                }
            }
        }
        return out
    }

    private fun resolveNumberOrSearchContact(context: Context, target: String): String? {
        val digits = target.filter { it.isDigit() || it == '+' }
        if (digits.length >= 3) return digits
        return searchContactsLocal(context, target).firstOrNull()?.phoneNumber
    }

    fun searchLocalFiles(query: String, limit: Int = 10): List<String> {
        val q = query.trim().lowercase()
        val roots = listOfNotNull(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        )
        val matches = mutableListOf<String>()
        roots.forEach { dir ->
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.forEach { file ->
                    if (matches.size < limit && (q.isBlank() || file.name.lowercase().contains(q))) {
                        matches.add("${file.name} (${file.parentFile?.name ?: ""})")
                    }
                }
            }
        }
        return matches
    }

    fun openConnectivityOrAccessibilitySettings(context: Context, targetAction: String) {
        runCatching {
            context.startActivity(Intent(targetAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
