package com.zpi.slowomir.overlay.log.db

import com.zpi.slowomir.overlay.log.ActionType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.mockito.Mockito.CALLS_REAL_METHODS
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify

class ActionDaoTest {
    private val dao = mock<ActionDao>(defaultAnswer = CALLS_REAL_METHODS)
    private val definition = ActionDefEntity(actionHash = "save-button", actionType = ActionType.UI_CLICK)

    @Test
    fun `first occurrence ties event to newly inserted definition`() = runTest {
        val event = ActionEventEntity(idActionDef = 42, timestamp = 300)
        doReturn(42L).`when`(dao).insertDef(definition)
        doReturn(52L).`when`(dao).insertEvent(event)

        val stored = dao.logEvent(definition, timestamp = 300)

        assertTrue(stored.defInserted)
        assertEquals(definition.copy(idActionDef = 42), stored.def)
        assertEquals(event.copy(idActionEvent = 52), stored.event)
        verify(dao, never()).findDefId(any())
    }

    @Test
    fun `repeated action reuses the known definition and creates a separate event`() = runTest {
        val event = ActionEventEntity(idActionDef = 42, timestamp = 900)
        doReturn(-1L).`when`(dao).insertDef(definition)
        doReturn(42L).`when`(dao).findDefId("save-button")
        doReturn(53L).`when`(dao).insertEvent(event)

        val stored = dao.logEvent(definition, timestamp = 900)

        assertFalse(stored.defInserted)
        assertEquals(definition.copy(idActionDef = 42), stored.def)
        assertEquals(event.copy(idActionEvent = 53), stored.event)
    }

    @Test
    fun `ensuring a definition never creates a history event`() = runTest {
        doReturn(-1L).`when`(dao).insertDef(definition)
        doReturn(42L).`when`(dao).findDefId("save-button")

        assertEquals(definition.copy(idActionDef = 42), dao.ensureDef(definition))
        verify(dao, never()).insertEvent(any())
    }

    @Test
    fun `a missing definition after an insert conflict fails before writing the event`() = runTest {
        doReturn(-1L).`when`(dao).insertDef(definition)
        doReturn(null).`when`(dao).findDefId("save-button")

        try {
            dao.logEvent(definition, timestamp = 900)
            fail("Expected the insert conflict to have an existing definition")
        } catch (failure: IllegalStateException) {
            assertTrue(failure.message.orEmpty().contains("save-button"))
        }
        verify(dao, never()).insertEvent(any())
    }
}
