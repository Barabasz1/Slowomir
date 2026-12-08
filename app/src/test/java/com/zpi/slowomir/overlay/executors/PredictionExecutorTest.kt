package com.zpi.slowomir.overlay.executors

import android.graphics.Rect
import com.zpi.slowomir.overlay.commands.CommandResult
import com.zpi.slowomir.overlay.commands.touch.TapCommand
import com.zpi.slowomir.prediction.PredictionManager
import com.zpi.slowomir.voice.mediator.CommandMediator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class PredictionExecutorTest {
    private val predictions = mock<PredictionManager>()
    private val factory = mock<TapCommand.Factory>()
    private val mediator = mock<CommandMediator>()
    private val executor = PredictionExecutor(predictions, factory, mediator)

    @Test
    fun `confirmation taps the center of the revalidated bounds and reports executor failure`() = runBlocking<Unit> {
        val bounds = mock<Rect> {
            on { centerX() }.thenReturn(141)
            on { centerY() }.thenReturn(375)
        }
        val click = mock<TapCommand>()
        whenever(predictions.onPredictionConfirmed()).thenReturn(bounds)
        whenever(factory.create(141f, 375f)).thenReturn(click)
        whenever(mediator.dispatch(click)).thenReturn(CommandResult.Success(), CommandResult.Failure("gesture denied"))

        assertTrue(executor.confirm())
        assertFalse(executor.confirm())
        verify(factory, times(2)).create(141f, 375f)
        verify(mediator, times(2)).dispatch(click)
    }

    @Test
    fun `a missing or stale suggestion never produces a tap`() = runBlocking {
        whenever(predictions.onPredictionConfirmed()).thenReturn(null)

        assertFalse(executor.confirm())
        verifyNoInteractions(factory, mediator)
    }

    @Test
    fun `dismissing a suggestion does not dispatch a tap`() = runBlocking {
        whenever(predictions.onPredictionDismissed()).thenReturn(true, false)

        assertTrue(executor.dismiss())
        assertFalse(executor.dismiss())
        verifyNoInteractions(factory, mediator)
    }
}
