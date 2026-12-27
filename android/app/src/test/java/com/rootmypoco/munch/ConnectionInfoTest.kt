package com.rootmypoco.munch

import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectionInfoTest {
    @Test fun usbOnlyIsDetected() {
        val raw = "USB=mtp,adb/\nTCP=/\nWIFI=0\nGADGET=CONFIGURED/"
        assertEquals("USB", ConnectionInfo.classify(raw))
    }

    @Test fun wirelessDebuggingIsDetected() {
        val raw = "USB=mtp/\nTCP=/\nWIFI=1\nGADGET=DISCONNECTED/"
        assertEquals("Wireless", ConnectionInfo.classify(raw))
    }

    @Test fun tcpPortIsWireless() {
        val raw = "USB=none/\nTCP=5555/\nWIFI=0\nGADGET=/"
        assertEquals("Wireless", ConnectionInfo.classify(raw))
    }

    @Test fun bothIsReportedTogether() {
        val raw = "USB=mtp,adb/\nTCP=5555/\nWIFI=0\nGADGET=CONFIGURED/"
        assertEquals("USB + Wireless", ConnectionInfo.classify(raw))
    }

    @Test fun nothingKnownIsUnknown() {
        val raw = "USB=none/\nTCP=/\nWIFI=0\nGADGET=/"
        assertEquals(ConnectionInfo.UNKNOWN, ConnectionInfo.classify(raw))
    }
}
