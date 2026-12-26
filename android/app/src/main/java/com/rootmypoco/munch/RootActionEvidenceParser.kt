package com.rootmypoco.munch

/** One optional read-only action that actually returned output inside the verified root child. */
data class ReturnedActionEvidence(
    val id: String,
    val label: String,
    val description: String,
    val value: String,
)

/**
 * Extracts returned optional-action evidence from the captured native stdout.
 * It only reads `[session-cmd] <allowlisted command>` blocks emitted by the native orchestrator.
 * No command text is accepted from the user and no value is invented when the block is absent.
 */
object RootActionEvidenceParser {
    fun parse(raw: String, selectedIds: Set<String>): List<ReturnedActionEvidence> {
        if (raw.isBlank()) return emptyList()
        val lines = raw.lines().map { it.trimEnd() }
        return RootActions.optional.filter { it.id in selectedIds }.mapNotNull { action ->
            val marker = "[session-cmd] ${action.command}"
            val start = lines.indexOfFirst { it.trim() == marker }
            if (start < 0) return@mapNotNull null
            val output = mutableListOf<String>()
            var index = start + 1
            while (index < lines.size) {
                val line = lines[index].trim()
                if (line.startsWith("[session-cmd]") || line.startsWith("[session-exit]") || line.startsWith("---")) break
                if (line.isNotEmpty()) output += line
                index++
            }
            if (output.isEmpty()) return@mapNotNull null
            val value = when (action.id) {
                "caps" -> {
                    val wanted = listOf("CapPrm", "CapEff", "CapBnd")
                    val found = wanted.mapNotNull { name -> output.firstOrNull { it.startsWith("$name:") }?.substringAfter(":")?.trim()?.takeIf { it.isNotEmpty() } }
                    if (found.size == 3 && found.distinct().size == 1) "CapPrm · CapEff · CapBnd = ${found.first()}"
                    else output.filter { it.startsWith("Cap") }.joinToString(" · ")
                }
                else -> output.joinToString(" · ")
            }.take(240)
            ReturnedActionEvidence(action.id, action.label, action.description, value)
        }
    }
}
