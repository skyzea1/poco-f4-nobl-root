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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rootmypoco.munch.CheckTone
import com.rootmypoco.munch.KeyAttestationResult
import com.rootmypoco.munch.OfflineReport
import com.rootmypoco.munch.ReliabilityStats
import com.rootmypoco.munch.RunRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ThemeMode(val label: String) { DARK("DARK"), SYSTEM("SYSTEM"), LIGHT("LIGHT") }

private fun formatTimestamp(ms: Long): String = SimpleDateFormat("MMM d · HH:mm:ss", Locale.getDefault()).format(Date(ms))
private fun formatDuration(ms: Long): String = if (ms < 60_000) "%.1f s".format(ms / 1000.0) else "%d m %02d s".format(ms / 60_000, (ms / 1000) % 60)

@Composable
fun HistoryScreen(colors: BloomPalette, runs: List<RunRecord>, onClear: () -> Unit, onGoHome: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    val selected = runs.firstOrNull { it.id == selectedId } ?: runs.firstOrNull()
    BloomHeader(colors, "HISTORY · 05", "Your runs.", "Little moments, kept locally. Nothing leaves the phone.")
    if (runs.isEmpty()) {
        TonalCard(colors.lavender, colors.onLavender) { Text("No runs yet.", style = MaterialTheme.typography.headlineSmall); Text("After a native attempt, its result and full log appear here. Only the latest eight records are kept on this device.", style = MaterialTheme.typography.bodySmall) }
        PrimaryAction("Go to Home", onGoHome, background = colors.primary, foreground = colors.onPrimary)
        return
    }
    val summary = ReliabilityStats.summarize(runs)
    TonalCard(colors.surfaceRaised, colors.ink, padding = 15.dp, spacing = 5.dp) {
        Text("OBSERVED RELIABILITY · THIS DEVICE ONLY", style = MaterialTheme.typography.labelMedium, color = colors.muted)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            MiniMetric("RECORDED", "${summary.recorded}", colors, colors.ink); Spacer(Modifier.width(14.dp))
            MiniMetric("VERIFIED", "${summary.verifiedPercent}%", colors, colors.success); Spacer(Modifier.width(14.dp))
            MiniMetric("INTERRUPTED*", "${summary.interrupted}", colors, colors.warning)
        }
        Text("Descriptive local history only. *Interrupted = controller recorded a start but no completion before the app stopped; panic/reboot is suspected, not confirmed. Small samples are not a stable reliability rate.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
    }
    val featured = runs.first()
    TonalCard(if (featured.verified) colors.lavender else colors.dangerContainer, if (featured.verified) colors.onLavender else colors.onDangerContainer, padding = 17.dp, spacing = 6.dp) {
        BloomPill("RUN 01 · FEATURED · ${formatTimestamp(featured.timestamp).uppercase()}", if (colors.dark) Color.White.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.55f), if (featured.verified) colors.onLavender else colors.onDangerContainer)
        Text(if (featured.verified) "Root verified!" else "Not verified", style = MaterialTheme.typography.headlineSmall, color = if (featured.verified) colors.onLavender else colors.onDangerContainer)
        Text(featured.explanation.ifBlank { if (featured.verified) "Direct native evidence passed every check." else "Inspect the durable trace before retrying." }, style = MaterialTheme.typography.bodySmall, color = (if (featured.verified) colors.onLavender else colors.onDangerContainer).copy(alpha = 0.9f))
        if (featured.verified) {
            val chipBg = if (colors.dark) Color.White.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.5f)
            listOf("uid 0", "clean gid", "full caps", "ROOT_APP_OK", "AUTO_RC=0", "NATIVE_RC=0").chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { chip -> BloomPill("✓ $chip", chipBg, colors.onLavender) } }
            }
            Surface(shape = RoundedCornerShape(13.dp), color = chipBg, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.Top) {
                    Text("i", style = MaterialTheme.typography.titleMedium, color = colors.onLavender, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Ours — this run only.", style = MaterialTheme.typography.bodySmall, color = colors.onLavender, fontWeight = FontWeight.ExtraBold)
                        Text("The verified root belongs to RootMyPoco’s temporary native child. It is not persistent compromise; reboot clears it.", style = MaterialTheme.typography.bodySmall, color = colors.onLavender.copy(alpha = 0.9f))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.Bottom) {
            MiniMetric("ELAPSED", formatDuration(featured.durationMs), colors, if (featured.verified) colors.onLavender else colors.onDangerContainer)
            Spacer(Modifier.width(14.dp)); MiniMetric("NATIVE_RC", featured.nativeRc?.toString() ?: "—", colors, if (featured.verified) colors.onLavender else colors.onDangerContainer)
            Spacer(Modifier.width(14.dp)); MiniMetric("VERSION", featured.versionName, colors, if (featured.verified) colors.onLavender else colors.onDangerContainer)
            Spacer(Modifier.weight(1f))
            BloomPill(if (featured.verified) "COMPLETE" else "REVIEW", colors.success.copy(alpha = 0.18f), if (featured.verified) colors.success else colors.onDangerContainer)
        }
    }
    if (runs.size > 1) {
        Text("EARLIER RUNS", style = MaterialTheme.typography.labelMedium, color = colors.muted, modifier = Modifier.padding(top = 4.dp, start = 3.dp))
        runs.drop(1).forEachIndexed { index, run ->
            val active = selected?.id == run.id
            val bg = if (active) colors.lavender else colors.surfaceRaised
            val fg = if (active) colors.onLavender else colors.ink
            Surface(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable { selectedId = run.id }, shape = RoundedCornerShape(24.dp), color = bg, contentColor = fg) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).background(if (run.verified) colors.mint else colors.peach, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Text(if (run.verified) "✓" else "!", color = if (run.verified) colors.onMint else colors.onPeach, fontWeight = FontWeight.ExtraBold) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { Text(if (run.verified) "Root verified" else "Not verified", style = MaterialTheme.typography.titleMedium, color = fg); Text("${formatTimestamp(run.timestamp)} · ${formatDuration(run.durationMs)}", style = MaterialTheme.typography.bodySmall, color = if (active) colors.onLavender.copy(alpha = 0.8f) else colors.muted) }
                    Text("#${index + 2}", style = MaterialTheme.typography.labelMedium, color = if (active) colors.onLavender else colors.muted)
                }
            }
        }
    }
    val selectedIndex = runs.indexOfFirst { it.id == selected?.id }.let { if (it < 0) 0 else it }
    if (selected != null) {
        TerminalLog(colors, "DURABLE TRACE · RUN %02d".format(selectedIndex + 1), if (selected.verified) "✓ VERIFIED" else "REVIEW", selected.log, "No output captured.")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PrimaryAction(if (copied) "Copied ✓" else "Copy trace", { clipboard.setText(AnnotatedString(selected.log)); copied = true }, modifier = Modifier.weight(1f), background = colors.lavender, foreground = colors.onLavender)
            PrimaryAction("Clear history", { confirmClear = true }, modifier = Modifier.weight(1f), background = colors.peach, foreground = colors.onPeach)
        }
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false }, title = { Text("Clear local run history?") }, text = { Text("This removes the ${runs.size} saved run records and their logs from this device. It does not touch the native trace in /data/local/tmp.") },
        confirmButton = { TextButton(onClick = { onClear(); selectedId = null; copied = false; confirmClear = false }) { Text("Clear") } }, dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Keep") } },
    )
}

@Composable
private fun MiniMetric(label: String, value: String, colors: BloomPalette, color: Color) {
    Column { Text(label, style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.7f)); Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color) }
}

@Composable
fun SettingsScreen(colors: BloomPalette, themeMode: ThemeMode, onThemeMode: (ThemeMode) -> Unit, bridgeStatus: String, bridgeGranted: Boolean, versionName: String, debugBuild: Boolean, runsCount: Int, report: OfflineReport?, pollingEnabled: Boolean, onPollingChange: (Boolean) -> Unit, onCheckUpdates: () -> Unit, attestation: KeyAttestationResult?, onOpenIntegrity: () -> Unit) {
    val offlineGood = report?.checks?.count { it.tone == CheckTone.GOOD } ?: 0
    val offlineInfo = report?.checks?.count { it.tone == CheckTone.INFO } ?: 0
    BloomHeader(colors, "SETTINGS · 06", "Make it yours.", "M3 Bloom appearance, safeguards and build identity.")
    TonalCard(colors.lavender, colors.onLavender, padding = 15.dp, spacing = 9.dp) {
        Text("APPEARANCE", style = MaterialTheme.typography.labelMedium, color = colors.onLavender.copy(alpha = 0.82f))
        Row(Modifier.fillMaxWidth().background(if (colors.dark) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.3f), RoundedCornerShape(50)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ThemeMode.entries.forEach { mode ->
                val selected = mode == themeMode
                Surface(onClick = { onThemeMode(mode) }, shape = RoundedCornerShape(50), color = if (selected) colors.primary else Color.Transparent, contentColor = if (selected) colors.onPrimary else colors.onLavender, modifier = Modifier.weight(1f)) {
                    Text(mode.label, modifier = Modifier.padding(vertical = 9.dp).fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold)
                }
            }
        }
        Text("M3 Bloom · ${if (colors.dark) "deep tonal dark" else "expressive pastel light"} · saved on this device. SYSTEM follows Android’s appearance.", style = MaterialTheme.typography.bodySmall, color = colors.onLavender.copy(alpha = 0.86f))
    }
    TonalCard(colors.mint, colors.onMint, padding = 16.dp, spacing = 2.dp) {
        Text("SAFETY", style = MaterialTheme.typography.labelMedium, color = colors.onMint.copy(alpha = 0.82f), modifier = Modifier.padding(bottom = 4.dp))
        InfoRow("Require fresh Enforcing boot", "LOCKED · native preflight checks kernel, uid 2000, Enforcing state and this-boot marker", colors) { BloomToggle(true, colors) }
        InfoRow("Verify payload SHA-256", "LOCKED · bundled asset and staged on-device file must both match", colors) { BloomToggle(true, colors) }
        InfoRow("Temporary memory-only root", "Reboot restores stock state · no partition is written", colors) { BloomToggle(true, colors) }
        InfoRow("Privileged bridge", bridgeStatus, colors) { BloomToggle(bridgeGranted, colors) }
        InfoRow("Live log polling · 1200 ms", if (pollingEnabled) "ON · durable trace polled while a run is active" else "OFF · final trace only · for reliability A/B comparison", colors) { Box(Modifier.clip(CircleShape).clickable { onPollingChangeSafe(onPollingChange, !pollingEnabled) }.padding(4.dp)) { BloomToggle(pollingEnabled, colors) } }
    }
    TonalCard(colors.pink, colors.onPink, padding = 16.dp, spacing = 3.dp) {
        Text("INTEGRITY", style = MaterialTheme.typography.labelMedium, color = colors.onPink.copy(alpha = 0.82f), modifier = Modifier.padding(bottom = 4.dp))
        InfoRow("Hardware key attestation", when { attestation == null -> "Probing AndroidKeyStore…"; attestation.hardwareBacked -> "${attestation.parsed?.attestationLevelLabel} · chain signatures verified · boot ${attestation.verifiedBootStateLabel} · device locked=${attestation.deviceLocked}"; attestation.available -> "Parsed, but hardware/chain/challenge checks were not all satisfied"; else -> "Unavailable on this device: ${attestation.error}" }, colors) { BloomPill(if (attestation?.hardwareBacked == true) "VERIFIED" else if (attestation == null) "CHECKING" else "CHECK", colors.onPink.copy(alpha = 0.14f), colors.onPink) }
        InfoRow("Offline root/tamper checks", if (report?.available == true) "${report.checks.size} shell-visible checks · $offlineInfo informational · no network permission" else "Not scanned · start Shizuku and open Checks", colors) { BloomPill(if (report?.available == true) "$offlineGood/${report.checks.size} CLEAR" else "IDLE", colors.onPink.copy(alpha = 0.14f), colors.onPink) }
        InfoRow("Play Integrity backend", "Not configured · trusted server required · credentials never in APK", colors) { BloomPill("NOT CONFIGURED", if (colors.dark) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.46f), colors.onPink) }
        PrimaryAction("Open integrity report →", onOpenIntegrity, background = colors.primary, foreground = colors.onPrimary)
    }
    TonalCard(colors.lemon, colors.onLemon, padding = 16.dp, spacing = 9.dp) {
        Text("PAYLOAD & BUILD", style = MaterialTheme.typography.labelMedium, color = colors.onLemon.copy(alpha = 0.8f))
        val cells = listOf("APP VERSION" to "v$versionName", "PAYLOAD BUILD" to "2a934e5 · 63.4 KB", "PAYLOAD SHA-256" to "6337bc73…b37377", "SIGNER" to if (debugBuild) "debug · disposable" else "6a4a3181…fa0d", "UPDATES" to "off · manual", "MIN ANDROID" to "13 · API 33")
        cells.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { (label, value) ->
                    Column(Modifier.weight(1f).background(Color.White.copy(alpha = if (colors.dark) 0.08f else 0.42f), RoundedCornerShape(15.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onLemon.copy(alpha = 0.72f))
                        Text(value, style = MaterialTheme.typography.labelMedium, color = colors.onLemon, maxLines = 1)
                    }
                }
            }
        }
        Text("Run archive · $runsCount saved locally", style = MaterialTheme.typography.bodySmall, color = colors.onLemon.copy(alpha = 0.84f))
    }
    PrimaryAction("Check for updates on GitHub ↗", onCheckUpdates, background = colors.lavender, foreground = colors.onLavender)
    Text("Experimental temporary in-memory research tool · root is lost on reboot · no partition modified · GPL-2.0-only upstream research, see NOTICE. Hardware signals are platform-reported properties, not a verified attestation chain. This build requests no network permission.", style = MaterialTheme.typography.bodySmall, color = colors.muted, modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp))
}

@Composable
fun RecoveryScreen(colors: BloomPalette, lastRun: RunRecord?, sessionVerified: Boolean, bridgeGranted: Boolean, onBack: () -> Unit, onViewTrace: () -> Unit, onReboot: () -> Unit) {
    val verified = lastRun?.verified == true
    BloomHeader(colors, "RECOVERY · 07", if (verified) "Verified, safely." else "Not verified, but safe and sound.", "A clear report after the run.", onBack)
    if (lastRun == null) {
        TonalCard(colors.lavender, colors.onLavender) { Text("No run recorded yet.", style = MaterialTheme.typography.headlineSmall); Text("Recovery guidance appears after a native attempt. RootMyPoco only changes memory; reboot restores stock state.", style = MaterialTheme.typography.bodySmall) }
        PrimaryAction("Back to Home", onBack, background = colors.primary, foreground = colors.onPrimary)
    } else {
        val bg = if (verified) colors.mint else colors.dangerContainer
        val fg = if (verified) colors.onMint else colors.onDangerContainer
        TonalCard(bg, fg, padding = 17.dp, spacing = 8.dp) {
            Box(Modifier.size(56.dp).background(if (verified) (if (colors.dark) colors.success else Color(0xFF0D6248)) else (if (colors.dark) colors.danger else colors.danger), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { Text(if (verified) "✓" else "!", color = if (verified) (if (colors.dark) Color(0xFF0D2B23) else Color.White) else (if (colors.dark) Color(0xFF690005) else Color.White), fontSize = 29.sp, fontWeight = FontWeight.ExtraBold) }
            Text(if (verified) "Root was verified." else "Root wasn’t verified.", style = MaterialTheme.typography.headlineSmall, color = fg)
            Text(lastRun.explanation.ifBlank { if (verified) "Direct native evidence passed every check." else "Inspect the saved trace before retrying." }, style = MaterialTheme.typography.bodyMedium, color = fg.copy(alpha = 0.92f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { BloomPill(if (verified) "MEMORY ONLY" else "REVIEW TRACE", fg.copy(alpha = 0.12f), fg); BloomPill(if (verified) "NATIVE_RC=0" else "NATIVE_RC=${lastRun.nativeRc ?: "—"}", fg.copy(alpha = 0.12f), fg); if (sessionVerified) BloomPill("THIS SESSION", fg.copy(alpha = 0.12f), fg) }
        }
        if (verified) {
            TonalCard(colors.lavender, colors.onLavender, padding = 16.dp, spacing = 9.dp) {
                Text("DIRECT EVIDENCE · THIS RUN ONLY", style = MaterialTheme.typography.labelMedium, color = colors.onLavender.copy(alpha = 0.84f))
                RecoveryEvidenceRow(colors, "✓", "Root child proved privilege", "uid=0 with clean gid and full effective capabilities inside the verified native child.")
                RecoveryEvidenceRow(colors, "✓", "Markers and return codes agree", "ROOT_APP_OK received from the root child · AUTO_RC=0 · NATIVE_RC=0.")
                RecoveryEvidenceRow(colors, "✓", "Memory-only cleanup recorded", "No su installed · no partition or boot image written · reboot clears temporary root.")
                RecoveryEvidenceRow(colors, "i", "Expected own-root path", "Stage 1 permissive SELinux was RootMyPoco’s own temporary step inside this run—not persistent tampering.")
            }
        }
        TonalCard(colors.mint, colors.onMint, padding = 16.dp, spacing = 7.dp) {
            Text("The phone is safe.", style = MaterialTheme.typography.headlineSmall, color = colors.onMint)
            Text("RootMyPoco changes kernel memory only. A reboot clears temporary root, Permissive SELinux and credential changes. No partition or persistent boot image is modified; this is not a persistent brick.", style = MaterialTheme.typography.bodySmall, color = colors.onMint.copy(alpha = 0.92f), fontWeight = FontWeight.Medium)
            val safe = listOf("✓ Memory-only root", "✓ No su installed", "✓ No partition writes", "✓ Reboot restores stock")
            safe.chunked(2).forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { text -> Text(text, modifier = Modifier.weight(1f).background(Color.White.copy(alpha = if (colors.dark) 0.08f else 0.42f), RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 7.dp), style = MaterialTheme.typography.bodySmall, color = colors.onMint, fontWeight = FontWeight.Bold) } } }
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Review the saved trace and last durable marker.", "Stay on this fresh Enforcing boot.", "Confirm Shizuku is running and permission granted.", "Retry only with healthy battery and thermal state.", "After success, reboot to restore stock state.").forEachIndexed { index, text -> Row(verticalAlignment = Alignment.Top) { Box(Modifier.size(24.dp).background(colors.lavender, CircleShape), contentAlignment = Alignment.Center) { Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = colors.onLavender) }; Spacer(Modifier.width(9.dp)); Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f).padding(top = 2.dp)) } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PrimaryAction("View trace", onViewTrace, modifier = Modifier.weight(1f), background = colors.lavender, foreground = colors.onLavender)
            PrimaryAction(if (verified) "Reboot to clean up ↻" else "Reboot device ↻", onReboot, modifier = Modifier.weight(1f), enabled = bridgeGranted, icon = null)
        }
        if (!bridgeGranted) Text("Reboot shortcut needs Shizuku permission. You can always reboot the phone manually.", style = MaterialTheme.typography.bodySmall, color = colors.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun RecoveryEvidenceRow(colors: BloomPalette, glyph: String, title: String, body: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(24.dp).background(colors.onLavender.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
            Text(glyph, style = MaterialTheme.typography.labelSmall, color = colors.onLavender, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onLavender, fontWeight = FontWeight.ExtraBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = colors.onLavender.copy(alpha = 0.88f))
        }
    }
}

private fun onPollingChangeSafe(callback: (Boolean) -> Unit, value: Boolean) = callback(value)
