package com.revivelink

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.revivelink.scrcpy.DeviceSessionManager
import com.revivelink.scrcpy.SessionState
import com.revivelink.ui.ConnectionScreen
import com.revivelink.ui.MirrorScreen
import com.revivelink.ui.StreamQualityPreset
import com.revivelink.ui.theme.ReviveLinkTheme

data class ConnectionParams(
    val ip: String,
    val port: Int,
    val preset: StreamQualityPreset,
    val turnScreenOff: Boolean = true,
    val isUsb: Boolean = false,
    val autoRotate: Boolean = false
)

class MainActivity : ComponentActivity() {

    private lateinit var sessionManager: DeviceSessionManager

    @Volatile
    private var isMirroringActive: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Keep screen on while app is open
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        sessionManager = DeviceSessionManager(this, lifecycleScope)

        setContent {
            ReviveLinkTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF080C14)
                ) {
                    val connectedDevices by sessionManager.devices.collectAsState()
                    val activeDeviceId by sessionManager.activeDeviceId.collectAsState()
                    var showConnectionScreen by remember { mutableStateOf(true) }

                    val activeDevice = remember(connectedDevices, activeDeviceId) {
                        activeDeviceId?.let { id -> connectedDevices.firstOrNull { it.id == id } }
                    }
                    val isMirroring = !showConnectionScreen && activeDevice != null
                    isMirroringActive = isMirroring

                    val activeSessionState: SessionState = if (activeDevice != null) {
                        val st by activeDevice.session.state.collectAsState()
                        st
                    } else {
                        SessionState.Idle
                    }

                    // Request notification permission on Android 13+ for foreground service status
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                            contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
                        ) {}
                        LaunchedEffect(Unit) {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    android.Manifest.permission.POST_NOTIFICATIONS
                                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }

                    val hasAnyDevice = connectedDevices.isNotEmpty()
                    val isPhoneScreen = resources.configuration.smallestScreenWidthDp < 600
                    LaunchedEffect(isMirroring, connectedDevices.size, activeDevice?.id) {
                        setImmersiveMode(isMirroring)
                        if (!isMirroring) {
                            requestedOrientation = if (isPhoneScreen) {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                        }
                        if (hasAnyDevice) {
                            try {
                                val targetLabel = when {
                                    connectedDevices.size > 1 -> "${connectedDevices.size} devices connected"
                                    activeDevice?.params?.isUsb == true -> "USB OTG Device"
                                    activeDevice != null -> "${activeDevice.params.ip}:${activeDevice.params.port}"
                                    else -> "Connected"
                                }
                                com.revivelink.service.MirroringService.start(
                                    this@MainActivity,
                                    targetLabel
                                )
                            } catch (t: Throwable) {
                                android.util.Log.w("MainActivity", "MirroringService start fallback: ${t.message}")
                            }
                        } else {
                            try {
                                com.revivelink.service.MirroringService.stop(this@MainActivity)
                            } catch (_: Throwable) {}
                        }
                    }

                    LaunchedEffect(activeSessionState, activeDevice?.id) {
                        val st = activeSessionState
                        val dev = activeDevice
                        if (st is SessionState.Connected && dev != null && st.deviceName.isNotBlank()) {
                            sessionManager.updateDeviceName(dev.id, st.deviceName.trim())
                            if (!dev.params.isUsb) {
                                val prefs = getSharedPreferences("ReviveLinkPrefs", android.content.Context.MODE_PRIVATE)
                                val raw = prefs.getString("device_names_by_ip", "{}") ?: "{}"
                                val obj = try { org.json.JSONObject(raw) } catch (_: Throwable) { org.json.JSONObject() }
                                obj.put(dev.params.ip.trim(), st.deviceName.trim())
                                prefs.edit().putString("device_names_by_ip", obj.toString()).apply()
                            }
                        }
                    }

                    var lastHomeBackTime by remember { mutableStateOf(0L) }

                    if (!isMirroring || activeDevice == null) {
                        BackHandler {
                            if (activeDevice != null && showConnectionScreen) {
                                // Return to active mirrored phone without disconnecting
                                showConnectionScreen = false
                            } else {
                                val now = System.currentTimeMillis()
                                if (now - lastHomeBackTime < 2000L) {
                                    finish()
                                } else {
                                    lastHomeBackTime = now
                                    Toast.makeText(this@MainActivity, getString(R.string.press_back_again_to_exit), Toast.LENGTH_SHORT).show()
                                }
                            }
                        }

                        ConnectionScreen(
                            sessionState = activeSessionState,
                            usbAdbManager = sessionManager.usbAdbManager,
                            connectedDevices = connectedDevices,
                            onResumeDevice = { deviceId ->
                                sessionManager.switchTo(deviceId)
                                showConnectionScreen = false
                            },
                            onDisconnectDevice = { deviceId ->
                                sessionManager.disconnectDevice(deviceId)
                            },
                            onConnect = { ip, port, preset, turnScreenOff, isUsb, autoRotate ->
                                val params = ConnectionParams(ip, port, preset, turnScreenOff, isUsb, autoRotate)
                                val prefs = getSharedPreferences("ReviveLinkPrefs", android.content.Context.MODE_PRIVATE)
                                val raw = prefs.getString("device_names_by_ip", "{}") ?: "{}"
                                val knownName = if (!isUsb) {
                                    try { org.json.JSONObject(raw).optString(ip.trim(), "") } catch (_: Throwable) { "" }
                                } else {
                                    "USB Device"
                                }
                                val managed = sessionManager.getOrCreate(params, fallbackName = knownName)
                                sessionManager.switchTo(managed.id)
                                showConnectionScreen = false
                            }
                        )
                    } else {
                        // Forward system back gesture / edge swipe directly to the active remote phone
                        BackHandler {
                            activeDevice.session.controller?.sendBack()
                        }

                        MirrorScreen(
                            deviceId = activeDevice.id,
                            session = activeDevice.session,
                            targetIp = activeDevice.params.ip,
                            targetPort = activeDevice.params.port,
                            preset = activeDevice.params.preset,
                            initialScreenOff = activeDevice.params.turnScreenOff,
                            isUsb = activeDevice.params.isUsb,
                            autoRotate = activeDevice.params.autoRotate,
                            connectedDevices = connectedDevices,
                            onSwitchDevice = { targetId ->
                                sessionManager.switchTo(targetId)
                            },
                            onAddDevice = {
                                activeDevice.session.notifySurfaceDestroyed()
                                showConnectionScreen = true
                            },
                            onDisconnect = {
                                sessionManager.disconnectDevice(activeDevice.id)
                                if (sessionManager.activeDeviceId.value == null) {
                                    showConnectionScreen = true
                                }
                            },
                            onDisconnectDevice = { targetId ->
                                sessionManager.disconnectDevice(targetId)
                                if (sessionManager.activeDeviceId.value == null) {
                                    showConnectionScreen = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isMirroringActive) {
            val ctrl = sessionManager.getActiveDevice()?.session?.controller
            if (ctrl != null) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_VOLUME_UP -> {
                        if (event.action == KeyEvent.ACTION_DOWN) ctrl.sendVolumeUp()
                        return true
                    }
                    KeyEvent.KEYCODE_VOLUME_DOWN -> {
                        if (event.action == KeyEvent.ACTION_DOWN) ctrl.sendVolumeDown()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun setImmersiveMode(immersive: Boolean) {
        try {
            val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (immersive) {
                windowInsetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        } catch (_: Throwable) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            com.revivelink.service.MirroringService.stop(this)
        } catch (_: Throwable) {}
        sessionManager.disconnectAll()
    }
}
