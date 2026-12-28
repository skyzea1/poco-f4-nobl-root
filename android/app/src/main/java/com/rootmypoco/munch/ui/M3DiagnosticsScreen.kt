package com.rootmypoco.munch.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rootmypoco.munch.BuildConfig
import com.rootmypoco.munch.CheckTone
import com.rootmypoco.munch.HardwareSummary
import com.rootmypoco.munch.KeyAttestationResult
import com.rootmypoco.munch.OfflineCheck
import com.rootmypoco.munch.OfflineReport

private enum class VerdictBadgeState { PASS, FAIL, UNEVALUATED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    widthClass: WindowWidthClass,
    innerPadding: PaddingValues,
    activeTab: DiagnosticsTab,
    onSelectTab: (DiagnosticsTab) -> Unit,
    report: OfflineReport?,
    loading: Boolean,
    strongBoxAdvertised: Boolean,
    attestation: KeyAttestationResult?,
    serverConfig: PlayIntegrityServerConfig = PlayIntegrityServerConfig(),
    onSaveServerConfig: (PlayIntegrityServerConfig) -> Unit = {},
    onCopyJson: (String) -> Unit = {},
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
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OfflineChecksPane(report = report, loading = loading)
            }
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HardwareAndIntegrityPane(
                    report = report,
                    strongBoxAdvertised = strongBoxAdvertised,
                    attestation = attestation,
                    serverConfig = serverConfig,
                    onSaveServerConfig = onSaveServerConfig,
                    onCopyJson = onCopyJson,
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            PrimaryTabRow(
                selectedTabIndex = activeTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                DiagnosticsTab.entries.forEach { tab ->
                    Tab(
                        selected = tab == activeTab,
                        onClick = { onSelectTab(tab) },
                        text = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .recordLongShot(shotLayer)
                    .padding(horizontal = hPad)
                    .padding(top = 16.dp, bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (activeTab) {
                    DiagnosticsTab.CHECKS -> OfflineChecksPane(report = report, loading = loading)
                    DiagnosticsTab.INTEGRITY -> HardwareAndIntegrityPane(
                        report = report,
                        strongBoxAdvertised = strongBoxAdvertised,
                        attestation = attestation,
                        serverConfig = serverConfig,
                        onSaveServerConfig = onSaveServerConfig,
                        onCopyJson = onCopyJson,
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineChecksPane(report: OfflineReport?, loading: Boolean) {
    val sem = M3SemanticTheme.colors
    val checks = report?.checks.orEmpty()
    val good = checks.count { it.tone == CheckTone.GOOD }
    val warn = checks.count { it.tone == CheckTone.WARN }
    val info = checks.size - good - warn

    M3SectionCard(
        containerColor = if (warn > 0) sem.warningContainer else sem.successContainer,
        contentColor = if (warn > 0) sem.onWarningContainer else sem.onSuccessContainer,
        padding = 20.dp,
    ) {
        val fg = if (warn > 0) sem.onWarningContainer else sem.onSuccessContainer
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = fg.copy(alpha = 0.14f),
                contentColor = fg,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (report?.available == true) "$good/${checks.size}" else "—",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("CLEAR", style = MaterialTheme.typography.labelSmall)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = when {
                        loading -> "Inspecting offline signals…"
                        report?.available != true -> "Shizuku bridge needed"
                        warn > 0 -> "Signals need review"
                        else -> "Offline checks clear"
                    },
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = if (report?.available == true) "$good clear · $warn flagged · $info informational · auto-runs when Shizuku is granted" else "Auto-runs once Shizuku is granted, or tap ↻ in the top bar.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        M3StatusPill("TEMPORARY SESSION ≠ PERSISTENT ROOT", fg.copy(alpha = 0.14f), fg)
    }

    if (loading && report == null) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
            Spacer(Modifier.width(12.dp))
            Text("Running read-only shell diagnostics…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    var expandedChecks by remember { mutableStateOf(setOf("temporary-session")) }
    checks.forEach { check ->
        val expanded = check.id in expandedChecks
        OfflineCheckCard(
            check = check,
            expanded = expanded,
            onToggle = { expandedChecks = if (expanded) expandedChecks - check.id else expandedChecks + check.id },
        )
    }

    Text(
        text = "A clean disk does not cancel a temporary memory root. RootMyPoco installs no su and writes no partition. These are shell-visible checks, not hardware attestation or Play Integrity; this app requests no network permission.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfflineCheckCard(
    check: OfflineCheck,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val sem = M3SemanticTheme.colors
    val (pillBg, pillFg, pillLabel) = when (check.tone) {
        CheckTone.GOOD -> Triple(sem.successContainer, sem.onSuccessContainer, "CLEAR")
        CheckTone.WARN -> Triple(sem.warningContainer, sem.onWarningContainer, "FLAGGED")
        CheckTone.INFO -> Triple(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, "INFO")
    }
    M3SectionCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        padding = 14.dp,
        spacing = 10.dp,
        onClick = onToggle,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(check.title, style = MaterialTheme.typography.titleSmall)
                Text(check.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                M3StatusPill(pillLabel, pillBg, pillFg)
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (expanded) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EvidenceField("Observed", check.observed.ifBlank { check.detail })
                    if (check.how.isNotBlank()) EvidenceField("How", check.how)
                    if (check.scope.isNotBlank()) EvidenceField("Scope & limit", check.scope)
                    if (check.raw.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = check.raw,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp),
                                )
                            }
                        }
                    }
                    if (check.tags.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            check.tags.forEach { tag ->
                                M3StatusPill(tag, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvidenceField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun IntegrityVerdictRow(
    state: VerdictBadgeState,
    title: String,
    codeLabel: String,
    trailingText: String,
) {
    val sem = M3SemanticTheme.colors
    val (icon, iconTint, pillBg, pillFg) = when (state) {
        VerdictBadgeState.PASS -> listOf(Icons.Rounded.CheckCircle, sem.success, sem.successContainer, sem.onSuccessContainer)
        VerdictBadgeState.FAIL -> listOf(Icons.Rounded.Cancel, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        VerdictBadgeState.UNEVALUATED -> listOf(Icons.Rounded.RadioButtonUnchecked, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    ListItem(
        leadingContent = {
            Icon(
                imageVector = icon as androidx.compose.ui.graphics.vector.ImageVector,
                contentDescription = trailingText,
                tint = iconTint as Color,
                modifier = Modifier.size(26.dp),
            )
        },
        headlineContent = { Text(title, style = MaterialTheme.typography.titleSmall) },
        supportingContent = {
            Text(
                text = codeLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = { M3StatusPill(trailingText, pillBg as Color, pillFg as Color) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Composable
private fun HardwareAndIntegrityPane(
    report: OfflineReport?,
    strongBoxAdvertised: Boolean,
    attestation: KeyAttestationResult?,
    serverConfig: PlayIntegrityServerConfig,
    onSaveServerConfig: (PlayIntegrityServerConfig) -> Unit,
    onCopyJson: (String) -> Unit,
) {
    var serverDialogOpen by remember { mutableStateOf(false) }
    val sem = M3SemanticTheme.colors
    val hw = report?.hardware ?: HardwareSummary(strongBoxAdvertised = strongBoxAdvertised)
    var rawDialogOpen by remember { mutableStateOf(false) }
    var rawInlineOpen by remember { mutableStateOf(false) }

    val teeBackend = hw.teeType.ifBlank { hw.keystoreHardware }.ifBlank { attestation?.parsed?.attestationLevelLabel ?: "not reported" }
    val rawRecord = buildString {
        appendLine("{")
        appendLine("  \"record\": \"RootMyPoco local attestation\",")
        appendLine("  \"source\": \"AndroidKeyStore + shell boot properties\",")
        appendLine("  \"available\": ${attestation?.available ?: false},")
        appendLine("  \"security_level\": \"${attestation?.parsed?.attestationLevelLabel ?: "unknown"}\",")
        appendLine("  \"keymaster_security_level\": \"${attestation?.parsed?.keymasterLevelLabel ?: "unknown"}\",")
        appendLine("  \"chain_signatures_valid\": ${attestation?.chainSignaturesValid ?: false},")
        appendLine("  \"chain_length\": ${attestation?.chainLength ?: 0},")
        appendLine("  \"challenge_bound\": ${attestation?.hardwareBacked == true},")
        appendLine("  \"hardware_backed\": ${attestation?.hardwareBacked ?: false},")
        appendLine("  \"boot_state\": \"${attestation?.verifiedBootStateLabel ?: "not reported"}\",")
        appendLine("  \"device_locked\": ${attestation?.deviceLocked ?: false},")
        appendLine("  \"bootloader\": \"${hw.deviceState.ifBlank { "unknown" }}\",")
        appendLine("  \"verified_boot\": \"${hw.bootState.ifBlank { "unknown" }}\",")
        appendLine("  \"dm_verity\": \"${hw.verityMode.ifBlank { "unknown" }}\",")
        appendLine("  \"tee_backend\": \"$teeBackend\",")
        appendLine("  \"play_integrity\": \"${if (serverConfig.isConfigured) "SERVER_SAVED_OFFLINE" else "NOT_CONFIGURED"}\",")
        appendLine("  \"verification_server\": ${if (serverConfig.isConfigured) "\"${serverConfig.serverUrl}\"" else "null"},")
        appendLine("  \"cloud_project_number\": ${if (serverConfig.cloudProjectNumber.isNotBlank()) "\"${serverConfig.cloudProjectNumber}\"" else "null"}")
        append("}")
    }
    val proofTitle = when {
        attestation?.hardwareBacked == true -> "Hardware attestation verified"
        report?.available == true && hw.lockedSignals -> "Boot chain locked"
        else -> "Hardware signals need review"
    }
    val attValue = when {
        attestation == null -> "CHECKING…"
        !attestation.available -> "UNAVAILABLE"
        attestation.hardwareBacked -> "${attestation.parsed?.attestationLevelLabel} · ${attestation.verifiedBootStateLabel} · locked=${attestation.deviceLocked}".uppercase()
        else -> "PARSED · CHECK FAILED"
    }
    val chainValue = when {
        attestation == null -> "CHECKING…"
        attestation.chainSignaturesValid -> "SIGNATURES OK · ${attestation.chainLength} CERTS"
        else -> "NOT VERIFIED"
    }

    // 1. Live Local Hardware Attestation Card (icon-first PIChecker clarity + full facts + SPIC-style Raw JSON dialog)
    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, padding = 18.dp, spacing = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = sem.success, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(proofTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Live AndroidKeyStore probe + shell-reported boot properties · offline, no quota.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Clear icon-first hardware verdict rows (inspired by Play Integrity API Checker)
        Column {
            IntegrityVerdictRow(
                state = when {
                    attestation == null -> VerdictBadgeState.UNEVALUATED
                    attestation.hardwareBacked -> VerdictBadgeState.PASS
                    else -> VerdictBadgeState.FAIL
                },
                title = "Hardware-backed TEE attestation",
                codeLabel = attValue,
                trailingText = if (attestation?.hardwareBacked == true) "PASS" else if (attestation == null) "WAIT" else "CHECK",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            IntegrityVerdictRow(
                state = when {
                    attestation == null -> VerdictBadgeState.UNEVALUATED
                    attestation.chainSignaturesValid -> VerdictBadgeState.PASS
                    else -> VerdictBadgeState.FAIL
                },
                title = "Certificate chain & challenge",
                codeLabel = chainValue,
                trailingText = if (attestation?.chainSignaturesValid == true) "PASS" else if (attestation == null) "WAIT" else "CHECK",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            IntegrityVerdictRow(
                state = when {
                    report?.available != true -> VerdictBadgeState.UNEVALUATED
                    hw.lockedSignals -> VerdictBadgeState.PASS
                    else -> VerdictBadgeState.FAIL
                },
                title = "Verified boot & dm-verity",
                codeLabel = "${hw.deviceState.ifBlank { "unknown" }} · ${hw.bootState.ifBlank { "unknown" }} · ${hw.verityMode.ifBlank { "unknown" }}".uppercase(),
                trailingText = if (report?.available != true) "REFRESH" else if (hw.lockedSignals) "LOCKED" else "REVIEW",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            IntegrityVerdictRow(
                state = if (hw.strongBoxAdvertised) VerdictBadgeState.PASS else VerdictBadgeState.UNEVALUATED,
                title = "StrongBox hardware keystore",
                codeLabel = if (hw.strongBoxAdvertised) "FEATURE_STRONGBOX_KEYSTORE" else "Not advertised · TEE active",
                trailingText = if (hw.strongBoxAdvertised) "YES" else "NO",
            )
        }

        M3KeyValueGrid(
            entries = listOf(
                "Bootloader" to hw.deviceState.ifBlank { "unknown" }.uppercase(),
                "Verified boot" to hw.bootState.ifBlank { "unknown" }.uppercase(),
                "dm-verity" to hw.verityMode.ifBlank { "unknown" }.uppercase(),
                "TEE backend" to teeBackend.uppercase(),
                "StrongBox" to if (hw.strongBoxAdvertised) "ADVERTISED" else "not reported",
                "Checked" to if (report?.available == true) "offline · now" else "refresh",
            ),
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { rawDialogOpen = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Raw JSON")
            }
            TextButton(onClick = { rawInlineOpen = !rawInlineOpen }) {
                Text(if (rawInlineOpen) "Hide inline" else "Show inline")
                Icon(
                    imageVector = if (rawInlineOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (rawInlineOpen) {
            Text(
                "DERIVED LOCALLY · NOT A PLAY RESPONSE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = MaterialTheme.shapes.small,
                color = sem.terminalContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectionContainer {
                    Text(
                        text = rawRecord,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, lineHeight = 15.sp),
                        color = sem.onTerminalContainer,
                    )
                }
            }
        }
    }

    // 2. Play Integrity Card (Play Integrity API Checker verdict rows + SPIC 4-section structured readout, honestly UNEVALUATED)
    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, padding = 18.dp, spacing = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = if (serverConfig.isConfigured) MaterialTheme.colorScheme.primary else sem.warning)
            Column(Modifier.weight(1f)) {
                Text("Play Integrity Result", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (serverConfig.isConfigured) "Server URL saved locally. This offline release declares no INTERNET permission, so no network request is sent."
                    else "Add your trusted verification server URL below. No Play verdict is requested or fabricated in this offline build.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            M3StatusPill(
                text = if (serverConfig.isConfigured) "SAVED · OFFLINE" else "SERVER REQUIRED",
                containerColor = if (serverConfig.isConfigured) MaterialTheme.colorScheme.secondaryContainer else sem.warningContainer,
                contentColor = if (serverConfig.isConfigured) MaterialTheme.colorScheme.onSecondaryContainer else sem.onWarningContainer,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Play Integrity API Checker clear tri-state verdict rows (neutral unchecked until server configured)
        Column {
            IntegrityVerdictRow(VerdictBadgeState.UNEVALUATED, "Device integrity", "MEETS_DEVICE_INTEGRITY", "NOT CHECKED")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            IntegrityVerdictRow(VerdictBadgeState.UNEVALUATED, "Basic integrity", "MEETS_BASIC_INTEGRITY", "NOT CHECKED")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            IntegrityVerdictRow(VerdictBadgeState.UNEVALUATED, "Strong integrity", "MEETS_STRONG_INTEGRITY", "NOT CHECKED")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            IntegrityVerdictRow(VerdictBadgeState.UNEVALUATED, "App & account", "appRecognitionVerdict · appLicensingVerdict", "NOT CHECKED")
        }

        // SPIC-style 4-section structured readout
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SpicGroupRow("Device Integrity", "Device recognition verdict", "○ ○ ○  NOT_CONFIGURED (server required)")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SpicGroupRow("App Integrity", "App recognition verdict", "UNEVALUATED · offline build")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SpicGroupRow("Account Details", "App licensing verdict", "UNEVALUATED · offline build")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SpicGroupRow(
                    "Request Details",
                    "Package · server endpoint",
                    if (serverConfig.isConfigured) {
                        val proj = serverConfig.cloudProjectNumber.takeIf { it.isNotBlank() }?.let { " · project=$it" } ?: ""
                        "${BuildConfig.APPLICATION_ID} · ${serverConfig.serverUrl}$proj (offline build)"
                    } else {
                        "${BuildConfig.APPLICATION_ID} · no server configured · no INTERNET permission"
                    },
                )
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("PREREQUISITES FOR OPTIONAL BACKEND", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(
                    "Google Cloud project with Play Integrity API enabled · Play Console linkage for package and signing certificate · trusted verification server · service-account credentials only on backend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        FilledTonalButton(onClick = { serverDialogOpen = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (serverConfig.isConfigured) "Edit verification server" else "Add verification server")
        }
    }

    Text(
        text = "Hardware signals are shell-visible properties. The attestation row comes from a fresh AndroidKeyStore key whose extension was parsed and certificate signatures verified offline; unavailable devices report that explicitly. PASS is never shown without a real server response.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    // SPIC-style Raw JSON Result Modal Dialog
    if (rawDialogOpen) {
        AlertDialog(
            onDismissRequest = { rawDialogOpen = false },
            icon = { Icon(Icons.Rounded.Code, contentDescription = null) },
            title = { Text("Raw JSON result") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Derived locally from AndroidKeyStore + shell boot properties (not a Play response).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = sem.terminalContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SelectionContainer {
                            Text(
                                text = rawRecord,
                                modifier = Modifier.heightIn(max = 340.dp).padding(12.dp).verticalScroll(rememberScrollState()),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, lineHeight = 15.sp),
                                color = sem.onTerminalContainer,
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { onCopyJson(rawRecord) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
            },
            confirmButton = {
                TextButton(onClick = { rawDialogOpen = false }) { Text("OK") }
            },
        )
    }

    if (serverDialogOpen) {
        var urlDraft by remember(serverConfig) { mutableStateOf(serverConfig.serverUrl) }
        var projectDraft by remember(serverConfig) { mutableStateOf(serverConfig.cloudProjectNumber) }
        val urlErr = PlayIntegrityServerConfig.validateServerUrl(urlDraft)
        val projErr = PlayIntegrityServerConfig.validateCloudProject(projectDraft)
        val canSave = urlErr == null && projErr == null

        AlertDialog(
            onDismissRequest = { serverDialogOpen = false },
            icon = { Icon(Icons.Rounded.Dns, contentDescription = null) },
            title = { Text("Verification server") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Store your own HTTPS Play Integrity verification server endpoint locally (like SPIC). Keep Google service-account keys only on your backend—never in the APK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text("HTTPS server URL") },
                        placeholder = { Text("https://integrity.example.com/verify") },
                        singleLine = true,
                        isError = urlErr != null,
                        supportingText = urlErr?.let { err -> { Text(err) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = projectDraft,
                        onValueChange = { projectDraft = it },
                        label = { Text("Cloud project number (optional)") },
                        placeholder = { Text("123456789012") },
                        singleLine = true,
                        isError = projErr != null,
                        supportingText = projErr?.let { err -> { Text(err) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "Note: This offline release has no INTERNET permission, so saving a server stores your config without sending network traffic.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            dismissButton = {
                Row {
                    if (serverConfig.isConfigured) {
                        TextButton(onClick = {
                            onSaveServerConfig(PlayIntegrityServerConfig())
                            serverDialogOpen = false
                        }) { Text("Clear") }
                    }
                    TextButton(onClick = { serverDialogOpen = false }) { Text("Cancel") }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = canSave,
                    onClick = {
                        onSaveServerConfig(PlayIntegrityServerConfig(urlDraft.trim(), projectDraft.trim()))
                        serverDialogOpen = false
                    },
                ) { Text("Save") }
            },
        )
    }
}

@Composable
private fun SpicGroupRow(section: String, subtitle: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(section, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
