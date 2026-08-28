package com.benson.colortool

import com.benson.colortool.data.model.ColorRGB
import com.benson.colortool.util.PaintCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintCalculatorTest {

    @Test
    fun `same colors - no adjustment needed`() {
        val c = ColorRGB(100, 150, 200)
        val suggestion = PaintCalculator.calculate(c, c)
        assertEquals(0, suggestion.black)
        assertEquals(0, suggestion.white)
        assertEquals(0, suggestion.red)
        assertEquals(0, suggestion.green)
        assertEquals(0, suggestion.blue)
        assertEquals(100, suggestion.matchPercent)
    }

    @Test
    fun `reference brighter - need white`() {
        val reference = ColorRGB(200, 200, 200)
        val current = ColorRGB(100, 100, 100)
        val suggestion = PaintCalculator.calculate(reference, current)
        assertTrue("Should need white, got ${suggestion.white}", suggestion.white > 0)
        assertEquals(0, suggestion.black)
    }

    @Test
    fun `reference darker - need black`() {
        val reference = ColorRGB(50, 50, 50)
        val current = ColorRGB(150, 150, 150)
        val suggestion = PaintCalculator.calculate(reference, current)
        assertTrue("Should need black, got ${suggestion.black}", suggestion.black > 0)
        assertEquals(0, suggestion.white)
    }

    @Test
    fun `reference more red - need red`() {
        val reference = ColorRGB(200, 100, 100)
        val current = ColorRGB(100, 100, 100)
        val suggestion = PaintCalculator.calculate(reference, current)
        assertTrue("Should need red, got ${suggestion.red}", suggestion.red > 0)
    }

    @Test
    fun `reference more green - need green`() {
        val reference = ColorRGB(100, 200, 100)
        val current = ColorRGB(100, 100, 100)
        val suggestion = PaintCalculator.calculate(reference, current)
        assertTrue("Should need green, got ${suggestion.green}", suggestion.green > 0)
    }

    @Test
    fun `reference more blue - need blue`() {
        val reference = ColorRGB(100, 100, 200)
        val current = ColorRGB(100, 100, 100)
        val suggestion = PaintCalculator.calculate(reference, current)
        assertTrue("Should need blue, got ${suggestion.blue}", suggestion.blue > 0)
    }

    @Test
    fun `black vs white - low match percent`() {
        val suggestion = PaintCalculator.calculate(ColorRGB.BLACK, ColorRGB.WHITE)
        assertTrue("Match percent should be low, got ${suggestion.matchPercent}",
            suggestion.matchPercent < 10)
    }

    @Test
    fun `all suggestions are non-negative`() {
        // 调色建议应该都是非负数（加多少，不减）
        val reference = ColorRGB(200, 50, 100)
        val current = ColorRGB(100, 150, 80)
        val suggestion = PaintCalculator.calculate(reference, current)
        assertTrue("black >= 0", suggestion.black >= 0)
        assertTrue("white >= 0", suggestion.white >= 0)
        assertTrue("red >= 0", suggestion.red >= 0)
        assertTrue("green >= 0", suggestion.green >= 0)
        assertTrue("blue >= 0", suggestion.blue >= 0)
    }
}
