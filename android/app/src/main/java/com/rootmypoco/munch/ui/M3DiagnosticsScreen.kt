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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rootmypoco.munch.CheckTone
import com.rootmypoco.munch.HardwareSummary
import com.rootmypoco.munch.KeyAttestationResult
import com.rootmypoco.munch.OfflineCheck
import com.rootmypoco.munch.OfflineReport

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
) {
    val hPad = screenHorizontalPadding(widthClass)
    val bottomClearance = if (widthClass == WindowWidthClass.COMPACT) 88.dp else 24.dp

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
                    text = if (report?.available == true) "$good clear · $warn flagged · $info informational" else "Start Shizuku and tap Refresh in the top bar.",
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
private fun HardwareAndIntegrityPane(
    report: OfflineReport?,
    strongBoxAdvertised: Boolean,
    attestation: KeyAttestationResult?,
) {
    val sem = M3SemanticTheme.colors
    val hw = report?.hardware ?: HardwareSummary(strongBoxAdvertised = strongBoxAdvertised)
    var rawRecordOpen by remember { mutableStateOf(true) }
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
        appendLine("  \"play_integrity\": \"NOT_CONFIGURED\"")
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

    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, padding = 18.dp, spacing = 14.dp) {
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
        M3KeyValueGrid(
            entries = listOf(
                "Bootloader" to hw.deviceState.ifBlank { "unknown" }.uppercase(),
                "Verified boot" to hw.bootState.ifBlank { "unknown" }.uppercase(),
                "dm-verity" to hw.verityMode.ifBlank { "unknown" }.uppercase(),
                "TEE backend" to teeBackend.uppercase(),
                "StrongBox" to if (hw.strongBoxAdvertised) "ADVERTISED" else "not reported",
                "Checked" to if (report?.available == true) "offline · now" else "refresh",
                "Key attestation" to attValue,
                "Attestation chain" to chainValue,
            ),
        )
        Surface(
            onClick = { rawRecordOpen = !rawRecordOpen },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("RAW ATTESTATION RECORD", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = if (rawRecordOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (rawRecordOpen) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (rawRecordOpen) {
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
        }
    }

    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, padding = 18.dp, spacing = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Security, contentDescription = null, tint = sem.warning)
            Column(Modifier.weight(1f)) {
                Text("Play Integrity · Not configured", style = MaterialTheme.typography.titleMedium)
                Text(
                    "No trusted verification backend is configured in this build. No Play Integrity verdict is requested or displayed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            M3StatusPill("SERVER REQUIRED", sem.warningContainer, sem.onWarningContainer)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        listOf(
            "Basic integrity" to "Meets basic Android integrity",
            "Device integrity" to "Genuine device · passes policy",
            "Strong integrity" to "Hardware-backed strong integrity",
            "App & account" to "App recognition · licensing · account details",
        ).forEachIndexed { idx, (title, sub) ->
            ListItem(
                headlineContent = { Text(title, style = MaterialTheme.typography.titleSmall) },
                supportingContent = { Text(sub, style = MaterialTheme.typography.bodySmall) },
                trailingContent = {
                    M3StatusPill("NOT CHECKED", MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            )
            if (idx < 3) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
    }

    Text(
        text = "Hardware signals are shell-visible properties. The attestation row comes from a fresh AndroidKeyStore key whose extension was parsed and certificate signatures verified offline; unavailable devices report that explicitly. PASS is never shown without a real server response.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
