package com.rootmypoco.munch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rootmypoco.munch.RunRecord

fun screenHorizontalPadding(widthClass: WindowWidthClass): Dp = when (widthClass) {
    WindowWidthClass.COMPACT -> 16.dp
    WindowWidthClass.MEDIUM, WindowWidthClass.EXPANDED -> 24.dp
}

@Composable
fun M3SectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    padding: Dp = 16.dp,
    spacing: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = colors,
        ) {
            Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = colors,
        ) {
            Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
        }
    }
}

@Composable
fun M3StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun M3KeyValueGrid(
    entries: List<Pair<String, String>>,
    cellContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (label, value) ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = cellContainerColor,
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.labelMedium,
                                color = valueColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun MonospaceLogCard(
    title: String,
    statusText: String,
    log: String,
    placeholder: String,
    onCopy: (() -> Unit)? = null,
) {
    val sem = M3SemanticTheme.colors
    Surface(
        shape = MaterialTheme.shapes.large,
        color = sem.terminalContainer,
        contentColor = sem.onTerminalContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = sem.terminalMuted,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = sem.terminalAccent,
                    maxLines = 1,
                )
                if (onCopy != null) {
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onCopy) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = sem.terminalAccent)
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", color = sem.terminalAccent)
                    }
                }
            }
            SelectionContainer {
                Text(
                    text = log.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    ),
                    color = sem.onTerminalContainer,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecoveryReportSheet(
    lastRun: RunRecord?,
    sessionVerified: Boolean,
    bridgeGranted: Boolean,
    onDismiss: () -> Unit,
    onOpenHistory: () -> Unit,
    onRequestReboot: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sem = M3SemanticTheme.colors
    val verified = lastRun?.verified == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (verified) "Verified, safely." else "Not verified, but safe.",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (lastRun == null) {
                M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    Text("No run recorded yet.", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Recovery guidance appears after a native attempt. RootMyPoco only changes memory; reboot restores stock state.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                M3SectionCard(
                    containerColor = if (verified) sem.successContainer else MaterialTheme.colorScheme.errorContainer,
                    contentColor = if (verified) sem.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = if (verified) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(if (verified) "Root was verified." else "Root was not verified.", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = lastRun.explanation.ifBlank { if (verified) "Direct native evidence passed every check." else "Inspect the saved trace before retrying." },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val chipBg = (if (verified) sem.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer).copy(alpha = 0.12f)
                        val chipFg = if (verified) sem.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer
                        M3StatusPill(if (verified) "MEMORY ONLY" else "REVIEW TRACE", chipBg, chipFg)
                        M3StatusPill("NATIVE_RC=${lastRun.nativeRc ?: "—"}", chipBg, chipFg)
                        if (sessionVerified) M3StatusPill("THIS SESSION", chipBg, chipFg)
                    }
                }

                if (verified) {
                    M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        Text("DIRECT EVIDENCE · THIS RUN ONLY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        listOf(
                            Triple(Icons.Rounded.CheckCircle, "Root child proved privilege", "uid=0 with clean gid and full effective capabilities inside the verified native child."),
                            Triple(Icons.Rounded.CheckCircle, "Markers and return codes agree", "ROOT_APP_OK received from the root child · AUTO_RC=0 · NATIVE_RC=0."),
                            Triple(Icons.Rounded.CheckCircle, "Memory-only cleanup recorded", "No su installed · no partition or boot image written · reboot clears temporary root."),
                            Triple(Icons.Rounded.Info, "Expected own-root path", "Stage 1 permissive SELinux was RootMyPoco's own temporary step inside this run—not persistent tampering."),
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

                M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = sem.success)
                        Text("The phone is safe.", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "RootMyPoco changes kernel memory only. A reboot clears temporary root, Permissive SELinux and credential changes. No partition or persistent boot image is modified; this is not a persistent brick.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    M3KeyValueGrid(
                        entries = listOf(
                            "Scope" to "Memory-only root",
                            "Binaries" to "No su installed",
                            "Storage" to "No partition writes",
                            "Recovery" to "Reboot restores stock",
                        ),
                    )
                }

                M3SectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    Text("NEXT STEPS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(
                        "Review the saved trace and last durable marker.",
                        "Stay on this fresh Enforcing boot.",
                        "Confirm Shizuku is running and permission granted.",
                        "Retry only with healthy battery and thermal state.",
                        "After success, reboot to restore stock state.",
                    ).forEachIndexed { idx, step ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { onDismiss(); onOpenHistory() }, modifier = Modifier.weight(1f)) {
                        Text("Inspect trace")
                    }
                    FilledTonalButton(
                        onClick = { onDismiss(); onRequestReboot() },
                        enabled = bridgeGranted,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (verified) "Reboot" else "Reboot now")
                    }
                }
                if (!bridgeGranted) {
                    Text(
                        "Reboot shortcut needs Shizuku permission. You can always reboot the phone manually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
