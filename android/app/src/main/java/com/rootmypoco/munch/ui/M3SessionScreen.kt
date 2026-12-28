package com.rootmypoco.munch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rootmypoco.munch.BuildConfig
import com.rootmypoco.munch.CheckTone
import com.rootmypoco.munch.OfflineReport
import com.rootmypoco.munch.ReturnedActionEvidence
import com.rootmypoco.munch.RootActions
import com.rootmypoco.munch.RootAnalysis
import com.rootmypoco.munch.RunRecord
import com.rootmypoco.munch.StepState
import com.rootmypoco.munch.TimelineStep

private fun formatElapsed(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(total / 60, total % 60)
}

@Composable
fun SessionScreen(
    widthClass: WindowWidthClass,
    innerPadding: PaddingValues,
    compatible: Boolean,
    bridgeRunning: Boolean,
    bridgeGranted: Boolean,
    running: Boolean,
    analysis: RootAnalysis,
    sessionVerified: Boolean,
    elapsedMs: Long,
    prepLabel: String,
    liveLog: String,
    lastRun: RunRecord?,
    offline: OfflineReport?,
    serverConfig: PlayIntegrityServerConfig,
    runsCount: Int,
    selectedActions: Set<String>,
    returnedActions: List<ReturnedActionEvidence>,
    onToggleAction: (String) -> Unit,
    onGrantShizuku: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenDiagnostics: (DiagnosticsTab) -> Unit,
    onOpenHistory: () -> Unit,
    onCopyLog: (String) -> Unit,
) {
    val hPad = screenHorizontalPadding(widthClass)
    val bottomClearance = if (widthClass == WindowWidthClass.COMPACT) 88.dp else 24.dp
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
                modifier = Modifier
                    .weight(1.05f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SessionPrimaryPane(
                    compatible = compatible,
                    bridgeRunning = bridgeRunning,
                    bridgeGranted = bridgeGranted,
                    running = running,
                    analysis = analysis,
                    sessionVerified = sessionVerified,
                    elapsedMs = elapsedMs,
                    prepLabel = prepLabel,
                    lastRun = lastRun,
                    offline = offline,
                    serverConfig = serverConfig,
                    runsCount = runsCount,
                    selectedActions = selectedActions,
                    returnedActions = returnedActions,
                    onToggleAction = onToggleAction,
                    onGrantShizuku = onGrantShizuku,
                    onOpenRecovery = onOpenRecovery,
                    onOpenDiagnostics = onOpenDiagnostics,
                    onOpenHistory = onOpenHistory,
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SessionSupportingPane(
                    running = running,
                    analysis = analysis,
                    sessionVerified = sessionVerified,
                    liveLog = liveLog,
                    onCopyLog = onCopyLog,
                )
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
            SessionPrimaryPane(
                compatible = compatible,
                bridgeRunning = bridgeRunning,
                bridgeGranted = bridgeGranted,
                running = running,
                analysis = analysis,
                sessionVerified = sessionVerified,
                elapsedMs = elapsedMs,
                prepLabel = prepLabel,
                lastRun = lastRun,
                offline = offline,
                serverConfig = serverConfig,
                runsCount = runsCount,
                selectedActions = selectedActions,
                returnedActions = returnedActions,
                onToggleAction = onToggleAction,
                onGrantShizuku = onGrantShizuku,
                onOpenRecovery = onOpenRecovery,
                onOpenDiagnostics = onOpenDiagnostics,
                onOpenHistory = onOpenHistory,
            )
            SessionSupportingPane(
                running = running,
                analysis = analysis,
                sessionVerified = sessionVerified,
                liveLog = liveLog,
                onCopyLog = onCopyLog,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionPrimaryPane(
    compatible: Boolean,
    bridgeRunning: Boolean,
    bridgeGranted: Boolean,
    running: Boolean,
    analysis: RootAnalysis,
    sessionVerified: Boolean,
    elapsedMs: Long,
    prepLabel: String,
    lastRun: RunRecord?,
    offline: OfflineReport?,
    serverConfig: PlayIntegrityServerConfig,
    runsCount: Int,
    selectedActions: Set<String>,
    returnedActions: List<ReturnedActionEvidence>,
    onToggleAction: (String) -> Unit,
    onGrantShizuku: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenDiagnostics: (DiagnosticsTab) -> Unit,
    onOpenHistory: () -> Unit,
) {
    val sem = M3SemanticTheme.colors
    val heroContainer = when {
        !compatible -> MaterialTheme.colorScheme.errorContainer
        sessionVerified -> sem.successContainer
        running -> MaterialTheme.colorScheme.primaryContainer
        analysis.failureExplanation != null -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val heroContent = when {
        !compatible -> MaterialTheme.colorScheme.onErrorContainer
        sessionVerified -> sem.onSuccessContainer
        running -> MaterialTheme.colorScheme.onPrimaryContainer
        analysis.failureExplanation != null -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val heroTitle = when {
        running -> if (prepLabel.isNotBlank()) prepLabel else analysis.currentPhase
        sessionVerified -> "Temporary root active"
        analysis.failureExplanation != null -> "Last run not verified"
        lastRun?.verified == true -> "Last run verified"
        compatible -> "Ready for a clean run"
        else -> "Unsupported device"
    }
    val heroSub = when {
        running -> "Stay connected and do not unplug or start another run. Root stays in memory only."
        sessionVerified -> "Verified inside this boot's native child. Reboot clears root and restores stock state."
        analysis.failureExplanation != null -> analysis.failureExplanation
        lastRun?.verified == true -> "A prior run recorded verified evidence. Temporary root is cleared on every reboot."
        compatible && bridgeGranted -> "Exact POCO F4 munch profile matched. Use the Run root button to start staged execution."
        compatible -> "Start Shizuku and grant RootMyPoco permission to enable staged execution."
        else -> "Fail-closed build: refuses to run on anything except munch with kernel 4.19.157-perf-g1f9b135a6fcc."
    }

    M3SectionCard(containerColor = heroContainer, contentColor = heroContent, padding = 20.dp, spacing = 12.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            M3StatusPill(
                text = when {
                    running -> "STREAMING · ${formatElapsed(elapsedMs)}"
                    sessionVerified -> "VERIFIED THIS RUN"
                    !compatible -> "FAIL-CLOSED"
                    bridgeGranted -> "BRIDGE READY"
                    else -> "SHIZUKU NEEDED"
                },
                containerColor = heroContent.copy(alpha = 0.14f),
                contentColor = heroContent,
            )
            Spacer(Modifier.weight(1f))
            Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall, color = heroContent.copy(alpha = 0.78f))
        }
        Text(heroTitle, style = MaterialTheme.typography.headlineMedium, color = heroContent)
        Text(heroSub, style = MaterialTheme.typography.bodyMedium, color = heroContent.copy(alpha = 0.9f))

        if (running || analysis.finished || sessionVerified) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                analysis.steps.forEach { step ->
                    val segColor = when (step.state) {
                        StepState.DONE -> sem.success
                        StepState.ACTIVE -> MaterialTheme.colorScheme.primary
                        StepState.FAILED -> MaterialTheme.colorScheme.error
                        StepState.PENDING -> heroContent.copy(alpha = 0.2f)
                    }
                    Box(Modifier.weight(1f).height(6.dp).background(segColor, CircleShape))
                }
            }
        }

        if (sessionVerified) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                M3StatusPill("MEMORY ONLY", heroContent.copy(alpha = 0.14f), heroContent)
                M3StatusPill("uid 0 · clean gid", heroContent.copy(alpha = 0.14f), heroContent)
                M3StatusPill("full effective caps", heroContent.copy(alpha = 0.14f), heroContent)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!bridgeGranted) {
                FilledTonalButton(onClick = onGrantShizuku, enabled = !running) {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (bridgeRunning) "Grant Shizuku" else "Refresh Shizuku")
                }
            }
            if (lastRun != null || sessionVerified) {
                OutlinedButton(onClick = onOpenRecovery) {
                    Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Recovery report")
                }
            }
        }
    }

    // Concise 4-tile status overview linking cleanly to Diagnostics (Checks / Integrity) and History
    val checks = offline?.checks.orEmpty()
    val goodChecks = checks.count { it.tone == CheckTone.GOOD }
    val hw = offline?.hardware
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatusOverviewTile(
            modifier = Modifier.weight(1f),
            label = "OFFLINE CHECKS",
            value = if (checks.isEmpty()) "Not scanned" else "$goodChecks/${checks.size} clear",
            supporting = "Shell-visible scan",
            onClick = { onOpenDiagnostics(DiagnosticsTab.CHECKS) },
        )
        StatusOverviewTile(
            modifier = Modifier.weight(1f),
            label = "HARDWARE PROOF",
            value = when {
                hw == null -> "Inspect"
                hw.lockedSignals -> "Locked"
                else -> "Review"
            },
            supporting = "Boot · verity · TEE",
            onClick = { onOpenDiagnostics(DiagnosticsTab.INTEGRITY) },
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatusOverviewTile(
            modifier = Modifier.weight(1f),
            label = "RUN ARCHIVE",
            value = "$runsCount saved",
            supporting = "Local history only",
            onClick = onOpenHistory,
        )
        val configuredHost = serverConfig.serverUrl
            .removePrefix("https://")
            .removePrefix("HTTPS://")
            .substringBefore('/')
        StatusOverviewTile(
            modifier = Modifier.weight(1f),
            label = "PLAY INTEGRITY",
            value = if (serverConfig.isConfigured) "Saved · offline" else "Not configured",
            supporting = if (serverConfig.isConfigured) configuredHost.ifBlank { "Server saved" } else "Server required",
            onClick = { onOpenDiagnostics(DiagnosticsTab.INTEGRITY) },
        )
    }

    // Bounded root-session actions (collapsible optional toggles before run; returned evidence after verified run)
    if (!sessionVerified) {
        var actionsExpanded by remember { mutableStateOf(false) }
        M3SectionCard(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            spacing = 8.dp,
            onClick = { actionsExpanded = !actionsExpanded },
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("OPTIONAL ROOT-CHILD DIAGNOSTICS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "${selectedActions.size} of ${RootActions.optional.size} selected · none required for root verification",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (actionsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (actionsExpanded) "Collapse optional diagnostics" else "Expand optional diagnostics",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (actionsExpanded) {
                Text(
                    "Core root proof (id, getenforce, Uid/Gid/CapEff, ROOT_APP_OK) always runs automatically. Tick any extra read-only commands to run inside the temporary root child before it exits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                RootActions.optional.forEachIndexed { idx, action ->
                    val checked = action.id in selectedActions
                    ListItem(
                        modifier = Modifier.clickable(enabled = !running) { onToggleAction(action.id) },
                        leadingContent = {
                            Checkbox(checked = checked, onCheckedChange = { if (!running) onToggleAction(action.id) }, enabled = !running)
                        },
                        headlineContent = { Text(action.label, style = MaterialTheme.typography.titleSmall) },
                        supportingContent = { Text(action.description, style = MaterialTheme.typography.bodySmall) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                    if (idx < RootActions.optional.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    } else {
        M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, spacing = 8.dp) {
            Text("ROOT-SESSION ACTIONS · RETURNED", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Read-only diagnostics executed inside the verified child during this run.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (returnedActions.isEmpty()) {
                Text(
                    "No optional action output was captured. Inspect the live trace card for full output.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                returnedActions.forEach { item ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.label, style = MaterialTheme.typography.titleSmall)
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = item.value,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (sessionVerified) {
        M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, spacing = 4.dp) {
            Text("HOW TO READ THIS RUN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            listOf(
                Triple(Icons.Rounded.VerifiedUser, "Direct proof, not a heuristic", "uid 0 · clean gid · full effective capabilities · ROOT_APP_OK · AUTO_RC=0 · NATIVE_RC=0."),
                Triple(Icons.Rounded.Info, "Some steps are ours", "Stage 1 permissive SELinux is RootMyPoco's own temporary path inside this run—not persistent tampering."),
                Triple(Icons.Rounded.Info, "Scope: this boot, this run", "No su is installed and no partition is written. Reboot clears temporary root and restores stock."),
            ).forEach { (icon, title, body) ->
                ListItem(
                    leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    headlineContent = { Text(title, style = MaterialTheme.typography.titleSmall) },
                    supportingContent = { Text(body, style = MaterialTheme.typography.bodySmall) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun SessionSupportingPane(
    running: Boolean,
    analysis: RootAnalysis,
    sessionVerified: Boolean,
    liveLog: String,
    onCopyLog: (String) -> Unit,
) {
    val sem = M3SemanticTheme.colors
    if (running) {
        M3SectionCard(containerColor = sem.warningContainer, contentColor = sem.onWarningContainer, spacing = 6.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null)
                Text("Keep the phone connected", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                "Do not unplug, force-stop, or launch another run. A kernel panic may reboot the device; root stays in memory only.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, spacing = 4.dp) {
        Text("PHASE TIMELINE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        analysis.steps.forEachIndexed { idx, step ->
            TimelineStepRow(index = idx + 1, step = step)
            if (idx < analysis.steps.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }

    MonospaceLogCard(
        title = "FIELD NOTES · LIVE TRACE",
        statusText = when {
            running -> "STREAMING"
            sessionVerified -> "AUTO_RC=0"
            analysis.finished -> "REVIEW TRACE"
            else -> "IDLE"
        },
        log = liveLog,
        placeholder = "No native output yet. Start a run with the Run root button.",
        onCopy = if (liveLog.isNotBlank()) ({ onCopyLog(liveLog) }) else null,
    )
}

@Composable
private fun TimelineStepRow(index: Int, step: TimelineStep) {
    val sem = M3SemanticTheme.colors
    val tint = when (step.state) {
        StepState.DONE -> sem.success
        StepState.ACTIVE -> MaterialTheme.colorScheme.primary
        StepState.FAILED -> MaterialTheme.colorScheme.error
        StepState.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    ListItem(
        leadingContent = {
            Box(
                modifier = Modifier.size(28.dp).background(tint.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                when (step.state) {
                    StepState.DONE -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Done", tint = tint, modifier = Modifier.size(18.dp))
                    StepState.FAILED -> Icon(Icons.Rounded.ErrorOutline, contentDescription = "Failed", tint = tint, modifier = Modifier.size(18.dp))
                    else -> Text("$index", style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.Bold)
                }
            }
        },
        headlineContent = {
            Text(
                text = step.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (step.state == StepState.PENDING) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        },
        supportingContent = { Text(step.detail, style = MaterialTheme.typography.bodySmall) },
        trailingContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (step.state == StepState.ACTIVE) {
                    M3StatusPill("ACTIVE", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                }
                if (step.expectedOwnPath && step.state == StepState.DONE) {
                    M3StatusPill("OUR PATH", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Composable
private fun StatusOverviewTile(
    modifier: Modifier,
    label: String,
    value: String,
    supporting: String,
    onClick: () -> Unit,
) {
    M3SectionCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        padding = 14.dp,
        spacing = 6.dp,
        onClick = onClick,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
