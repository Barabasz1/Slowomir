package com.zpi.slowomir.voice.mediator

import com.zpi.slowomir.overlay.OverlayContext
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandIdentifier
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.log.ICommandLogger
import com.zpi.slowomir.voice.OverlayError
import com.zpi.slowomir.voice.OverlayState
import com.zpi.slowomir.voice.VoiceIntent
import com.zpi.slowomir.voice.stt.TextMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultCommandMediatorTest {

    private val main = StandardTestDispatcher()
    private val logged = mutableListOf<Command>()
    private val logger = object : ICommandLogger {
        override fun log(command: Command) {
            logged += command
        }
    }

    @Before
    fun installMain() = Dispatchers.setMain(main)

    @After
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun `a rejected command sees current context but is never executed or logged`() = runTest(main) {
        val mediator = DefaultCommandMediator(logger)
        val context = OverlayContext(packageName = "com.example.editor", isTextFieldFocused = true)
        mediator.updateContext(context)
        val command = TestCommand(allowed = false)

        assertTrue(mediator.dispatch(command) is CommandResult.InvalidContext)
        assertSame(context, command.checkedContext)
        assertEquals(0, command.executions)
        assertEquals(emptyList<Command>(), logged)
    }

    @Test
    fun `only successful commands that opt in to logging are recorded`() = runTest(main) {
        val mediator = DefaultCommandMediator(logger)
        val recorded = TestCommand { CommandResult.Success("applied") }
        val nested = TestCommand()
        val failed = TestCommand { CommandResult.Failure("gesture denied") }

        assertEquals(CommandResult.Success("applied"), mediator.dispatchScoped(recorded).await())
        assertEquals(CommandResult.Success(), mediator.dispatch(nested, logged = false))
        assertEquals(CommandResult.Failure("gesture denied"), mediator.dispatch(failed))
        assertEquals(listOf(recorded), logged)
        assertEquals(listOf(1, 1, 1), listOf(recorded, nested, failed).map { it.executions })
    }

    @Test
    fun `executor exception is reported as failure but cancellation propagates`() = runTest(main) {
        val mediator = DefaultCommandMediator(logger)
        val failed = TestCommand { error("inaccessible editor") }
        val result = mediator.dispatch(failed)
        assertTrue(result is CommandResult.Failure && result.reason.contains("inaccessible editor"))

        val cancelled = CancellationException("session ended")
        try {
            mediator.dispatch(TestCommand { throw cancelled })
            fail("Cancellation was converted into a result")
        } catch (e: CancellationException) {
            assertEquals("session ended", e.message)
        }
        assertTrue(logged.isEmpty())
    }

    @Test
    fun `overlay shows the executed intent and preserves the outcome when the session goes idle`() = runTest(main) {
        val mediator = DefaultCommandMediator(logger)
        val intent = VoiceIntent(CommandIdentifier.TEXT_DELETE_WORD, rawText = "usuń słowo")
        val command = TestCommand()

        mediator.handleEvent(OverlayEvent.WakeWordDetected)
        assertEquals(OverlayState.ListeningForCommand, mediator.mediatorState.value.overlayState)
        mediator.handleEvent(OverlayEvent.SpeechPartial("usuń", TextMode.EDIT))
        assertEquals(OverlayState.Editing("usuń"), mediator.mediatorState.value.overlayState)
        mediator.handleEvent(OverlayEvent.ProcessingCommand(intent.rawText))
        mediator.handleEvent(OverlayEvent.IntentParsed(intent))
        assertEquals(OverlayState.ProcessingCommand("usuń słowo"), mediator.mediatorState.value.overlayState)

        mediator.handleEvent(OverlayEvent.CommandExecuted(command, mediator.dispatch(command)))
        mediator.handleEvent(OverlayEvent.SessionIdle)
        assertEquals(
            OverlayState.CommandExecuted("TestCommand", intent),
            mediator.mediatorState.value.overlayState,
        )
    }

    @Test
    fun `overlay distinguishes a failed action from invalid context`() = runTest(main) {
        val mediator = DefaultCommandMediator(logger)
        val command = TestCommand()
        mediator.handleEvent(OverlayEvent.CommandExecuted(command, CommandResult.Failure("no effect")))
        assertEquals(
            OverlayState.Error(OverlayError.CommandFailed("TestCommand", "no effect")),
            mediator.mediatorState.value.overlayState,
        )
        mediator.handleEvent(OverlayEvent.CommandExecuted(command, CommandResult.InvalidContext("no focus")))
        assertEquals(
            OverlayState.Error(OverlayError.InvalidContext("no focus")),
            mediator.mediatorState.value.overlayState,
        )
    }

    private class TestCommand(
        private val allowed: Boolean = true,
        private val result: () -> CommandResult = { CommandResult.Success() },
    ) : Command {
        var checkedContext: OverlayContext? = null
            private set
        var executions = 0
            private set

        override fun canExecute(context: OverlayContext): Boolean {
            checkedContext = context
            return allowed
        }

        override fun execute(): CommandResult {
            executions++
            return result()
        }
    }
}
