package com.rootmypoco.munch

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/** Local-only run history and crash-safe pending-run journal. No network permission and no cloud upload. */
data class RunRecord(
    val id: Long, val timestamp: Long, val durationMs: Long, val verified: Boolean, val title: String,
    val explanation: String, val nativeRc: Int?, val versionName: String, val payloadLabel: String, val log: String,
    val connection: String = "Unknown",
)

data class PendingRun(val id: Long, val timestamp: Long, val versionName: String, val payloadLabel: String, val connection: String = "Unknown")

object RunHistoryStore {
    private const val PREFS = "rootmypoco.runs.v2"
    private const val KEY = "runs"
    private const val PENDING = "pendingRun"
    private const val MAX_RUNS = 8

    /**
     * Shell-owned mirror of the run history. App-private SharedPreferences are deleted when the app is
     * uninstalled/reinstalled during an update; /data/local/tmp survives that, so history is restored
     * from here on the next start once Shizuku is granted.
     */
    const val MIRROR_PATH = "/data/local/tmp/rootmypoco-history.json"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun parse(raw: String): List<RunRecord> = runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                add(
                    RunRecord(
                        id = o.getLong("id"), timestamp = o.getLong("timestamp"), durationMs = o.optLong("durationMs"),
                        verified = o.optBoolean("verified"), title = o.optString("title"), explanation = o.optString("explanation"),
                        nativeRc = if (o.has("nativeRc") && !o.isNull("nativeRc")) o.optInt("nativeRc") else null,
                        versionName = o.optString("versionName"), payloadLabel = o.optString("payloadLabel"),
                        log = o.optString("log"), connection = o.optString("connection", "Unknown").ifBlank { "Unknown" },
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun toJson(list: List<RunRecord>): String {
        val array = JSONArray()
        list.forEach { r ->
            array.put(
                JSONObject().apply {
                    put("id", r.id); put("timestamp", r.timestamp); put("durationMs", r.durationMs); put("verified", r.verified); put("title", r.title); put("explanation", r.explanation)
                    if (r.nativeRc == null) put("nativeRc", JSONObject.NULL) else put("nativeRc", r.nativeRc)
                    put("versionName", r.versionName); put("payloadLabel", r.payloadLabel); put("connection", r.connection); put("log", r.log)
                },
            )
        }
        return array.toString()
    }

    private fun saveLocal(context: Context, list: List<RunRecord>) {
        prefs(context).edit().putString(KEY, toJson(list)).apply()
    }

    fun load(context: Context): List<RunRecord> = runCatching { parse(prefs(context).getString(KEY, "[]") ?: "[]") }.getOrDefault(emptyList())

    /** Commit synchronously before launching the native chain, so a panic/reboot cannot erase the fact that a run began. */
    fun markStarted(context: Context, pending: PendingRun): Boolean {
        val json = JSONObject().apply { put("id", pending.id); put("timestamp", pending.timestamp); put("versionName", pending.versionName); put("payloadLabel", pending.payloadLabel); put("connection", pending.connection) }
        return prefs(context).edit().putString(PENDING, json.toString()).commit()
    }

    fun clearPending(context: Context) { prefs(context).edit().remove(PENDING).apply() }

    fun loadPending(context: Context): PendingRun? = runCatching {
        val raw = prefs(context).getString(PENDING, null) ?: return null
        val o = JSONObject(raw)
        PendingRun(o.getLong("id"), o.getLong("timestamp"), o.optString("versionName"), o.optString("payloadLabel"), o.optString("connection", "Unknown").ifBlank { "Unknown" })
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
        return append(
            context,
            RunRecord(
                id = pending.id, timestamp = pending.timestamp, durationMs = 0, verified = false,
                title = "Interrupted · panic or reboot suspected",
                explanation = "The controller recorded that this run started, but no completion was saved before the app stopped. The phone may have panicked or rebooted, or the app/Shizuku transport was killed. Treat root as NOT verified. Inspect the durable trace after recovery before another attempt.",
                nativeRc = null, versionName = pending.versionName, payloadLabel = pending.payloadLabel,
                log = "(No completion was persisted by the controller. This is an interrupted-run marker, not a native log. The durable native trace may still exist at /data/local/tmp/gl12.log.)",
                connection = pending.connection,
            ),
        )
    }

    fun append(context: Context, record: RunRecord): List<RunRecord> {
        val next = (listOf(record) + load(context).filterNot { it.id == record.id }).take(MAX_RUNS)
        saveLocal(context, next)
        return next
    }

    /** Mirror the history to [MIRROR_PATH] so it survives an app uninstall/reinstall. No-op without Shizuku. */
    fun mirror(context: Context, list: List<RunRecord>) {
        if (!ShizukuController.isGranted()) return
        runCatching {
            val b64 = Base64.encodeToString(toJson(list).toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            ShizukuController.capture(arrayOf("sh", "-c", "echo $b64 | base64 -d > $MIRROR_PATH"))
        }
    }

    /**
     * Merge history mirrored at [MIRROR_PATH] (survives reinstall) with local history.
     * Returns the merged list when a mirror was found, or null when there is nothing to restore.
     */
    fun restoreFromMirror(context: Context): List<RunRecord>? {
        if (!ShizukuController.isGranted()) return null
        val raw = runCatching { ShizukuController.capture(arrayOf("cat", MIRROR_PATH)) }.getOrDefault("")
        val mirrored = parse(raw)
        if (mirrored.isEmpty()) return null
        val local = load(context)
        val merged = (mirrored + local).distinctBy { it.id }.sortedByDescending { it.timestamp }.take(MAX_RUNS)
        saveLocal(context, merged)
        return merged
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY).apply()
        mirror(context, emptyList())
    }
}
