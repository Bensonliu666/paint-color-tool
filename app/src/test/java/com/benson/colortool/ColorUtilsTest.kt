package com.benson.colortool

import com.benson.colortool.data.model.ColorRGB
import com.benson.colortool.util.ColorUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorUtilsTest {

    @Test
    fun `rgbToCmyk - pure white`() {
        val cmyk = ColorUtils.rgbToCmyk(ColorRGB.WHITE)
        assertEquals(0.0, cmyk.c, 0.01)
        assertEquals(0.0, cmyk.m, 0.01)
        assertEquals(0.0, cmyk.y, 0.01)
        assertEquals(0.0, cmyk.k, 0.01)
    }

    @Test
    fun `rgbToCmyk - pure black`() {
        val cmyk = ColorUtils.rgbToCmyk(ColorRGB.BLACK)
        assertEquals(0.0, cmyk.c, 0.01)
        assertEquals(0.0, cmyk.m, 0.01)
        assertEquals(0.0, cmyk.y, 0.01)
        assertEquals(1.0, cmyk.k, 0.01)
    }

    @Test
    fun `rgbToCmyk - pure red`() {
        val cmyk = ColorUtils.rgbToCmyk(ColorRGB.RED)
        assertEquals(0.0, cmyk.c, 0.01)
        assertEquals(1.0, cmyk.m, 0.01)
        assertEquals(1.0, cmyk.y, 0.01)
        assertEquals(0.0, cmyk.k, 0.01)
    }

    @Test
    fun `rgbToLab - pure white`() {
        val lab = ColorUtils.rgbToLab(ColorRGB.WHITE)
        assertEquals(100.0, lab.l, 1.0)
        assertEquals(0.0, lab.a, 1.0)
        assertEquals(0.0, lab.b, 1.0)
    }

    @Test
    fun `rgbToLab - pure black`() {
        val lab = ColorUtils.rgbToLab(ColorRGB.BLACK)
        assertEquals(0.0, lab.l, 1.0)
        assertEquals(0.0, lab.a, 1.0)
        assertEquals(0.0, lab.b, 1.0)
    }

    @Test
    fun `rgbToLab - pure red`() {
        val lab = ColorUtils.rgbToLab(ColorRGB.RED)
        // 红色的 L 大约 53, a 大约 80, b 大约 67
        assertEquals(53.0, lab.l, 3.0)
        assertTrue(lab.a > 70)
        assertTrue(lab.b > 60)
    }

    @Test
    fun `colorDistance - same color is zero`() {
        val c = ColorRGB(100, 150, 200)
        assertEquals(0.0, ColorUtils.colorDistance(c, c), 0.001)
    }

    @Test
    fun `colorDistance - black to white`() {
        val dist = ColorUtils.colorDistance(ColorRGB.BLACK, ColorRGB.WHITE)
        assertEquals(441.67, dist, 1.0)
    }

    @Test
    fun `matchPercent - same color is 100`() {
        val c = ColorRGB(100, 150, 200)
        assertEquals(100, ColorUtils.matchPercent(c, c))
    }

    @Test
    fun `matchPercent - black vs white is 0`() {
        assertEquals(0, ColorUtils.matchPercent(ColorRGB.BLACK, ColorRGB.WHITE))
    }

    @Test
    fun `matchPercent - similar colors high match`() {
        val c1 = ColorRGB(100, 100, 100)
        val c2 = ColorRGB(105, 100, 100)
        val percent = ColorUtils.matchPercent(c1, c2)
        assertTrue("Match percent should be high for similar colors, got $percent", percent > 95)
    }

    @Test
    fun `averageColor - single pixel`() {
        val pixels = intArrayOf(ColorUtils.rgbToInt(100, 150, 200))
        val avg = ColorUtils.averageColor(pixels)
        assertEquals(100, avg.r)
        assertEquals(150, avg.g)
        assertEquals(200, avg.b)
    }

    @Test
    fun `averageColor - multiple pixels`() {
        val pixels = intArrayOf(
            ColorUtils.rgbToInt(0, 0, 0),
            ColorUtils.rgbToInt(255, 255, 255)
        )
        val avg = ColorUtils.averageColor(pixels)
        assertEquals(127, avg.r)
        assertEquals(127, avg.g)
        assertEquals(127, avg.b)
    }

    @Test
    fun `averageColor - empty array returns black`() {
        val avg = ColorUtils.averageColor(intArrayOf())
        assertEquals(ColorRGB.BLACK, avg)
    }

    @Test
    fun `applyWhiteBalance - identity gains`() {
        val rgb = ColorRGB(100, 150, 200)
        val result = ColorUtils.applyWhiteBalance(rgb, Triple(1f, 1f, 1f))
        assertEquals(rgb, result)
    }

    @Test
    fun `calculateWhiteBalanceGains - perfect white`() {
        val gains = ColorUtils.calculateWhiteBalanceGains(ColorRGB.WHITE)
        assertEquals(1f, gains.first, 0.01f)
        assertEquals(1f, gains.second, 0.01f)
        assertEquals(1f, gains.third, 0.01f)
    }

    @Test
    fun `calculateWhiteBalanceGains - warm white boosts blue`() {
        // 暖白色（R高B低），蓝色增益应该大于1
        val warmWhite = ColorRGB(200, 180, 150)
        val gains = ColorUtils.calculateWhiteBalanceGains(warmWhite)
        assertTrue("Blue gain should be > 1 for warm white, got ${gains.third}", gains.third > 1f)
        assertTrue("Blue gain should be largest, got $gains",
            gains.third >= gains.first && gains.third >= gains.second)
    }
}
