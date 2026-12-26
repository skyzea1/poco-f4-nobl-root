package com.rootmypoco.munch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RootActionEvidenceParserTest {
    private val raw = """
        [session-cmd] id
        uid=0(root) gid=0(root) groups=0(root) context=u:r:kernel:s0
        [session-cmd] uname -a
        Linux localhost 4.19.157-perf-g1f9b135a6fcc #1 SMP PREEMPT aarch64 Toybox
        [session-cmd] cat /proc/self/attr/current
        u:r:kernel:s0
        [session-cmd] grep Cap /proc/self/status
        CapInh: 0000000000000000
        CapPrm: 0000003fffffffff
        CapEff: 0000003fffffffff
        CapBnd: 0000003fffffffff
        CapAmb: 0000000000000000
        [session-cmd] echo ROOT_APP_OK
        ROOT_APP_OK
        [session-exit] status=0x0
    """.trimIndent()

    @Test fun extractsOnlySelectedAllowlistedActionBlocksFromRealMarkers() {
        val result = RootActionEvidenceParser.parse(raw, setOf("kernel", "context", "caps", "limits", "mounts"))
        assertEquals(listOf("kernel", "context", "caps"), result.map { it.id })
        assertEquals("Kernel identity", result.first().label)
        assertTrue(result.first().value.contains("4.19.157-perf-g1f9b135a6fcc"))
        assertEquals("u:r:kernel:s0", result[1].value)
        assertEquals("CapPrm · CapEff · CapBnd = 0000003fffffffff", result[2].value)
    }

    @Test
    fun missingBlocksAreNotInventedAndBlankInputReturnsEmpty() {
        val result = RootActionEvidenceParser.parse("[session-cmd] id\nuid=0(root) gid=0(root)", setOf("kernel", "context", "caps"))
        assertTrue(result.isEmpty())
        assertTrue(RootActionEvidenceParser.parse("", setOf("kernel")).isEmpty())
        val onlyCaps = RootActionEvidenceParser.parse(raw, setOf("caps"))
        assertEquals(1, onlyCaps.size)
        assertFalse(onlyCaps.first().value.contains("uid=0"))
    }

    @Test fun stageOneIsAnnotatedAsExpectedOwnPathAndOtherStepsAreNot() {
        val analysis = RootLogParser.analyze("auto-start\nauto-preflight-ok\nleak-start\nauto-stage1-ok\nsession-ready\ngeneric-cleanup-ok\nsession-shutdown\nROOT_APP_OK\nNATIVE_RC=0", running = false)
        assertTrue(analysis.steps.first { it.key == "stage1" }.expectedOwnPath)
        assertFalse(analysis.steps.first { it.key == "preflight" }.expectedOwnPath)
        assertFalse(analysis.steps.first { it.key == "verified" }.expectedOwnPath)
    }
}
