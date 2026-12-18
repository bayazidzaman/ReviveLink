package com.revivelink

import com.revivelink.update.AppUpdateManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {

    @Test
    fun testIsNewerVersion() {
        assertTrue(AppUpdateManager.isNewerVersion("1.3.1", "1.3.2"))
        assertTrue(AppUpdateManager.isNewerVersion("1.3.1", "v1.4.0"))
        assertTrue(AppUpdateManager.isNewerVersion("1.3.1", "2.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("1.3.1", "1.3.1"))
        assertFalse(AppUpdateManager.isNewerVersion("1.3.1", "v1.3.1"))
        assertFalse(AppUpdateManager.isNewerVersion("1.4.0", "1.3.9"))
    }
}
