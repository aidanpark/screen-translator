package com.galaxy.airviewdictionary.ui.screen.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayPositionTest {

    private val width = 1080
    private val height = 2400
    private val view = 200

    @Test
    fun `position is kept when the screen size does not change`() {
        // 화면 밖으로 조금 나가 있는 도킹 위치도 그대로 둔다
        listOf(-60, 0, 300, 1436, 2200, 2260).forEach { assertEquals(it, repositionOnResize(it, view, height, height)) }
    }

    @Test
    fun `edges stay on the edges after rotation`() {
        assertEquals(0, repositionOnResize(0, view, width, height))
        assertEquals(height - view, repositionOnResize(width - view, view, width, height))
        assertEquals(width - view, repositionOnResize(height - view, view, height, width))
    }

    @Test
    fun `centre moves in proportion and rotating back restores it`() {
        assertEquals(height / 2 - view / 2, repositionOnResize(width / 2 - view / 2, view, width, height))
        val landscape = repositionOnResize(1436, view, height, width)
        assertEquals(1436.0, repositionOnResize(landscape, view, width, height).toDouble(), 3.0)
    }

    @Test
    fun `result is inside the screen`() {
        assertEquals(0, repositionOnResize(-60, view, height, width))
        assertEquals(width - view, repositionOnResize(2380, view, height, width))
    }
}
