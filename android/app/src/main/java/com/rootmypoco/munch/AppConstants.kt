package com.rootmypoco.munch

/** Verified exact-device constants and bundled payload identity. */
const val EXPECTED_KERNEL = "4.19.157-perf-g1f9b135a6fcc"
const val EXPECTED_SHA256 = "e43d83d7dc1cdf01f5a586657a5e45a5fb84bd5313fa85b3ec5b222575d410a7"
const val REMOTE_PATH = "/data/local/tmp/rootmypoco-munch-0.1"

/** Real SHA-256 digest (not a hex dump of the input bytes). Unit-tested in cloud CI. */
fun sha256Hex(bytes: ByteArray): String = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
