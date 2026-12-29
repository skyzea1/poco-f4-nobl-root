package com.rootmypoco.munch

/** Pure parsing of native stdout and durable markers. No Android dependency, so it is unit-testable in cloud CI. */
enum class StepState { PENDING, ACTIVE, DONE, FAILED }

data class TimelineStep(
    val key: String,
    val title: String,
    val detail: String,
    val state: StepState,
    val expectedOwnPath: Boolean = false,
)

data class RootEvidence(
    val uidRoot: Boolean = false,
    val gidClean: Boolean = false,
    val capFull: Boolean = false,
    val rootAppOk: Boolean = false,
    val nativeRcZero: Boolean = false,
    val autoRcZero: Boolean = false,
) {
    val verified: Boolean get() = uidRoot && gidClean && capFull && rootAppOk && nativeRcZero && autoRcZero
}

data class RootAnalysis(
    val evidence: RootEvidence,
    val steps: List<TimelineStep>,
    val currentPhase: String,
    val finished: Boolean,
    val failureExplanation: String?,
    val nativeRc: Int?,
)

object RootLogParser {
    private val uidStatus = Regex("""Uid:\s+0\s+0\s+0\s+0""")
    private val gidStatus = Regex("""Gid:\s+0\s+0\s+0\s+0""")
    private val capStatus = Regex("""CapEff:\s+0000003fffffffff""", RegexOption.IGNORE_CASE)
    private val idRoot = Regex("""uid=0\(root\)\s+gid=0\(root\)""")
    private val nativeRc = Regex("""NATIVE_RC=(-?\d+)""")
    private val autoRc = Regex("""AUTO_RC=(-?\d+)""")
    private val votes = Regex("""w-stack-votes=\d+/\d+\s+n=\d+""")

    private fun hasLine(raw: String, marker: String): Boolean = raw.lineSequence().any { it.trim() == marker }

    fun analyze(raw: String, running: Boolean = false, transportExit: Int? = null): RootAnalysis {
        val finished = !running && (raw.contains("NATIVE_RC=") || raw.contains("---TRACE---") || transportExit != null)
        val evidence = RootEvidence(
            uidRoot = uidStatus.containsMatchIn(raw) && idRoot.containsMatchIn(raw),
            gidClean = gidStatus.containsMatchIn(raw) && idRoot.containsMatchIn(raw),
            capFull = capStatus.containsMatchIn(raw),
            rootAppOk = hasLine(raw, "ROOT_APP_OK"),
            nativeRcZero = nativeRc.find(raw)?.groupValues?.getOrNull(1) == "0",
            /* The verified 2a934e5 binary returns its exit status to the caller as NATIVE_RC=0 and does not emit an AUTO_RC text marker. Accept either direct zero return evidence. */
            autoRcZero = nativeRc.find(raw)?.groupValues?.getOrNull(1) == "0" || autoRc.find(raw)?.groupValues?.getOrNull(1) == "0",
        )
        val preflightDone = raw.contains("auto-preflight-ok") || autoRc.find(raw)?.groupValues?.getOrNull(1) == "0"
        val refused = raw.contains("auto-refuse") || raw.contains("auto-preflight-fail")
        val preflightStarted = raw.contains("auto-start") || raw.contains("auto-preflight")
        val leakDone = votes.containsMatchIn(raw) || raw.contains("auto-leak-ok") || raw.contains("auto-stage1-ok") || evidence.rootAppOk
        val leakStarted = raw.contains("leak-start") || leakDone
        val stage1Done = raw.contains("auto-stage1-ok")
        val stage1Started = raw.contains("post-trigger") || raw.contains("auto-stage1") || (leakDone && running)
        val stage3Started = raw.contains("auto-stage3-exec") || raw.contains("auto-stage2-ok") || raw.contains("session-ready") || (stage1Done && running)
        val sessionDone = raw.contains("session-ready") || evidence.rootAppOk
        val repairStarted = raw.contains("session-ready") || raw.contains("session-child-repair")
        val repairDone = raw.contains("generic-cleanup-ok") && raw.contains("session-shutdown")
        val failedWithoutVerification = finished && !evidence.verified
        fun state(done: Boolean, started: Boolean, failed: Boolean = false): StepState = when {
            done -> StepState.DONE
            failed -> StepState.FAILED
            started && running -> StepState.ACTIVE
            else -> StepState.PENDING
        }
        val voteText = votes.find(raw)?.value?.substringAfter("w-stack-votes=")
        val steps = listOf(
            TimelineStep("preflight", "Preflight", if (preflightDone) "Kernel, shell uid and Enforcing boot accepted" else if (refused) "Refused before any kernel write" else "Checks exact kernel, boot state and this-boot marker", state(preflightDone, preflightStarted, refused || (failedWithoutVerification && !preflightDone))),
            TimelineStep("leak", "Memory leak", if (leakDone) (if (voteText != null) "Stack votes sampled · $voteText" else "Kernel sampling completed") else "Sample stack votes and recover the kernel slide", state(leakDone, leakStarted, failedWithoutVerification && preflightDone && !leakDone)),
            TimelineStep("stage1", "Stage 1 · SELinux", if (stage1Done) "Permissive write acknowledged by the orchestrator" else "Controlled SELinux write after the leak", state(stage1Done, stage1Started, failedWithoutVerification && leakDone && !stage1Done), expectedOwnPath = true),
            TimelineStep("stage3", "Stage 3 · credentials", if (sessionDone) "Credential write reached session-ready" else "Replace effective credentials inside the trigger window", state(sessionDone, stage3Started, failedWithoutVerification && stage1Done && !sessionDone)),
            TimelineStep("repair", "Repair & cleanup", if (repairDone) "Clean gid, generic cleanup and shutdown logged" else "Matched children repair credentials; release kernel state", state(repairDone, repairStarted, failedWithoutVerification && sessionDone && !repairDone)),
            TimelineStep("verified", "Verified", if (evidence.verified) "uid 0, clean gid, full caps and ROOT_APP_OK" else "Requires direct root evidence from this run", if (evidence.verified) StepState.DONE else if (failedWithoutVerification) StepState.FAILED else if (sessionDone && running) StepState.ACTIVE else StepState.PENDING),
        )
        val current = steps.lastOrNull { it.state == StepState.ACTIVE } ?: steps.lastOrNull { it.state == StepState.DONE } ?: steps.first()
        val rc = nativeRc.find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val explanation = if (failedWithoutVerification) explainFailure(raw, evidence, rc, transportExit) else null
        return RootAnalysis(evidence, steps, current.title, finished, explanation, rc)
    }

    private fun explainFailure(raw: String, evidence: RootEvidence, rc: Int?, transportExit: Int?): String {
        if (raw.contains("auto-refuse")) return "Refused before any kernel write. The boot was not clean Enforcing, or this boot already ran RootMyPoco. Reboot before retrying."
        if (raw.contains("perf mmap") && (raw.contains("errno=12") || raw.contains("ENOMEM"))) {
            return "Memory leak setup hit ENOMEM (perf mmap errno=12) because locked memory was fragmented on this boot. Failed closed before any kernel write; SELinux remained Enforcing. Reboot cleanly and retry right after unlock."
        }
        if (raw.contains("w-stack-weak-fail-closed") || raw.contains("w-weak-spin-abort")) {
            val votes = Regex("""w-stack-votes=\d+/\d+\s+n=\d+""").find(raw)?.value
            return "Reliability gate refused the trigger before any kernel write${if (votes != null) " (${votes.removePrefix("w-stack-votes=")})" else ""}: the W-stack sample was too sparse (requires n >= 2200 and votes >= 2100). The native fail-closed worker parked instead of exiting; the controller terminated the stuck attempt. SELinux and credentials were not changed. Reboot before retrying."
        }
        if (raw.contains("auto-stage1-ok") && !raw.contains("session-ready")) return "Stage 1 changed SELinux, but the credential stages did not reach session-ready. Do not retry on this boot; inspect the trace and reboot."
        if (raw.contains("w-anchor-weak-fail-closed") || raw.contains("w-anchor-resample-disagree")) {
            return "KASLR anchor gate refused the write before it happened: no cleanly separated kernel slide candidate (accepts a single sample at >=5x, or >=2 agreeing samples at >=3x; a sample below 3x is unusable and re-sampled read-only). No kernel writes were made, so this boot stays retryable - a reboot is optional."
        }
        if (raw.contains("session-ready")) return "A session was reported, but the final uid/gid/capability or exit evidence is incomplete. Treat this run as NOT verified and reboot."
        if (raw.contains("w-stack-votes=") || raw.contains("pre-trigger") || raw.contains("stamp-ret")) return "The native chain stopped before a verified root session. A weak-sample refusal or kernel panic is possible. Preserve the trace, do not blind-retry, and reboot to a clean state."
        if (rc != null && rc != 0) return "The native orchestrator returned NATIVE_RC=$rc. Treat root as NOT verified; inspect the log and reboot."
        if (transportExit != null && transportExit != 0) return "The remote shell ended with exit $transportExit before producing complete root evidence. The phone may have rebooted. Reboot and inspect the saved trace."
        val missing = buildList {
            if (!evidence.uidRoot) add("uid/euid 0")
            if (!evidence.gidClean) add("clean gid")
            if (!evidence.capFull) add("full effective capabilities")
            if (!evidence.rootAppOk) add("ROOT_APP_OK")
            if (!evidence.nativeRcZero) add("NATIVE_RC=0")
            if (!evidence.autoRcZero) add("AUTO_RC=0")
        }
        return "Root was NOT verified. Missing direct evidence: ${missing.joinToString()}. Reboot before another attempt."
    }
}