package com.rootmypoco.munch.ui

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import com.rootmypoco.munch.BuildConfig
import com.rootmypoco.munch.CheckTone
import com.rootmypoco.munch.ConnectionInfo
import com.rootmypoco.munch.EXPECTED_KERNEL
import com.rootmypoco.munch.EXPECTED_SHA256
import com.rootmypoco.munch.KSU_SHA256
import com.rootmypoco.munch.KSU_SETUP_SHA256
import com.rootmypoco.munch.KSU_REMOTE_PATH
import com.rootmypoco.munch.KSU_SETUP_REMOTE_PATH
import com.rootmypoco.munch.KSUD_REMOTE_PATH
import com.rootmypoco.munch.KSUD_SHA256
import com.rootmypoco.munch.KSUD_URL
import com.rootmypoco.munch.KSU_MANAGER_APK_SHA256
import com.rootmypoco.munch.KSU_MANAGER_REMOTE_PATH
import com.rootmypoco.munch.KSU_MANAGER_SIG_SHA256
import com.rootmypoco.munch.KSU_MANAGER_SIG_SIZE
import com.rootmypoco.munch.KSU_MANAGER_URL
import com.rootmypoco.munch.KsuArtifacts
import com.rootmypoco.munch.GitHubSync
import com.rootmypoco.munch.KeyAttestationProbe
import com.rootmypoco.munch.KeyAttestationResult
import com.rootmypoco.munch.OfflineChecksRunner
import com.rootmypoco.munch.OfflineReport
import com.rootmypoco.munch.PendingRun
import com.rootmypoco.munch.REMOTE_PATH
import com.rootmypoco.munch.RootActionEvidenceParser
import com.rootmypoco.munch.RootActions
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

private const val SETTINGS_PREFS = "rootmypoco.settings.v1"

@Composable
fun RootMyPocoApp() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val prefs = remember { context.getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE) }

    var themeMode by remember {
        mutableStateOf(
            runCatching { ThemeMode.valueOf(prefs.getString("theme", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name) }
                .getOrDefault(ThemeMode.SYSTEM),
        )
    }
    var dynamicColor by remember { mutableStateOf(prefs.getBoolean("dynamic_color", true)) }
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    RootMyPocoTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }
        fun showNotice(message: String) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
            }
        }

        var destination by remember { mutableStateOf(M3Destination.SESSION) }
        var diagnosticsTab by remember { mutableStateOf(DiagnosticsTab.CHECKS) }
        var selectedRunId by remember { mutableStateOf<Long?>(null) }
        var searchQuery by remember { mutableStateOf("") }
        var showRecoverySheet by remember { mutableStateOf(false) }

        val kernel = remember { System.getProperty("os.version") ?: "unknown" }
        val compatible = remember { Build.DEVICE == "munch" && kernel == EXPECTED_KERNEL }
        val strongBoxAdvertised = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE) }

        var bridgeRunning by remember { mutableStateOf(false) }
        var bridgeGranted by remember { mutableStateOf(false) }
        fun refreshBridge() {
            bridgeRunning = ShizukuController.isRunning()
            bridgeGranted = ShizukuController.isGranted()
        }
        val bridgeStatus = when {
            !bridgeRunning -> "Not running — start Shizuku first"
            bridgeGranted -> "Running — permission granted"
            else -> "Running — permission not granted"
        }
        LaunchedEffect(Unit) { while (isActive) { refreshBridge(); delay(1500) } }

        var runs by remember { mutableStateOf(RunHistoryStore.recoverInterrupted(context)) }
        var runConnection by remember { mutableStateOf(ConnectionInfo.UNKNOWN) }
        val ghCfg = remember { GitHubSync.loadConfig(context) }
        var ghEnabled by remember { mutableStateOf(ghCfg.enabled) }
        var ghRepo by remember { mutableStateOf(ghCfg.repo) }
        var ghPath by remember { mutableStateOf(ghCfg.path) }
        var ghToken by remember { mutableStateOf(ghCfg.token) }
        var ghStatus by remember { mutableStateOf(GitHubSync.lastStatus(context)) }
        fun saveGh(enabled: Boolean, repo: String, path: String, token: String) {
            GitHubSync.saveConfig(context, GitHubSync.Config(enabled, repo, path, token, ghCfg.branch))
        }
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
        var selectedActionIds by remember {
            mutableStateOf(
                if (prefs.contains("selected_actions")) {
                    val saved = prefs.getStringSet("selected_actions", emptySet()).orEmpty()
                    val valid = RootActions.optional.map { it.id }.toSet()
                    saved.filter { it in valid }.toSet()
                } else {
                    RootActions.defaultSelected
                },
            )
        }
        var pollingEnabled by remember { mutableStateOf(prefs.getBoolean("polling", true)) }
        var serverConfig by remember {
            mutableStateOf(
                PlayIntegrityServerConfig(
                    serverUrl = prefs.getString("pi_server_url", "").orEmpty(),
                    cloudProjectNumber = prefs.getString("pi_cloud_project", "").orEmpty(),
                ),
            )
        }
        var attestation by remember { mutableStateOf<KeyAttestationResult?>(null) }

        LaunchedEffect(Unit) { attestation = withContext(Dispatchers.IO) { KeyAttestationProbe.run() } }

        val liveRaw = if (running) {
            buildString {
                append(streamed)
                if (trace.isNotBlank()) append("\n--- DURABLE TRACE ---\n").append(trace)
            }
        } else {
            finalRaw.ifBlank { streamed }
        }
        val analysis = RootLogParser.analyze(liveRaw, running, if (!running && finalRaw.isNotBlank()) finishExit else null)

        fun refreshDiagnostics() {
            if (checksLoading) return
            checksLoading = true
            scope.launch {
                val report = withContext(Dispatchers.IO) { OfflineChecksRunner.run(strongBoxAdvertised) }
                offlineReport = report
                checksLoading = false
            }
        }
        LaunchedEffect(bridgeGranted) { if (bridgeGranted && offlineReport?.available != true) refreshDiagnostics() }
        // Restore history mirrored in /data/local/tmp after an app update/reinstall wiped app-private prefs.
        LaunchedEffect(bridgeGranted) {
            if (bridgeGranted) {
                val restored = withContext(Dispatchers.IO) { RunHistoryStore.restoreFromMirror(context) }
                if (restored != null) runs = restored
                withContext(Dispatchers.IO) { RunHistoryStore.mirror(context, runs) }
            }
        }

        fun requestOrRefreshShizuku() {
            if (bridgeRunning) {
                ShizukuController.requestPermission {
                    scope.launch(Dispatchers.Main) {
                        refreshBridge()
                        showNotice(if (bridgeGranted) "Shizuku permission granted" else "Shizuku permission not granted")
                    }
                }
            } else {
                refreshBridge()
                showNotice("Start Shizuku first, then grant permission")
            }
        }

        fun startRun() {
            if (running || !compatible || !bridgeGranted) return
            val pendingId = System.currentTimeMillis()
            val connection = ConnectionInfo.detect()
            runConnection = connection
            val pending = PendingRun(pendingId, pendingId, BuildConfig.VERSION_NAME, "2a934e5 · 63.4 KB", connection)
            if (!RunHistoryStore.markStarted(context, pending)) {
                showNotice("Could not persist pending-run journal; refusing to run.")
                return
            }
            running = true
            sessionVerified = false
            startedAt = pendingId
            elapsedMs = 0L
            streamed = ""
            trace = ""
            finalRaw = ""
            finishExit = null
            prepLabel = "Verifying bundled payload…"
            destination = M3Destination.SESSION

            scope.launch {
                val ticker = launch {
                    while (isActive) {
                        elapsedMs = System.currentTimeMillis() - startedAt
                        delay(200)
                    }
                }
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
                        if ("ksu" in selectedActionIds) {
                            withContext(Dispatchers.Main) { prepLabel = "Staging KernelSU module through Shizuku…" }
                            val ksuBundled = context.assets.open("kernelsu.ko").use { sha256Hex(it.readBytes()) }
                            check(ksuBundled == KSU_SHA256) { "Bundled kernelsu.ko hash mismatch: ${ksuBundled.take(16)}…" }
                            context.assets.open("kernelsu.ko").use { input -> ShizukuController.writeFile(KSU_REMOTE_PATH, "644", input) }
                            val ksuRemote = ShizukuController.capture(arrayOf("sha256sum", KSU_REMOTE_PATH)).trim().substringBefore(' ')
                            check(ksuRemote.equals(KSU_SHA256, ignoreCase = true)) { "On-device kernelsu.ko hash mismatch: ${ksuRemote.take(16)}…" }
                            val setupBundled = context.assets.open("ksu_setup.sh").use { sha256Hex(it.readBytes()) }
                            check(setupBundled == KSU_SETUP_SHA256) { "Bundled ksu_setup.sh hash mismatch: ${setupBundled.take(16)}…" }
                            context.assets.open("ksu_setup.sh").use { input -> ShizukuController.writeFile(KSU_SETUP_REMOTE_PATH, "644", input) }
                            val setupRemote = ShizukuController.capture(arrayOf("sha256sum", KSU_SETUP_REMOTE_PATH)).trim().substringBefore(' ')
                            check(setupRemote.equals(KSU_SETUP_SHA256, ignoreCase = true)) { "On-device ksu_setup.sh hash mismatch: ${setupRemote.take(16)}…" }
                            withContext(Dispatchers.Main) { prepLabel = "Fetching KernelSU ksud + manager APK…" }
                            val ksud = KsuArtifacts.fetch(context, "ksud", KSUD_URL, KSUD_SHA256)
                            val managerApk = KsuArtifacts.fetch(context, "kernelsu-manager.apk", KSU_MANAGER_URL, KSU_MANAGER_APK_SHA256)
                            check(KsuArtifacts.verifyApkV2Signer(managerApk, KSU_MANAGER_SIG_SIZE, KSU_MANAGER_SIG_SHA256)) {
                                "Manager APK is not signed by the production KernelSU certificate"
                            }
                            withContext(Dispatchers.Main) { prepLabel = "Staging ksud + manager APK through Shizuku…" }
                            ShizukuController.writeFile(KSUD_REMOTE_PATH, "755", ksud.inputStream())
                            val ksudRemote = ShizukuController.capture(arrayOf("sha256sum", KSUD_REMOTE_PATH)).trim().substringBefore(' ')
                            check(ksudRemote.equals(KSUD_SHA256, ignoreCase = true)) { "On-device ksud hash mismatch: ${ksudRemote.take(16)}…" }
                            ShizukuController.writeFile(KSU_MANAGER_REMOTE_PATH, "644", managerApk.inputStream())
                            val managerRemote = ShizukuController.capture(arrayOf("sha256sum", KSU_MANAGER_REMOTE_PATH)).trim().substringBefore(' ')
                            check(managerRemote.equals(KSU_MANAGER_APK_SHA256, ignoreCase = true)) { "On-device manager APK hash mismatch: ${managerRemote.take(16)}…" }
                        }
                        withContext(Dispatchers.Main) { prepLabel = "Starting native orchestrator…" }
                        RootSessionRunner.run(RootActions.commandsFor(selectedActionIds), pollingEnabled) { event ->
                            withContext(Dispatchers.Main) {
                                when (event) {
                                    is RootSessionEvent.Stdout -> {
                                        streamed = streamed + event.line + "\n"
                                        if (prepLabel.isNotBlank() && event.line.isNotBlank()) prepLabel = ""
                                    }
                                    is RootSessionEvent.Trace -> trace = event.snapshot
                                    is RootSessionEvent.Finished -> {
                                        finalRaw = event.rawLog
                                        finishExit = event.exitCode
                                        prepLabel = ""
                                    }
                                }
                            }
                        }
                    } catch (t: Throwable) {
                        prepError = t.message ?: t.javaClass.simpleName
                    }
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
                    id = startedAt,
                    timestamp = startedAt,
                    durationMs = elapsedMs,
                    verified = verified,
                    title = if (verified) "Root session verified" else if (prepError != null && finalRaw.isBlank()) "Preparation failed" else "Not verified",
                    explanation = explanation,
                    nativeRc = finalAnalysis.nativeRc,
                    versionName = BuildConfig.VERSION_NAME,
                    payloadLabel = "2a934e5 · 63.4 KB",
                    log = raw,
                    connection = runConnection,
                )
                finalRaw = raw
                val updatedRuns = RunHistoryStore.append(context, record)
                runs = updatedRuns
                withContext(Dispatchers.IO) { RunHistoryStore.mirror(context, updatedRuns) }
                if (ghEnabled && ghToken.isNotBlank()) {
                    ghStatus = withContext(Dispatchers.IO) { GitHubSync.sync(context, updatedRuns, BuildConfig.VERSION_NAME) }
                }
                selectedRunId = record.id
                RunHistoryStore.clearPending(context)
                if (bridgeGranted) refreshDiagnostics()
                if (!verified) showRecoverySheet = true
                showNotice(if (verified) "Temporary root verified for this session" else "Run finished without verified root")
            }
        }

        fun rebootDevice() {
            if (!bridgeGranted) return
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching { ShizukuController.exec(arrayOf("sh", "-c", "reboot")); true }.getOrDefault(false)
                }
                showNotice(if (ok) "Reboot requested through Shizuku" else "Could not request reboot; reboot manually")
            }
        }

        val fabState = buildCanonicalFabState(
            running = running,
            sessionVerified = sessionVerified,
            compatible = compatible,
            bridgeGranted = bridgeGranted,
            onRequestRun = { showRunConfirm = true },
            onRequestReboot = { showRebootConfirm = true },
            onBlockedHint = {
                val msg = when {
                    !compatible -> "Unsupported device/kernel — execution is fail-closed"
                    !bridgeGranted -> "Start Shizuku and grant permission first"
                    else -> "Unavailable in current state"
                }
                showNotice(msg)
            },
        )

        val searchResults = remember(searchQuery, offlineReport, runs) {
            M3SearchEngine.search(searchQuery, offlineReport?.checks.orEmpty(), runs)
        }
        val flaggedChecksCount = offlineReport?.checks?.count { it.tone == CheckTone.WARN } ?: 0
        val deviceStatusLabel = when {
            !compatible -> "Unsupported"
            sessionVerified -> "Root active"
            bridgeGranted -> "munch · Ready"
            else -> "munch · Locked"
        }

        val longShot = remember { LongShotController() }
        CompositionLocalProvider(LocalLongShot provides longShot) {
        RootMyPocoScaffold(
            destination = destination,
            onSelectDestination = { destination = it },
            fabState = fabState,
            snackbarHostState = snackbarHostState,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            searchResults = searchResults,
            onSearchResultClick = { hit ->
                destination = hit.destination
                hit.diagnosticsTab?.let { diagnosticsTab = it }
                hit.runId?.let { selectedRunId = it }
            },
            sessionBadgeActive = running || sessionVerified,
            flaggedChecksCount = flaggedChecksCount,
            canRefreshDiagnostics = bridgeGranted,
            diagnosticsLoading = checksLoading,
            onRefreshDiagnostics = { refreshDiagnostics() },
            onSaveScreenshot = {
                scope.launch {
                    val layer = longShot.layer
                    if (layer == null) {
                        showNotice("Long screenshot not available on this screen")
                    } else {
                        val name = runCatching {
                            val bmp = layer.toImageBitmap().asAndroidBitmap()
                            withContext(Dispatchers.IO) { ScreenshotSaver.save(context, bmp, "long") }
                        }.getOrNull()
                        showNotice(if (name != null) "Saved Pictures/RootMyPoco/$name" else "Screenshot failed")
                    }
                }
            },
            deviceStatusLabel = deviceStatusLabel,
        ) { widthClass, innerPadding ->
            when (destination) {
                M3Destination.SESSION -> SessionScreen(
                    widthClass = widthClass,
                    innerPadding = innerPadding,
                    compatible = compatible,
                    bridgeRunning = bridgeRunning,
                    bridgeGranted = bridgeGranted,
                    running = running,
                    analysis = analysis,
                    sessionVerified = sessionVerified,
                    elapsedMs = elapsedMs,
                    prepLabel = prepLabel,
                    liveLog = if (running) liveRaw else finalRaw.ifBlank { streamed },
                    lastRun = runs.firstOrNull(),
                    offline = offlineReport,
                    serverConfig = serverConfig,
                    runsCount = runs.size,
                    selectedActions = selectedActionIds,
                    returnedActions = RootActionEvidenceParser.parse(finalRaw.ifBlank { runs.firstOrNull()?.log.orEmpty() }, selectedActionIds),
                    onToggleAction = { id ->
                        if (!running && !sessionVerified) {
                            val next = if (id in selectedActionIds) selectedActionIds - id else selectedActionIds + id
                            selectedActionIds = next
                            prefs.edit().putStringSet("selected_actions", next).apply()
                        }
                    },
                    onGrantShizuku = { requestOrRefreshShizuku() },
                    onOpenRecovery = { showRecoverySheet = true },
                    onOpenDiagnostics = { tab -> diagnosticsTab = tab; destination = M3Destination.DIAGNOSTICS },
                    onOpenHistory = { destination = M3Destination.HISTORY },
                    onCopyLog = { text ->
                        clipboard.setText(AnnotatedString(text))
                        showNotice("Trace copied to clipboard")
                    },
                )

                M3Destination.DIAGNOSTICS -> DiagnosticsScreen(
                    widthClass = widthClass,
                    innerPadding = innerPadding,
                    activeTab = diagnosticsTab,
                    onSelectTab = { diagnosticsTab = it },
                    report = offlineReport,
                    loading = checksLoading,
                    strongBoxAdvertised = strongBoxAdvertised,
                    attestation = attestation,
                    serverConfig = serverConfig,
                    onSaveServerConfig = { cfg ->
                        serverConfig = cfg
                        prefs.edit()
                            .putString("pi_server_url", cfg.serverUrl)
                            .putString("pi_cloud_project", cfg.cloudProjectNumber)
                            .apply()
                        showNotice(if (cfg.isConfigured) "Verification server saved locally" else "Verification server cleared")
                    },
                    onCopyJson = { json ->
                        clipboard.setText(AnnotatedString(json))
                        showNotice("Raw attestation JSON copied")
                    },
                )

                M3Destination.HISTORY -> HistoryScreen(
                    widthClass = widthClass,
                    innerPadding = innerPadding,
                    runs = runs,
                    selectedRunId = selectedRunId,
                    onSelectRun = { selectedRunId = it },
                    onCopyTrace = { text ->
                        clipboard.setText(AnnotatedString(text))
                        showNotice("Run trace copied to clipboard")
                    },
                    onClearHistory = {
                        RunHistoryStore.clear(context)
                        runs = emptyList()
                        selectedRunId = null
                        showNotice("Local run history cleared")
                    },
                    onGoToSession = { destination = M3Destination.SESSION },
                )

                M3Destination.SETTINGS -> SettingsScreen(
                    widthClass = widthClass,
                    innerPadding = innerPadding,
                    themeMode = themeMode,
                    onThemeMode = { mode ->
                        themeMode = mode
                        prefs.edit().putString("theme", mode.name).apply()
                    },
                    dynamicColor = dynamicColor,
                    onDynamicColorChange = { enabled ->
                        dynamicColor = enabled
                        prefs.edit().putBoolean("dynamic_color", enabled).apply()
                    },
                    bridgeStatus = bridgeStatus,
                    bridgeGranted = bridgeGranted,
                    onGrantBridge = { requestOrRefreshShizuku() },
                    pollingEnabled = pollingEnabled,
                    onPollingChange = { enabled ->
                        pollingEnabled = enabled
                        prefs.edit().putBoolean("polling", enabled).apply()
                    },
                    versionName = BuildConfig.VERSION_NAME,
                    debugBuild = BuildConfig.DEBUG,
                    runsCount = runs.size,
                    onCheckUpdates = {
                        runCatching { uriHandler.openUri("https://github.com/skyzea1/poco-f4-nobl-root/releases/latest") }
                            .onFailure { showNotice("Could not open GitHub releases page") }
                    },
                    ghEnabled = ghEnabled,
                    onGhEnabledChange = { v -> ghEnabled = v; saveGh(v, ghRepo, ghPath, ghToken) },
                    ghRepo = ghRepo,
                    onGhRepoChange = { v -> ghRepo = v; saveGh(ghEnabled, v, ghPath, ghToken) },
                    ghPath = ghPath,
                    onGhPathChange = { v -> ghPath = v; saveGh(ghEnabled, ghRepo, v, ghToken) },
                    ghToken = ghToken,
                    onGhTokenChange = { v -> ghToken = v; saveGh(ghEnabled, ghRepo, ghPath, v) },
                    ghStatus = ghStatus,
                    onGhSyncNow = {
                        scope.launch {
                            val snapshot = runs
                            val status = withContext(Dispatchers.IO) { GitHubSync.sync(context, snapshot, BuildConfig.VERSION_NAME) }
                            ghStatus = status
                            showNotice(status)
                        }
                    },
                )
            }
        }
        }

        if (showRecoverySheet) {
            RecoveryReportSheet(
                lastRun = runs.firstOrNull(),
                sessionVerified = sessionVerified,
                bridgeGranted = bridgeGranted,
                onDismiss = { showRecoverySheet = false },
                onOpenHistory = { destination = M3Destination.HISTORY },
                onRequestReboot = { showRebootConfirm = true },
            )
        }

        if (showRunConfirm) {
            AlertDialog(
                onDismissRequest = { showRunConfirm = false },
                title = { Text("Run temporary root?") },
                text = {
                    Text(
                        "Experimental kernel research tool for your own POCO F4 only.\n\n" +
                            "• The native chain can panic and reboot the phone.\n" +
                            "• Root is temporary and memory-only; reboot restores stock.\n" +
                            "• Keep the phone charged, back up important data and do not unplug during a run.\n" +
                            "• Never blind-retry after a panic. Inspect the saved trace first.\n\n" +
                            "Run only on a fresh Enforcing boot with Shizuku permission granted.",
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showRunConfirm = false; startRun() }) { Text("Run temporary root") }
                },
                dismissButton = {
                    TextButton(onClick = { showRunConfirm = false }) { Text("Cancel") }
                },
            )
        }

        if (showRebootConfirm) {
            AlertDialog(
                onDismissRequest = { showRebootConfirm = false },
                title = { Text("Reboot the phone?") },
                text = { Text("A reboot clears temporary root and restores stock state. Save anything important first. RootMyPoco will request the reboot through Shizuku.") },
                confirmButton = {
                    TextButton(onClick = { showRebootConfirm = false; rebootDevice() }) { Text("Reboot now") }
                },
                dismissButton = {
                    TextButton(onClick = { showRebootConfirm = false }) { Text("Cancel") }
                },
            )
        }
    }
}