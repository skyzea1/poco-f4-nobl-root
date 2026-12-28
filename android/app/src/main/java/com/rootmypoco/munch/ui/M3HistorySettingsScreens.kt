package com.rootmypoco.munch.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.rootmypoco.munch.ReliabilityStats
import com.rootmypoco.munch.RunRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTimestamp(ms: Long): String = SimpleDateFormat("MMM d · HH:mm:ss", Locale.getDefault()).format(Date(ms))
private fun formatDuration(ms: Long): String = if (ms < 60_000) "%.1f s".format(ms / 1000.0) else "%d m %02d s".format(ms / 60_000, (ms / 1000) % 60)

@Composable
fun HistoryScreen(
    widthClass: WindowWidthClass,
    innerPadding: PaddingValues,
    runs: List<RunRecord>,
    selectedRunId: Long?,
    onSelectRun: (Long) -> Unit,
    onCopyTrace: (String) -> Unit,
    onClearHistory: () -> Unit,
    onGoToSession: () -> Unit,
) {
    val hPad = screenHorizontalPadding(widthClass)
    val bottomClearance = if (widthClass == WindowWidthClass.COMPACT) 88.dp else 24.dp
    val shot = LocalLongShot.current
    val shotLayer = rememberGraphicsLayer()
    DisposableEffect(shotLayer) { shot.layer = shotLayer; onDispose { if (shot.layer === shotLayer) shot.layer = null } }
    var confirmClear by remember { mutableStateOf(false) }

    if (runs.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = hPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, padding = 20.dp) {
                Text("No runs recorded yet", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "After a native attempt, its verdict, explanation, and durable trace appear here. Only the latest eight records stay on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(onClick = onGoToSession) { Text("Go to Session") }
            }
        }
        return
    }

    val selected = runs.firstOrNull { it.id == selectedRunId } ?: runs.first()
    val selectedIndex = runs.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)

    if (widthClass != WindowWidthClass.COMPACT) {
        // Canonical List-Detail Pane on Medium & Expanded
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = hPad, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier.weight(0.95f).verticalScroll(rememberScrollState()).padding(bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HistoryListPane(runs = runs, selectedId = selected.id, onSelectRun = onSelectRun, onRequestClear = { confirmClear = true })
            }
            Column(
                modifier = Modifier.weight(1.05f).verticalScroll(rememberScrollState()).padding(bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HistoryDetailPane(run = selected, index = selectedIndex, onCopyTrace = onCopyTrace)
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .recordLongShot(shotLayer)
                .padding(horizontal = hPad)
                .padding(top = 16.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HistoryListPane(runs = runs, selectedId = selected.id, onSelectRun = onSelectRun, onRequestClear = { confirmClear = true })
            HistoryDetailPane(run = selected, index = selectedIndex, onCopyTrace = onCopyTrace)
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear local run history?") },
            text = { Text("This removes the ${runs.size} saved run records and logs from this device. It does not touch the native trace in /data/local/tmp.") },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClearHistory() }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Keep") }
            },
        )
    }
}

@Composable
private fun HistoryListPane(
    runs: List<RunRecord>,
    selectedId: Long,
    onSelectRun: (Long) -> Unit,
    onRequestClear: () -> Unit,
) {
    val sem = M3SemanticTheme.colors
    val summary = ReliabilityStats.summarize(runs)

    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, spacing = 10.dp) {
        Text("OBSERVED RELIABILITY · THIS DEVICE ONLY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ReliabilityMetric("RECORDED", "${summary.recorded}", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
            ReliabilityMetric("VERIFIED", "${summary.verifiedPercent}%", sem.success, Modifier.weight(1f))
            ReliabilityMetric("INTERRUPTED*", "${summary.interrupted}", sem.warning, Modifier.weight(1f))
        }
        Text(
            "Descriptive local history only. *Interrupted = controller recorded a start but no completion before the app stopped; panic/reboot is suspected, not confirmed. Small samples are not a stable reliability rate.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, spacing = 6.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("SAVED RUNS (${runs.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            TextButton(onClick = onRequestClear) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear")
            }
        }
        runs.forEachIndexed { idx, run ->
            val active = run.id == selectedId
            Surface(
                onClick = { onSelectRun(run.id) },
                shape = MaterialTheme.shapes.medium,
                color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ListItem(
                    leadingContent = {
                        Icon(
                            imageVector = if (run.verified) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (run.verified) sem.success else MaterialTheme.colorScheme.error,
                        )
                    },
                    headlineContent = { Text(if (run.verified) "Root verified" else run.title.ifBlank { "Not verified" }, style = MaterialTheme.typography.titleSmall) },
                    supportingContent = { Text("${formatTimestamp(run.timestamp)} · ${formatDuration(run.durationMs)} · ${run.connection}", style = MaterialTheme.typography.bodySmall) },
                    trailingContent = { Text("#${idx + 1}", style = MaterialTheme.typography.labelMedium) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryDetailPane(
    run: RunRecord,
    index: Int,
    onCopyTrace: (String) -> Unit,
) {
    val sem = M3SemanticTheme.colors
    val cardBg = if (run.verified) sem.successContainer else MaterialTheme.colorScheme.errorContainer
    val cardFg = if (run.verified) sem.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer

    M3SectionCard(containerColor = cardBg, contentColor = cardFg, padding = 18.dp, spacing = 10.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            M3StatusPill("RUN %02d · %s".format(index + 1, formatTimestamp(run.timestamp).uppercase()), cardFg.copy(alpha = 0.14f), cardFg)
            Spacer(Modifier.weight(1f))
            M3StatusPill(if (run.verified) "COMPLETE" else "REVIEW", cardFg.copy(alpha = 0.14f), cardFg)
        }
        Text(if (run.verified) "Root verified" else run.title.ifBlank { "Not verified" }, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = run.explanation.ifBlank { if (run.verified) "Direct native evidence passed every check." else "Inspect the durable trace before retrying." },
            style = MaterialTheme.typography.bodyMedium,
        )
        if (run.verified) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("uid 0", "clean gid", "full caps", "ROOT_APP_OK", "AUTO_RC=0", "NATIVE_RC=0").forEach { chip ->
                    M3StatusPill("✓ $chip", cardFg.copy(alpha = 0.14f), cardFg)
                }
            }
            Surface(shape = MaterialTheme.shapes.medium, color = cardFg.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Ours — this run only.", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "Verified root belongs to RootMyPoco's temporary native child. It is not persistent compromise; reboot clears it.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        M3KeyValueGrid(
            entries = listOf(
                "Elapsed" to formatDuration(run.durationMs),
                "NATIVE_RC" to (run.nativeRc?.toString() ?: "—"),
                "Version" to run.versionName,
                "Payload" to run.payloadLabel,
                "Connection" to run.connection,
            ),
            cellContainerColor = cardFg.copy(alpha = 0.1f),
            labelColor = cardFg.copy(alpha = 0.78f),
            valueColor = cardFg,
        )
    }

    MonospaceLogCard(
        title = "DURABLE TRACE · RUN %02d".format(index + 1),
        statusText = if (run.verified) "VERIFIED" else "REVIEW",
        log = run.log,
        placeholder = "No output captured.",
        onCopy = if (run.log.isNotBlank()) ({ onCopyTrace(run.log) }) else null,
    )
}

@Composable
private fun ReliabilityMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.2.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    widthClass: WindowWidthClass,
    innerPadding: PaddingValues,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    bridgeStatus: String,
    bridgeGranted: Boolean,
    onGrantBridge: () -> Unit,
    pollingEnabled: Boolean,
    onPollingChange: (Boolean) -> Unit,
    versionName: String,
    debugBuild: Boolean,
    runsCount: Int,
    onCheckUpdates: () -> Unit,
    ghEnabled: Boolean,
    onGhEnabledChange: (Boolean) -> Unit,
    ghRepo: String,
    onGhRepoChange: (String) -> Unit,
    ghPath: String,
    onGhPathChange: (String) -> Unit,
    ghToken: String,
    onGhTokenChange: (String) -> Unit,
    ghStatus: String,
    onGhSyncNow: () -> Unit,
) {
    val hPad = screenHorizontalPadding(widthClass)
    val bottomClearance = 24.dp
    val shot = LocalLongShot.current
    val shotLayer = rememberGraphicsLayer()
    DisposableEffect(shotLayer) { shot.layer = shotLayer; onDispose { if (shot.layer === shotLayer) shot.layer = null } }

    if (widthClass == WindowWidthClass.EXPANDED) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = hPad, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AppearanceSettingsCard(themeMode, onThemeMode, dynamicColor, onDynamicColorChange)
                SafetySettingsCard(bridgeStatus, bridgeGranted, onGrantBridge, pollingEnabled, onPollingChange)
                GitHubSyncSettingsCard(ghEnabled, onGhEnabledChange, ghRepo, onGhRepoChange, ghPath, onGhPathChange, ghToken, onGhTokenChange, ghStatus, onGhSyncNow)
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BuildIdentitySettingsCard(versionName, debugBuild, runsCount, onCheckUpdates)
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .recordLongShot(shotLayer)
                .padding(horizontal = hPad)
                .padding(top = 16.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppearanceSettingsCard(themeMode, onThemeMode, dynamicColor, onDynamicColorChange)
            SafetySettingsCard(bridgeStatus, bridgeGranted, onGrantBridge, pollingEnabled, onPollingChange)
            GitHubSyncSettingsCard(ghEnabled, onGhEnabledChange, ghRepo, onGhRepoChange, ghPath, onGhPathChange, ghToken, onGhTokenChange, ghStatus, onGhSyncNow)
            BuildIdentitySettingsCard(versionName, debugBuild, runsCount, onCheckUpdates)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceSettingsCard(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, spacing = 12.dp) {
        Text("APPEARANCE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = mode == themeMode,
                    onClick = { onThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = ThemeMode.entries.size),
                ) {
                    Text(mode.label)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ListItem(
            headlineContent = { Text("Material You dynamic color", style = MaterialTheme.typography.titleSmall) },
            supportingContent = { Text("Match system wallpaper tones on Android 13+; off uses M3 Expressive Violet.", style = MaterialTheme.typography.bodySmall) },
            trailingContent = { Switch(checked = dynamicColor, onCheckedChange = onDynamicColorChange) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun SafetySettingsCard(
    bridgeStatus: String,
    bridgeGranted: Boolean,
    onGrantBridge: () -> Unit,
    pollingEnabled: Boolean,
    onPollingChange: (Boolean) -> Unit,
) {
    val sem = M3SemanticTheme.colors
    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, spacing = 4.dp) {
        Text("SAFEGUARDS & BRIDGE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        ListItem(
            headlineContent = { Text("Fresh Enforcing boot gate", style = MaterialTheme.typography.titleSmall) },
            supportingContent = { Text("Native preflight checks exact kernel, shell uid 2000, Enforcing SELinux, and this-boot marker.", style = MaterialTheme.typography.bodySmall) },
            trailingContent = { M3StatusPill("LOCKED ON", sem.successContainer, sem.onSuccessContainer) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ListItem(
            headlineContent = { Text("Dual payload SHA-256 verification", style = MaterialTheme.typography.titleSmall) },
            supportingContent = { Text("Bundled asset and staged on-device helper must both match pinned digest before execution.", style = MaterialTheme.typography.bodySmall) },
            trailingContent = { M3StatusPill("LOCKED ON", sem.successContainer, sem.onSuccessContainer) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ListItem(
            headlineContent = { Text("Memory-only temporary root", style = MaterialTheme.typography.titleSmall) },
            supportingContent = { Text("No partition or boot image written; reboot restores stock state.", style = MaterialTheme.typography.bodySmall) },
            trailingContent = { M3StatusPill("ENFORCED", sem.successContainer, sem.onSuccessContainer) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ListItem(
            headlineContent = { Text("Privileged Shizuku bridge", style = MaterialTheme.typography.titleSmall) },
            supportingContent = { Text(bridgeStatus, style = MaterialTheme.typography.bodySmall) },
            trailingContent = {
                if (bridgeGranted) {
                    M3StatusPill("GRANTED", sem.successContainer, sem.onSuccessContainer)
                } else {
                    TextButton(onClick = onGrantBridge) { Text("Grant") }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ListItem(
            headlineContent = { Text("Live log polling · 1200 ms", style = MaterialTheme.typography.titleSmall) },
            supportingContent = {
                Text(
                    if (pollingEnabled) "Streams durable trace while active (safety watchdog always active)."
                    else "Final trace only for reliability A/B comparison (safety watchdog stays active at 2500 ms).",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            trailingContent = { Switch(checked = pollingEnabled, onCheckedChange = onPollingChange) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun GitHubSyncSettingsCard(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    repo: String,
    onRepoChange: (String) -> Unit,
    path: String,
    onPathChange: (String) -> Unit,
    token: String,
    onTokenChange: (String) -> Unit,
    status: String,
    onSyncNow: () -> Unit,
) {
    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, spacing = 10.dp) {
        Text("GITHUB HISTORY SYNC", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        ListItem(
            headlineContent = { Text("Auto-upload history after each run", style = MaterialTheme.typography.titleSmall) },
            supportingContent = { Text("Uploads the run archive to the repository below so it survives a reinstall and can be diagnosed from GitHub. Requires a fine-grained token with Contents: read/write.", style = MaterialTheme.typography.bodySmall) },
            trailingContent = { Switch(checked = enabled, onCheckedChange = onEnabledChange) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
        OutlinedTextField(
            value = repo, onValueChange = onRepoChange, singleLine = true,
            label = { Text("Repository (owner/name)") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = path, onValueChange = onPathChange, singleLine = true,
            label = { Text("File path in repo") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = token, onValueChange = onTokenChange, singleLine = true,
            label = { Text("GitHub token (Contents: read/write)") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
        )
        if (status.isNotBlank()) {
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(onClick = onSyncNow, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sync history to GitHub now")
        }
    }
}

@Composable
private fun BuildIdentitySettingsCard(
    versionName: String,
    debugBuild: Boolean,
    runsCount: Int,
    onCheckUpdates: () -> Unit,
) {
    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, spacing = 12.dp) {
        Text("PAYLOAD & BUILD IDENTITY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        M3KeyValueGrid(
            entries = listOf(
                "App version" to "v$versionName",
                "Payload build" to "2a934e5 · 63.4 KB",
                "Payload SHA-256" to "6337bc73…b37377",
                "Signer" to if (debugBuild) "debug · disposable" else "6a4a3181…fa0d",
                "Updates" to "Manual · GitHub releases",
                "Min Android" to "13 · API 33",
            ),
        )
        Text("Local run archive · $runsCount saved on this device", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = onCheckUpdates, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Check releases on GitHub")
        }
    }
    Text(
        text = "Experimental temporary in-memory kernel research tool for POCO F4 (munch) only. Root is lost on reboot, no partition is modified, and GPL-2.0-only upstream research attributions are documented in NOTICE. INTERNET permission is used only for the optional GitHub history sync you enable in Settings; nothing is uploaded unless you turn it on and provide a token.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
