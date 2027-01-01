package com.revivelink.scrcpy

import android.content.Context
import com.revivelink.ConnectionParams
import com.revivelink.usb.UsbAdbManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ManagedDevice(
    val id: String,
    val params: ConnectionParams,
    val session: ScrcpySession,
    val lastKnownName: String
)

/**
 * Manages a pool of warm ScrcpySession instances keyed by device ID (IP for Wi-Fi, "usb" for USB).
 * Keying Wi-Fi sessions by IP prevents duplicate entries when a target phone's port changes after reboot.
 * Only the active device attaches to the SurfaceView/decoder at a time; inactive devices
 * keep their ADB connection warm in the background for fast 1-tap switching.
 */
class DeviceSessionManager(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) {
    val usbAdbManager = UsbAdbManager(context)

    private val _devices = MutableStateFlow<List<ManagedDevice>>(emptyList())
    val devices: StateFlow<List<ManagedDevice>> = _devices.asStateFlow()

    private val _activeDeviceId = MutableStateFlow<String?>(null)
    val activeDeviceId: StateFlow<String?> = _activeDeviceId.asStateFlow()

    fun deviceIdFor(params: ConnectionParams): String {
        return if (params.isUsb) "usb" else params.ip.trim()
    }

    fun getDevice(deviceId: String): ManagedDevice? {
        return _devices.value.firstOrNull { it.id == deviceId }
    }

    fun getActiveDevice(): ManagedDevice? {
        val id = _activeDeviceId.value ?: return null
        return getDevice(id)
    }

    fun getOrCreate(params: ConnectionParams, fallbackName: String = ""): ManagedDevice {
        val id = deviceIdFor(params)
        val existing = getDevice(id)
        if (existing != null) {
            val updated = existing.copy(
                params = params,
                lastKnownName = fallbackName.ifBlank { existing.lastKnownName }
            )
            _devices.value = _devices.value.map { if (it.id == id) updated else it }
            return updated
        }

        val defaultName = when {
            fallbackName.isNotBlank() -> fallbackName
            params.isUsb -> "USB Device"
            else -> params.ip.trim()
        }
        val session = ScrcpySession(context, coroutineScope)
        val managed = ManagedDevice(
            id = id,
            params = params,
            session = session,
            lastKnownName = defaultName
        )
        _devices.value = _devices.value + managed
        return managed
    }

    fun updateDeviceName(deviceId: String, name: String) {
        if (name.isBlank()) return
        _devices.value = _devices.value.map { dev ->
            if (dev.id == deviceId && dev.lastKnownName != name) {
                dev.copy(lastKnownName = name)
            } else {
                dev
            }
        }
    }

    fun switchTo(deviceId: String) {
        val prevId = _activeDeviceId.value
        if (prevId != null && prevId != deviceId) {
            getDevice(prevId)?.session?.notifySurfaceDestroyed()
        }
        if (getDevice(deviceId) != null) {
            _activeDeviceId.value = deviceId
        }
    }

    fun disconnectDevice(deviceId: String) {
        val target = getDevice(deviceId) ?: return
        target.session.disconnect()
        val remaining = _devices.value.filterNot { it.id == deviceId }
        _devices.value = remaining
        if (_activeDeviceId.value == deviceId) {
            _activeDeviceId.value = remaining.lastOrNull()?.id
        }
    }

    fun disconnectAll() {
        _devices.value.forEach { it.session.disconnect() }
        _devices.value = emptyList()
        _activeDeviceId.value = null
    }
}
