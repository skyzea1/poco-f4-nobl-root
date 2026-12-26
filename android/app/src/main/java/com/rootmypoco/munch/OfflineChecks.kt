package com.rootmypoco.munch

enum class CheckTone { GOOD, INFO, WARN }

data class OfflineCheck(val id: String, val title: String, val detail: String, val tone: CheckTone)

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
        checks += OfflineCheck(
            "identity", "Bridge identity · Shizuku shell",
            when {
                id.isBlank() -> "Identity not reported by the bridge."
                id.contains("uid=0(root)") -> "$id — bridge is already privileged; this does not prove RootMyPoco performed a write."
                id.contains("uid=2000(shell)") -> "${id.substringBefore(" groups=").substringBefore(" context=")}${if (id.contains(" context=")) " · " + id.substringAfter(" context=").substringBefore(" ") else ""} — normal ADB-shell identity. RootMyPoco root exists only inside its verified native child session."
                else -> id
            },
            if (id.isBlank()) CheckTone.INFO else CheckTone.INFO,
        )
        checks += OfflineCheck(
            "selinux", "SELinux mode",
            when (selinux.lowercase()) {
                "enforcing" -> "Enforcing."
                "permissive" -> "Permissive — could be a temporary RootMyPoco session or another change. Permissive alone is not proof of persistent root."
                "" -> "SELinux mode not reported."
                else -> "$selinux (unexpected value)."
            },
            if (selinux.equals("enforcing", true)) CheckTone.GOOD else CheckTone.WARN,
        )
        checks += OfflineCheck(
            "artifacts", "su binaries and root-manager directories",
            if (artifacts.isEmpty()) "None found in the checked common paths." else "Found: ${artifacts.joinToString()}",
            if (artifacts.isEmpty()) CheckTone.GOOD else CheckTone.WARN,
        )
        val safeProps = props.filter { it.isNotBlank() }
        checks += OfflineCheck(
            "properties", "Root-manager properties",
            if (safeProps.isEmpty()) "No Magisk, KernelSU or APatch properties in the getprop snapshot." else "Reported: ${safeProps.take(6).joinToString(" · ")}",
            if (safeProps.isEmpty()) CheckTone.GOOD else CheckTone.WARN,
        )
        val mountProblems = mounts.filter { m -> Regex("""\b(rw|tmpfs)\b""", RegexOption.IGNORE_CASE).containsMatchIn(m) }
        checks += OfflineCheck(
            "mounts", "System, vendor and verified mounts",
            when {
                mounts.isEmpty() -> "No matching mounts returned; check manually if this is unexpected."
                mountProblems.isNotEmpty() -> "Writable or overlay-like mount reported: ${mountProblems.first()}"
                else -> "Checked mounts report read-only operation; no writable overlay in this snapshot."
            },
            if (mounts.isNotEmpty() && mountProblems.isEmpty()) CheckTone.GOOD else if (mounts.isEmpty()) CheckTone.INFO else CheckTone.WARN,
        )
        val hw = HardwareSummary(values["RMP_BOOT"].orEmpty(), values["RMP_DEVICE_STATE"].orEmpty(), values["RMP_FLASH_LOCKED"].orEmpty(), values["RMP_VERITY"].orEmpty(), values["RMP_TEE"].orEmpty(), values["RMP_KEYSTORE_HW"].orEmpty(), strongBoxAdvertised)
        checks += OfflineCheck(
            "verified-boot", "Verified-boot signals",
            if (hw.lockedSignals) "verifiedBootState=green · deviceState=locked · flash.locked=1 · veritymode=enforcing."
            else "Reported: boot=${hw.bootState.ifBlank { "unknown" }} · device=${hw.deviceState.ifBlank { "unknown" }} · flash.locked=${hw.flashLocked.ifBlank { "unknown" }} · verity=${hw.verityMode.ifBlank { "unknown" }}.",
            if (hw.lockedSignals) CheckTone.GOOD else CheckTone.WARN,
        )
        val completedCleanup = traceText.contains("auto-stage1-ok") && traceText.contains("generic-cleanup-ok") && traceText.contains("session-shutdown") && traceText.contains("AUTO_RC=0")
        checks += OfflineCheck(
            "temporary-session", "Temporary RootMyPoco session vs persistent root",
            when {
                completedCleanup -> "Durable trace records the RootMyPoco memory-only chain, cleanup and shutdown. This is a temporary session, not a persistent root install."
                traceText.isNotBlank() -> "A durable native trace exists on this boot but does not show complete verified cleanup. Inspect it before another run."
                else -> "No durable RootMyPoco trace found on this boot. Temporary root is lost on reboot by design."
            },
            if (completedCleanup) CheckTone.GOOD else CheckTone.INFO,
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
