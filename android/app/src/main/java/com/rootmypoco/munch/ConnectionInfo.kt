package com.rootmypoco.munch

/**
 * Detects how the ADB bridge that started Shizuku is attached: USB, wireless, or both.
 * Pure read-only property/file probes executed through Shizuku; never touches the network.
 */
object ConnectionInfo {
    const val UNKNOWN = "Unknown"

    private const val PROBE =
        "echo USB=$(getprop sys.usb.state)/$(getprop sys.usb.config); " +
        "echo TCP=$(getprop service.adb.tcp.port)/$(getprop persist.adb.tcp.port); " +
        "echo WIFI=$(settings get global adb_wifi_enabled 2>/dev/null); " +
        "echo GADGET=$(cat /config/usb_gadget/g1/state 2>/dev/null)/$(cat /sys/class/android_usb/android0/state 2>/dev/null)"

    /** Runs the probe through the Shizuku shell; returns [UNKNOWN] when Shizuku is unavailable. */
    fun detect(): String = classify(runCatching { ShizukuController.capture(arrayOf("sh", "-c", PROBE)) }.getOrDefault(""))

    /**
     * USB = usb gadget state contains adb or is CONFIGURED; wireless = adb tcp port set or adb_wifi_enabled=1.
     * Both present is reported as "USB + Wireless".
     */
    fun classify(raw: String): String {
        val values = raw.lineSequence().mapNotNull { line ->
            val i = line.indexOf('=')
            if (i <= 0) null else line.substring(0, i).trim() to line.substring(i + 1).trim()
        }.toMap()
        val usbTokens = (values["USB"].orEmpty() + "," + values["GADGET"].orEmpty()).lowercase().split(',', '/', ' ').filter { it.isNotBlank() }
        val usb = usbTokens.any { it == "adb" || it == "configured" }
        val tcp = values["TCP"].orEmpty().split('/').any { it.toIntOrNull()?.let { p -> p > 0 } == true }
        val wifi = values["WIFI"] == "1"
        val wireless = tcp || wifi
        return when {
            usb && wireless -> "USB + Wireless"
            usb -> "USB"
            wireless -> "Wireless"
            else -> UNKNOWN
        }
    }
}
