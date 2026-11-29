package com.zpi.slowomir.overlay.executors

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.util.DisplayMetrics
import com.zpi.slowomir.utils.ScreenPoint
import com.zpi.slowomir.utils.SwipeDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*

class NavigationExecutorTest {

    private lateinit var service: AccessibilityService
    private lateinit var resources: Resources
    private lateinit var displayMetrics: DisplayMetrics
    private lateinit var mockTouchExecutor: TouchExecutor
    private lateinit var executor: NavigationExecutor

    @Before
    fun setUp() {
        service = mock()
        resources = mock()
        displayMetrics = DisplayMetrics().apply {
            widthPixels = 1080
            heightPixels = 1920
        }

        whenever(service.resources).thenReturn(resources)
        whenever(resources.displayMetrics).thenReturn(displayMetrics)

        whenever(service.performGlobalAction(any())).thenReturn(true)

        mockTouchExecutor = mock()
        whenever(
            mockTouchExecutor.swipe(
                any<ScreenPoint>(),
                any(),
                any(),
                any(),
                any()
            )
        ).thenReturn(true)
        whenever(
            mockTouchExecutor.pinchIn(
                any<ScreenPoint>(),
                any(),
                any(),
                any()
            )
        ).thenReturn(true)
        whenever(mockTouchExecutor.pinchOut(any<ScreenPoint>(), any(), any(), any())).thenReturn(
            true
        )

        executor = NavigationExecutor(service, mockTouchExecutor)
    }

    @Test
    fun `navigateBack should perform GLOBAL_ACTION_BACK`() {
        val result = executor.navigateBack()

        assertTrue(result)
        verify(service).performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
    }

    @Test
    fun `navigateHome should perform GLOBAL_ACTION_HOME`() {
        val result = executor.navigateHome()

        assertTrue(result)
        verify(service).performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
    }

    @Test
    fun `navigateRecent should perform GLOBAL_ACTION_RECENTS`() {
        val result = executor.navigateRecent()

        assertTrue(result)
        verify(service).performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
    }

    @Test
    fun `notifications should perform GLOBAL_ACTION_NOTIFICATIONS`() {
        val result = executor.notifications()

        assertTrue(result)
        verify(service).performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
    }

    @Test
    fun `quickSettings should perform GLOBAL_ACTION_QUICK_SETTINGS`() {
        val result = executor.quickSettings()

        assertTrue(result)
        verify(service).performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
    }

    @Test
    fun `lockScreen should perform GLOBAL_ACTION_LOCK_SCREEN`() {
        val result = executor.lockScreen()

        assertTrue(result)
        verify(service).performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
    }

    @Test
    fun `screenshot should perform GLOBAL_ACTION_TAKE_SCREENSHOT`() {
        val result = executor.screenshot()

        assertTrue(result)
        verify(service).performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
    }

    @Test
    fun `direction sets the gesture start and passes the requested force`() {
        val starts = mapOf(
            SwipeDirection.UP to ScreenPoint(540f, 1536f),
            SwipeDirection.DOWN to ScreenPoint(540f, 384f),
            SwipeDirection.LEFT to ScreenPoint(864f, 960f),
            SwipeDirection.RIGHT to ScreenPoint(216f, 960f),
        )
        for ((direction, start) in starts) {
            assertTrue(executor.swipe(direction, force = 3))
            verify(mockTouchExecutor).swipe(eq(start), eq(direction), eq(3), any(), any())
        }
    }

    @Test
    fun `inverted controls mirror the starting point along the active swipe axis`() {
        whenever(mockTouchExecutor.invertedControls).thenReturn(true)
        assertTrue(executor.swipe(SwipeDirection.UP))
        assertTrue(executor.swipe(SwipeDirection.RIGHT))

        val point = argumentCaptor<ScreenPoint>()
        verify(mockTouchExecutor).swipe(point.capture(), eq(SwipeDirection.UP), eq(5), any(), any())
        verify(mockTouchExecutor).swipe(point.capture(), eq(SwipeDirection.RIGHT), eq(5), any(), any())
        val (up, right) = point.allValues
        assertEquals(540f, up.x, 0.001f)
        assertEquals(384f, up.y, 0.001f)
        assertEquals(864f, right.x, 0.001f)
        assertEquals(960f, right.y, 0.001f)
    }

    @Test
    fun `zoom maps screen fractions to the correct pinch direction and reports gesture denial`() {
        val center = ScreenPoint(270f, 1440f)
        assertTrue(executor.zoomIn(0.25f, 0.75f))
        verify(mockTouchExecutor).pinchOut(eq(center), any(), any(), any())

        whenever(mockTouchExecutor.pinchIn(eq(center), any(), any(), any())).thenReturn(false)
        assertFalse(executor.zoomOut(0.25f, 0.75f))
        verify(mockTouchExecutor).pinchIn(eq(center), any(), any(), any())
    }

    @Test
    fun `app library preserves system action failure instead of reporting success`() {
        whenever(service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_ALL_APPS)).thenReturn(false)

        assertFalse(executor.navigateAppLibrary())
        verify(service).performGlobalAction(AccessibilityService.GLOBAL_ACTION_ACCESSIBILITY_ALL_APPS)
    }

    @Test
    fun `app launch adds new task flag and reports an Android launch exception`() {
        val packages = mock<PackageManager>()
        val intent = mock<Intent>()
        whenever(service.packageManager).thenReturn(packages)
        whenever(packages.getLaunchIntentForPackage("com.example.editor")).thenReturn(intent)
        whenever(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)).thenReturn(intent)

        assertFalse(executor.openApp("com.example.missing"))
        verify(service, never()).startActivity(any<Intent>())
        doThrow(SecurityException("cannot launch")).whenever(service).startActivity(intent)
        assertFalse(executor.openApp("com.example.editor"))
        inOrder(intent, service) {
            verify(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            verify(service).startActivity(intent)
        }
    }
}
