package com.zpi.slowomir.utils

import android.content.Context
import android.content.SharedPreferences
import com.zpi.slowomir.overlay.ui.grid.GridType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class PreferencesManagerTest {

    private val values = mutableMapOf<String, Any>()
    private val editor = mock<SharedPreferences.Editor>()
    private val prefs = mock<SharedPreferences>()
    private val context = mock<Context>()

    init {
        whenever(context.getSharedPreferences("slowomir_settings", Context.MODE_PRIVATE)).thenReturn(prefs)
        whenever(prefs.edit()).thenReturn(editor)
        whenever(prefs.getBoolean(any(), any())).thenAnswer {
            values[it.getArgument(0)] ?: it.getArgument<Boolean>(1)
        }
        whenever(prefs.getInt(any(), any())).thenAnswer {
            values[it.getArgument(0)] ?: it.getArgument<Int>(1)
        }
        whenever(prefs.getString(any(), anyOrNull())).thenAnswer {
            values[it.getArgument(0)] ?: it.getArgument<String?>(1)
        }
        val pending = mutableMapOf<String, Any>()
        whenever(editor.putBoolean(any(), any())).thenAnswer {
            pending[it.getArgument(0)] = it.getArgument<Boolean>(1)
            editor
        }
        whenever(editor.putInt(any(), any())).thenAnswer {
            pending[it.getArgument(0)] = it.getArgument<Int>(1)
            editor
        }
        whenever(editor.putString(any(), any())).thenAnswer {
            pending[it.getArgument(0)] = it.getArgument<String>(1)
            editor
        }
        org.mockito.kotlin.doAnswer {
            values.putAll(pending)
            pending.clear()
            null
        }.`when`(editor).apply()
    }

    @Test
    fun `grid clamps older saved values and round trips valid changes`() {
        values["grid_rows"] = 0
        values["grid_cols"] = 99
        values["grid_type"] = "unknown-version"
        val manager = PreferencesManager(context)
        assertEquals(1, manager.gridRows.value)
        assertEquals(20, manager.gridCols.value)
        assertEquals(GridType.DASHED, manager.gridType.value)

        manager.setGridRows(Int.MAX_VALUE)
        manager.setGridCols(-5)
        manager.setGridType(GridType.CONTRAST)
        assertEquals(20, manager.gridRows.value)
        assertEquals(1, manager.gridCols.value)
        val reopened = PreferencesManager(context)
        assertEquals(20, reopened.gridRows.value)
        assertEquals(1, reopened.gridCols.value)
        assertEquals(GridType.CONTRAST, reopened.gridType.value)
    }

    @Test
    fun `onboarding enables initial tutorial until completed and settings survive recreation`() {
        val manager = PreferencesManager(context)
        assertFalse(manager.isOnboardingCompleted.value)
        assertFalse(manager.shouldShowInitialTutorial.value)
        assertTrue(manager.isOverlayEnabled.value)

        manager.setOnboardingCompleted(true)
        manager.setOverlayEnabled(false)
        manager.setInvertedControls(true)
        assertTrue(manager.shouldShowInitialTutorial.value)
        assertTrue(PreferencesManager(context).shouldShowInitialTutorial.value)

        manager.setShouldShowInitialTutorial(false)
        val reopened = PreferencesManager(context)
        assertTrue(reopened.isOnboardingCompleted.value)
        assertFalse(reopened.shouldShowInitialTutorial.value)
        assertFalse(reopened.isOverlayEnabled.value)
        assertTrue(reopened.invertedControls.value)
    }

    @Test
    fun `macro history and action prediction remain independent across recreation`() {
        val manager = PreferencesManager(context)
        assertTrue(manager.isMacroHistoryEnabled.value)
        assertTrue(manager.isActionPredictionEnabled.value)

        manager.setMacroHistoryEnabled(false)
        val reopened = PreferencesManager(context)
        assertFalse(reopened.isMacroHistoryEnabled.value)
        assertTrue(reopened.isActionPredictionEnabled.value)

        reopened.setActionPredictionEnabled(false)
        reopened.setMacroHistoryEnabled(true)
        val configured = PreferencesManager(context)
        assertTrue(configured.isMacroHistoryEnabled.value)
        assertFalse(configured.isActionPredictionEnabled.value)
    }
}
