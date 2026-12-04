package com.zpi.slowomir.voice

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandArgument
import com.zpi.slowomir.overlay.commands.CommandIdentifier
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.commands.textEdit.DictateCommand
import com.zpi.slowomir.overlay.macro.MacroPlaybackState
import com.zpi.slowomir.overlay.ui.confirmation.ConfirmationManager
import com.zpi.slowomir.utils.MediaPlaybackMonitor
import com.zpi.slowomir.voice.dictation.FieldProfileHolder
import com.zpi.slowomir.voice.dictation.PunctuationRestorer
import com.zpi.slowomir.voice.intent.CommandIntentParser
import com.zpi.slowomir.voice.intent.CommandIntentResolver
import com.zpi.slowomir.voice.intent.IntentResolution
import com.zpi.slowomir.voice.mediator.CommandMediator
import com.zpi.slowomir.voice.mediator.OverlayEvent
import com.zpi.slowomir.voice.stt.VoiceInput
import com.zpi.slowomir.voice.stt.VoiceState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class VoiceSessionManagerIntentFlowTest {
    private val events = Channel<OverlayEvent>(Channel.UNLIMITED)
    private val mediator = mock<CommandMediator>()
    private val resolver = mock<CommandResolver>()
    private val media = mock<MediaPlaybackMonitor>()
    private val model = IntentModelStub()
    private val fields = FieldProfileHolder()
    private val dictateFactory = mock<DictateCommand.Factory>()
    private val confirmation = mock<ConfirmationManager>()
    private val macroPlaybackState = mock<MacroPlaybackState>()
    private val restoration = object : PunctuationRestorer {
        var request: Pair<String, Boolean>? = null

        override suspend fun initialize() = Result.success(Unit)
        override fun release() = Unit

        override suspend fun restore(text: String, punctuation: Boolean): String {
            request = text to punctuation
            return text.replaceFirstChar { it.uppercase() }
        }
    }
    private val normalizer = PolishTextNormalizer()

    @Test
    fun `model fallback forwards normalized text and dispatches a complete intent`() = runBlocking<Unit> {
        val phrase = "Chcę to pole"
        val argument = CommandArgument.Number(6)
        model.result = IntentResolution.Resolved(CommandIdentifier.CELL_SELECT, 0.9f, argument)
        val command = mock<Command>()
        val expected = VoiceIntent(CommandIdentifier.CELL_SELECT, argument, phrase)
        whenever(resolver.resolve(expected)).thenReturn(command)
        val session = listeningSession()

        session.accept(VoiceInput.SpeechFinal(phrase))

        assertEquals(
            OverlayEvent.CommandExecuted(command, CommandResult.Success()),
            awaitEvent<OverlayEvent.CommandExecuted>(),
        )
        assertEquals("chcę to pole" to CommandIntentParser.Context.DEFAULT, withTimeout(5_000) { model.requests.receive() })
        verify(resolver).resolve(expected)
    }

    @Test
    fun `model result with missing or incorrectly typed cell number is rejected before resolving`() = runBlocking {
        val session = listeningSession()
        for (argument in listOf(null, CommandArgument.Text("sześć"))) {
            val phrase = "Chcę to pole"
            model.result = IntentResolution.Resolved(CommandIdentifier.CELL_SELECT, 0.9f, argument)
            session.accept(VoiceInput.SpeechFinal(phrase))

            assertEquals(OverlayEvent.InvalidCommand(phrase), awaitEvent<OverlayEvent.InvalidCommand>())
            session.state.await { it is VoiceState.Listening }
        }
        verifyNoInteractions(resolver)
    }

    @Test
    fun `dictation sends speech resembling a navigation command to the editor using the field profile`() = runBlocking {
        fields.update(EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        })
        val enter = mock<Command>()
        val dictate = mock<DictateCommand>()
        val phrase = "otwórz ustawienia"
        whenever(resolver.resolve(VoiceIntent(CommandIdentifier.TEXT_ENTER, rawText = "Pisz"))).thenReturn(enter)
        whenever(dictateFactory.create("OTWÓRZ USTAWIENIA")).thenReturn(dictate)
        val session = listeningSession()
        session.accept(VoiceInput.SpeechFinal("Pisz"))
        session.state.await { it is VoiceState.Dictating }

        session.accept(VoiceInput.SpeechFinal(phrase))
        val dispatched = withTimeout(5_000) {
            dispatchedCommands.receiveAsFlow().first { it === dictate }
        }
        assertEquals(dictate, dispatched)
        session.state.await { it is VoiceState.Dictating }
        assertEquals(phrase to false, restoration.request)
        val resolverCalls = argumentCaptor<VoiceIntent>()
        verify(resolver).resolve(resolverCalls.capture())
        assertEquals(CommandIdentifier.TEXT_ENTER, resolverCalls.singleValue.identifier)
    }

    private val dispatchedCommands = Channel<Command>(Channel.UNLIMITED)

    private suspend fun listeningSession(): VoiceSessionManager {
        whenever(mediator.handleEvent(any())).thenAnswer {
            events.trySend(it.getArgument<OverlayEvent>(0))
            Unit
        }
        whenever(mediator.dispatch(any(), any())).thenAnswer {
            dispatchedCommands.trySend(it.getArgument<Command>(0))
            CommandResult.Success()
        }
        return VoiceSessionManager(
            mediator = mediator,
            intentParser = CommandIntentParser(normalizer),
            commandResolver = resolver,
            selectionManager = mock(),
            intentResolver = model,
            normalizer = normalizer,
            dictateCommandFactory = dictateFactory,
            punctuationRestorer = restoration,
            fieldProfileHolder = fields,
            mediaPlaybackMonitor = media,
            confirmationManager = confirmation,
            macroPlaybackState = macroPlaybackState,
        ).also { session ->
            session.accept(VoiceInput.ServiceStarted)
            session.accept(VoiceInput.KeywordDetected)
            session.state.await { it is VoiceState.Listening }
        }
    }

    private suspend inline fun <reified T : OverlayEvent> awaitEvent(): T =
        withTimeout(5_000) { events.receiveAsFlow().first { it is T } as T }

    private suspend fun StateFlow<VoiceState>.await(predicate: (VoiceState) -> Boolean) {
        withTimeout(5_000) { first { predicate(it) } }
    }

    private class IntentModelStub : CommandIntentResolver {
        @Volatile
        var result: IntentResolution = IntentResolution.Unrecognized
        val requests = Channel<Pair<String, CommandIntentParser.Context>>(Channel.UNLIMITED)

        override suspend fun initialize() = Result.success(Unit)
        override fun release() = Unit

        override suspend fun resolve(text: String, context: CommandIntentParser.Context): IntentResolution {
            requests.send(text to context)
            return result
        }
    }
}
