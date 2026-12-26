package com.rootmypoco.munch

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Local-only run history and crash-safe pending-run journal. No network permission and no cloud upload. */
data class RunRecord(
    val id: Long, val timestamp: Long, val durationMs: Long, val verified: Boolean, val title: String,
    val explanation: String, val nativeRc: Int?, val versionName: String, val payloadLabel: String, val log: String,
)

data class PendingRun(val id: Long, val timestamp: Long, val versionName: String, val payloadLabel: String)

object RunHistoryStore {
    private const val PREFS = "rootmypoco.runs.v2"
    private const val KEY = "runs"
    private const val PENDING = "pendingRun"
    private const val MAX_RUNS = 8

    fun load(context: Context): List<RunRecord> = runCatching {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                add(RunRecord(o.getLong("id"), o.getLong("timestamp"), o.optLong("durationMs"), o.optBoolean("verified"), o.optString("title"), o.optString("explanation"), if (o.has("nativeRc") && !o.isNull("nativeRc")) o.optInt("nativeRc") else null, o.optString("versionName"), o.optString("payloadLabel"), o.optString("log")))
            }
        }
    }.getOrDefault(emptyList())

    /** Commit synchronously before launching the native chain, so a panic/reboot cannot erase the fact that a run began. */
    fun markStarted(context: Context, pending: PendingRun): Boolean {
        val json = JSONObject().apply { put("id", pending.id); put("timestamp", pending.timestamp); put("versionName", pending.versionName); put("payloadLabel", pending.payloadLabel) }
        return context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(PENDING, json.toString()).commit()
    }

    fun clearPending(context: Context) { context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(PENDING).apply() }

    fun loadPending(context: Context): PendingRun? = runCatching {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(PENDING, null) ?: return null
        val o = JSONObject(raw)
        PendingRun(o.getLong("id"), o.getLong("timestamp"), o.optString("versionName"), o.optString("payloadLabel"))
    }.getOrNull()

    /**
     * Called once when the app process starts. If a previous run began but no completion was persisted, the phone
     * likely rebooted/panicked or the app/Shizuku transport was killed. Record it conservatively as Interrupted.
     */
    fun recoverInterrupted(context: Context): List<RunRecord> {
        val existing = load(context)
        val pending = loadPending(context) ?: return existing
        clearPending(context)
        if (existing.any { it.id == pending.id }) return existing
        return append(context, RunRecord(
            id = pending.id, timestamp = pending.timestamp, durationMs = 0, verified = false, title = "Interrupted · panic or reboot suspected",
            explanation = "The controller recorded that this run started, but no completion was saved before the app stopped. The phone may have panicked or rebooted, or the app/Shizuku transport was killed. Treat root as NOT verified. Inspect the durable trace after recovery before another attempt.",
            nativeRc = null, versionName = pending.versionName, payloadLabel = pending.payloadLabel,
            log = "(No completion was persisted by the controller. This is an interrupted-run marker, not a native log. The durable native trace may still exist at /data/local/tmp/gl12.log.)",
        ))
    }

    fun append(context: Context, record: RunRecord): List<RunRecord> {
        val next = (listOf(record) + load(context).filterNot { it.id == record.id }).take(MAX_RUNS)
        val array = JSONArray()
        next.forEach { r ->
            array.put(JSONObject().apply {
                put("id", r.id); put("timestamp", r.timestamp); put("durationMs", r.durationMs); put("verified", r.verified); put("title", r.title); put("explanation", r.explanation)
                if (r.nativeRc == null) put("nativeRc", JSONObject.NULL) else put("nativeRc", r.nativeRc)
                put("versionName", r.versionName); put("payloadLabel", r.payloadLabel); put("log", r.log)
            })
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
        return next
    }

    fun clear(context: Context) { context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply() }
}
