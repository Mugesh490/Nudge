package com.calmtodo.app.data.updater

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun `detects newer semantic versions including v prefix and debug suffix`() {
        assertTrue(AppUpdateManager.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(AppUpdateManager.isNewerVersion("1.1.0", "1.0.9"))
        assertTrue(AppUpdateManager.isNewerVersion("v2.0.0", "1.9.9-debug"))
        assertTrue(AppUpdateManager.isNewerVersion("1.0.10", "1.0.2"))
        assertTrue(AppUpdateManager.isNewerVersion("1.1", "1.0.0"))
    }

    @Test
    fun `ignores equal or older versions`() {
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.0.0", "1.0.0-debug"))
        assertFalse(AppUpdateManager.isNewerVersion("1.0.0", "1.0.1"))
        assertFalse(AppUpdateManager.isNewerVersion("0.9.9", "1.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("", "1.0.0"))
    }
}
