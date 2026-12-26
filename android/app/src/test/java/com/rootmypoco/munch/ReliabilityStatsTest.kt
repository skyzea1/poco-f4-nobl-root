package com.rootmypoco.munch

import org.junit.Assert.assertEquals
import org.junit.Test

class ReliabilityStatsTest {
    private fun run(id: Long, verified: Boolean, title: String) = RunRecord(id, id, 1000, verified, title, "", null, "0.3.0", "2a934e5", "")

    @Test fun interruptedRunsAreCountedSeparatelyFromCompletedFailures() {
        val summary = ReliabilityStats.summarize(listOf(run(4, true, "Root session verified"), run(3, false, "Interrupted · panic or reboot suspected"), run(2, false, "Not verified"), run(1, false, "Interrupted · panic or reboot suspected")))
        assertEquals(4, summary.recorded); assertEquals(1, summary.verified); assertEquals(1, summary.otherIncomplete); assertEquals(2, summary.interrupted)
        assertEquals(25, summary.verifiedPercent); assertEquals(50, summary.interruptedPercent); assertEquals(50, summary.completedSuccessPercent)
    }

    @Test fun emptyArchiveHasZeroRatesWithoutDivisionByZero() {
        val summary = ReliabilityStats.summarize(emptyList())
        assertEquals(0, summary.recorded); assertEquals(0, summary.verifiedPercent); assertEquals(0, summary.interruptedPercent); assertEquals(0, summary.completedSuccessPercent)
    }
}
