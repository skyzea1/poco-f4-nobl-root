package com.rootmypoco.munch

enum class CheckTone { GOOD, INFO, WARN }

data class OfflineCheck(
    val id: String,
    val title: String,
    val detail: String,
    val tone: CheckTone,
    val observed: String = "",
    val how: String = "",
    val scope: String = "",
    val raw: String = "",
    val tags: List<String> = emptyList(),
)

data class HardwareSummary(
    val bootState: String = "",
    val deviceState: String = "",
    val flashLocked: String = "",
    val verityMode: String = "",
    val teeType: String = "",
    val keystoreHardware: String = "",
    val strongBoxAdvertised: Boolean = false,
) {
    val lockedSignals: Boolean get() = bootState == "green" && deviceState == "locked" && flashLocked == "1" && verityMode == "enforcing"
}

data class OfflineReport(
    val available: Boolean,
    val checks: List<OfflineCheck>,
    val hardware: HardwareSummary,
    val raw: String,
    val timestamp: Long,
)

/** Pure parser for the read-only shell snapshot. No network and no root-required calls. */
object OfflineCheckParser {
    fun parse(raw: String, strongBoxAdvertised: Boolean): OfflineReport {
        val values = HashMap<String, String>()
        val artifacts = mutableListOf<String>()
        val props = mutableListOf<String>()
        val mounts = mutableListOf<String>()
        val trace = mutableListOf<String>()
        var section: String? = null
        raw.lineSequence().forEach { original ->
            val line = original.trim()
            when (line) {
                "RMP_ARTIFACTS_BEGIN" -> { section = "artifacts"; return@forEach }
                "RMP_ARTIFACTS_END" -> { section = null; return@forEach }
                "RMP_PROPS_BEGIN" -> { section = "props"; return@forEach }
                "RMP_PROPS_END" -> { section = null; return@forEach }
                "RMP_MOUNTS_BEGIN" -> { section = "mounts"; return@forEach }
                "RMP_MOUNTS_END" -> { section = null; return@forEach }
                "RMP_TRACE_BEGIN" -> { section = "trace"; return@forEach }
                "RMP_TRACE_END" -> { section = null; return@forEach }
            }
            when (section) {
                "artifacts" -> if (line.isNotEmpty()) artifacts += line.removePrefix("RMP_ARTIFACT=")
                "props" -> if (line.isNotEmpty()) props += line
                "mounts" -> if (line.isNotEmpty()) mounts += line
                "trace" -> if (line.isNotEmpty()) trace += line
                null -> if (line.startsWith("RMP_")) line.substringBefore('=').let { key -> if (key in setOf("RMP_ID", "RMP_SELINUX", "RMP_UID", "RMP_GID", "RMP_CAP", "RMP_BOOT", "RMP_DEVICE_STATE", "RMP_FLASH_LOCKED", "RMP_VERITY", "RMP_TEE", "RMP_KEYSTORE_HW")) values[key] = line.substringAfter('=', "") }
            }
        }
        val id = values["RMP_ID"].orEmpty()
        val selinux = values["RMP_SELINUX"].orEmpty()
        val traceText = trace.joinToString("\n")
        val checks = mutableListOf<OfflineCheck>()
        val identityDetail = when {
            id.isBlank() -> "Identity not reported by the bridge."
            id.contains("uid=0(root)") -> "$id — bridge is already privileged; this does not prove RootMyPoco performed a write."
            id.contains("uid=2000(shell)") -> "${id.substringBefore(" groups=").substringBefore(" context=")}${if (id.contains(" context=")) " · " + id.substringAfter(" context=").substringBefore(" ") else ""} — normal ADB-shell identity. RootMyPoco root exists only inside its verified native child session."
            else -> id
        }
        checks += OfflineCheck(
            "identity", "Bridge identity · Shizuku shell", identityDetail, CheckTone.INFO,
            observed = identityDetail,
            how = "id executed inside the read-only Shizuku shell before any root child exists.",
            scope = "Informational context only. Even a privileged bridge would not prove RootMyPoco performed a write; RootMyPoco root lives only inside its verified native child.",
            raw = id.ifBlank { "identity not reported by the bridge" },
            tags = listOf("INFO", "BRIDGE CONTEXT", "SNAPSHOT"),
        )
        val selinuxDetail = when (selinux.lowercase()) {
            "enforcing" -> "Enforcing."
            "permissive" -> "Permissive — could be a temporary RootMyPoco session or another change. Permissive alone is not proof of persistent root."
            "" -> "SELinux mode not reported."
            else -> "$selinux (unexpected value)."
        }
        checks += OfflineCheck(
            "selinux", "SELinux mode", selinuxDetail, if (selinux.equals("enforcing", true)) CheckTone.GOOD else CheckTone.WARN,
            observed = selinuxDetail,
            how = "Read-only getenforce query through the Shizuku shell.",
            scope = "Permissive alone is not proof of persistent root. RootMyPoco's own native path can make SELinux permissive temporarily inside its verified run.",
            raw = if (selinux.isBlank()) "getenforce → not reported" else "getenforce → $selinux",
            tags = listOf(if (selinux.equals("enforcing", true)) "CLEAR" else "REVIEW", "AT SCAN TIME", "POLICY STATE"),
        )
        val artifactDetail = if (artifacts.isEmpty()) "None found in the checked common paths." else "Found: ${artifacts.joinToString()}"
        checks += OfflineCheck(
            "artifacts", "su binaries and root-manager directories", artifactDetail, if (artifacts.isEmpty()) CheckTone.GOOD else CheckTone.WARN,
            observed = if (artifacts.isEmpty()) "0 of 9 tested paths exist in the shell snapshot." else "${artifacts.size} matching path(s): ${artifacts.joinToString()}",
            how = "Read-only existence tests on nine fixed paths: /system/bin/su, /system/xbin/su, /sbin/su, /su/bin/su, /data/adb/su, /data/adb/magisk, /data/adb/ksu, /data/adb/ap and /data/adb/apatch.",
            scope = "Finite path list. Absence is a useful clue, not proof: a renamed or hidden binary could evade it.",
            raw = if (artifacts.isEmpty()) "paths_checked=9 · matches=0" else "matches=${artifacts.size} · ${artifacts.joinToString(" · ")}",
            tags = if (artifacts.isEmpty()) listOf("CLEAR", "FINITE SEARCH", "NO su FOUND") else listOf("REVIEW", "PERSISTENT ARTIFACT", "FINITE SEARCH"),
        )
        val safeProps = props.filter { it.isNotBlank() }
        val propsDetail = if (safeProps.isEmpty()) "No Magisk, KernelSU or APatch properties in the getprop snapshot." else "Reported: ${safeProps.take(6).joinToString(" · ")}"
        checks += OfflineCheck(
            "properties", "Root-manager properties", propsDetail, if (safeProps.isEmpty()) CheckTone.GOOD else CheckTone.WARN,
            observed = if (safeProps.isEmpty()) "No property line matched Magisk, KernelSU, KSU or APatch names." else propsDetail,
            how = "A getprop snapshot filtered with grep -Ei 'magisk|kernelsu|ksu|apatch'.",
            scope = "Property snapshot only. Absence does not rule out a hidden implementation or a restricted property read.",
            raw = if (safeProps.isEmpty()) "matches=0 · source=getprop snapshot" else "matches=${safeProps.size} · ${safeProps.take(6).joinToString(" · ")}",
            tags = if (safeProps.isEmpty()) listOf("CLEAR", "HEURISTIC", "SNAPSHOT") else listOf("REVIEW", "PROPERTY MATCH", "SNAPSHOT"),
        )
        val mountProblems = mounts.filter { m -> Regex("""\b(rw|tmpfs)\b""", RegexOption.IGNORE_CASE).containsMatchIn(m) }
        val mountsDetail = when {
            mounts.isEmpty() -> "No matching mounts returned; check manually if this is unexpected."
            mountProblems.isNotEmpty() -> "Writable or overlay-like mount reported: ${mountProblems.first()}"
            else -> "Checked mounts report read-only operation; no writable overlay in this snapshot."
        }
        checks += OfflineCheck(
            "mounts", "System, vendor and verified mounts", mountsDetail, if (mounts.isNotEmpty() && mountProblems.isEmpty()) CheckTone.GOOD else if (mounts.isEmpty()) CheckTone.INFO else CheckTone.WARN,
            observed = mountsDetail,
            how = "mount output filtered to protected system, vendor, product, system_ext, odm or boot paths through the Shizuku shell.",
            scope = "Only reported mount lines were inspected. A read-only overlay is expected for RootMyPoco and is not counted as tampering.",
            raw = when { mounts.isEmpty() -> "no matching mount lines returned"; mountProblems.isNotEmpty() -> "writable_or_tmpfs_matches=${mountProblems.size} · ${mountProblems.first()}"; else -> "writable_or_tmpfs_matches=0 · read-only paths=${mounts.size} · read-only overlay allowed" },
            tags = when { mounts.isEmpty() -> listOf("INFO", "NO MATCHING LINES"); mountProblems.isNotEmpty() -> listOf("REVIEW", "WRITABLE MOUNT", "CHECK TRACE"); else -> listOf("CLEAR", "READ-ONLY", "OWN OVERLAY EXPECTED") },
        )
        val hw = HardwareSummary(values["RMP_BOOT"].orEmpty(), values["RMP_DEVICE_STATE"].orEmpty(), values["RMP_FLASH_LOCKED"].orEmpty(), values["RMP_VERITY"].orEmpty(), values["RMP_TEE"].orEmpty(), values["RMP_KEYSTORE_HW"].orEmpty(), strongBoxAdvertised)
        val bootDetail = if (hw.lockedSignals) "verifiedBootState=green · deviceState=locked · flash.locked=1 · veritymode=enforcing." else "Reported: boot=${hw.bootState.ifBlank { "unknown" }} · device=${hw.deviceState.ifBlank { "unknown" }} · flash.locked=${hw.flashLocked.ifBlank { "unknown" }} · verity=${hw.verityMode.ifBlank { "unknown" }}."
        checks += OfflineCheck(
            "verified-boot", "Verified-boot signals", bootDetail, if (hw.lockedSignals) CheckTone.GOOD else CheckTone.WARN,
            observed = bootDetail,
            how = "Read-only getprop queries through the Shizuku shell.",
            scope = "Platform-reported boot properties, not a cryptographic attestation chain. The hardware-backed AndroidKeyStore record is shown separately in Integrity.",
            raw = "ro.boot.verifiedbootstate=${hw.bootState.ifBlank { "unknown" }} · ro.boot.vbmeta.device_state=${hw.deviceState.ifBlank { "unknown" }} · ro.boot.flash.locked=${hw.flashLocked.ifBlank { "unknown" }} · ro.boot.veritymode=${hw.verityMode.ifBlank { "unknown" }}",
            tags = listOf(if (hw.lockedSignals) "CLEAR" else "REVIEW", "BOOT START", "NOT ATTESTATION"),
        )
        val completedCleanup = traceText.contains("auto-stage1-ok") && traceText.contains("generic-cleanup-ok") && traceText.contains("session-shutdown")
        val sessionDetail = when {
            completedCleanup -> "Durable trace records the RootMyPoco memory-only chain, cleanup and shutdown. This is a temporary session, not a persistent root install."
            traceText.isNotBlank() -> "A durable native trace exists on this boot but does not show complete verified cleanup. Inspect it before another run."
            else -> "No durable RootMyPoco trace found on this boot. Temporary root is lost on reboot by design."
        }
        checks += OfflineCheck(
            "temporary-session", "Temporary RootMyPoco session vs persistent root", sessionDetail, if (completedCleanup) CheckTone.GOOD else CheckTone.INFO,
            observed = sessionDetail,
            how = "Read-only tail of the last 48 lines of /data/local/tmp/gl12.log through the Shizuku shell.",
            scope = "Expected RootMyPoco evidence scoped to this boot and run. It is not evidence of persistent compromise; reboot removes the session.",
            raw = when { completedCleanup -> if (traceText.contains("AUTO_RC=0")) "auto-stage1-ok · generic-cleanup-ok · session-shutdown · AUTO_RC=0" else "auto-stage1-ok · generic-cleanup-ok · session-shutdown"; traceText.isNotBlank() -> "durable trace present · cleanup incomplete"; else -> "no durable RootMyPoco trace found on this boot" },
            tags = when { completedCleanup -> listOf("CLEAR", "OUR ROOT", "THIS RUN ONLY", "EXPECTED"); traceText.isNotBlank() -> listOf("INFO", "INCOMPLETE CLEANUP", "INSPECT TRACE"); else -> listOf("INFO", "NO TRACE THIS BOOT") },
        )
        return OfflineReport(true, checks, hw, raw, System.currentTimeMillis())
    }
}

object OfflineChecksRunner {
    private val script = """
        echo RMP_ID=${'$'}(id)
        echo RMP_SELINUX=${'$'}(getenforce 2>/dev/null)
        echo RMP_UID=${'$'}(grep '^Uid:' /proc/self/status 2>/dev/null)
        echo RMP_GID=${'$'}(grep '^Gid:' /proc/self/status 2>/dev/null)
        echo RMP_CAP=${'$'}(grep '^CapEff:' /proc/self/status 2>/dev/null)
        echo RMP_BOOT=${'$'}(getprop ro.boot.verifiedbootstate)
        echo RMP_DEVICE_STATE=${'$'}(getprop ro.boot.vbmeta.device_state)
        echo RMP_FLASH_LOCKED=${'$'}(getprop ro.boot.flash.locked)
        echo RMP_VERITY=${'$'}(getprop ro.boot.veritymode)
        echo RMP_TEE=${'$'}(getprop ro.boot.teetype)
        echo RMP_KEYSTORE_HW=${'$'}(getprop ro.hardware.keystore)
        echo RMP_ARTIFACTS_BEGIN
        for p in /system/bin/su /system/xbin/su /sbin/su /su/bin/su /data/adb/su /data/adb/magisk /data/adb/ksu /data/adb/ap /data/adb/apatch; do [ -e "${'$'}p" ] && echo "RMP_ARTIFACT=${'$'}p"; done
        echo RMP_ARTIFACTS_END
        echo RMP_PROPS_BEGIN
        getprop 2>/dev/null | grep -Ei 'magisk|kernelsu|ksu|apatch' || true
        echo RMP_PROPS_END
        echo RMP_MOUNTS_BEGIN
        mount 2>/dev/null | grep -E ' on /(system|vendor|product|system_ext|odm|boot)( |/)' || true
        echo RMP_MOUNTS_END
        echo RMP_TRACE_BEGIN
        tail -n 48 /data/local/tmp/gl12.log 2>/dev/null || true
        echo RMP_TRACE_END
    """.trimIndent()

    fun run(strongBoxAdvertised: Boolean): OfflineReport {
        if (!ShizukuController.isGranted()) {
            return OfflineReport(false, listOf(OfflineCheck("bridge", "Offline checks need the privileged bridge", "Start Shizuku and grant RootMyPoco permission. No network permission is used.", CheckTone.INFO)), HardwareSummary(strongBoxAdvertised = strongBoxAdvertised), "", System.currentTimeMillis())
        }
        return try {
            val raw = ShizukuController.capture(arrayOf("sh", "-c", script))
            OfflineCheckParser.parse(raw, strongBoxAdvertised)
        } catch (t: Throwable) {
            OfflineReport(false, listOf(OfflineCheck("bridge", "Offline checks could not complete", t.message ?: t.javaClass.simpleName, CheckTone.WARN)), HardwareSummary(strongBoxAdvertised = strongBoxAdvertised), "", System.currentTimeMillis())
        }
    }
}
