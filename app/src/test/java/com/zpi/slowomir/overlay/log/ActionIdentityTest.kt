package com.zpi.slowomir.overlay.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ActionIdentityTest {

    @Test
    fun `same node retains identity after its click coordinates change`() {
        val click = ActionDescriptor(
            ActionType.UI_CLICK,
            packageName = "com.example.notes",
            resourceId = "com.example.notes:id/save",
            hierarchyPath = "View[1]/Button[0]",
            labelHash = ActionHasher.sha256Hex("save"),
            commandType = "TapCommand",
            commandArgs = """{"x":35,"y":200}""",
        )

        assertEquals(ActionHasher.hash(click), ActionHasher.hash(click.copy(commandArgs = """{"x":25,"y":120}""")))
        assertNotEquals(ActionHasher.hash(click), ActionHasher.hash(click.copy(hierarchyPath = "View[1]/Button[1]")))
        assertNotEquals(ActionHasher.hash(click), ActionHasher.hash(click.copy(packageName = "com.example.other")))
    }

    @Test
    fun `coordinate clicks without node metadata and commands include execution arguments in identity`() {
        for (type in listOf(ActionType.UI_CLICK, ActionType.COMMAND)) {
            val action = ActionDescriptor(type, packageName = "com.example.notes", commandType = "TapCommand")
            assertNotEquals(ActionHasher.hash(action), ActionHasher.hash(action.copy(commandArgs = "")))
            assertNotEquals(
                ActionHasher.hash(action.copy(commandArgs = """{"x":20}""")),
                ActionHasher.hash(action.copy(commandArgs = """{"x":40}""")),
            )
        }
    }

    @Test
    fun `stored hashes use lowercase SHA256 and hierarchy keeps the leaf end`() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", ActionHasher.sha256Hex("abc"))
        val segments = (0..9).map { HierarchyPath.segment("android.widget.Button", it) }
        assertEquals(
            "Button[2]/Button[3]/Button[4]/Button[5]/Button[6]/Button[7]/Button[8]/Button[9]",
            HierarchyPath.format(segments),
        )
        assertEquals("Unknown[0]", HierarchyPath.segment(null, 0))
    }
}
