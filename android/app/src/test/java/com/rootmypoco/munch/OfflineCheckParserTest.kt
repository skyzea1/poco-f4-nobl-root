package com.rootmypoco.munch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineCheckParserTest {
    private val clean = listOf(
        "RMP_ID=uid=2000(shell) gid=2000(shell) groups=2000(shell) context=u:r:shell:s0", "RMP_SELINUX=Enforcing", "RMP_BOOT=green", "RMP_DEVICE_STATE=locked", "RMP_FLASH_LOCKED=1", "RMP_VERITY=enforcing", "RMP_TEE=trusty", "RMP_KEYSTORE_HW=trusty",
        "RMP_ARTIFACTS_BEGIN", "RMP_ARTIFACTS_END", "RMP_PROPS_BEGIN", "RMP_PROPS_END", "RMP_MOUNTS_BEGIN", "/dev/block/dm-0 on /system type erofs (ro,seclabel,relatime)", "/dev/block/dm-1 on /vendor type erofs (ro,seclabel,relatime)", "RMP_MOUNTS_END",
        "RMP_TRACE_BEGIN", "auto-stage1-ok", "generic-cleanup-ok", "session-shutdown", "AUTO_RC=0", "RMP_TRACE_END",
    ).joinToString("\n")

    @Test fun cleanShellSnapshotSeparatesTemporarySessionFromPersistentRoot() {
        val report = OfflineCheckParser.parse(clean, strongBoxAdvertised = false)
        assertTrue(report.available)
        assertTrue(report.hardware.lockedSignals)
        assertEquals("trusty", report.hardware.teeType)
        assertEquals(7, report.checks.size)
        assertEquals(CheckTone.INFO, report.checks.first { it.id == "identity" }.tone)
        assertEquals(CheckTone.GOOD, report.checks.first { it.id == "selinux" }.tone)
        assertEquals(CheckTone.GOOD, report.checks.first { it.id == "artifacts" }.tone)
        assertEquals(CheckTone.GOOD, report.checks.first { it.id == "temporary-session" }.tone)
        assertFalse(report.checks.any { it.tone == CheckTone.WARN })
        assertTrue(report.checks.first { it.id == "identity" }.detail.contains("uid=2000(shell)"))
        val artifacts = report.checks.first { it.id == "artifacts" }
        assertEquals("0 of 9 tested paths exist in the shell snapshot.", artifacts.observed)
        assertTrue(artifacts.how.contains("nine fixed paths"))
        assertTrue(artifacts.scope.contains("not proof"))
        assertEquals("paths_checked=9 · matches=0", artifacts.raw)
        assertTrue(artifacts.tags.contains("FINITE SEARCH"))
        val session = report.checks.first { it.id == "temporary-session" }
        assertEquals(CheckTone.GOOD, session.tone)
        assertTrue(session.raw.contains("generic-cleanup-ok"))
        assertTrue(session.tags.containsAll(listOf("OUR ROOT", "THIS RUN ONLY", "EXPECTED")))
        val boot = report.checks.first { it.id == "verified-boot" }
        assertTrue(boot.raw.contains("ro.boot.verifiedbootstate=green"))
        assertTrue(boot.scope.contains("not a cryptographic attestation chain"))
    }

    @Test fun persistentArtifactsAndWritableMountsAreFlagged() {
        val dirty = clean
            .replace("RMP_SELINUX=Enforcing", "RMP_SELINUX=Permissive").replace("RMP_BOOT=green", "RMP_BOOT=orange").replace("RMP_DEVICE_STATE=locked", "RMP_DEVICE_STATE=unlocked")
            .replace("RMP_ARTIFACTS_BEGIN\nRMP_ARTIFACTS_END", "RMP_ARTIFACTS_BEGIN\nRMP_ARTIFACT=/system/bin/su\nRMP_ARTIFACTS_END")
            .replace("RMP_PROPS_BEGIN\nRMP_PROPS_END", "RMP_PROPS_BEGIN\n[ro.magisk.version]: [27.0]\nRMP_PROPS_END")
            .replace("/dev/block/dm-1 on /vendor type erofs (ro,seclabel,relatime)", "/dev/block/loop7 on /vendor type ext4 (rw,seclabel)")
        val report = OfflineCheckParser.parse(dirty, strongBoxAdvertised = true)
        assertFalse(report.hardware.lockedSignals)
        assertTrue(report.hardware.strongBoxAdvertised)
        assertTrue(report.checks.first { it.id == "selinux" }.tone == CheckTone.WARN)
        assertTrue(report.checks.first { it.id == "artifacts" }.detail.contains("/system/bin/su"))
        assertTrue(report.checks.first { it.id == "properties" }.detail.contains("ro.magisk.version"))
        assertTrue(report.checks.first { it.id == "mounts" }.tone == CheckTone.WARN)
        assertTrue(report.checks.first { it.id == "verified-boot" }.tone == CheckTone.WARN)
        val flaggedArtifacts = report.checks.first { it.id == "artifacts" }
        assertEquals(CheckTone.WARN, flaggedArtifacts.tone)
        assertTrue(flaggedArtifacts.raw.contains("/system/bin/su"))
        assertTrue(flaggedArtifacts.tags.contains("PERSISTENT ARTIFACT"))
        assertTrue(report.checks.first { it.id == "selinux" }.raw.contains("Permissive"))
        assertTrue(report.checks.first { it.id == "verified-boot" }.tags.contains("REVIEW"))
    }

    @Test fun readOnlyOverlayIsNormalAndMustNotBeFlaggedAsWritable() {
        val overlay = clean.replace("/dev/block/dm-1 on /vendor type erofs (ro,seclabel,relatime)", "overlay on /product/overlay type overlay (ro,seclabel,relatime,lowerdir=/product/overlay)")
        val report = OfflineCheckParser.parse(overlay, strongBoxAdvertised = false)
        val mounts = report.checks.first { it.id == "mounts" }
        assertEquals(CheckTone.GOOD, mounts.tone)
        assertFalse(mounts.detail.contains("Writable or overlay-like"))
    }

    @Test fun verified2a934e5TraceWithoutAutoRcMarkerIsClear() {
        val traceWithoutAutoRc = clean.replace("AUTO_RC=0\n", "")
        val report = OfflineCheckParser.parse(traceWithoutAutoRc, strongBoxAdvertised = false)
        val session = report.checks.first { it.id == "temporary-session" }
        assertEquals(CheckTone.GOOD, session.tone)
        assertTrue(session.raw.contains("generic-cleanup-ok"))
        assertTrue(session.raw.contains("session-shutdown"))
    }
}
