package com.rootmypoco.munch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RootLogParserTest {
    private val success = listOf(
        "auto-start", "auto-preflight-ok", "w-stack-votes=4260/4291 n=4291", "auto-stage1-ok", "auto-stage3-exec",
        "session-ready", "session-child-repair rg=0 ge=0 ru=0 ue=0", "generic-cleanup-ok", "session-eof", "session-shutdown", "AUTO_RC=0",
        "---TRACE---", "---ROOT_OUTPUT---", "uid=0(root) gid=0(root) groups=0(root)", "Enforcing", "Uid:\t0\t0\t0\t0", "Gid:\t0\t0\t0\t0", "CapEff:\t0000003fffffffff", "ROOT_APP_OK", "NATIVE_RC=0",
    ).joinToString("\n")

    @Test fun verifiedRunRequiresEveryDirectEvidenceMarker() {
        val result = RootLogParser.analyze(success, running = false, transportExit = 0)
        assertTrue(result.evidence.verified)
        assertTrue(result.finished)
        assertNull(result.failureExplanation)
        assertTrue(result.steps.all { it.state == StepState.DONE })
        assertEquals(0, result.nativeRc)
        assertEquals("Verified", result.currentPhase)
    }

    @Test fun missingCapabilityOrRootChildIsNotVerified() {
        val raw = success.replace("CapEff:\t0000003fffffffff", "CapEff:\t0000000000000000").replace("ROOT_APP_OK", "NOT_ROOT")
        val result = RootLogParser.analyze(raw, running = false, transportExit = 0)
        assertFalse(result.evidence.capFull)
        assertFalse(result.evidence.rootAppOk)
        assertFalse(result.evidence.verified)
        assertNotNull(result.failureExplanation)
        assertTrue(result.failureExplanation!!.contains("NOT verified"))
        assertEquals(StepState.FAILED, result.steps.last().state)
    }

    @Test fun refusalIsExplainedAsNoWriteAndRequiresReboot() {
        val raw = listOf("auto-start", "auto-refuse-not-enforcing", "AUTO_RC=13", "NATIVE_RC=13").joinToString("\n")
        val result = RootLogParser.analyze(raw, running = false, transportExit = 0)
        assertFalse(result.evidence.verified)
        assertTrue(result.failureExplanation!!.contains("Refused before any kernel write"))
        assertEquals(StepState.FAILED, result.steps.first().state)
        assertEquals(13, result.nativeRc)
    }

    @Test fun runningLogDoesNotClaimCompletion() {
        val partial = listOf("auto-start", "auto-preflight-ok", "w-stack-votes=2500/2510 n=2510").joinToString("\n")
        val result = RootLogParser.analyze(partial, running = true)
        assertFalse(result.finished)
        assertFalse(result.evidence.verified)
        assertNull(result.failureExplanation)
        assertEquals(StepState.DONE, result.steps[0].state)
        assertEquals(StepState.ACTIVE, result.steps[2].state)
        assertEquals("Stage 1 · SELinux", result.currentPhase)
    }

    @Test fun nativeZeroReturnWithoutAutoRcMarkerIsAccepted() {
        val raw = success.replace("AUTO_RC=0\n", "")
        assertFalse(raw.contains("AUTO_RC=0"))
        val result = RootLogParser.analyze(raw, running = false, transportExit = 0)
        assertTrue(result.evidence.nativeRcZero)
        assertTrue(result.evidence.autoRcZero)
        assertTrue(result.evidence.verified)
        assertNull(result.failureExplanation)
    }

    @Test fun weakSampleSpinAbortIsExplainedAsFailClosedNoWrite() {
        val raw = listOf("auto-start", "auto-preflight-ok", "leak-start", "w-stack-votes=860/879 n=879 lo_sp=0xffffff8008033b30", "w-stack-weak-fail-closed", "w-weak-spin-abort", "---TRACE---", "CONTROLLER_ABORT=Native weak-sample reliability gate parked its worker before any kernel write; the controller terminated the stuck attempt.").joinToString("\n")
        val result = RootLogParser.analyze(raw, running = false, transportExit = null)
        assertTrue(result.finished)
        assertFalse(result.evidence.verified)
        org.junit.Assert.assertNotNull(result.failureExplanation)
        assertTrue(result.failureExplanation!!.contains("refused the trigger before any kernel write"))
        assertTrue(result.failureExplanation!!.contains("860/879 n=879"))
        assertTrue(result.failureExplanation!!.contains("terminated the stuck attempt"))
        assertEquals(StepState.FAILED, result.steps.first { it.key == "stage1" }.state)
        assertEquals(StepState.DONE, result.steps.first { it.key == "leak" }.state)
    }

    @Test fun perfMmapEnomemIsExplainedAsFailClosedNoWrite() {
        val raw = listOf("auto-start", "auto-preflight-ok", "leak-start", "perf mmap failed errno=12", "NATIVE_RC=20", "---TRACE---").joinToString("\n")
        val result = RootLogParser.analyze(raw, running = false, transportExit = 0)
        assertTrue(result.finished)
        assertFalse(result.evidence.verified)
        assertNotNull(result.failureExplanation)
        assertTrue(result.failureExplanation!!.contains("ENOMEM"))
        assertTrue(result.failureExplanation!!.contains("perf mmap errno=12"))
        assertEquals(20, result.nativeRc)
    }
}
