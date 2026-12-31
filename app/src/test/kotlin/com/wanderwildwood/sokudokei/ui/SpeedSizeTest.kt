package com.wanderwildwood.sokudokei.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedSizeTest {
    @Test
    fun `never larger than the most`() {
        assertEquals(190f, speedSize(width = 280f, height = 400f, widthAt100 = 112f), 0.01f)
    }

    @Test
    fun `three figures give way to the width`() {
        assertEquals(166.67f, speedSize(width = 280f, height = 400f, widthAt100 = 168f), 0.01f)
    }

    @Test
    fun `a low space gives way to the height`() {
        assertEquals(100f, speedSize(width = 280f, height = 120f, widthAt100 = 112f), 0.01f)
    }

    @Test
    fun `never smaller than the least`() {
        assertEquals(48f, speedSize(width = 280f, height = 10f, widthAt100 = 112f), 0.01f)
    }
}
