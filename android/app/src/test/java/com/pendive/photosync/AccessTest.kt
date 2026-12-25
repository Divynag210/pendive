package com.pendive.photosync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AccessTest {
    private fun level(sdk: Int, vararg granted: String) = Access.level(sdk) { it in granted }

    @Test
    fun olderAndroidUsesTheStoragePermission() {
        assertEquals(AccessLevel.FULL, level(32, Access.STORAGE))
        assertEquals(AccessLevel.NONE, level(32))
    }

    @Test
    fun newerAndroidNeedsBothMediaPermissionsForFullAccess() {
        assertEquals(AccessLevel.FULL, level(37, Access.IMAGES, Access.VIDEO, Access.SELECTED))
        assertEquals(AccessLevel.PARTIAL, level(37, Access.SELECTED))
        assertEquals(AccessLevel.PARTIAL, level(33, Access.IMAGES))
        assertEquals(AccessLevel.NONE, level(37))
    }

    @Test
    fun theOldPermissionIsNotAskedForOnNewerAndroid() {
        assertFalse(Access.STORAGE in Access.toRequest(37))
        assertFalse(Access.SELECTED in Access.toRequest(33))
    }
}
