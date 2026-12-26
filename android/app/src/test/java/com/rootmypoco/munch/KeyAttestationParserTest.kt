package com.rootmypoco.munch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class KeyAttestationParserTest {
    private fun der(tag: Int, value: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        if (tag < 31) out.write(tag) else { out.write(0xBF); var n = tag; val parts = mutableListOf<Int>(); do { parts.add(n and 0x7F); n = n shr 7 } while (n > 0); parts.reversed().forEachIndexed { i, v -> out.write(if (i < parts.size - 1) v or 0x80 else v) } }
        val len = value.size
        when { len < 128 -> out.write(len); len < 256 -> { out.write(0x81); out.write(len) }; else -> { out.write(0x82); out.write(len shr 8); out.write(len and 0xFF) } }
        out.write(value); return out.toByteArray()
    }
    private fun intBytes(v: Int) = byteArrayOf(((v shr 24) and 0xFF).toByte(), ((v shr 16) and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte(), (v and 0xFF).toByte())
    private fun concat(vararg arrays: ByteArray): ByteArray = arrays.fold(ByteArray(0)) { a, b -> a + b }

    @Test fun parsesHardwareAttestationRootOfTrustAndChallenge() {
        val bootKey = ByteArray(32) { 0xAB.toByte() }
        val root = der(0x30, concat(der(0x04, bootKey), der(0x01, byteArrayOf(0xFF.toByte())), der(0x0A, byteArrayOf(0x00)), der(0x04, ByteArray(32) { 0x11 })))
        val tee = der(0x30, concat(der(704, root), der(0x0A, byteArrayOf(0x02))))
        val software = der(0x30, ByteArray(0))
        val challenge = byteArrayOf(1, 2, 3, 4)
        val keyDesc = der(0x30, concat(der(0x02, intBytes(3)), der(0x0A, byteArrayOf(0x01)), der(0x02, intBytes(4)), der(0x0A, byteArrayOf(0x01)), der(0x04, challenge), der(0x04, ByteArray(0)), software, tee))
        val extension = der(0x04, keyDesc)
        val parsed = KeyAttestationParser.parseExtension(extension)
        assertEquals(3, parsed.attestationVersion); assertEquals(1, parsed.attestationSecurityLevel); assertEquals(4, parsed.keymasterVersion)
        assertEquals("01020304", parsed.challengeHex); assertTrue(parsed.hardwareBacked)
        assertEquals("TEE", parsed.attestationLevelLabel)
        val trust = parsed.rootOfTrust; assertNotNull(trust); assertTrue(trust!!.deviceLocked); assertEquals("Verified", trust.bootStateLabel)
        assertEquals("AB".repeat(32), trust.verifiedBootKeyHex); assertEquals("11".repeat(32), trust.verifiedBootHashHex)
    }

    @Test fun softwareOnlyAttestationIsNotTreatedAsHardwareBacked() {
        val root = der(0x30, concat(der(0x04, ByteArray(32) { 0x22 }), der(0x01, byteArrayOf(0x00)), der(0x0A, byteArrayOf(0x02))))
        val software = der(0x30, der(704, root))
        val tee = der(0x30, ByteArray(0))
        val keyDesc = der(0x30, concat(der(0x02, intBytes(2)), der(0x0A, byteArrayOf(0x00)), der(0x02, intBytes(4)), der(0x0A, byteArrayOf(0x00)), der(0x04, byteArrayOf(9)), der(0x04, ByteArray(0)), software, tee))
        val parsed = KeyAttestationParser.parseExtension(der(0x04, keyDesc))
        assertFalse(parsed.hardwareBacked); assertEquals("Software", parsed.attestationLevelLabel)
        assertNotNull(parsed.rootOfTrust); assertFalse(parsed.rootOfTrust!!.deviceLocked); assertEquals("Unverified", parsed.rootOfTrust!!.bootStateLabel)
    }
}
