package com.rootmypoco.munch

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec

data class KeyAttestationResult(
    val available: Boolean,
    val parsed: ParsedKeyAttestation?,
    val chainLength: Int,
    val chainSignaturesValid: Boolean,
    val hardwareBacked: Boolean,
    val error: String? = null,
) {
    val verifiedBootStateLabel: String get() = parsed?.rootOfTrust?.bootStateLabel ?: "not reported"
    val deviceLocked: Boolean? get() = parsed?.rootOfTrust?.deviceLocked
}

/** Generates a short-lived hardware-attested AndroidKeyStore EC key, parses and checks its certificate chain, then deletes it. */
object KeyAttestationProbe {
    private const val ALIAS = "rootmypoco_attestation_probe"
    private const val OID = "1.3.6.1.4.1.11129.2.1.17"
    fun run(): KeyAttestationResult {
        var ks: KeyStore? = null
        return try {
            ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (ks.containsAlias(ALIAS)) ks.deleteEntry(ALIAS)
            val challenge = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setAttestationChallenge(challenge)
                .setUserAuthenticationRequired(false)
                .build()
            generator.initialize(spec)
            generator.generateKeyPair()
            val chain = ks.getCertificateChain(ALIAS)?.map { it as X509Certificate }.orEmpty()
            check(chain.isNotEmpty()) { "AndroidKeyStore returned no certificate chain" }
            val extension = chain[0].getExtensionValue(OID) ?: error("Key has no attestation extension")
            val parsed = KeyAttestationParser.parseExtension(extension)
            var signaturesOk = chain.size >= 2
            for (i in 0 until chain.size - 1) { try { chain[i].verify(chain[i + 1].publicKey) } catch (_: Throwable) { signaturesOk = false } }
            val validityOk = chain.all { runCatching { it.checkValidity(); true }.getOrDefault(false) }
            val challengeOk = parsed.challengeHex.equals(challenge.joinToString("") { "%02x".format(it) }, ignoreCase = true)
            val hw = parsed.hardwareBacked && signaturesOk && validityOk && challengeOk
            KeyAttestationResult(true, parsed, chain.size, signaturesOk, hw, if (hw) null else "Attestation parsed but hardware/chain/challenge checks were not all satisfied")
        } catch (t: Throwable) {
            KeyAttestationResult(false, null, 0, false, false, (t.message ?: t.javaClass.simpleName).take(160))
        } finally { runCatching { ks?.deleteEntry(ALIAS) } }
    }
}
