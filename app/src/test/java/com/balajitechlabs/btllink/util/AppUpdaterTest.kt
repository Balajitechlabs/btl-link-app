package com.balajitechlabs.btllink.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun normalizeVersionStripsPrefixAndPrerelease() {
        assertEquals("0.1", AppUpdater.normalizeVersion("v0.1"))
        assertEquals("1.2.3", AppUpdater.normalizeVersion("V1.2.3-beta1"))
        assertEquals("0.2", AppUpdater.normalizeVersion("  0.2  "))
    }

    @Test
    fun isNewerVersionComparesSemverParts() {
        assertTrue(AppUpdater.isNewerVersion("0.2", "0.1"))
        assertTrue(AppUpdater.isNewerVersion("0.1.1", "0.1"))
        assertTrue(AppUpdater.isNewerVersion("1.0", "0.9"))
        assertFalse(AppUpdater.isNewerVersion("0.1", "0.1"))
        assertFalse(AppUpdater.isNewerVersion("0.1.0", "0.1"))
        assertFalse(AppUpdater.isNewerVersion("0.1", "0.2"))
    }
}
