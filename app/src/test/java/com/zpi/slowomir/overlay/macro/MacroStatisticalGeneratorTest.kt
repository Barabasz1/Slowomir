package com.zpi.slowomir.overlay.macro

import android.content.Context
import android.content.pm.PackageManager
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandFactory
import com.zpi.slowomir.overlay.commands.SerializedCommand
import com.zpi.slowomir.overlay.log.ActionType
import com.zpi.slowomir.overlay.log.db.ActionDao
import com.zpi.slowomir.overlay.log.db.LoggedActionEvent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class MacroStatisticalGeneratorTest {

    private val dao = mock<ActionDao>()
    private val factory = mock<CommandFactory>()
    private val packages = mock<PackageManager>()
    private val context = mock<Context> {
        on { packageManager }.thenReturn(packages)
    }
    private val generator = MacroStatisticalGenerator(context, dao, factory) { error("No foreground service") }

    @Test
    fun `suggests the most frequent sequence and filters by starting app`() = runTest {
        val a = register("A")
        val b = register("B")
        val unrelated = register("C")
        whenever(dao.getAllLoggedEvents()).thenReturn(
            listOf(
                event(0, "A"),
                event(1, "B"),
                event(70_000, "A"),
                event(70_001, "B"),
                event(140_000, "A", "other.app"),
                event(140_001, "C", "other.app"),
            ),
        )

        val inApp = generator.generateMacros(currentPackageName = "notes.app")
        assertEquals(listOf(listOf(a, b)), inApp.map { it.commands })
        assertEquals(MacroStartingPoint.App("notes.app"), inApp.single().startingPoint)
        assertEquals(listOf("A", "B"), inApp.single().serializedCommands.map { it.type })
        val acrossApps = generator.generateMacros(currentPackageName = "notes.app", anyPosition = true)
        assertEquals(listOf(listOf(a, b), listOf(a, unrelated)), acrossApps.map { it.commands })
        assertEquals(listOf(MacroStartingPoint.App("notes.app"), MacroStartingPoint.App("other.app")), acrossApps.map { it.startingPoint })
    }

    @Test
    fun `never invents a macro across a session gap`() = runTest {
        register("A")
        register("B")
        whenever(dao.getAllLoggedEvents()).thenReturn(listOf(event(0, "A"), event(60_001, "B")))

        assertEquals(emptyList<Macro>(), generator.generateMacros(currentPackageName = "notes.app"))
    }

    @Test
    fun `longer sequence wins equal frequency and limit caps independent suggestions`() = runTest {
        val a = register("A")
        val b = register("B")
        val c = register("C")
        val d = register("D")
        whenever(dao.getAllLoggedEvents()).thenReturn(
            listOf(event(0, "A"), event(1, "B"), event(2, "C"), event(70_000, "D"), event(70_001, "A")),
        )

        val all = generator.generateMacros(currentPackageName = "notes.app")
        assertEquals(listOf(listOf(a, b, c), listOf(d, a)), all.map { it.commands })

        val limited = generator.generateMacros(currentPackageName = "notes.app", limit = 1)
        assertEquals(listOf(listOf(a, b, c)), limited.map { it.commands })
    }

    private fun register(type: String): Command = mock<Command>().also { command ->
        whenever(factory.createFromJson(type, null)).thenReturn(command)
        val serialized = mock<SerializedCommand> {
            on { this.type }.thenReturn(type)
            on { argumentsJson }.thenReturn("{}")
        }
        whenever(factory.serialize(command)).thenReturn(serialized)
    }

    private fun event(time: Long, type: String, pkg: String = "notes.app") = LoggedActionEvent(
        idActionEvent = time + 1,
        timestamp = time,
        idActionDef = 1,
        actionHash = type,
        actionType = ActionType.COMMAND,
        packageName = pkg,
        resourceId = null,
        hierarchyPath = null,
        labelHash = null,
        commandType = type,
        commandArgs = null,
    )
}
