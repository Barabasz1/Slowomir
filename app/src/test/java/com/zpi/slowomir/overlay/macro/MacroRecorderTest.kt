package com.zpi.slowomir.overlay.macro

import android.content.Context
import com.zpi.slowomir.overlay.commands.Command
import com.zpi.slowomir.overlay.log.CommandLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions

class MacroRecorderTest {

    private val logger = mock<CommandLogger>()
    private val repository = mock<MacroRepository>()
    private val supplier = mock<MacroSupplier>()
    private val recorder = MacroRecorder(mock<Context>(), logger, repository, supplier, { mock() }, mock())

    @Test
    fun `recording publishes action count, confirms the edited sequence and saves it once`() {
        val first = mock<Command>()
        val second = mock<Command>()
        val removed = mock<Command>()

        assertTrue(recorder.startRecording())
        verify(logger).attachListener(recorder)
        assertEquals(RecordingState.Recording(0), recorder.state.value)
        recorder.update(first)
        recorder.update(second)
        recorder.update(removed)
        assertEquals(RecordingState.Recording(3), recorder.state.value)
        assertTrue(recorder.deleteLastAction())
        assertEquals(RecordingState.Recording(2), recorder.state.value)
        assertTrue(recorder.finishRecording())
        verify(logger).detachListener()
        assertEquals(RecordingState.AwaitingConfirmation(listOf(first, second), null), recorder.state.value)
        verifyNoInteractions(repository, supplier)

        assertTrue(recorder.acceptRecording())
        assertFalse(recorder.acceptRecording())
        assertEquals(RecordingState.Idle, recorder.state.value)
        inOrder(repository, supplier) {
            verify(repository).saveRecordedMacro(listOf(first, second), null)
            verify(supplier).refresh()
        }
    }

    @Test
    fun `finishing or emptying a recording without an app starting point cannot save it`() {
        recorder.startRecording()
        assertTrue(recorder.finishRecording())
        assertEquals(RecordingState.Idle, recorder.state.value)
        assertFalse(recorder.acceptRecording())

        recorder.startRecording()
        recorder.update(mock())
        recorder.finishRecording()
        assertTrue(recorder.deleteLastAction())
        assertEquals(RecordingState.Idle, recorder.state.value)
        assertFalse(recorder.deleteLastAction())
        assertFalse(recorder.acceptRecording())
        verifyNoInteractions(repository, supplier)
    }

    @Test
    fun `discard clears pending confirmation and a new recording starts from scratch`() {
        recorder.startRecording()
        recorder.update(mock())
        recorder.finishRecording()
        assertTrue(recorder.discardRecording())
        assertFalse(recorder.hasRecordedActions())
        assertFalse(recorder.acceptRecording())
        assertTrue(recorder.startRecording())
        assertEquals(RecordingState.Recording(0), recorder.state.value)
        verifyNoInteractions(repository, supplier)
    }
}
