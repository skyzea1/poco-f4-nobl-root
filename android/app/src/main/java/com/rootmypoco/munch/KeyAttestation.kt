package com.rootmypoco.munch

/** Pure parser for Android's Key Attestation extension (OID 1.3.6.1.4.1.11129.2.1.17). */
data class AttestationRootOfTrust(val verifiedBootKeyHex: String, val deviceLocked: Boolean, val verifiedBootState: Int, val verifiedBootHashHex: String? = null) {
    val bootStateLabel: String get() = when (verifiedBootState) { 0 -> "Verified"; 1 -> "Self-signed"; 2 -> "Unverified"; 3 -> "Failed"; else -> "Unknown($verifiedBootState)" }
}

data class ParsedKeyAttestation(
    val attestationVersion: Int,
    val attestationSecurityLevel: Int,
    val keymasterVersion: Int,
    val keymasterSecurityLevel: Int,
    val challengeHex: String,
    val rootOfTrust: AttestationRootOfTrust?,
) {
    val attestationLevelLabel: String get() = securityLabel(attestationSecurityLevel)
    val keymasterLevelLabel: String get() = securityLabel(keymasterSecurityLevel)
    val hardwareBacked: Boolean get() = attestationSecurityLevel >= 1 && keymasterSecurityLevel >= 1 && rootOfTrust != null
    companion object { fun securityLabel(level: Int): String = when (level) { 0 -> "Software"; 1 -> "TEE"; 2 -> "StrongBox"; else -> "Unknown($level)" } }
}

object KeyAttestationParser {
    private data class Tlv(val tag: Int, val value: ByteArray)
    private fun parseTlv(data: ByteArray, start: Int): Pair<Tlv, Int> {
        var p = start
        val first = data[p++].toInt() and 0xFF
        var tag = first
        if ((first and 0x1F) == 0x1F) {
            tag = 0
            while (true) { val b = data[p++].toInt() and 0xFF; tag = (tag shl 7) or (b and 0x7F); if ((b and 0x80) == 0) break }
        }
        val lenByte = data[p++].toInt() and 0xFF
        val len = if (lenByte < 128) lenByte else { val count = lenByte and 0x7F; require(count in 1..4); var v = 0; repeat(count) { v = (v shl 8) or (data[p++].toInt() and 0xFF) }; v }
        require(len >= 0 && p + len <= data.size) { "Truncated DER value" }
        return Tlv(tag, data.copyOfRange(p, p + len)) to (p + len)
    }
    private fun children(sequence: ByteArray): List<Tlv> = buildList { var p = 0; while (p < sequence.size) { val (tlv, next) = parseTlv(sequence, p); add(tlv); p = next } }
    private fun integer(bytes: ByteArray): Int { var v = 0; for (b in bytes) v = (v shl 8) or (b.toInt() and 0xFF); return v }
    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    fun parseExtension(extensionValue: ByteArray): ParsedKeyAttestation {
        val (outer, _) = parseTlv(extensionValue, 0)
        require(outer.tag == 0x04) { "Attestation extension is not an OCTET STRING" }
        val (description, _) = parseTlv(outer.value, 0)
        require(description.tag == 0x30) { "KeyDescription is not a SEQUENCE" }
        val fields = children(description.value)
        require(fields.size >= 8) { "KeyDescription is incomplete" }
        val software = children(fields[6].value)
        val tee = children(fields[7].value)
        fun findRoot(list: List<Tlv>): AttestationRootOfTrust? {
            val tagged = list.firstOrNull { it.tag == 704 } ?: return null
            val rootBytes = runCatching { parseTlv(tagged.value, 0) }.getOrNull()?.let { if (it.first.tag == 0x30) it.first.value else tagged.value } ?: tagged.value
            val parts = children(rootBytes)
            require(parts.size >= 3) { "RootOfTrust is incomplete" }
            val bootKey = parts[0].value
            val locked = parts[1].value.firstOrNull()?.toInt() != 0
            val state = integer(parts[2].value)
            val hash = parts.getOrNull(3)?.value?.let { hex(it) }
            return AttestationRootOfTrust(hex(bootKey), locked, state, hash)
        }
        return ParsedKeyAttestation(
            attestationVersion = integer(fields[0].value), attestationSecurityLevel = integer(fields[1].value),
            keymasterVersion = integer(fields[2].value), keymasterSecurityLevel = integer(fields[3].value),
            challengeHex = hex(fields[4].value), rootOfTrust = findRoot(tee) ?: findRoot(software),
        )
    }
}
