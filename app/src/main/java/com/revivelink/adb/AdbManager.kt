package com.revivelink.adb

import android.content.Context
import android.util.Log
import dadb.AdbKeyPair
import dadb.AdbShellStream
import dadb.AdbStream
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class AdbManager(private val context: Context) {

    companion object {
        private const val TAG = "AdbManager"
        const val DEFAULT_IP = "192.168.0.145"
        const val DEFAULT_PORT = 5555
        const val REMOTE_SERVER_PATH = "/data/local/tmp/scrcpy-server.jar"
        const val ABSTRACT_SOCKET_NAME = "localabstract:scrcpy"
    }

    private var dadb: Dadb? = null
    private var shellStream: AdbShellStream? = null

    val isConnected: Boolean
        get() = dadb != null

    fun getOrCreateKeyPair(): AdbKeyPair {
        val privKey = File(context.filesDir, "adbkey")
        val pubKey = File(context.filesDir, "adbkey.pub")
        if (!privKey.exists() || !pubKey.exists()) {
            Log.d(TAG, "Generating new ADB 2048-bit RSA key pair...")
            AdbKeyPair.generate(privKey, pubKey)
        }
        return AdbKeyPair.read(privKey, pubKey)
    }

    suspend fun connect(host: String, port: Int = DEFAULT_PORT): Dadb = withContext(Dispatchers.IO) {
        disconnect()
        val keyPair = getOrCreateKeyPair()
        Log.d(TAG, "Connecting to ADB target $host:$port...")
        var lastError: Throwable? = null
        for (attempt in 1..3) {
            try {
                // Dadb.create() is lazy and does not open a TCP socket until the first I/O call.
                // Probe reachability here so callers catch ECONNREFUSED immediately (e.g. for mDNS TLS fallback).
                java.net.Socket().use { probe ->
                    probe.connect(java.net.InetSocketAddress(host, port), 1500)
                }
                val instance = Dadb.create(host, port, keyPair)
                dadb = instance
                return@withContext instance
            } catch (e: java.net.ConnectException) {
                // Port is actively refused (e.g. tcpip:5555 cleared after reboot) — fail fast.
                Log.w(TAG, "ADB connect refused on $host:$port: ${e.message}")
                throw e
            } catch (e: Throwable) {
                lastError = e
                Log.w(TAG, "ADB connect attempt $attempt failed: ${e.message}")
                if (attempt < 3) {
                    kotlinx.coroutines.delay(300)
                }
            }
        }
        throw lastError ?: IllegalStateException("Failed to connect to ADB target $host:$port")
    }

    private var isServerPushed = false

    suspend fun pushServerAsset(): Unit = withContext(Dispatchers.IO) {
        if (isServerPushed) {
            Log.d(TAG, "scrcpy-server.jar already pushed to remote target, skipping file transfer.")
            return@withContext
        }
        val currentDadb = dadb ?: throw IllegalStateException("Not connected to ADB")
        
        // Extract asset to local cache file first (validate size against bundled asset)
        val assetLength = context.assets.open("scrcpy-server.jar").use { it.available().toLong() }
        val localJar = File(context.cacheDir, "scrcpy-server.jar")
        if (!localJar.exists() || localJar.length() != assetLength) {
            context.assets.open("scrcpy-server.jar").use { input ->
                FileOutputStream(localJar).use { output ->
                    input.copyTo(output)
                }
            }
        }

        Log.d(TAG, "Pushing scrcpy-server.jar (${localJar.length()} bytes) to $REMOTE_SERVER_PATH...")
        // 0b111101101 is 0755 permissions in octal
        currentDadb.push(localJar, REMOTE_SERVER_PATH, 493, System.currentTimeMillis())
        isServerPushed = true
        Log.d(TAG, "scrcpy-server.jar successfully pushed to remote device.")
    }

    suspend fun startServer(
        version: String = "4.1",
        maxSize: Int = 1280,
        bitRate: Int = 8000000,
        maxFps: Int = 30,
        lockPortrait: Boolean = true,
        iFrameInterval: Int = 2
    ): AdbShellStream = withContext(Dispatchers.IO) {
        val currentDadb = dadb ?: throw IllegalStateException("Not connected to ADB")
        
        // Kill any lingering scrcpy-server process on the target phone to prevent abstract socket conflicts
        try {
            currentDadb.shell("pkill -f com.genymobile.scrcpy.Server 2>/dev/null || true")
        } catch (e: Exception) {
            Log.d(TAG, "Lingering scrcpy server cleanup: ${e.message}")
        }

        // Omitting scid allows the server to create the default socket name 'localabstract:scrcpy'
        // tunnel_forward=true: Server creates localabstract:scrcpy and waits for client connections
        // audio=false: Focus on video and touch responsiveness
        // control=true: Enable touch/keyboard injection
        // send_frame_meta=true: 12-byte packet headers (PTS + packet size)
        // maxSize <= 0 omits max_size so scrcpy-server streams at native resolution (Max)
        val maxSizeFlag = if (maxSize > 0) "max_size=$maxSize " else ""
        val orientationFlag = if (lockPortrait) " capture_orientation=@0" else ""
        val cmd = "CLASSPATH=$REMOTE_SERVER_PATH app_process / com.genymobile.scrcpy.Server $version " +
                "tunnel_forward=true audio=false control=true send_frame_meta=true stay_awake=true " +
                "${maxSizeFlag}video_bit_rate=$bitRate max_fps=$maxFps codec_options=i-frame-interval=$iFrameInterval$orientationFlag"

        Log.d(TAG, "Executing scrcpy-server shell command: $cmd")
        val stream = currentDadb.openShell(cmd)
        shellStream = stream
        stream
    }

    suspend fun openSocket(destination: String = ABSTRACT_SOCKET_NAME): AdbStream = withContext(Dispatchers.IO) {
        val currentDadb = dadb ?: throw IllegalStateException("Not connected to ADB")
        currentDadb.open(destination)
    }

    /**
     * Disables Android's default 7-day ADB key expiry on the target device and,
     * if ReLink Helper is installed, grants WRITE_SECURE_SETTINGS and Doze whitelist.
     * Runs once on explicit user action (no PC required).
     */
    suspend fun keepAdbAuthorized(host: String, port: Int): Result<String> = withContext(Dispatchers.IO) {
        val tempManager = AdbManager(context)
        try {
            tempManager.connect(host, port)
            val d = tempManager.dadb ?: throw IllegalStateException("ADB connection unavailable")

            val lines = mutableListOf<String>()
            try {
                d.shell("settings put global adb_allowed_connection_time 0")
                lines.add("✓ 7-day ADB expiry disabled")
            } catch (e: Throwable) {
                lines.add("✗ Failed to disable 7-day expiry: ${e.message}")
            }

            val helperPath = try {
                d.shell("pm path com.revivelink.host").output.trim()
            } catch (_: Throwable) {
                ""
            }

            if (helperPath.contains("package:")) {
                try {
                    d.shell("pm grant com.revivelink.host android.permission.WRITE_SECURE_SETTINGS")
                    lines.add("✓ ReLink Helper permission granted")
                } catch (e: Throwable) {
                    lines.add("✗ Helper grant blocked (check Security settings)")
                }
                try {
                    d.shell("dumpsys deviceidle whitelist +com.revivelink.host")
                    lines.add("✓ ReLink Helper battery whitelist added")
                } catch (_: Throwable) {}
            } else {
                lines.add("• ReLink Helper not installed (skipped)")
            }

            Result.success(lines.joinToString("\n"))
        } catch (e: Throwable) {
            Log.w(TAG, "keepAdbAuthorized failed for $host:$port: ${e.message}", e)
            Result.failure(
                IllegalStateException(
                    "Could not reach $host:$port. Make sure the target phone is connected/reachable first.",
                    e
                )
            )
        } finally {
            tempManager.disconnect()
        }
    }

    fun disconnect() {
        isServerPushed = false
        try {
            shellStream?.close()
        } catch (_: Exception) {}
        shellStream = null

        try {
            dadb?.close()
        } catch (_: Exception) {}
        dadb = null
    }
}
