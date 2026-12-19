package com.revivelink.host

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log

/**
 * Keeps ADB authorization from expiring after 7 days and keeps Wireless Debugging enabled
 * when the user has granted WRITE_SECURE_SETTINGS once via ADB.
 */
object AdbAutoGuard {
    private const val TAG = "AdbAutoGuard"
    private const val SETTING_ADB_ALLOWED_TIME = "adb_allowed_connection_time"
    private const val SETTING_ADB_WIFI_ENABLED = "adb_wifi_enabled"

    fun hasWriteSecureSettings(context: Context): Boolean {
        return context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun ensureAdbSettings(context: Context) {
        if (!hasWriteSecureSettings(context)) {
            Log.d(TAG, "WRITE_SECURE_SETTINGS not granted yet; skipping auto-guard.")
            return
        }

        val cr = context.contentResolver
        try {
            val currentTimeout = Settings.Global.getLong(cr, SETTING_ADB_ALLOWED_TIME, -1L)
            if (currentTimeout != 0L) {
                Settings.Global.putLong(cr, SETTING_ADB_ALLOWED_TIME, 0L)
                Log.i(TAG, "Set $SETTING_ADB_ALLOWED_TIME=0 (disabled 7-day expiry).")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to update $SETTING_ADB_ALLOWED_TIME: ${t.message}")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val wifiAdb = Settings.Global.getInt(cr, SETTING_ADB_WIFI_ENABLED, 0)
                if (wifiAdb != 1) {
                    Settings.Global.putInt(cr, SETTING_ADB_WIFI_ENABLED, 1)
                    Log.i(TAG, "Re-enabled $SETTING_ADB_WIFI_ENABLED=1 (Wireless Debugging).")
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to update $SETTING_ADB_WIFI_ENABLED: ${t.message}")
            }
        }
    }
}
