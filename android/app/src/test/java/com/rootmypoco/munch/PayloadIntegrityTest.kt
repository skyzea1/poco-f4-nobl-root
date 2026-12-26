package com.rootmypoco.munch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PayloadIntegrityTest {
    @Test fun sha256HexMatchesKnownDigestOfAbc() {
        val expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        val actual = sha256Hex("abc".toByteArray(Charsets.UTF_8))
        assertEquals(expected, actual)
        assertNotEquals("616263", actual) // regression: alpha6 accidentally hex-dumped raw bytes
        assertEquals(64, actual.length)
    }
}
