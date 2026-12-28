package com.rootmypoco.munch

/** Verified exact-device constants and bundled payload identity. */
const val EXPECTED_KERNEL = "4.19.157-perf-g1f9b135a6fcc"
const val EXPECTED_SHA256 = "7693512d788e3bcfa9243a625c7f0115eb1889cf492a8fbc13c06c0fb121f0e6"
const val REMOTE_PATH = "/data/local/tmp/rootmypoco-munch-0.1"
/** KernelSU late-load artifacts bundled as assets and staged next to the payload. */
const val KSU_SHA256 = "46909d174b9e3867a57b2b37b95222687c455f6dc1c6b03070694fd9a3cf6648"
const val KSU_SETUP_SHA256 = "5c553e186ff69ac6eb6a802cb664ea47def2de87f6958abf0ca7e51eb90804c3"
const val KSU_REMOTE_PATH = "/data/local/tmp/kernelsu.ko"
const val KSU_SETUP_REMOTE_PATH = "/data/local/tmp/ksu_setup.sh"

/** Real SHA-256 digest (not a hex dump of the input bytes). Unit-tested in cloud CI. */
fun sha256Hex(bytes: ByteArray): String = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }