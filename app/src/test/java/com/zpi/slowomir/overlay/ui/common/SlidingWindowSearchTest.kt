package com.zpi.slowomir.overlay.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SlidingWindowSearchTest {

    @Test
    fun `bar avoids the focused editor at the top and anchors above the keyboard`() {
        val screen = ScreenGeometry(300, 500, topInset = 20, bottomInset = 30, keyboardTop = 310)
        val editor = Obstacle(ScreenRect(0, 20, 300, 110), ObstacleKind.FOCUSED_FIELD)
        val keyboard = Obstacle(ScreenRect(0, 310, 300, 500), ObstacleKind.KEYBOARD)

        assertEquals(
            OverlayPlacement(OverlayPosition(0, 260), OverlaySide.BOTTOM, offset = 190),
            SlidingWindowSearch.place(OverlayShape.Bar(50), screen, listOf(editor, keyboard), step = 37),
        )
    }

    @Test
    fun `card can use the right edge even when the search step does not land on it`() {
        val screen = ScreenGeometry(305, 70, topInset = 10, bottomInset = 10)
        val occupied = Obstacle(ScreenRect(0, 10, 205, 60), ObstacleKind.FOCUSED_FIELD)

        assertEquals(
            OverlayPosition(205, 10),
            SlidingWindowSearch.search(OverlayShape.Card(100, 50), screen, listOf(occupied), step = 60),
        )
    }

    @Test
    fun `keeps a clear existing position but moves away when the focused editor is covered`() {
        val screen = ScreenGeometry(300, 400, topInset = 20, bottomInset = 20)
        val bar = OverlayShape.Bar(40)
        val current = OverlayPosition(0, 120)

        assertEquals(current, SlidingWindowSearch.search(bar, screen, emptyList(), 20, current))
        val editor = Obstacle(ScreenRect(0, 120, 300, 160), ObstacleKind.FOCUSED_FIELD)
        assertEquals(
            OverlayPosition(0, 20),
            SlidingWindowSearch.search(bar, screen, listOf(editor), 20, current),
        )
    }

    @Test
    fun `clamps the old placement when the keyboard shrinks usable screen space`() {
        val screen = ScreenGeometry(300, 500, topInset = 20, bottomInset = 30, keyboardTop = 250)
        assertEquals(
            OverlayPosition(200, 200),
            SlidingWindowSearch.search(
                OverlayShape.Card(100, 50), screen, emptyList(), 17, OverlayPosition(245, 400),
            ),
        )
    }

    @Test
    fun `returns no placement when the card is too wide or the bar is too tall`() {
        val screen = ScreenGeometry(200, 400, topInset = 40, bottomInset = 10, keyboardTop = 140)
        assertNull(SlidingWindowSearch.place(OverlayShape.Card(201, 50), screen, emptyList(), 10))
        assertNull(SlidingWindowSearch.place(OverlayShape.Bar(101), screen, emptyList(), 10))
    }

    @Test
    fun `tiny controls are discounted while focused fields keep full weight and gain a gap`() {
        val field = ScreenRect(100, 100, 105, 105)
        val keyboard = ScreenRect(0, 200, 300, 400)
        val smallControl = ScreenRect(12, 50, 17, 55)
        val mediumControl = ScreenRect(20, 50, 35, 65)
        val snapshot = UiSnapshot(
            nodes = listOf(
                UiNode(field, editable = true, focused = true),
                UiNode(smallControl, clickable = true),
                UiNode(mediumControl, clickable = true),
            ),
            focusedField = field,
            keyboard = keyboard,
        )

        val obstacles = snapshot.toObstacles().toAvoidByOverlay(tinyPx = 10, fullPx = 20, fieldGapPx = 8)
        assertEquals(listOf(ObstacleKind.FOCUSED_FIELD, ObstacleKind.INTERACTIVE, ObstacleKind.KEYBOARD), obstacles.map { it.kind })
        assertEquals(ScreenRect(92, 92, 113, 113), obstacles[0].bounds)
        assertEquals(1f, obstacles[0].importance, 0f)
        assertEquals(mediumControl, obstacles[1].bounds)
        assertEquals(0.6f, obstacles[1].importance, 0.0001f)
        assertEquals(keyboard, obstacles[2].bounds)
    }
}
