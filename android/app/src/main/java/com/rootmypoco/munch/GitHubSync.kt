package com.rootmypoco.munch

import android.content.Context
import android.os.Build
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Optional GitHub sync of the local run archive. Disabled by default; the user supplies a
 * fine-grained token with Contents: read/write on the target repository. Nothing is uploaded
 * until both the switch is on and a token is present.
 */
object GitHubSync {
    const val PREFS = "rootmypoco.settings.v1"
    const val KEY_ENABLED = "gh_sync_enabled"
    const val KEY_REPO = "gh_repo"
    const val KEY_PATH = "gh_path"
    const val KEY_TOKEN = "gh_token"
    const val KEY_BRANCH = "gh_branch"
    const val KEY_LAST_STATUS = "gh_last_status"
    const val DEFAULT_REPO = "skyzea1/poco-f4-nobl-root"
    const val DEFAULT_PATH = "history/device-history.json"
    const val DEFAULT_BRANCH = "main"

    data class Config(
        val enabled: Boolean = false,
        val repo: String = DEFAULT_REPO,
        val path: String = DEFAULT_PATH,
        val token: String = "",
        val branch: String = DEFAULT_BRANCH,
    )

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadConfig(context: Context): Config {
        val p = prefs(context)
        return Config(
            enabled = p.getBoolean(KEY_ENABLED, false),
            repo = p.getString(KEY_REPO, DEFAULT_REPO).orEmpty().ifBlank { DEFAULT_REPO },
            path = p.getString(KEY_PATH, DEFAULT_PATH).orEmpty().ifBlank { DEFAULT_PATH },
            token = p.getString(KEY_TOKEN, "").orEmpty(),
            branch = p.getString(KEY_BRANCH, DEFAULT_BRANCH).orEmpty().ifBlank { DEFAULT_BRANCH },
        )
    }

    fun saveConfig(context: Context, cfg: Config) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, cfg.enabled)
            .putString(KEY_REPO, cfg.repo)
            .putString(KEY_PATH, cfg.path)
            .putString(KEY_TOKEN, cfg.token)
            .putString(KEY_BRANCH, cfg.branch)
            .apply()
    }

    fun lastStatus(context: Context): String = prefs(context).getString(KEY_LAST_STATUS, "").orEmpty()
    fun setLastStatus(context: Context, status: String) { prefs(context).edit().putString(KEY_LAST_STATUS, status).apply() }

    private fun iso(ms: Long): String {
        val f = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        f.timeZone = TimeZone.getTimeZone("UTC")
        return f.format(Date(ms))
    }

    /** Pure JSON document builder (no Android APIs) so it can be unit-tested on the JVM. */
    fun buildPayload(
        runs: List<RunRecord>,
        appVersion: String,
        nowMs: Long,
        deviceModel: String,
        deviceCodename: String,
        androidRelease: String,
        kernel: String,
    ): String {
        val arr = JSONArray()
        runs.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id); put("timestamp", r.timestamp); put("durationMs", r.durationMs); put("verified", r.verified)
                    put("title", r.title); put("explanation", r.explanation)
                    if (r.nativeRc == null) put("nativeRc", JSONObject.NULL) else put("nativeRc", r.nativeRc)
                    put("versionName", r.versionName); put("payloadLabel", r.payloadLabel)
                    put("connection", r.connection); put("log", r.log)
                },
            )
        }
        return JSONObject().apply {
            put("device", deviceModel)
            put("deviceCodename", deviceCodename)
            put("android", androidRelease)
            put("kernel", kernel)
            put("appVersion", appVersion)
            put("updatedAt", iso(nowMs))
            put("runs", arr)
        }.toString(2)
    }

    /** Upload the archive to GitHub. Blocking; call from Dispatchers.IO. Returns a short status string. */
    fun sync(context: Context, runs: List<RunRecord>, appVersion: String): String {
        val cfg = loadConfig(context)
        if (cfg.token.isBlank()) return "GitHub sync skipped: no token configured"
        if (cfg.repo.count { it == '/' } != 1) return "GitHub sync failed: repo must be owner/name"
        val payload = buildPayload(
            runs = runs, appVersion = appVersion, nowMs = System.currentTimeMillis(),
            deviceModel = Build.MODEL ?: "unknown", deviceCodename = Build.DEVICE ?: "unknown",
            androidRelease = Build.VERSION.RELEASE ?: "unknown", kernel = System.getProperty("os.version") ?: "unknown",
        )
        return try {
            val api = "https://api.github.com/repos/${cfg.repo}/contents/${cfg.path}"
            val sha = getSha(api + "?ref=" + cfg.branch, cfg.token)
            val body = JSONObject().apply {
                put("message", "chore(history): sync run history from ${Build.MODEL ?: "device"} (${runs.size} runs)")
                put("content", Base64.encodeToString(payload.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
                put("branch", cfg.branch)
                if (sha != null) put("sha", sha)
            }
            val code = put(api, cfg.token, body.toString())
            val status = if (code == 200 || code == 201) {
                "Synced ${runs.size} runs to ${cfg.repo}/${cfg.path} · " + iso(System.currentTimeMillis())
            } else {
                "GitHub sync failed: HTTP $code"
            }
            setLastStatus(context, status)
            status
        } catch (t: Throwable) {
            val status = "GitHub sync failed: ${t.message ?: t.javaClass.simpleName}"
            setLastStatus(context, status)
            status
        }
    }

    private fun getSha(url: String, token: String): String? {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        return try {
            val code = conn.responseCode
            if (code == 404) {
                null
            } else {
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
                if (code !in 200..299) throw IllegalStateException("GET HTTP $code: ${text.take(120)}")
                JSONObject(text).optString("sha", null)
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun put(url: String, token: String, body: String): Int {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "PUT"
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        return try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            conn.responseCode
        } finally {
            conn.disconnect()
        }
    }
}
