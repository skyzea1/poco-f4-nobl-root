package com.rootmypoco.munch

/** Local descriptive statistics only. An interrupted run is suspected panic/reboot/loss, not a confirmed kernel panic. */
data class ReliabilitySummary(
    val recorded: Int,
    val verified: Int,
    val otherIncomplete: Int,
    val interrupted: Int,
) {
    val verifiedPercent: Int get() = if (recorded == 0) 0 else ((verified * 100.0) / recorded).toInt()
    val interruptedPercent: Int get() = if (recorded == 0) 0 else ((interrupted * 100.0) / recorded).toInt()
    val completed: Int get() = verified + otherIncomplete
    val completedSuccessPercent: Int get() = if (completed == 0) 0 else ((verified * 100.0) / completed).toInt()
}

object ReliabilityStats {
    fun summarize(runs: List<RunRecord>): ReliabilitySummary {
        val interrupted = runs.count { it.title.startsWith("Interrupted") }
        val verified = runs.count { it.verified }
        return ReliabilitySummary(runs.size, verified, runs.size - verified - interrupted, interrupted)
    }
}
