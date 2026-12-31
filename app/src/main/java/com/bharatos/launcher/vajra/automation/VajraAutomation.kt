package com.bharatos.launcher.vajra.automation

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * VAJRA Smart Automation Engine
 *
 * Parses natural-language user routines (English, Bengali, Hindi) into multi-step
 * workflows, enforces explicit user confirmation before sensitive actions (DND, Alarm,
 * Call, Torch), and stores routines purely locally.
 */
enum class RoutineTriggerKind(val id: String, val labelEn: String, val labelBn: String) {
    MANUAL("manual", "Manual One-Tap", "ম্যানুয়াল এক-ট্যাপ"),
    SCHEDULED("schedule", "Scheduled Time", "নির্দিষ্ট সময়"),
    LOW_BATTERY("low_battery", "Battery Below 20%", "ব্যাটারি ২০%-এর নিচে"),
    VOICE_PHRASE("voice", "Voice Routine", "ভয়েস রুটিন");

    companion object {
        fun fromId(id: String): RoutineTriggerKind = entries.firstOrNull { it.id == id } ?: MANUAL
    }
}

enum class RoutineStepType(val id: String, val labelEn: String, val sensitive: Boolean) {
    ENABLE_DND("enable_dnd", "Enable Do Not Disturb", true),
    OPEN_APP("open_app", "Open Selected App", false),
    SET_ALARM("set_alarm", "Create Morning Alarm", true),
    READ_BATTERY_STATUS("read_battery", "Read Battery & RAM Summary", false),
    TOGGLE_TORCH("toggle_torch", "Toggle Flashlight", true),
    LAUNCH_CAMERA("launch_camera", "Launch Bharat Camera", false);

    companion object {
        fun fromId(id: String): RoutineStepType = entries.firstOrNull { it.id == id } ?: READ_BATTERY_STATUS
    }
}

data class VajraRoutineStep(
    val type: RoutineStepType,
    val parameter: String = ""
) {
    val requiresExplicitConfirm: Boolean get() = type.sensitive
}

data class VajraRoutine(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val triggerKind: RoutineTriggerKind,
    val triggerValue: String,
    val steps: List<VajraRoutineStep>,
    val enabled: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val hasSensitiveSteps: Boolean get() = steps.any { it.requiresExplicitConfirm }
}

enum class RoutineExecutionStatus {
    EXECUTED,
    CANCELLED,
    BLOCKED_PERMISSION
}

data class RoutineExecutionRecord(
    val runId: String = UUID.randomUUID().toString().take(8),
    val routineId: String,
    val routineName: String,
    val status: RoutineExecutionStatus,
    val executedAtMs: Long = System.currentTimeMillis(),
    val summary: String
)

object VajraAutomationEngine {

    private const val PREF_NAME = "bharatos_vajra_automation"
    private const val KEY_ROUTINES = "routines_json"
    private const val KEY_HISTORY = "routine_history_json"

    fun recordExecution(
        context: Context?,
        routine: VajraRoutine,
        status: RoutineExecutionStatus,
        summary: String
    ): List<RoutineExecutionRecord> {
        val current = if (context != null) loadHistory(context) else emptyList()
        val next = (listOf(RoutineExecutionRecord(routineId = routine.id, routineName = routine.name, status = status, summary = summary)) + current).take(40)
        if (context != null) {
            val arr = JSONArray()
            next.forEach { rec ->
                arr.put(
                    JSONObject()
                        .put("runId", rec.runId)
                        .put("routineId", rec.routineId)
                        .put("routineName", rec.routineName)
                        .put("status", rec.status.name)
                        .put("executedAtMs", rec.executedAtMs)
                        .put("summary", rec.summary)
                )
            }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString(KEY_HISTORY, arr.toString()).apply()
        }
        return next
    }

    fun loadHistory(context: Context): List<RoutineExecutionRecord> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                RoutineExecutionRecord(
                    runId = o.optString("runId"),
                    routineId = o.optString("routineId"),
                    routineName = o.optString("routineName"),
                    status = runCatching { RoutineExecutionStatus.valueOf(o.optString("status")) }.getOrDefault(RoutineExecutionStatus.EXECUTED),
                    executedAtMs = o.optLong("executedAtMs", 0L),
                    summary = o.optString("summary", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    val builtInPresets: List<VajraRoutine> = listOf(
        VajraRoutine(
            id = "preset_night_dnd",
            name = "Night Calm (22:30 DND + 06:30 Alarm)",
            triggerKind = RoutineTriggerKind.SCHEDULED,
            triggerValue = "22:30",
            steps = listOf(
                VajraRoutineStep(RoutineStepType.ENABLE_DND),
                VajraRoutineStep(RoutineStepType.SET_ALARM, "06:30")
            ),
            enabled = true
        ),
        VajraRoutine(
            id = "preset_morning_brief",
            name = "Morning Briefing (Status + Calendar)",
            triggerKind = RoutineTriggerKind.VOICE_PHRASE,
            triggerValue = "Good morning Vajra",
            steps = listOf(
                VajraRoutineStep(RoutineStepType.READ_BATTERY_STATUS),
                VajraRoutineStep(RoutineStepType.OPEN_APP, "Calendar")
            ),
            enabled = true
        )
    )

    /**
     * Parses free-form natural language descriptions into structured multi-step routines.
     */
    fun compileNaturalLanguageRoutine(rawInput: String): VajraRoutine {
        val text = rawInput.trim()
        val low = text.lowercase()

        val timeMatch = Regex("(\\d{1,2}:\\d{2})").find(low)?.groupValues?.getOrNull(1)
        val triggerKind = when {
            timeMatch != null || low.contains("night") || low.contains("রাত") || low.contains("रात") -> RoutineTriggerKind.SCHEDULED
            low.contains("battery") || low.contains("ব্যাটারি") || low.contains("बैटरी") -> RoutineTriggerKind.LOW_BATTERY
            low.contains("say") || low.contains("বললে") || low.contains("voice") -> RoutineTriggerKind.VOICE_PHRASE
            else -> RoutineTriggerKind.MANUAL
        }

        val steps = mutableListOf<VajraRoutineStep>()
        if (low.contains("dnd") || low.contains("do not disturb") || low.contains("silent") || low.contains("সাইলেন্ট") || low.contains("নীরব")) {
            steps.add(VajraRoutineStep(RoutineStepType.ENABLE_DND))
        }
        if (low.contains("alarm") || low.contains("অ্যালার্ম") || low.contains("अलार्म")) {
            steps.add(VajraRoutineStep(RoutineStepType.SET_ALARM, timeMatch ?: "07:00"))
        }
        if (low.contains("torch") || low.contains("flash") || low.contains("টর্চ")) {
            steps.add(VajraRoutineStep(RoutineStepType.TOGGLE_TORCH))
        }
        if (low.contains("camera") || low.contains("ক্যামেরা") || low.contains("कैमरा")) {
            steps.add(VajraRoutineStep(RoutineStepType.LAUNCH_CAMERA))
        }
        if (low.contains("battery") || low.contains("ram") || low.contains("notification") || low.contains("summary") || steps.isEmpty()) {
            steps.add(VajraRoutineStep(RoutineStepType.READ_BATTERY_STATUS))
        }

        return VajraRoutine(
            name = text.take(44).ifBlank { "Custom Routine" },
            triggerKind = triggerKind,
            triggerValue = timeMatch ?: if (triggerKind == RoutineTriggerKind.LOW_BATTERY) "< 20%" else "Tap / Voice",
            steps = steps.distinct(),
            enabled = true
        )
    }

    fun loadRoutines(context: Context): List<VajraRoutine> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_ROUTINES, null)
        if (raw.isNullOrBlank()) return builtInPresets
        return parseJson(raw).ifEmpty { builtInPresets }
    }

    fun saveRoutines(context: Context, routines: List<VajraRoutine>) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_ROUTINES, serializeJson(routines))
            .apply()
    }

    fun serializeJson(routines: List<VajraRoutine>): String {
        val arr = JSONArray()
        routines.forEach { r ->
            val stepsArr = JSONArray()
            r.steps.forEach { s ->
                stepsArr.put(JSONObject().put("type", s.type.id).put("param", s.parameter))
            }
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("name", r.name)
                    .put("triggerKind", r.triggerKind.id)
                    .put("triggerValue", r.triggerValue)
                    .put("enabled", r.enabled)
                    .put("createdAtMs", r.createdAtMs)
                    .put("steps", stepsArr)
            )
        }
        return arr.toString(2)
    }

    fun parseJson(json: String): List<VajraRoutine> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val stepsArr = o.optJSONArray("steps") ?: JSONArray()
            val steps = (0 until stepsArr.length()).mapNotNull { j ->
                val so = stepsArr.optJSONObject(j) ?: return@mapNotNull null
                VajraRoutineStep(
                    type = RoutineStepType.fromId(so.optString("type")),
                    parameter = so.optString("param", "")
                )
            }
            VajraRoutine(
                id = o.optString("id"),
                name = o.optString("name", "Routine"),
                triggerKind = RoutineTriggerKind.fromId(o.optString("triggerKind")),
                triggerValue = o.optString("triggerValue", ""),
                steps = steps,
                enabled = o.optBoolean("enabled", true),
                createdAtMs = o.optLong("createdAtMs", 0L)
            )
        }
    }.getOrDefault(emptyList())
}
