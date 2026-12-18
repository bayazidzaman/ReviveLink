package com.revivelink

import com.revivelink.adb.AdbMdnsDiscovery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPairingFormatTest {

    @Test
    fun testAdbWifiQrPayloadFormat() {
        val (serviceName, password) = AdbMdnsDiscovery.generateQrCredentials()
        assertTrue(serviceName.startsWith("revivelink-"))
        assertEquals(12, password.length)

        val payload = AdbMdnsDiscovery.buildAdbWifiQrPayload(serviceName, password)
        assertEquals("WIFI:T:ADB;S:$serviceName;P:$password;;", payload)
    }
}
