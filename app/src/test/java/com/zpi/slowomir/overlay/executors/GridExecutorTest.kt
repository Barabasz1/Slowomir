package com.zpi.slowomir.overlay.executors

import android.content.Context
import android.graphics.RectF
import android.view.WindowManager
import com.zpi.slowomir.overlay.ui.common.OverlayHost
import com.zpi.slowomir.overlay.ui.common.OverlayHostProvider
import com.zpi.slowomir.overlay.ui.grid.GridType
import com.zpi.slowomir.overlay.ui.grid.GridView
import com.zpi.slowomir.utils.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.MockedConstruction
import org.mockito.Mockito.mockConstruction
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class GridExecutorTest {

    private val windowManager = mock<WindowManager>()
    private val context = mock<Context> {
        on { getSystemService(WindowManager::class.java) }.thenReturn(windowManager)
    }
    private val overlayHost = OverlayHost(context, isAccessibility = true)
    private val hostProvider = mock<OverlayHostProvider> {
        on { host }.thenReturn(MutableStateFlow(overlayHost))
    }
    private val savedRows = MutableStateFlow(2)
    private val savedCols = MutableStateFlow(3)
    private val preferences = mock<PreferencesManager> {
        on { gridRows }.thenReturn(savedRows)
        on { gridCols }.thenReturn(savedCols)
        on { gridType }.thenReturn(MutableStateFlow(GridType.SINGLE))
    }
    private lateinit var views: MockedConstruction<GridView>
    private val view: GridView get() = views.constructed().single()
    private lateinit var grid: GridExecutor

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        views = mockConstruction(GridView::class.java) { gridView, _ ->
            whenever(gridView.rows).thenReturn(2)
            whenever(gridView.cols).thenReturn(3)
            whenever(gridView.width).thenReturn(360)
            whenever(gridView.height).thenReturn(240)
            whenever(gridView.isAttachedToWindow).thenReturn(true)
            doAnswer {
                val location = it.getArgument<IntArray>(0)
                location[0] = 10
                location[1] = 20
                null
            }.whenever(gridView).getLocationOnScreen(any())
        }
        grid = GridExecutor(
            hostProvider, mock(), mock(), mock(), mock(), mock(), mock(), mock(),
            mock(), mock(), mock(), preferences, mock(),
        )
    }

    @After
    fun tearDown() {
        try {
            grid.disable()
        } finally {
            views.close()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `selection must be in range and switching grid dimensions clears it`() {
        grid.enable()
        grid.selectCell(0)
        grid.selectCell(7)
        assertFalse(grid.canExecuteActionOnCell())

        grid.selectCell(6)
        assertTrue(grid.canExecuteActionOnCell())
        verify(view).update(2, 3, 6, null, emptyList(), GridType.SINGLE)
        savedCols.value = 4
        assertFalse(grid.isCellSelected())
        verify(view).update(2, 4, null, null, emptyList(), GridType.SINGLE)
    }

    @Test
    fun `nested grids compute bounds from the overlay origin and return to the parent on undo`() {
        grid.enable()
        assertBounds(5, 130f, 140f, 250f, 260f)
        grid.selectCell(5)
        assertTrue(grid.divide(2))
        assertFalse(grid.isCellSelected())
        grid.selectCell(4)
        assertTrue(grid.divide(3))
        assertBounds(7, 190f, 240f, 210f, 260f)
        assertBounds(10, 0f, 0f, 0f, 0f)

        assertTrue(grid.undivide())
        assertBounds(4, 190f, 200f, 250f, 260f)
        assertFalse(grid.canExecuteActionOnCell())
    }

    @Test
    fun `row and column reductions clamp dimensions independently and reset selection`() {
        grid.enable()
        grid.selectCell(2)
        grid.addRows(-10)
        verify(view).update(1, 3, null, null, emptyList(), GridType.SINGLE)
        grid.addCols(-10)
        verify(view).update(1, 1, null, null, emptyList(), GridType.SINGLE)
        assertFalse(grid.isCellSelected())

        grid.disable()
        verify(windowManager).removeView(view)
        assertFalse(grid.isEnabled())
        assertFalse(grid.canExecuteActionOnCell())
    }

    private fun assertBounds(cell: Int, left: Float, top: Float, right: Float, bottom: Float) {
        // The local Android stub does not store RectF constructor arguments.
        val calls = mutableListOf<List<*>>()
        mockConstruction(RectF::class.java) { _, call -> calls.add(call.arguments()) }.use {
            grid.getCellBounds(cell)
        }
        assertEquals(listOf(listOf(left, top, right, bottom)), calls)
    }
}
