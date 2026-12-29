package com.rootmypoco.munch

/** Verified exact-device constants and bundled payload identity. */
const val EXPECTED_KERNEL = "4.19.157-perf-g1f9b135a6fcc"
const val EXPECTED_SHA256 = "cad325df7ebdb1fa61db4797148c02324737dde71eba6f8653353b9cba5ad1f6"
const val REMOTE_PATH = "/data/local/tmp/rootmypoco-munch-0.1"
/** KernelSU late-load artifacts bundled as assets and staged next to the payload. */
const val KSU_SHA256 = "089703603068a550d825acf525979fbc229838ff93fab2673c31669d7ba3fc56"
const val KSU_SETUP_SHA256 = "889d4b99b27be802adeffd67ccf4e82f13ad75fc86d3abd152d423b5d1e1d3ad"
const val KSU_REMOTE_PATH = "/data/local/tmp/kernelsu.ko"
const val KSU_SETUP_REMOTE_PATH = "/data/local/tmp/ksu_setup.sh"

/**
 * KernelSU userspace artifacts from the official KernelSU v3.3.2 release. They are fetched at
 * run time from the pinned release URL (never bundled), pinned by SHA-256, and the manager APK
 * must carry the production KernelSU v2 signer certificate - the same certificate the kernel
 * module checks when it crowns the manager (EXPECTED_SIZE 0x33b / EXPECTED_HASH c371061b...).
 */
const val KSUD_URL = "https://github.com/tiann/KernelSU/releases/download/v3.3.2/ksud-aarch64-linux-android"
const val KSUD_SHA256 = "6f8bea8ebd31517fa78b0f49855d2eec1505d4bc9891fc1e565d760a3d12833c"
const val KSUD_REMOTE_PATH = "/data/local/tmp/ksud"
const val KSU_MANAGER_URL = "https://github.com/tiann/KernelSU/releases/download/v3.3.2/KernelSU_v3.3.2_32767-release.apk"
const val KSU_MANAGER_APK_SHA256 = "6ec8cf9be90b88328e9298702b43be42c1d12f8843c34dddf8de6bee38115790"
const val KSU_MANAGER_REMOTE_PATH = "/data/local/tmp/kernelsu-manager.apk"
const val KSU_MANAGER_PACKAGE = "me.weishu.kernelsu"
const val KSU_MANAGER_SIG_SIZE = 0x33b
const val KSU_MANAGER_SIG_SHA256 = "c371061b19d8c7d7d6133c6a9bafe198fa944e50c1b31c9d8daa8d7f1fc2d2d6"

/** Real SHA-256 digest (not a hex dump of the input bytes). Unit-tested in cloud CI. */
fun sha256Hex(bytes: ByteArray): String = java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }