package com.zpi.slowomir.overlay.ui.common

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class OverlayWindowManagerTest {

    private val appWindows = mock<WindowManager>()
    private val accessibilityWindows = mock<WindowManager>()
    private val app = mock<Context> {
        on { getSystemService(WindowManager::class.java) }.thenReturn(appWindows)
    }
    private val service = mock<AccessibilityService> {
        on { getSystemService(WindowManager::class.java) }.thenReturn(accessibilityWindows)
    }
    private val host = OverlayHostProvider(app)
    private lateinit var overlay: ProbeOverlay

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        overlay = ProbeOverlay(host)
    }

    @After
    fun tearDown() {
        try {
            overlay.hide()
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `visible overlay moves to the accessibility window and detaches from the old host first`() {
        mockStatic(Settings::class.java).use { settings ->
            settings.`when`<Boolean> { Settings.canDrawOverlays(app) }.thenReturn(true)
            assertTrue(overlay.show())
            assertTrue(overlay.show())
        }
        host.useAccessibility(service)
        assertTrue(overlay.isShowing)
        assertEquals(listOf(app, service), overlay.created.map { it.first })
        assertEquals(
            listOf(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY),
            overlay.windowTypes,
        )

        val first = overlay.created[0].second
        val second = overlay.created[1].second
        val (appParams, serviceParams) = overlay.params
        inOrder(appWindows, accessibilityWindows) {
            verify(appWindows).addView(first, appParams)
            verify(appWindows).removeView(first)
            verify(accessibilityWindows).addView(second, serviceParams)
        }

        overlay.moveTo(42)
        verify(accessibilityWindows).updateViewLayout(second, serviceParams)
        assertEquals(42, serviceParams.x)
        overlay.hide()
        host.useApplication()
        assertFalse(overlay.isShowing)
        verify(accessibilityWindows).removeView(second)
        assertEquals(listOf(first, second), overlay.detached)
        assertEquals(2, overlay.created.size)
    }

    @Test
    fun `application host checks permission before constructing the overlay`() {
        mockStatic(Settings::class.java).use { settings ->
            settings.`when`<Boolean> { Settings.canDrawOverlays(app) }.thenReturn(false)
            assertFalse(overlay.show())
            assertFalse(overlay.isShowing)
            assertTrue(overlay.created.isEmpty())
            assertEquals(listOf(app), overlay.denied)
            verifyNoInteractions(appWindows)
        }
    }

    @Test
    fun `failed add does not leave an attached view and the next show can retry`() {
        host.useAccessibility(service)
        doThrow(WindowManager.BadTokenException("removed window")).doNothing()
            .whenever(accessibilityWindows).addView(any(), any())

        assertFalse(overlay.show())
        val failedView = overlay.created.single().second
        assertFalse(overlay.isShowing)
        assertEquals(listOf(failedView), overlay.detached)
        overlay.moveTo(15)
        verify(accessibilityWindows, never()).updateViewLayout(any(), any())

        assertTrue(overlay.show())
        val nextView = overlay.created.last().second
        assertEquals(listOf(nextView), overlay.attached)
        overlay.hide()
        assertEquals(listOf(failedView, nextView), overlay.detached)
        verify(accessibilityWindows, never()).removeView(failedView)
    }

    private class ProbeOverlay(host: OverlayHostProvider) : OverlayWindowManager(host) {
        override val tag = "ProbeOverlay"
        val created = mutableListOf<Pair<Context, View>>()
        val windowTypes = mutableListOf<Int>()
        val params = mutableListOf<WindowManager.LayoutParams>()
        val attached = mutableListOf<View>()
        val detached = mutableListOf<View>()
        val denied = mutableListOf<Context>()

        override fun onCreateView(context: Context): View = mock<View>().also { created += context to it }

        override fun onCreateLayoutParams(windowType: Int): WindowManager.LayoutParams {
            windowTypes += windowType
            return WindowManager.LayoutParams().also { params += it }
        }

        override fun onViewAttached(view: View) {
            attached += view
        }

        override fun onViewDetached(view: View) {
            detached += view
        }

        override fun onAttachDenied(host: OverlayHost) {
            denied += host.context
        }

        fun moveTo(x: Int) = updateLayout { this.x = x }
    }
}
