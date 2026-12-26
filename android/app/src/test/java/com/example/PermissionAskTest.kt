package com.example

import android.os.SystemClock
import com.example.kidmode.KidModeService
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PermissionAskTest {
    private val android = "com.google.android.permissioncontroller"

    @Test fun kidModeLetsTheWindowThroughOnlyWhenAParentJustAsked() {
        KidModeService.permissionAskEnded()
        assertFalse(KidModeService.isPermissionAsk(android))
        KidModeService.permissionAskStarted()
        assertTrue(KidModeService.isPermissionAsk(android))
        assertFalse(KidModeService.isPermissionAsk("com.android.settings"))
        SystemClock.setCurrentTimeMillis(SystemClock.elapsedRealtime() + 61_000L)
        assertFalse(KidModeService.isPermissionAsk(android))
        KidModeService.permissionAskStarted()
        KidModeService.permissionAskEnded()
        assertFalse(KidModeService.isPermissionAsk(android))
    }
}
