package com.zpi.slowomir.overlay.log

import com.zpi.slowomir.overlay.log.db.ActionDao
import com.zpi.slowomir.overlay.log.db.ActionDefEntity
import com.zpi.slowomir.overlay.log.db.ActionEventEntity
import com.zpi.slowomir.overlay.log.db.LoggedAction
import com.zpi.slowomir.overlay.log.db.PredictionDao
import com.zpi.slowomir.prediction.PredictionManager
import com.zpi.slowomir.prediction.ScreenSnapshot
import com.zpi.slowomir.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class ActionRecorderTest {
    private val actionDao = mock<ActionDao>()
    private val predictionDao = mock<PredictionDao>()
    private val predictions = mock<PredictionManager>()
    private val historyEnabled = MutableStateFlow(true)
    private val predictionEnabled = MutableStateFlow(true)
    private val preferences = mock<PreferencesManager> {
        on { isMacroHistoryEnabled }.thenReturn(historyEnabled)
        on { isActionPredictionEnabled }.thenReturn(predictionEnabled)
    }
    private val recorder = ActionRecorder(actionDao, predictionDao, { predictions }, preferences)
    private val action = ActionDescriptor(
        type = ActionType.UI_CLICK,
        packageName = "notes.app",
        resourceId = "notes.app:id/save",
        hierarchyPath = "Button[2]",
        labelHash = "save-hash",
        commandType = "TapCommand",
        commandArgs = """{"x":50,"y":80}""",
    )
    private val definition = ActionDefEntity(
        idActionDef = 27,
        actionHash = ActionHasher.hash(action),
        actionType = ActionType.UI_CLICK,
        packageName = "notes.app",
        resourceId = "notes.app:id/save",
        hierarchyPath = "Button[2]",
        labelHash = "save-hash",
        commandType = "TapCommand",
        commandArgs = """{"x":50,"y":80}""",
    )

    @Test
    fun `history alone keeps the timestamp and replay information without asking for a prediction`() = runBlocking {
        predictionEnabled.value = false
        whenever(actionDao.logEvent(any(), eq(123L))).thenReturn(
            LoggedAction(definition, true, ActionEventEntity(6, definition.idActionDef, 123)),
        )

        recorder.record(action, 123)
        recorder.clearHistory()

        val saved = argumentCaptor<ActionDefEntity>()
        verify(actionDao).logEvent(saved.capture(), eq(123L))
        assertEquals(definition.copy(idActionDef = 0), saved.singleValue)
        verify(actionDao, never()).ensureDef(any())
        verify(predictions, never()).captureScreenSnapshot(any())
        verify(predictions, never()).onActionRecorded(any(), any(), any(), org.mockito.kotlin.anyOrNull())
    }

    @Test
    fun `prediction alone uses the stored definition and captured screen without logging an event`() = runBlocking {
        historyEnabled.value = false
        val screen = ScreenSnapshot("editor")
        whenever(predictions.captureScreenSnapshot(action)).thenReturn(screen)
        whenever(actionDao.ensureDef(definition.copy(idActionDef = 0))).thenReturn(definition)

        recorder.record(action, 123)
        recorder.clearHistory()

        verify(actionDao).ensureDef(definition.copy(idActionDef = 0))
        verify(actionDao, never()).logEvent(any(), any())
        verify(predictions).onActionRecorded(action, definition.actionHash, definition.idActionDef, screen)
    }

    @Test
    fun `disabled activity features do not store a new action or read the screen`() = runBlocking {
        historyEnabled.value = false
        predictionEnabled.value = false

        recorder.record(action, 123)
        recorder.clearHistory()

        verify(actionDao, never()).logEvent(any(), any())
        verify(actionDao, never()).ensureDef(any())
        verify(predictions, never()).captureScreenSnapshot(any())
        verify(predictions, never()).onActionRecorded(any(), any(), any(), org.mockito.kotlin.anyOrNull())
    }

    @Test
    fun `clearing history clears both data stores before resetting live suggestions`() = runBlocking {
        recorder.clearHistory()

        val ordered = inOrder(predictionDao, actionDao, predictions)
        ordered.verify(predictionDao).deleteAll()
        ordered.verify(actionDao).clearAll()
        ordered.verify(predictions).onHistoryCleared()
    }
}
