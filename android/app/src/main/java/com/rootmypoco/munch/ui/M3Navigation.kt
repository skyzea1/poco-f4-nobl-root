package com.rootmypoco.munch.ui

import com.rootmypoco.munch.OfflineCheck
import com.rootmypoco.munch.RootActions
import com.rootmypoco.munch.RunRecord

/**
 * Four canonical top-level destinations consolidating the previous seven fragmented screens:
 * - SESSION: Home + Live + Recovery report
 * - DIAGNOSTICS: Offline Checks + Hardware & Play Integrity
 * - HISTORY: Observed reliability + local run archive + durable trace
 * - SETTINGS: Theme, Dynamic Color, safety switches, payload/build identity
 */
enum class M3Destination(val label: String, val topBarTitle: String) {
    SESSION("Session", "RootMyPoco"),
    DIAGNOSTICS("Checks", "Diagnostics"),
    HISTORY("History", "Run history"),
    SETTINGS("Settings", "Settings"),
}

enum class DiagnosticsTab(val label: String) {
    CHECKS("Offline checks"),
    INTEGRITY("Hardware & Play"),
}

/** Official Material 3 window width breakpoints. */
enum class WindowWidthClass {
    COMPACT,   // < 600dp  -> Bottom NavigationBar
    MEDIUM,    // 600..839 -> Collapsed NavigationRail
    EXPANDED;  // >= 840dp -> Expanded NavigationRail (toggleable) + multi-pane layouts

    companion object {
        fun fromWidthDp(widthDp: Int): WindowWidthClass = when {
            widthDp < 600 -> COMPACT
            widthDp < 840 -> MEDIUM
            else -> EXPANDED
        }
    }
}

enum class NavChromeKind { BOTTOM_BAR, COLLAPSED_RAIL, EXPANDED_RAIL }

fun navChromeFor(widthClass: WindowWidthClass, railExpanded: Boolean): NavChromeKind = when (widthClass) {
    WindowWidthClass.COMPACT -> NavChromeKind.BOTTOM_BAR
    WindowWidthClass.MEDIUM -> NavChromeKind.COLLAPSED_RAIL
    WindowWidthClass.EXPANDED -> if (railExpanded) NavChromeKind.EXPANDED_RAIL else NavChromeKind.COLLAPSED_RAIL
}

data class M3SearchResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val destination: M3Destination,
    val diagnosticsTab: DiagnosticsTab? = null,
    val runId: Long? = null,
)

/** Unified global search engine powering the single TopAppBar search trigger across all destinations. */
object M3SearchEngine {
    fun search(
        query: String,
        checks: List<OfflineCheck>,
        runs: List<RunRecord>,
    ): List<M3SearchResult> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val results = mutableListOf<M3SearchResult>()
        RootActions.optional.forEach { action ->
            if (action.label.lowercase().contains(q) || action.description.lowercase().contains(q) || action.command.lowercase().contains(q)) {
                results += M3SearchResult(
                    id = "action:${action.id}",
                    title = action.label,
                    subtitle = "Root-session action · ${action.command}",
                    destination = M3Destination.SESSION,
                )
            }
        }
        checks.forEach { check ->
            if (check.title.lowercase().contains(q) || check.detail.lowercase().contains(q) || check.raw.lowercase().contains(q)) {
                results += M3SearchResult(
                    id = "check:${check.id}",
                    title = check.title,
                    subtitle = "Offline check · ${check.detail}",
                    destination = M3Destination.DIAGNOSTICS,
                    diagnosticsTab = DiagnosticsTab.CHECKS,
                )
            }
        }
        val integrityKeywords = listOf(
            "Hardware key attestation" to "AndroidKeyStore TEE certificate chain & RootOfTrust",
            "Play Integrity & verification server" to "Add HTTPS verification server URL & Cloud project number locally",
            "Raw attestation record" to "Derived local JSON hardware & boot snapshot",
        )
        integrityKeywords.forEachIndexed { i, (title, sub) ->
            if (title.lowercase().contains(q) || sub.lowercase().contains(q)) {
                results += M3SearchResult(
                    id = "integrity:$i",
                    title = title,
                    subtitle = sub,
                    destination = M3Destination.DIAGNOSTICS,
                    diagnosticsTab = DiagnosticsTab.INTEGRITY,
                )
            }
        }
        runs.forEach { run ->
            if (run.title.lowercase().contains(q) || run.explanation.lowercase().contains(q) || run.log.lowercase().contains(q)) {
                results += M3SearchResult(
                    id = "run:${run.id}",
                    title = run.title,
                    subtitle = "Saved run · ${run.versionName} · ${run.connection} · ${run.explanation.take(72)}",
                    destination = M3Destination.HISTORY,
                    runId = run.id,
                )
            }
        }
        val settingsTopics = listOf(
            "Appearance & Dynamic Color" to "System, Light, Dark themes and Material You palette",
            "Privileged Shizuku bridge (Wireless & USB)" to "Start Shizuku via Wireless debugging or USB — offline APK needs no GitHub access",
            "Live log polling" to "1200 ms durable trace polling toggle",
            "Payload & build identity" to "SHA-256 verification, version, signer, GitHub releases",
        )
        settingsTopics.forEachIndexed { i, (title, sub) ->
            if (title.lowercase().contains(q) || sub.lowercase().contains(q)) {
                results += M3SearchResult(
                    id = "settings:$i",
                    title = title,
                    subtitle = sub,
                    destination = M3Destination.SETTINGS,
                )
            }
        }
        return results.take(12)
    }
}

/** Locally saved optional Play Integrity backend configuration (no credentials stored in APK). */
data class PlayIntegrityServerConfig(
    val serverUrl: String = "",
    val cloudProjectNumber: String = "",
) {
    val isConfigured: Boolean get() = serverUrl.isNotBlank()

    companion object {
        fun validateServerUrl(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            if (!trimmed.startsWith("https://", ignoreCase = true)) {
                return "Server URL must start with https://"
            }
            if (trimmed.any { it.isWhitespace() }) {
                return "Server URL cannot contain spaces"
            }
            if (trimmed.contains("@")) {
                return "Do not embed credentials in the URL"
            }
            val host = trimmed.removePrefix("https://").removePrefix("HTTPS://").substringBefore('/').substringBefore(':')
            if (host.isBlank() || !host.contains('.')) {
                return "Enter a valid HTTPS host (e.g. https://integrity.example.com/verify)"
            }
            return null
        }

        fun validateCloudProject(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            if (!trimmed.all { it.isDigit() } || trimmed.length < 6) {
                return "Cloud project number must be numeric (6+ digits)"
            }
            return null
        }
    }
}
