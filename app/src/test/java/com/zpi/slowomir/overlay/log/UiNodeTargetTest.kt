package com.zpi.slowomir.overlay.log

import com.zpi.slowomir.overlay.commands.CommandArgumentCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UiNodeTargetTest {

    private val target = UiNodeTarget(
        packageName = "com.example",
        resourceId = "com.example:id/ok",
        hierarchyPath = "FrameLayout[0]/Button[2]",
        labelHash = "abc",
        label = "OK",
        relX = 0.25f,
        relY = 0.75f,
    )


    @Test
    fun `arguments without an element give no target`() {
        assertNull(UiNodeTarget.fromArguments(mapOf("x" to 10f, "y" to 20f)))
        assertNull(UiNodeTarget.fromArguments(mapOf("targetPackage" to "com.example")))
    }

    @Test
    fun `descriptor carries the element identity`() {
        val descriptor = target.toDescriptor(ActionType.UI_CLICK)

        assertEquals("com.example:id/ok", descriptor.resourceId)
        assertEquals("FrameLayout[0]/Button[2]", descriptor.hierarchyPath)
        assertEquals("OK", descriptor.label)
    }
}
