package com.rootmypoco.munch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KsuArtifactsTest {
    private fun u32(v: Int): ByteArray = byteArrayOf(
        (v and 0xff).toByte(), ((v ushr 8) and 0xff).toByte(),
        ((v ushr 16) and 0xff).toByte(), ((v ushr 24) and 0xff).toByte()
    )

    private fun u64(v: Long): ByteArray = u32(v.toInt()) + u32((v ushr 32).toInt())

    private fun lp(body: ByteArray): ByteArray = u32(body.size) + body

    /** Minimal APK container with an APK Signing Block carrying one v2 signer. */
    private fun syntheticApk(cert: ByteArray): ByteArray {
        val digests = lp(ByteArray(0))
        val certificates = lp(lp(cert))
        val signedData = lp(digests) + lp(certificates)
        val signer = lp(signedData) + lp(ByteArray(0)) + lp(ByteArray(0))
        val signers = lp(lp(signer))
        val pair = u64((4 + signers.size).toLong()) + u32(0x7109871a) + signers
        val pairs = pair
        val sizeOfBlock = pairs.size + 24L
        val block = u64(sizeOfBlock) + pairs + u64(sizeOfBlock) + "APK Sig Block 42".toByteArray(Charsets.US_ASCII)
        val prefix = ByteArray(32)
        val cdOffset = prefix.size + block.size
        val eocd = byteArrayOf(0x50, 0x4b, 0x05, 0x06) + ByteArray(8) + u32(0) + u32(cdOffset) + ByteArray(2)
        return prefix + block + eocd
    }

    @Test fun verifiesV2SignerCertificateAgainstProductionStylePins() {
        val cert = ByteArray(0x33b) { (it * 7 + 3).toByte() }
        val apk = syntheticApk(cert)
        val hash = sha256Hex(cert)
        assertTrue(KsuArtifacts.verifyApkV2Signer(apk, 0x33b, hash))
        assertFalse(KsuArtifacts.verifyApkV2Signer(apk, 0x33b, "0".repeat(64)))
        assertFalse(KsuArtifacts.verifyApkV2Signer(apk, 0x33c, hash))
        assertFalse(KsuArtifacts.verifyApkV2Signer(ByteArray(64), 0x33b, hash))
        assertFalse(KsuArtifacts.verifyApkV2Signer("not an apk".toByteArray(), 0x33b, hash))
        // a v1-only APK (no APK Signing Block) must be rejected
        val noBlock = ByteArray(32) + byteArrayOf(0x50, 0x4b, 0x05, 0x06) + ByteArray(8) + u32(0) + u32(32) + ByteArray(2)
        assertFalse(KsuArtifacts.verifyApkV2Signer(noBlock, 0x33b, hash))
    }

    @Test fun pinnedKernelSuArtifactConstantsAreWellFormed() {
        assertEquals(64, KSUD_SHA256.length)
        assertEquals(64, KSU_MANAGER_APK_SHA256.length)
        assertEquals(0x33b, KSU_MANAGER_SIG_SIZE)
        assertEquals("c371061b19d8c7d7d6133c6a9bafe198fa944e50c1b31c9d8daa8d7f1fc2d2d6", KSU_MANAGER_SIG_SHA256)
        assertEquals("me.weishu.kernelsu", KSU_MANAGER_PACKAGE)
        assertTrue(KSUD_URL.startsWith("https://github.com/tiann/KernelSU/releases/download/v3.3.2/"))
        assertTrue(KSU_MANAGER_URL.startsWith("https://github.com/tiann/KernelSU/releases/download/v3.3.2/"))
    }
}
