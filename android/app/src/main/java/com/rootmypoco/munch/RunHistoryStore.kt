package com.rootmypoco.munch

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Local-only run history. No network permission and no cloud upload. Full logs stay on this device. */
data class RunRecord(
    val id: Long,
    val timestamp: Long,
    val durationMs: Long,
    val verified: Boolean,
    val title: String,
    val explanation: String,
    val nativeRc: Int?,
    val versionName: String,
    val payloadLabel: String,
    val log: String,
)

object RunHistoryStore {
    private const val PREFS = "rootmypoco.runs.v2"
    private const val KEY = "runs"
    private const val MAX_RUNS = 8

    fun load(context: Context): List<RunRecord> = runCatching {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                add(RunRecord(
                    id = o.getLong("id"), timestamp = o.getLong("timestamp"), durationMs = o.optLong("durationMs"),
                    verified = o.optBoolean("verified"), title = o.optString("title"),
                    explanation = o.optString("explanation"), nativeRc = if (o.has("nativeRc") && !o.isNull("nativeRc")) o.optInt("nativeRc") else null,
                    versionName = o.optString("versionName"), payloadLabel = o.optString("payloadLabel"), log = o.optString("log"),
                ))
            }
        }
    }.getOrDefault(emptyList())

    fun append(context: Context, record: RunRecord): List<RunRecord> {
        val next = (listOf(record) + load(context)).take(MAX_RUNS)
        val array = JSONArray()
        next.forEach { r ->
            array.put(JSONObject().apply {
                put("id", r.id); put("timestamp", r.timestamp); put("durationMs", r.durationMs)
                put("verified", r.verified); put("title", r.title); put("explanation", r.explanation)
                if (r.nativeRc == null) put("nativeRc", JSONObject.NULL) else put("nativeRc", r.nativeRc)
                put("versionName", r.versionName); put("payloadLabel", r.payloadLabel); put("log", r.log)
            })
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
        return next
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
