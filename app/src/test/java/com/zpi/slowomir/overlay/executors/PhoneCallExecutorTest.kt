package com.zpi.slowomir.overlay.executors

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class PhoneCallExecutorTest {

    private val service = mock<AccessibilityService>()
    private val touch = mock<TouchExecutor>()
    private val executor = PhoneCallExecutor(service, touch)

    @Test
    fun `speaker ignores a different app and effects even when their labels match`() {
        val root = mock<AccessibilityNodeInfo>()
        val unrelated = node("com.example.music", "Głośnik")
        val effect = node("com.android.dialer", "Efekt głośnika")
        val speaker = node("com.android.dialer", "Głośnik")
        whenever(service.rootInActiveWindow).thenReturn(root)
        whenever(root.findAccessibilityNodeInfosByText("głośnik")).thenReturn(listOf(unrelated, effect, speaker))
        whenever(touch.tapNode(speaker)).thenReturn(true)

        assertTrue(executor.speakerToggle())
        verify(touch).tapNode(speaker)
        verify(touch, never()).tapNode(unrelated)
        verify(touch, never()).tapNode(effect)
    }

    @Test
    fun `speaker falls back to the resource id of a child in a second window`() {
        val root = mock<AccessibilityNodeInfo>()
        val inCallRoot = mock<AccessibilityNodeInfo>()
        val speaker = node("com.android.incallui", id = "com.android.incallui:id/incall_audio_button")
        val window = mock<AccessibilityWindowInfo> {
            on { this.root }.thenReturn(inCallRoot)
        }
        whenever(inCallRoot.childCount).thenReturn(1)
        whenever(inCallRoot.getChild(0)).thenReturn(speaker)
        whenever(service.rootInActiveWindow).thenReturn(root)
        whenever(service.windows).thenReturn(listOf(window))
        whenever(touch.tapNode(speaker)).thenReturn(true)

        assertTrue(executor.speakerToggle())
        verify(touch).tapNode(speaker)
    }

    @Test
    fun `speaker returns false without a candidate and when the action fails`() {
        assertFalse(executor.speakerToggle())
        verifyNoInteractions(touch)

        val root = node("com.android.dialer", "Słuchawka")
        whenever(service.rootInActiveWindow).thenReturn(root)
        whenever(touch.tapNode(root)).thenReturn(false)
        assertFalse(executor.speakerToggle())
        verify(touch).tapNode(root)
    }

    @Suppress("DEPRECATION")
    @Test
    fun `decline handles missing service and telecom permission denial`() {
        assertFalse(executor.decline())
        val telecom = mock<TelecomManager>()
        whenever(service.getSystemService(Context.TELECOM_SERVICE)).thenReturn(telecom)
        whenever(telecom.endCall()).thenReturn(true).thenThrow(SecurityException("call permission"))

        assertTrue(executor.decline())
        assertFalse(executor.decline())
    }

    private fun node(pkg: String, label: String? = null, id: String? = null): AccessibilityNodeInfo = mock {
        on { packageName }.thenReturn(pkg)
        on { text }.thenReturn(label)
        on { viewIdResourceName }.thenReturn(id)
    }
}
