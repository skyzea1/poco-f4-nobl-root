package com.rootmypoco.munch.ui

import android.content.Context
import android.os.Build
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.rootmypoco.munch.BuildConfig
import com.rootmypoco.munch.RootActions
import com.rootmypoco.munch.RootActionEvidenceParser
import com.rootmypoco.munch.KeyAttestationResult
import com.rootmypoco.munch.KeyAttestationProbe
import com.rootmypoco.munch.EXPECTED_KERNEL
import com.rootmypoco.munch.EXPECTED_SHA256
import com.rootmypoco.munch.REMOTE_PATH
import com.rootmypoco.munch.OfflineChecksRunner
import com.rootmypoco.munch.OfflineReport
import com.rootmypoco.munch.PendingRun
import com.rootmypoco.munch.RootLogParser
import com.rootmypoco.munch.RootSessionEvent
import com.rootmypoco.munch.RootSessionRunner
import com.rootmypoco.munch.RunHistoryStore
import com.rootmypoco.munch.RunRecord
import com.rootmypoco.munch.ShizukuController
import com.rootmypoco.munch.sha256Hex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.UUID

private const val SETTINGS = "rootmypoco.settings.v1"

@Composable
fun RootMyPocoApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SETTINGS, Context.MODE_PRIVATE) }
    var themeMode by remember { mutableStateOf(runCatching { ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM)) }
    val darkTheme = when (themeMode) { ThemeMode.DARK -> true; ThemeMode.LIGHT -> false; ThemeMode.SYSTEM -> isSystemInDarkTheme() }
    RootMyPocoTheme(darkTheme) {
        val colors = BloomTheme.colors
        val scope = rememberCoroutineScope()
        var screen by remember { mutableStateOf(AppScreen.HOME) }
        var detailReturn by remember { mutableStateOf(AppScreen.HOME) }
        val kernel = remember { System.getProperty("os.version") ?: "unknown" }
        val compatible = remember { Build.DEVICE == "munch" && kernel == EXPECTED_KERNEL }
        var bridgeRunning by remember { mutableStateOf(false) }
        var bridgeGranted by remember { mutableStateOf(false) }
        val strongBoxAdvertised = remember { context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_STRONGBOX_KEYSTORE) }
        fun refreshBridge() { bridgeRunning = ShizukuController.isRunning(); bridgeGranted = ShizukuController.isGranted() }
        val bridgeStatus = when { !bridgeRunning -> "Not running — start Shizuku first"; bridgeGranted -> "Running — permission granted"; else -> "Running — permission not granted" }
        LaunchedEffect(Unit) { while (isActive) { refreshBridge(); delay(1500) } }

        var runs by remember { mutableStateOf(RunHistoryStore.recoverInterrupted(context)) }
        var running by remember { mutableStateOf(false) }
        var startedAt by remember { mutableLongStateOf(0L) }
        var elapsedMs by remember { mutableLongStateOf(0L) }
        var streamed by remember { mutableStateOf("") }
        var trace by remember { mutableStateOf("") }
        var finalRaw by remember { mutableStateOf("") }
        var finishExit by remember { mutableStateOf<Int?>(null) }
        var prepLabel by remember { mutableStateOf("") }
        var sessionVerified by remember { mutableStateOf(false) }
        var offlineReport by remember { mutableStateOf<OfflineReport?>(null) }
        var checksLoading by remember { mutableStateOf(false) }
        var showRunConfirm by remember { mutableStateOf(false) }
        var showRebootConfirm by remember { mutableStateOf(false) }
        var selectedActionIds by remember { mutableStateOf(RootActions.defaultSelected) }
        var pollingEnabled by remember { mutableStateOf(prefs.getBoolean("polling", true)) }
        var attestation by remember { mutableStateOf<KeyAttestationResult?>(null) }
        val uriHandler = LocalUriHandler.current
        LaunchedEffect(Unit) { attestation = withContext(Dispatchers.IO) { KeyAttestationProbe.run() } }

        val liveRaw = if (running) buildString { append(streamed); if (trace.isNotBlank()) append("\n--- DURABLE TRACE ---\n").append(trace) } else finalRaw.ifBlank { streamed }
        val analysis = RootLogParser.analyze(liveRaw, running, if (!running && finalRaw.isNotBlank()) finishExit else null)

        fun refreshChecks() {
            if (checksLoading) return
            checksLoading = true
            scope.launch {
                val report = withContext(Dispatchers.IO) { OfflineChecksRunner.run(strongBoxAdvertised) }
                offlineReport = report
                checksLoading = false
            }
        }
        LaunchedEffect(bridgeGranted) { if (bridgeGranted && offlineReport == null) refreshChecks() }

        fun startRun() {
            if (running || !compatible || !bridgeGranted) return
            val pendingId = System.currentTimeMillis()
            val pending = PendingRun(pendingId, pendingId, BuildConfig.VERSION_NAME, "2a934e5 · 63.4 KB")
            if (!RunHistoryStore.markStarted(context, pending)) { Toast.makeText(context, "Could not persist the pending-run journal; refusing to run.", Toast.LENGTH_LONG).show(); return }
            running = true
            sessionVerified = false
            startedAt = pendingId
            elapsedMs = 0L
            streamed = ""
            trace = ""
            finalRaw = ""
            finishExit = null
            prepLabel = "Verifying bundled payload…"
            scope.launch {
                val ticker = launch { while (isActive) { elapsedMs = System.currentTimeMillis() - startedAt; delay(200) } }
                var prepError: String? = null
                withContext(Dispatchers.IO) {
                    try {
                        val bundled = context.assets.open("munch-stamp").use { sha256Hex(it.readBytes()) }
                        check(bundled == EXPECTED_SHA256) { "Bundled payload hash mismatch: ${bundled.take(16)}…" }
                        withContext(Dispatchers.Main) { prepLabel = "Staging payload through Shizuku…" }
                        context.assets.open("munch-stamp").use { input -> ShizukuController.writeFile(REMOTE_PATH, "700", input) }
                        withContext(Dispatchers.Main) { prepLabel = "Checking on-device SHA-256…" }
                        val remoteHash = ShizukuController.capture(arrayOf("sha256sum", REMOTE_PATH)).trim().substringBefore(' ')
                        check(remoteHash.equals(EXPECTED_SHA256, ignoreCase = true)) { "On-device payload hash mismatch: ${remoteHash.take(16)}…" }
                        withContext(Dispatchers.Main) { prepLabel = "Starting native orchestrator…" }
                        RootSessionRunner.run(RootActions.commandsFor(selectedActionIds), pollingEnabled) { event ->
                            withContext(Dispatchers.Main) {
                                when (event) {
                                    is RootSessionEvent.Stdout -> { streamed = streamed + event.line + "\n"; if (prepLabel.isNotBlank() && event.line.isNotBlank()) prepLabel = "" }
                                    is RootSessionEvent.Trace -> trace = event.snapshot
                                    is RootSessionEvent.Finished -> { finalRaw = event.rawLog; finishExit = event.exitCode; prepLabel = "" }
                                }
                            }
                        }
                    } catch (t: Throwable) { prepError = t.message ?: t.javaClass.simpleName }
                }
                ticker.cancel()
                elapsedMs = System.currentTimeMillis() - startedAt
                running = false
                prepLabel = ""
                val raw = finalRaw.ifBlank { streamed.ifBlank { "ERROR: ${prepError ?: "No native output captured."}" } }
                val finalAnalysis = RootLogParser.analyze(raw, false, finishExit ?: if (prepError != null) 1 else null)
                val verified = finalAnalysis.evidence.verified
                sessionVerified = verified
                val explanation = when {
                    prepError != null && finalRaw.isBlank() -> "Controller preparation failed before native execution: $prepError"
                    verified -> "uid 0 · clean gid · full effective capabilities · ROOT_APP_OK · AUTO_RC=0 · NATIVE_RC=0"
                    else -> finalAnalysis.failureExplanation ?: "Root was NOT verified. Reboot before another attempt."
                }
                val record = RunRecord(
                    id = startedAt, timestamp = startedAt, durationMs = elapsedMs, verified = verified,
                    title = if (verified) "Root session verified" else if (prepError != null && finalRaw.isBlank()) "Preparation failed" else "Not verified",
                    explanation = explanation, nativeRc = finalAnalysis.nativeRc, versionName = BuildConfig.VERSION_NAME, payloadLabel = "2a934e5 · 63.4 KB", log = raw,
                )
                finalRaw = raw
                runs = RunHistoryStore.append(context, record)
                RunHistoryStore.clearPending(context)
                screen = if (verified) AppScreen.LIVE else AppScreen.RECOVERY
            }
        }

        fun rebootDevice() {
            if (!bridgeGranted) return
            scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { ShizukuController.exec(arrayOf("sh", "-c", "reboot")); true }.getOrDefault(false) }
                Toast.makeText(context, if (ok) "Reboot requested through Shizuku." else "Could not request reboot. Reboot manually.", Toast.LENGTH_LONG).show()
            }
        }

        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.background, if (darkTheme) Color(0xFF1B1222) else Color(0xFFFFF5FC))))) {
            Scaffold(containerColor = Color.Transparent, bottomBar = { if (screen in BottomDestinations) BloomDock(screen) { screen = it } }) { inner ->
                Column(Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    when (screen) {
                        AppScreen.HOME -> HomeScreen(colors, compatible, bridgeGranted, running, analysis, sessionVerified, runs.firstOrNull(), offlineReport, runs, { screen = it }, { showRunConfirm = true }, { showRebootConfirm = true }, {
                            if (bridgeRunning) ShizukuController.requestPermission { scope.launch(Dispatchers.Main) { refreshBridge() } } else refreshBridge()
                        }, bridgeRunning, selectedActionIds, { id -> if (!running && !sessionVerified) selectedActionIds = if (id in selectedActionIds) selectedActionIds - id else selectedActionIds + id }, RootActionEvidenceParser.parse(finalRaw.ifBlank { runs.firstOrNull()?.log.orEmpty() }, selectedActionIds))
                        AppScreen.LIVE -> LiveScreen(colors, running, analysis, sessionVerified, elapsedMs, if (running) liveRaw else finalRaw.ifBlank { streamed }, { showRunConfirm = true }, { showRebootConfirm = true }, compatible, bridgeGranted, prepLabel, { screen = AppScreen.RECOVERY })
                        AppScreen.CHECKS -> ChecksScreen(colors, offlineReport, checksLoading, bridgeGranted) { refreshChecks() }
                        AppScreen.INTEGRITY -> IntegrityScreen(colors, offlineReport, strongBoxAdvertised, attestation, { screen = detailReturn }, { detailReturn = screen; screen = AppScreen.SETTINGS }, { refreshChecks() })
                        AppScreen.HISTORY -> HistoryScreen(colors, runs, { RunHistoryStore.clear(context); runs = emptyList() }, { screen = AppScreen.HOME })
                        AppScreen.SETTINGS -> SettingsScreen(colors, themeMode, { mode -> themeMode = mode; prefs.edit().putString("theme", mode.name).apply() }, bridgeStatus, bridgeGranted, BuildConfig.VERSION_NAME, BuildConfig.DEBUG, runs.size, offlineReport, pollingEnabled, { enabled -> pollingEnabled = enabled; prefs.edit().putBoolean("polling", enabled).apply() }, { runCatching { uriHandler.openUri("https://github.com/skyzea1/poco-f4-nobl-root/releases/latest") }.onFailure { Toast.makeText(context, "Could not open release page", Toast.LENGTH_SHORT).show() } }, attestation) { detailReturn = AppScreen.SETTINGS; screen = AppScreen.INTEGRITY }
                        AppScreen.RECOVERY -> RecoveryScreen(colors, runs.firstOrNull(), sessionVerified, bridgeGranted, { screen = AppScreen.HOME }, { screen = AppScreen.HISTORY }, { showRebootConfirm = true })
                    }
                }
            }
        }
        if (showRunConfirm) AlertDialog(
            onDismissRequest = { showRunConfirm = false }, title = { Text("Run temporary root?") },
            text = { Text("Experimental kernel research tool for your own POCO F4 only.\n\n• The native chain can panic and reboot the phone.\n• Root is temporary and memory-only; reboot restores stock.\n• Keep the phone charged, back up important data and do not unplug during a run.\n• Never blind-retry after a panic. Inspect the saved trace first.\n\nRun only on a fresh Enforcing boot with Shizuku permission granted.") },
            confirmButton = { TextButton(onClick = { showRunConfirm = false; startRun() }) { Text("Run temporary root") } }, dismissButton = { TextButton(onClick = { showRunConfirm = false }) { Text("Cancel") } },
        )
        if (showRebootConfirm) AlertDialog(
            onDismissRequest = { showRebootConfirm = false }, title = { Text("Reboot the phone?") },
            text = { Text("A reboot clears temporary root and restores stock state. Save anything important first. RootMyPoco will request the reboot through Shizuku.") },
            confirmButton = { TextButton(onClick = { showRebootConfirm = false; rebootDevice() }) { Text("Reboot now") } }, dismissButton = { TextButton(onClick = { showRebootConfirm = false }) { Text("Cancel") } },
        )
    }
}
