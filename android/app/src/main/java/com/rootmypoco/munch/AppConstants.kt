package com.rootmypoco.munch

/** Verified exact-device constants and bundled payload identity. */
const val EXPECTED_KERNEL = "4.19.157-perf-g1f9b135a6fcc"
const val EXPECTED_SHA256 = "6337bc7300c5ce760236fd60da7d06398362b4320c582c9479c4153067b37377"
const val REMOTE_PATH = "/data/local/tmp/rootmypoco-munch-0.1"

/** Real SHA-256 digest (not a hex dump of the input bytes). Unit-tested in cloud CI. */
fun sha256Hex(bytes: ByteArray): String = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
