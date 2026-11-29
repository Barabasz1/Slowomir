package com.zpi.slowomir.overlay.macro

import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.voice.mediator.CommandMediator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever

class MacroPlayerTest {

    private val mediator = mock<CommandMediator>()
    private val state = MacroPlaybackState()
    private val player = MacroPlayer(mediator, mock(), mock(), state, mock(), mock())

    @Test
    fun `playback dispatches the recorded action without logging it again and clears progress`() = runTest {
        val action = mock<Command>()
        whenever(mediator.dispatch(action, logged = false)).thenAnswer {
            assertEquals(MacroPlayback(1, 1), state.playback.value)
            CommandResult.Success()
        }

        assertTrue(player.play(Macro(listOf(action))))
        verify(mediator).dispatch(action, logged = false)
        verifyNoMoreInteractions(mediator)
        assertNull(state.playback.value)
    }

    @Test
    fun `stop while executing the first action skips subsequent actions and permits a new playback`() = runTest {
        val first = mock<Command>()
        val second = mock<Command>()
        whenever(mediator.dispatch(first, logged = false)).thenAnswer {
            assertEquals(MacroPlayback(2, 2), state.playback.value)
            player.stop()
            CommandResult.Success()
        }

        assertFalse(player.play(Macro(listOf(first, second))))
        verify(mediator).dispatch(first, logged = false)
        verifyNoMoreInteractions(mediator)
        assertNull(state.playback.value)

        whenever(mediator.dispatch(second, logged = false)).thenReturn(CommandResult.Success())
        assertTrue(player.play(Macro(listOf(second))))
        verify(mediator).dispatch(second, logged = false)
        assertNull(state.playback.value)
    }

    @Test
    fun `progress clears even when dispatch throws`() = runTest {
        val action = mock<Command>()
        val exception = IllegalStateException("mediator disconnected")
        whenever(mediator.dispatch(action, logged = false)).thenThrow(exception)

        assertSame(exception, assertThrows(IllegalStateException::class.java) { player.play(Macro(listOf(action))) })
        assertNull(state.playback.value)
    }
}
