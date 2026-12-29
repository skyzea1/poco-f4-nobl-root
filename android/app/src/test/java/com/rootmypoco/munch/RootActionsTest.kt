package com.rootmypoco.munch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RootActionsTest {
    @Test fun selectionUsesAllowlistOnlyAndKeepsDeclaredOrder() {
        val commands = RootActions.commandsFor(setOf("mounts", "kernel", "not-allowed; rm -rf /data"))
        assertEquals(listOf("uname -a", "head -n 12 /proc/mounts"), commands)
        assertFalse(commands.any { it.contains("rm -rf") })
    }

    @Test fun scriptKeepsRequiredEvidenceAndAddsSelectedReadOnlyActions() {
        val script = RootActions.buildScript(listOf("uname -a", "cat /proc/self/attr/current", "bad\ninjection"))
        assertTrue(script.contains("'id'")); assertTrue(script.contains("'getenforce'")); assertTrue(script.contains("'echo ROOT_APP_OK'")); assertTrue(script.contains("'exit'"))
        assertTrue(script.contains("'uname -a'")); assertTrue(script.contains("'cat /proc/self/attr/current'"))
        assertFalse(script.contains("injection")); assertTrue(script.contains("tail -n 80 /data/local/tmp/gl12.out")); assertTrue(script.contains("echo NATIVE_RC="))
    }

    @Test fun defaultActionsAreBoundedAndReadOnly() {
        assertEquals(setOf("kernel", "context", "caps", "limits", "mounts"), RootActions.defaultSelected)
        assertTrue(RootActions.optional.all { it.command in setOf("uname -a", "cat /proc/self/attr/current", "grep Cap /proc/self/status", "ulimit -a", "head -n 12 /proc/mounts", "/data/local/tmp/rootmypoco-munch-0.1 sukisu /data/local/tmp/kernelsu.ko /data/local/tmp/ksu_setup.sh /data/local/tmp/kernelsu-manager.apk") })
        assertFalse(RootActions.defaultSelected.contains("ksu"))
    }
}