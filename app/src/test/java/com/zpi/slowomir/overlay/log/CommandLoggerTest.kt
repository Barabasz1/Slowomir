package com.zpi.slowomir.overlay.log

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandFactory
import com.zpi.slowomir.overlay.commands.CommandIdentifier
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.commands.LogCommand
import com.zpi.slowomir.overlay.commands.SerializedCommand
import com.zpi.slowomir.voice.mediator.CommandMediator
import com.zpi.slowomir.voice.mediator.MediatorState
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class CommandLoggerTest {

    private val recorder = mock<ActionRecorder>()
    private val factory = mock<CommandFactory>()
    private val mediator = mock<CommandMediator> {
        on { mediatorState }.thenReturn(MutableStateFlow(MediatorState(
            overlayContext = OverlayContext("com.example.editor", isTextFieldFocused = false),
        )))
    }
    private val logger = CommandLogger(recorder, factory) { mediator }
    private fun recordedAction(): ActionDescriptor = argumentCaptor<ActionDescriptor>().let { captor ->
        verify(recorder).record(captor.capture(), any())
        captor.singleValue
    }

    @Test
    fun `retains the tapped node and includes the serialized command for replay`() {
        val descriptor = ActionDescriptor(
            ActionType.UI_CLICK,
            packageName = "com.example.target",
            resourceId = "com.example.target:id/save",
            labelHash = "save-hash",
        )
        val command = TestCommand(descriptor)
        serialize(command, "TapCommand", """{"x":15,"y":24}""")
        val observed = mutableListOf<Command>()
        logger.attachListener(object : CommandLogger.ICommandLoggerListener {
            override fun update(command: Command) { observed += command }
        })

        logger.log(command)

        assertEquals(listOf(command), observed)
        assertEquals(descriptor.copy(commandType = "TapCommand", commandArgs = """{"x":15,"y":24}"""), recordedAction())
    }

    @Test
    fun `command without a specific UI target uses the active package`() {
        val command = TestCommand()
        serialize(command, "InsertCommand", "{}")

        logger.log(command)

        assertEquals(ActionDescriptor(
            ActionType.COMMAND,
            packageName = "com.example.editor",
            commandType = "InsertCommand",
            commandArgs = "{}",
        ), recordedAction())
    }

    @Test
    fun `placeholder commands never reach history or macro recording`() {
        val listener = mock<CommandLogger.ICommandLoggerListener>()
        logger.attachListener(listener)
        logger.log(LogCommand(CommandIdentifier.OVERLAY_START, null))

        verifyNoInteractions(listener, recorder, factory)
    }

    private fun serialize(command: Command, kind: String, json: String) {
        val serialized = mock<SerializedCommand> {
            on { type }.thenReturn(kind)
            on { argumentsJson }.thenReturn(json)
        }
        whenever(factory.serialize(command)).thenReturn(serialized)
    }

    private class TestCommand(private val descriptor: ActionDescriptor? = null) : Command, ActionLoggable {
        override fun canExecute(context: OverlayContext) = true
        override fun execute() = CommandResult.Success()
        override fun consumeLoggedAction() = descriptor
    }
}
