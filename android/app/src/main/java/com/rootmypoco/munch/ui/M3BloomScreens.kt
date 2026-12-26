package com.rootmypoco.munch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rootmypoco.munch.CheckTone
import com.rootmypoco.munch.HardwareSummary
import com.rootmypoco.munch.RootActions
import com.rootmypoco.munch.KeyAttestationResult
import com.rootmypoco.munch.OfflineReport
import com.rootmypoco.munch.RootAnalysis
import com.rootmypoco.munch.ReturnedActionEvidence
import com.rootmypoco.munch.RunRecord
import com.rootmypoco.munch.StepState
import com.rootmypoco.munch.TimelineStep

private fun heroBrush(colors: BloomPalette) = Brush.linearGradient(listOf(colors.heroStart, colors.heroMid, colors.heroEnd))

private fun formatElapsed(ms: Long): String { val total = (ms / 1000).coerceAtLeast(0); return "%02d:%02d".format(total / 60, total % 60) }

@Composable
fun HomeScreen(colors: BloomPalette, compatible: Boolean, bridgeGranted: Boolean, running: Boolean, analysis: RootAnalysis, sessionVerified: Boolean, lastRun: RunRecord?, offline: OfflineReport?, runs: List<RunRecord>, onNavigate: (AppScreen) -> Unit, onRun: () -> Unit, onReboot: () -> Unit, onGrant: () -> Unit, bridgeRunning: Boolean, selectedActions: Set<String> = RootActions.defaultSelected, onToggleAction: (String) -> Unit = {}, returnedActions: List<ReturnedActionEvidence> = emptyList()) {
    val heroTitle = when { running -> "Working on it."; sessionVerified -> "Root active!"; lastRun?.verified == true -> "Last run passed."; compatible -> "Ready when you are."; else -> "Unsupported device." }
    val heroSub = when {
        running -> "Keep the phone connected. Current phase: ${analysis.currentPhase}."
        sessionVerified -> "Temporary memory-only root is verified in this session. Reboot to return to stock."
        lastRun?.verified == true -> "A previous run recorded verified evidence. Root is memory-only and is gone after reboot."
        compatible && bridgeGranted -> "M3 Bloom controller for POCO F4. A clean run starts with exact-device and payload checks."
        compatible -> "Start Shizuku and grant RootMyPoco permission to enable a run."
        else -> "This build refuses to run on anything except munch with the exact verified kernel."
    }
    BloomHeader(colors, "M3 BLOOM · 01", if (compatible) "Good to go." else "Not supported.", if (compatible) "Your root session, clearly presented." else "Fail-closed compatibility screen.")
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(34.dp), color = Color.Transparent) {
        Column(Modifier.background(heroBrush(colors), RoundedCornerShape(34.dp)).padding(20.dp)) {
            Box(Modifier.size(64.dp).background(if (colors.dark) colors.success else Color(0xFF0D6248), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) { Text(if (compatible) "✓" else "!", color = if (colors.dark) Color(0xFF0D2B23) else Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold) }
            Spacer(Modifier.height(14.dp))
            Text(heroTitle, style = MaterialTheme.typography.headlineMedium, color = colors.heroText)
            Spacer(Modifier.height(5.dp))
            Text(heroSub, style = MaterialTheme.typography.bodyMedium, color = colors.heroSub)
            if (sessionVerified) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BloomPill("✓ VERIFIED THIS RUN", colors.heroText.copy(alpha = 0.13f), colors.heroText)
                    BloomPill("MEMORY ONLY", colors.heroText.copy(alpha = 0.13f), colors.heroText)
                    BloomPill("uid 0 · full caps", colors.heroText.copy(alpha = 0.13f), colors.heroText)
                }
            }
        }
    }
    if (sessionVerified) PrimaryAction("Reboot to clean up ↻", onReboot, enabled = bridgeGranted, icon = Icons.Rounded.Refresh)
    else PrimaryAction(if (running) "Rooting…" else "Run temporary root", onRun, enabled = compatible && bridgeGranted && !running, icon = if (running) null else Icons.Rounded.Refresh)
    if (!bridgeGranted) PrimaryAction(if (bridgeRunning) "Grant Shizuku permission" else "Refresh Shizuku status", onGrant, enabled = !running, background = colors.lavender, foreground = colors.onLavender)
    if (!sessionVerified) TonalCard(colors.sky, colors.onSky, padding = 15.dp, spacing = 4.dp) {
        Text("ROOT-SESSION ACTIONS", style = MaterialTheme.typography.labelMedium, color = colors.onSky.copy(alpha = 0.82f))
        Text("Read-only diagnostics sent to the verified root child during the next run. No arbitrary command text.", style = MaterialTheme.typography.bodySmall, color = colors.onSky.copy(alpha = 0.88f))
        RootActions.optional.forEach { action ->
            val checked = action.id in selectedActions
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = !running) { onToggleAction(action.id) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (checked) "✓" else "○", style = MaterialTheme.typography.titleMedium, color = colors.onSky, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) { Text(action.label, style = MaterialTheme.typography.titleMedium, color = colors.onSky); Text(action.description, style = MaterialTheme.typography.bodySmall, color = colors.onSky.copy(alpha = 0.82f)) }
            }
        }
    } else {
        TonalCard(colors.sky, colors.onSky, padding = 15.dp, spacing = 6.dp) {
            Text("ROOT-SESSION ACTIONS · RETURNED", style = MaterialTheme.typography.labelMedium, color = colors.onSky.copy(alpha = 0.82f))
            Text("Read-only diagnostics executed inside the verified child during this run. No arbitrary command text.", style = MaterialTheme.typography.bodySmall, color = colors.onSky.copy(alpha = 0.88f))
            if (returnedActions.isEmpty()) {
                Text("No optional action output was captured. Open Live to inspect the full root trace.", style = MaterialTheme.typography.bodySmall, color = colors.onSky.copy(alpha = 0.88f))
            } else {
                returnedActions.forEach { item ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Text("✓", style = MaterialTheme.typography.titleMedium, color = colors.onSky, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.label, style = MaterialTheme.typography.titleMedium, color = colors.onSky)
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = colors.onSky.copy(alpha = 0.82f))
                            Spacer(Modifier.height(4.dp))
                            Surface(shape = RoundedCornerShape(8.dp), color = colors.onSky.copy(alpha = 0.1f)) {
                                Text(item.value, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 14.sp), color = colors.onSky, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
    val checks = offline?.checks.orEmpty()
    val goodChecks = checks.count { it.tone == CheckTone.GOOD }
    val hw = offline?.hardware
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BloomTile(Modifier.weight(1f), colors.mint, colors.onMint, "ROOT CHECK", if (checks.isEmpty()) "Run scan" else "$goodChecks/${checks.size}", "offline integrity scan") { onNavigate(AppScreen.CHECKS) }
        BloomTile(Modifier.weight(1f), colors.sky, colors.onSky, "HARDWARE PROOF", when { hw == null -> "View"; hw.lockedSignals -> "LOCKED"; else -> "REVIEW" }, "boot · verity · TEE") { onNavigate(AppScreen.INTEGRITY) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BloomTile(Modifier.weight(1f), colors.lavender, colors.onLavender, "RUN ARCHIVE", "${runs.size} saved", "local memories") { onNavigate(AppScreen.HISTORY) }
        BloomTile(Modifier.weight(1f), colors.peach, colors.onPeach, "PLAY INTEGRITY", "NOT CONFIGURED", "server required", compact = true) { onNavigate(AppScreen.INTEGRITY) }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("View live trace →", modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onNavigate(AppScreen.LIVE) }.padding(vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = colors.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text("v0.3.0-alpha.12 · 2a934e5", style = MaterialTheme.typography.bodySmall, color = colors.muted)
    }
    if (!compatible) TonalCard(colors.peach, colors.onPeach) { Text("Unsupported exact build", style = MaterialTheme.typography.titleMedium); Text("Expected munch · 4.19.157-perf-g1f9b135a6fcc. The run action is disabled.", style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun BloomTile(modifier: Modifier, background: Color, foreground: Color, label: String, value: String, supporting: String, compact: Boolean = false, onClick: () -> Unit) {
    Surface(modifier = modifier.clip(RoundedCornerShape(27.dp)).clickable(onClick = onClick), shape = RoundedCornerShape(27.dp), color = background, contentColor = foreground) {
        Column(Modifier.fillMaxWidth().heightIn(min = 104.dp).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = foreground.copy(alpha = 0.82f), maxLines = 1)
            Spacer(Modifier.height(10.dp))
            Text(value, style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = foreground, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Text(supporting, style = MaterialTheme.typography.bodySmall, color = foreground.copy(alpha = 0.84f), maxLines = 1)
        }
    }
}

@Composable
fun LiveScreen(colors: BloomPalette, running: Boolean, analysis: RootAnalysis, sessionVerified: Boolean, elapsedMs: Long, log: String, onRun: () -> Unit, onReboot: () -> Unit, compatible: Boolean, bridgeGranted: Boolean, prepLabel: String = "", onOpenRecovery: (() -> Unit)? = null) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val subtitle = when { running -> "Rooting in progress · stay close"; sessionVerified -> "Verified root session · temporary until reboot"; analysis.failureExplanation != null -> "Last run stopped without verified root"; else -> "A clear view of every phase." }
    BloomHeader(colors, "LIVE · 02", "Live session", subtitle)
    Surface(shape = RoundedCornerShape(32.dp), color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.background(heroBrush(colors), RoundedCornerShape(32.dp)).padding(18.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (running) "CURRENT PHASE" else if (sessionVerified) "SESSION VERIFIED" else if (analysis.finished) "RUN FINISHED" else "READY", style = MaterialTheme.typography.labelMedium, color = colors.heroSub)
                Spacer(Modifier.weight(1f))
                BloomPill(when { running -> "● STREAMING"; sessionVerified -> "✓ VERIFIED"; analysis.finished -> "REVIEW"; else -> "IDLE" }, if (colors.dark) colors.mint else colors.surfaceRaised, if (colors.dark) colors.onMint else colors.primary)
            }
            Spacer(Modifier.height(12.dp))
            Text(when { running -> if (prepLabel.isNotBlank()) prepLabel else analysis.currentPhase; sessionVerified -> "Root verified"; analysis.finished -> "Not verified"; else -> "Awaiting a run" }, style = MaterialTheme.typography.headlineMedium, color = colors.heroText)
            Spacer(Modifier.height(4.dp))
            Text(when { running -> if (prepLabel.isNotBlank()) "Preparing the verified native helper…" else analysis.steps.lastOrNull { it.state == StepState.ACTIVE }?.detail ?: "Native orchestrator is preparing the verified chain."; sessionVerified -> "uid 0 · clean gid · full effective capabilities"; analysis.finished -> "Inspect the saved trace before any retry."; else -> "Preflight → leak → stage 1 → stage 3 → repair → verified." }, style = MaterialTheme.typography.bodyMedium, color = colors.heroSub)
            Spacer(Modifier.height(15.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                analysis.steps.forEach { step -> Box(Modifier.weight(1f).height(5.dp).background(when (step.state) { StepState.DONE -> if (colors.dark) colors.success else colors.success; StepState.ACTIVE -> if (colors.dark) colors.primary else colors.primary; StepState.FAILED -> colors.danger; else -> colors.heroText.copy(alpha = 0.18f) }, RoundedCornerShape(5.dp))) }
            }
            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text("ELAPSED", style = MaterialTheme.typography.labelSmall, color = colors.heroSub)
                Spacer(Modifier.weight(1f))
                Text(formatElapsed(elapsedMs), style = MaterialTheme.typography.titleLarge, color = colors.heroText, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
    if (!running && !sessionVerified) PrimaryAction(if (analysis.finished) "Run again only after a clean reboot" else "Run temporary root", onRun, enabled = compatible && bridgeGranted && !analysis.finished, icon = Icons.Rounded.Refresh)
    else if (sessionVerified) PrimaryAction("Reboot to clean up ↻", onReboot, enabled = bridgeGranted, icon = Icons.Rounded.Refresh)
    if (running) TonalCard(colors.peach, colors.onPeach) { Text("!  Stay cosy and connected", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold); Text("Don’t unplug, force-stop or start another run. A kernel panic may reboot the phone; root stays in memory only.", style = MaterialTheme.typography.bodySmall) }
    if (sessionVerified) {
        TonalCard(colors.sky, colors.onSky, padding = 15.dp, spacing = 8.dp) {
            Text("HOW TO READ THIS RUN", style = MaterialTheme.typography.labelMedium, color = colors.onSky.copy(alpha = 0.82f))
            RunEvidenceNote(colors, "✓", "Direct proof, not a heuristic", "uid 0 · clean gid · full effective capabilities · ROOT_APP_OK · AUTO_RC=0 · NATIVE_RC=0.")
            RunEvidenceNote(colors, "i", "Some steps are ours", "The Stage 1 permissive write is RootMyPoco’s own temporary path inside this run—not persistent tampering.")
            RunEvidenceNote(colors, "i", "Scope: this boot, this run", "No su is installed and no partition is written. Reboot clears the root and returns to stock.")
            if (onOpenRecovery != null) {
                Spacer(Modifier.height(2.dp))
                Surface(onClick = onOpenRecovery, shape = RoundedCornerShape(50), color = colors.onSky.copy(alpha = 0.12f), contentColor = colors.onSky, modifier = Modifier.fillMaxWidth()) {
                    Text("View recovery report →", modifier = Modifier.padding(vertical = 10.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
    TimelineCard(colors, analysis.steps)
    TerminalLog(colors, "FIELD NOTES · LIVE", when { running -> "● STREAMING"; analysis.finished -> if (analysis.evidence.verified) "✓ AUTO_RC=0" else "REVIEW TRACE"; else -> "IDLE" }, log.ifBlank { "No native output yet. Start a run from Home." }, log.ifBlank { "waiting for a clean run…" }, onCopy = if (log.isNotBlank()) ({ clipboard.setText(AnnotatedString(log)); copied = true }) else null, copied = copied)
}

@Composable
private fun RunEvidenceNote(colors: BloomPalette, glyph: String, title: String, body: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(22.dp).background(colors.onSky.copy(alpha = 0.09f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Text(glyph, style = MaterialTheme.typography.labelSmall, color = colors.onSky, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSky, fontWeight = FontWeight.ExtraBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = colors.onSky.copy(alpha = 0.88f))
        }
    }
}

@Composable
private fun TimelineCard(colors: BloomPalette, steps: List<TimelineStep>) {
    TonalCard(colors.surfaceRaised, colors.ink, padding = 16.dp, spacing = 11.dp) {
        Text("PHASE TIMELINE", style = MaterialTheme.typography.labelMedium, color = colors.muted)
        steps.forEachIndexed { index, step ->
            val stateColor = when (step.state) { StepState.DONE -> colors.success; StepState.ACTIVE -> colors.primary; StepState.FAILED -> colors.danger; else -> colors.muted }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(26.dp).background(stateColor.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) { Text(when (step.state) { StepState.DONE -> "✓"; StepState.FAILED -> "!"; else -> "${index + 1}" }, style = MaterialTheme.typography.labelSmall, color = stateColor) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(step.title, style = MaterialTheme.typography.titleMedium, color = if (step.state == StepState.PENDING) colors.muted else colors.ink)
                    Text(step.detail, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                }
                if (step.state == StepState.ACTIVE) BloomPill("NOW", colors.primary.copy(alpha = 0.18f), colors.primary)
                if (step.expectedOwnPath && step.state == StepState.DONE) { Spacer(Modifier.width(5.dp)); BloomPill("OUR PATH", colors.primary.copy(alpha = 0.18f), colors.primary) }
            }
        }
    }
}

@Composable
fun TerminalLog(colors: BloomPalette, title: String, status: String, log: String, placeholder: String, onCopy: (() -> Unit)? = null, copied: Boolean = false) {
    Surface(shape = RoundedCornerShape(28.dp), color = colors.terminalBg, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = colors.terminalMuted)
                Spacer(Modifier.weight(1f))
                Text(status, style = MaterialTheme.typography.labelSmall, color = colors.terminalGreen, maxLines = 1)
                if (onCopy != null) {
                    Spacer(Modifier.width(7.dp))
                    Surface(onClick = onCopy, shape = RoundedCornerShape(50), color = colors.terminalInk.copy(alpha = 0.07f), contentColor = colors.terminalGreen) {
                        Text(if (copied) "Copied ✓" else "Copy", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            SelectionContainer { Text(if (log.isBlank()) placeholder else log, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 15.sp), color = colors.terminalInk) }
        }
    }
}

@Composable
fun ChecksScreen(colors: BloomPalette, report: OfflineReport?, loading: Boolean, bridgeGranted: Boolean, onRefresh: () -> Unit) {
    BloomHeader(colors, "CHECKS · 03", "A clearer picture.", "Offline diagnostics · no network permission")
    val checks = report?.checks.orEmpty()
    val good = checks.count { it.tone == CheckTone.GOOD }
    val warn = checks.count { it.tone == CheckTone.WARN }
    TonalCard(colors.mint, colors.onMint, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp).background(if (colors.dark) colors.success else Color(0xFF0D6248), RoundedCornerShape(26.dp)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(if (report?.available == true) "$good/${checks.size}" else "—", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = if (colors.dark) Color(0xFF0D2B23) else Color.White); Text("CLEAR", style = MaterialTheme.typography.labelSmall, color = if (colors.dark) Color(0xFF0D2B23) else Color.White.copy(alpha = 0.86f)) }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(when { loading -> "Inspecting…"; report?.available != true -> "Bridge needed"; warn > 0 -> "Signals need review"; report != null -> "A clearer picture."; else -> "Not scanned yet" }, style = MaterialTheme.typography.headlineSmall, color = colors.onMint)
                Spacer(Modifier.height(3.dp))
                Text(if (report?.available == true) "$good clear · $warn flagged · ${checks.size - good - warn} informational" else "Start Shizuku and grant permission, then refresh.", style = MaterialTheme.typography.bodySmall, color = colors.onMint.copy(alpha = 0.9f))
                Spacer(Modifier.height(7.dp))
                BloomPill("TEMPORARY SESSION ≠ PERSISTENT ROOT", if (colors.dark) colors.mint.copy(alpha = 0.2f) else Color(0xFF0D6248), if (colors.dark) colors.success else Color.White)
            }
        }
    }
    if (loading && report == null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(24.dp), color = colors.primary, strokeWidth = 3.dp); Spacer(Modifier.width(10.dp)); Text("Running read-only checks…", color = colors.muted, style = MaterialTheme.typography.bodyMedium) }
    var expandedChecks by remember { mutableStateOf(setOf("temporary-session")) }
    val pairs = listOf(colors.lavender to colors.onLavender, colors.peach to colors.onPeach, colors.mint to colors.onMint, colors.sky to colors.onSky, colors.pink to colors.onPink, colors.lemon to colors.onLemon, colors.lavender to colors.onLavender)
    checks.forEachIndexed { index, check ->
        val pair = pairs[index % pairs.size]
        val expanded = check.id in expandedChecks
        TonalCard(pair.first, pair.second, padding = 15.dp, spacing = 4.dp, onClick = { expandedChecks = if (expanded) expandedChecks - check.id else expandedChecks + check.id }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(check.title, style = MaterialTheme.typography.titleMedium, color = pair.second)
                    Spacer(Modifier.height(2.dp))
                    Text(check.detail, style = MaterialTheme.typography.bodySmall, color = pair.second.copy(alpha = 0.9f))
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    BloomPill(when (check.tone) { CheckTone.GOOD -> "CLEAR"; CheckTone.WARN -> "FLAGGED"; else -> "INFO" }, pair.second.copy(alpha = 0.14f), pair.second)
                    Text(if (expanded) "▴" else "▾", style = MaterialTheme.typography.titleMedium, color = pair.second.copy(alpha = 0.72f), fontWeight = FontWeight.ExtraBold)
                }
            }
            if (expanded) {
                Column(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = if (colors.dark) 0.16f else 0.06f), RoundedCornerShape(18.dp)).padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CheckEvidenceField("Observed", check.observed.ifBlank { check.detail }, pair.second)
                    if (check.how.isNotBlank()) CheckEvidenceField("How", check.how, pair.second)
                    if (check.scope.isNotBlank()) CheckEvidenceField("Scope & limit", check.scope, pair.second)
                    if (check.raw.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = Color.Black.copy(alpha = if (colors.dark) 0.2f else 0.06f)) {
                            SelectionContainer { Text(check.raw, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, lineHeight = 15.sp), color = pair.second) }
                        }
                    }
                    if (check.tags.isNotEmpty()) Text(check.tags.joinToString("  ·  "), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.35.sp), color = pair.second.copy(alpha = 0.86f), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
    Text("A clean disk doesn’t cancel a temporary memory root. RootMyPoco installs no su and changes no partition. These are shell-visible checks, not hardware attestation or Play Integrity.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
    PrimaryAction(if (loading) "Checking…" else "Re-run offline checks ↻", onRefresh, enabled = bridgeGranted && !loading, background = colors.lavender, foreground = colors.onLavender, icon = Icons.Rounded.Refresh)
}

@Composable
private fun CheckEvidenceField(label: String, value: String, color: Color) {
    Column {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.6.sp), color = color.copy(alpha = 0.72f), fontWeight = FontWeight.ExtraBold)
        Text(value, style = MaterialTheme.typography.bodySmall, color = color.copy(alpha = 0.96f))
    }
}

@Composable
fun IntegrityScreen(colors: BloomPalette, report: OfflineReport?, strongBoxAdvertised: Boolean, attestation: KeyAttestationResult?, onBack: () -> Unit, onOpenSettings: () -> Unit, onRefresh: () -> Unit) {
    BloomHeader(colors, "INTEGRITY · 04", "Honest proof.", "Hardware signals now. Server verdicts only when configured.", onBack)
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
    val proofTitle = when { attestation?.hardwareBacked == true -> "Hardware attestation verified."; report?.available == true && hw.lockedSignals -> "Boot chain locked."; else -> "Hardware signals need review." }
    TonalCard(colors.mint, colors.onMint, padding = 16.dp, spacing = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).background(if (colors.dark) colors.success else Color(0xFF0D6248), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) { Text("✓", color = if (colors.dark) Color(0xFF0D2B23) else Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(proofTitle, style = MaterialTheme.typography.titleLarge, color = colors.onMint); Text("Live AndroidKeyStore probe + shell-reported boot properties · offline, no quota.", style = MaterialTheme.typography.bodySmall, color = colors.onMint.copy(alpha = 0.9f)) }
        }
        val facts = listOf("Bootloader" to hw.deviceState.ifBlank { "unknown" }.uppercase(), "Verified boot" to hw.bootState.ifBlank { "unknown" }.uppercase(), "dm-verity" to hw.verityMode.ifBlank { "unknown" }.uppercase(), "TEE backend" to teeBackend.uppercase(), "StrongBox" to if (hw.strongBoxAdvertised) "ADVERTISED" else "not reported", "Checked" to if (report?.available == true) "offline · now" else "refresh")
        val attValue = when { attestation == null -> "CHECKING…"; !attestation.available -> "UNAVAILABLE"; attestation.hardwareBacked -> "${attestation.parsed?.attestationLevelLabel} · ${attestation.verifiedBootStateLabel} · locked=${attestation.deviceLocked}".uppercase(); else -> "PARSED · CHECK FAILED" }
        val chainValue = when { attestation == null -> "CHECKING…"; attestation.chainSignaturesValid -> "SIGNATURES OK · ${attestation.chainLength} CERTS"; else -> "NOT VERIFIED" }
        (facts + listOf("Key attestation" to attValue, "Attestation chain" to chainValue)).chunked(2).forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) { row.forEach { (label, value) -> Column(Modifier.weight(1f).background(Color.White.copy(alpha = if (colors.dark) 0.08f else 0.42f), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) { Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onMint.copy(alpha = 0.76f)); Text(value, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, lineHeight = 14.sp), color = colors.onMint, maxLines = 2) } }; if (row.size == 1) Spacer(Modifier.weight(1f)) } }
        Surface(onClick = { rawRecordOpen = !rawRecordOpen }, shape = RoundedCornerShape(16.dp), color = Color.Black.copy(alpha = if (colors.dark) 0.16f else 0.06f), contentColor = colors.onMint, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(11.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("</>", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = colors.onMint, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(7.dp))
                    Text("RAW ATTESTATION RECORD", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp), color = colors.onMint, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.weight(1f))
                    Text(if (rawRecordOpen) "▴" else "▾", style = MaterialTheme.typography.titleMedium, color = colors.onMint, fontWeight = FontWeight.ExtraBold)
                }
                if (rawRecordOpen) {
                    Spacer(Modifier.height(8.dp))
                    Text("DERIVED LOCALLY · NOT A PLAY RESPONSE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.4.sp), color = colors.onMint.copy(alpha = 0.78f), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.terminalBg, modifier = Modifier.fillMaxWidth()) {
                        SelectionContainer { Text(rawRecord, modifier = Modifier.fillMaxWidth().padding(11.dp), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.3.sp, lineHeight = 15.sp), color = colors.terminalInk) }
                    }
                }
            }
        }
    }
    TonalCard(colors.peach, colors.onPeach, padding = 16.dp, spacing = 9.dp) {
        BloomPill("SERVER REQUIRED", if (colors.dark) colors.lemon else colors.lemon, if (colors.dark) colors.onLemon else colors.onLemon)
        Text("Not configured", style = MaterialTheme.typography.headlineSmall, color = colors.onPeach)
        Text("A trusted backend is not configured in this build. No Play Integrity verdict is requested or displayed.", style = MaterialTheme.typography.bodySmall, color = colors.onPeach.copy(alpha = 0.9f))
        listOf("Basic integrity" to "meets basic Android integrity", "Device integrity" to "genuine device · passes policy", "Strong integrity" to "hardware-backed strong integrity", "App & account" to "app recognition · licensing · account details").forEach { (title, sub) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onPeach); Text(sub, style = MaterialTheme.typography.bodySmall, color = colors.onPeach.copy(alpha = 0.82f)) }; BloomPill("NOT CHECKED", if (colors.dark) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.46f), colors.onPeach) }
        }
        Column(Modifier.fillMaxWidth().background(if (colors.dark) Color.Black.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.34f), RoundedCornerShape(16.dp)).padding(11.dp)) { Text("TO TURN THIS ON", style = MaterialTheme.typography.labelSmall, color = colors.onPeach.copy(alpha = 0.8f)); Spacer(Modifier.height(3.dp)); Text("Google Cloud project with Play Integrity enabled · Play Console linkage for package and signing certificate · trusted verification server · service-account credentials only on backend.", style = MaterialTheme.typography.bodySmall, color = colors.onPeach.copy(alpha = 0.92f)) }
        PrimaryAction("Configure backend in Settings →", onOpenSettings, icon = null)
    }
    Text("Hardware signals are shell-visible properties. The attestation row comes from a fresh AndroidKeyStore key whose extension was parsed and certificate signatures checked offline; unavailable devices say so. This is not a Play Integrity verdict, and PASS is never shown without a real server response.", style = MaterialTheme.typography.bodySmall, color = colors.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp))
    PrimaryAction("Refresh offline evidence", onRefresh, background = colors.lavender, foreground = colors.onLavender, icon = Icons.Rounded.Refresh)
}

