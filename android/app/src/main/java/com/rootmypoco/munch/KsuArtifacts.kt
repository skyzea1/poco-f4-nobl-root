package com.rootmypoco.munch

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * KernelSU userspace artifacts from the official KernelSU v3.3.2 release.
 *
 * Nothing is bundled in the APK: each file is downloaded from the pinned release URL, its
 * SHA-256 must equal the pinned value, and the manager APK's v2 signer certificate must be
 * the production KernelSU certificate (size 0x33b, sha256 c371061b...). The kernel module
 * repeats that certificate check when it crowns the manager, so a tampered APK can neither
 * pass this gate nor be crowned.
 */
object KsuArtifacts {
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 60_000

    /** Returns the verified bytes; reuses a cached copy from the app cache while it still matches. */
    fun fetch(context: Context, name: String, url: String, sha256: String): ByteArray {
        val dir = File(context.cacheDir, "ksu").apply { mkdirs() }
        val cached = File(dir, name)
        if (cached.isFile) {
            val bytes = runCatching { cached.readBytes() }.getOrNull()
            if (bytes != null && sha256Hex(bytes).equals(sha256, ignoreCase = true)) return bytes
        }
        val bytes = download(url)
        val actual = sha256Hex(bytes)
        check(actual.equals(sha256, ignoreCase = true)) {
            "$name SHA-256 mismatch: ${actual.take(16)}… (expected ${sha256.take(16)}…)"
        }
        runCatching { cached.writeBytes(bytes) }
        return bytes
    }

    private fun download(url: String): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "RootMyPoco")
            conn.setRequestProperty("Accept", "application/octet-stream")
            val code = conn.responseCode
            check(code == HttpURLConnection.HTTP_OK) { "Download failed: HTTP $code for $url" }
            return conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * True when the APK's v2 signing block carries a first signer certificate of exactly
     * [expectedSize] bytes whose SHA-256 equals [expectedSha256] (the same check as the
     * kernel's manager/apk_sign.c check_v2_signature/check_block).
     */
    fun verifyApkV2Signer(apk: ByteArray, expectedSize: Int, expectedSha256: String): Boolean {
        val cert = firstV2SignerCertificate(apk) ?: return false
        if (cert.size != expectedSize) return false
        return sha256Hex(cert).equals(expectedSha256, ignoreCase = true)
    }

    private fun firstV2SignerCertificate(d: ByteArray): ByteArray? = try {
        parseV2Signer(d)
    } catch (_: Throwable) {
        null
    }

    private fun parseV2Signer(d: ByteArray): ByteArray? {
        val eocd = findEocd(d) ?: return null
        val cdSize = le32(d, eocd + 12).toLong() and 0xffffffffL
        val cdOffset = le32(d, eocd + 16)
        if (cdOffset <= 0 || cdOffset.toLong() + cdSize != eocd.toLong()) return null
        if (cdOffset < 0x20) return null
        val sizeOfBlock = le64(d, cdOffset - 0x18)
        if (sizeOfBlock < 0x18 || sizeOfBlock > cdOffset - 8L) return null
        if (String(d, cdOffset - 0x10, 16, Charsets.US_ASCII) != "APK Sig Block 42") return null
        val blockStart = (cdOffset - sizeOfBlock - 8).toInt()
        if (blockStart < 0 || le64(d, blockStart) != sizeOfBlock) return null
        var pos = blockStart + 8
        val pairsEnd = cdOffset - 0x18
        while (pos + 8 <= pairsEnd) {
            val pairLen = le64(d, pos)
            if (pairLen < 4 || pairLen > Int.MAX_VALUE.toLong() || pairLen > (pairsEnd - pos - 8).toLong()) return null
            val pairEnd = pos + 8 + pairLen.toInt()
            if (le32(d, pos + 8) == 0x7109871a) {
                var p = pos + 12
                val signersEnd = lpEnd(d, p, pairEnd) ?: return null
                p += 4
                val signerEnd = lpEnd(d, p, signersEnd) ?: return null
                p += 4
                val signedEnd = lpEnd(d, p, signerEnd) ?: return null
                val signedStart = p + 4
                val digestsEnd = lpEnd(d, signedStart, signedEnd) ?: return null
                var q = digestsEnd
                val certsEnd = lpEnd(d, q, signedEnd) ?: return null
                q += 4
                val certEnd = lpEnd(d, q, certsEnd) ?: return null
                q += 4
                return d.copyOfRange(q, certEnd)
            }
            pos = pairEnd
        }
        return null
    }

    private fun findEocd(d: ByteArray): Int? {
        val min = maxOf(0, d.size - 22 - 0xffff)
        var i = d.size - 22
        while (i >= min) {
            if (d[i] == 0x50.toByte() && d[i + 1] == 0x4b.toByte() && d[i + 2] == 0x05.toByte() && d[i + 3] == 0x06.toByte()) {
                val comment = (d[i + 20].toInt() and 0xff) or ((d[i + 21].toInt() and 0xff) shl 8)
                if (i + 22 + comment == d.size) return i
            }
            i--
        }
        return null
    }

    private fun le32(d: ByteArray, o: Int): Int =
        (d[o].toInt() and 0xff) or ((d[o + 1].toInt() and 0xff) shl 8) or
            ((d[o + 2].toInt() and 0xff) shl 16) or ((d[o + 3].toInt() and 0xff) shl 24)

    private fun le64(d: ByteArray, o: Int): Long {
        val lo = le32(d, o).toLong() and 0xffffffffL
        val hi = le32(d, o + 4).toLong() and 0xffffffffL
        return lo or (hi shl 32)
    }

    /** End offset of a u32 length-prefixed field starting at [p], or null when out of bounds. */
    private fun lpEnd(d: ByteArray, p: Int, containerEnd: Int): Int? {
        if (p + 4 > containerEnd) return null
        val n = le32(d, p)
        if (n < 0 || n > containerEnd - p - 4) return null
        return p + 4 + n
    }
}
