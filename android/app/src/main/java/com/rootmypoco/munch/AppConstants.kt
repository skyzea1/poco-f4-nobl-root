package com.rootmypoco.munch

/** Verified exact-device constants and bundled payload identity. */
const val EXPECTED_KERNEL = "4.19.157-perf-g1f9b135a6fcc"
const val EXPECTED_SHA256 = "b6608aeb7b8e533da19f3b029aa6e29959fa3052148204b742a7f32bca084500"
const val REMOTE_PATH = "/data/local/tmp/rootmypoco-munch-0.1"

/** Real SHA-256 digest (not a hex dump of the input bytes). Unit-tested in cloud CI. */
fun sha256Hex(bytes: ByteArray): String = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
