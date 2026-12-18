package com.revivelink.adb

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import java.security.SecureRandom

data class MdnsEndpoint(
    val host: String,
    val port: Int,
    val serviceName: String
)

/**
 * Discovers Android 11+ Wireless Debugging mDNS services:
 * - `_adb-tls-pairing._tcp.` when target phone scans our QR code
 * - `_adb-tls-connect._tcp.` to find the live Wireless Debugging port after pairing
 */
class AdbMdnsDiscovery(private val context: Context) {

    companion object {
        private const val TAG = "AdbMdnsDiscovery"
        const val SERVICE_TYPE_PAIRING = "_adb-tls-pairing._tcp."
        const val SERVICE_TYPE_CONNECT = "_adb-tls-connect._tcp."

        fun generateQrCredentials(): Pair<String, String> {
            val random = SecureRandom()
            val suffix = (100000 + random.nextInt(900000)).toString()
            val serviceName = "revivelink-$suffix"
            val chars = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val password = buildString {
                repeat(12) { append(chars[random.nextInt(chars.length)]) }
            }
            return serviceName to password
        }

        fun buildAdbWifiQrPayload(serviceName: String, password: String): String {
            return "WIFI:T:ADB;S:$serviceName;P:$password;;"
        }
    }

    suspend fun awaitPairingService(
        expectedServiceName: String,
        timeoutMs: Long = 120_000L
    ): MdnsEndpoint? = withContext(Dispatchers.IO) {
        discoverMatchingService(
            serviceType = SERVICE_TYPE_PAIRING,
            timeoutMs = timeoutMs,
            matcher = { info ->
                info.serviceName == expectedServiceName ||
                    info.serviceName.startsWith(expectedServiceName)
            }
        )
    }

    suspend fun discoverConnectPort(
        targetIp: String,
        timeoutMs: Long = 8_000L
    ): Int? = withContext(Dispatchers.IO) {
        val endpoint = discoverMatchingService(
            serviceType = SERVICE_TYPE_CONNECT,
            timeoutMs = timeoutMs,
            matcher = { info ->
                val hostIp = resolveIpv4Host(info)
                hostIp == targetIp
            }
        )
        endpoint?.port
    }

    @Suppress("DEPRECATION")
    private suspend fun discoverMatchingService(
        serviceType: String,
        timeoutMs: Long,
        matcher: (NsdServiceInfo) -> Boolean
    ): MdnsEndpoint? {
        val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return null
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicastLock = wifiManager?.createMulticastLock("revivelink_mdns_lock")?.apply {
            setReferenceCounted(false)
            try {
                acquire()
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to acquire multicast lock: ${t.message}")
            }
        }

        val result = CompletableDeferred<MdnsEndpoint?>()
        val discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                Log.d(TAG, "mDNS discovery started for $regType")
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                Log.d(TAG, "mDNS service found: ${serviceInfo.serviceName} (${serviceInfo.serviceType})")
                if (result.isCompleted) return

                try {
                    nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(failedInfo: NsdServiceInfo, errorCode: Int) {
                            Log.w(TAG, "Resolve failed for ${failedInfo.serviceName}: code=$errorCode")
                        }

                        override fun onServiceResolved(resolvedInfo: NsdServiceInfo) {
                            val hostIp = resolveIpv4Host(resolvedInfo)
                            val port = resolvedInfo.port
                            Log.d(TAG, "Resolved ${resolvedInfo.serviceName} -> $hostIp:$port")
                            if (hostIp != null && port > 0 && matcher(resolvedInfo)) {
                                result.complete(MdnsEndpoint(hostIp, port, resolvedInfo.serviceName))
                            }
                        }
                    })
                } catch (t: Throwable) {
                    Log.w(TAG, "resolveService error: ${t.message}")
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                Log.d(TAG, "mDNS service lost: ${serviceInfo.serviceName}")
            }

            override fun onDiscoveryStopped(serviceType: String) {
                Log.d(TAG, "mDNS discovery stopped: $serviceType")
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.e(TAG, "Start mDNS discovery failed ($serviceType): $errorCode")
                result.complete(null)
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "Stop mDNS discovery failed ($serviceType): $errorCode")
            }
        }

        return try {
            nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
            withTimeoutOrNull(timeoutMs) {
                result.await()
            }
        } catch (t: Throwable) {
            Log.e(TAG, "mDNS discovery error: ${t.message}")
            null
        } finally {
            try {
                nsdManager.stopServiceDiscovery(discoveryListener)
            } catch (_: Throwable) {}
            try {
                if (multicastLock?.isHeld == true) multicastLock.release()
            } catch (_: Throwable) {}
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveIpv4Host(info: NsdServiceInfo): String? {
        val host = info.host ?: return null
        if (host is Inet4Address) return host.hostAddress
        return host.hostAddress?.takeIf { !it.contains(":") }
    }
}
