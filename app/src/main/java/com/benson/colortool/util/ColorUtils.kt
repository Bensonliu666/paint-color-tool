package com.benson.colortool.util

import com.benson.colortool.data.model.ColorCMYK
import com.benson.colortool.data.model.ColorLAB
import com.benson.colortool.data.model.ColorRGB
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 颜色转换工具类
 * 支持 RGB ↔ CMYK, RGB ↔ LAB (D65 白点)
 */
object ColorUtils {

    /**
     * RGB 转 CMYK
     */
    fun rgbToCmyk(rgb: ColorRGB): ColorCMYK {
        val r = rgb.r / 255.0
        val g = rgb.g / 255.0
        val b = rgb.b / 255.0

        val k = 1.0 - maxOf(r, g, b)
        if (k == 1.0) {
            return ColorCMYK(0.0, 0.0, 0.0, 1.0)
        }
        val c = (1.0 - r - k) / (1.0 - k)
        val m = (1.0 - g - k) / (1.0 - k)
        val y = (1.0 - b - k) / (1.0 - k)

        return ColorCMYK(
            c = c.coerceIn(0.0, 1.0),
            m = m.coerceIn(0.0, 1.0),
            y = y.coerceIn(0.0, 1.0),
            k = k.coerceIn(0.0, 1.0)
        )
    }

    /**
     * RGB 转 LAB (D65 白点, 2度视角)
     * 先转 XYZ，再转 LAB
     */
    fun rgbToLab(rgb: ColorRGB): ColorLAB {
        // RGB -> XYZ (sRGB, D65)
        val r = srgbToLinear(rgb.r / 255.0)
        val g = srgbToLinear(rgb.g / 255.0)
        val b = srgbToLinear(rgb.b / 255.0)

        // sRGB -> XYZ 转换矩阵 (D65)
        val x = (r * 0.4124564 + g * 0.3575761 + b * 0.1804375) * 100.0
        val y = (r * 0.2126729 + g * 0.7151522 + b * 0.0721750) * 100.0
        val z = (r * 0.0193339 + g * 0.1191920 + b * 0.9503041) * 100.0

        // D65 参考白点
        val xn = 95.047
        val yn = 100.000
        val zn = 108.883

        val fx = labF(x / xn)
        val fy = labF(y / yn)
        val fz = labF(z / zn)

        val l = 116.0 * fy - 16.0
        val a = 500.0 * (fx - fy)
        val bLab = 200.0 * (fy - fz)

        return ColorLAB(l, a, bLab)
    }

    /**
     * 计算两个 RGB 颜色的欧氏距离
     */
    fun colorDistance(c1: ColorRGB, c2: ColorRGB): Double {
        val dr = (c1.r - c2.r).toDouble()
        val dg = (c1.g - c2.g).toDouble()
        val db = (c1.b - c2.b).toDouble()
        return kotlin.math.sqrt(dr * dr + dg * dg + db * db)
    }

    /**
     * 计算两个颜色的匹配度 (0-100)
     * 基于 RGB 欧氏距离，最大距离约 441.67 (黑白)
     */
    fun matchPercent(c1: ColorRGB, c2: ColorRGB): Int {
        val distance = colorDistance(c1, c2)
        val maxDistance = 441.67 // sqrt(255^2 * 3)
        val percent = (1.0 - distance / maxDistance) * 100.0
        return percent.coerceIn(0.0, 100.0).roundToInt()
    }

    /**
     * 计算像素区域的平均颜色
     * @param pixels IntArray of ARGB colors
     * @return 平均 RGB 颜色
     */
    fun averageColor(pixels: IntArray): ColorRGB {
        if (pixels.isEmpty()) return ColorRGB.BLACK
        var r = 0L
        var g = 0L
        var b = 0L
        for (pixel in pixels) {
            r += (pixel shr 16) and 0xFF
            g += (pixel shr 8) and 0xFF
            b += pixel and 0xFF
        }
        val count = pixels.size
        return ColorRGB(
            r = (r / count).toInt().coerceIn(0, 255),
            g = (g / count).toInt().coerceIn(0, 255),
            b = (b / count).toInt().coerceIn(0, 255)
        )
    }

    /**
     * 将 RGB 打包成 ARGB Int
     */
    fun rgbToInt(r: Int, g: Int, b: Int): Int {
        return (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
    }

    /**
     * 应用白平衡修正
     * @param rgb 原始颜色
     * @param gains RGB 三通道的增益 (rGain, gGain, bGain)
     */
    fun applyWhiteBalance(rgb: ColorRGB, gains: Triple<Float, Float, Float>): ColorRGB {
        return ColorRGB(
            r = (rgb.r * gains.first).toInt().coerceIn(0, 255),
            g = (rgb.g * gains.second).toInt().coerceIn(0, 255),
            b = (rgb.b * gains.third).toInt().coerceIn(0, 255)
        )
    }

    /**
     * 从白纸颜色计算白平衡增益
     * 目标是让白纸变成纯白 (255,255,255)
     */
    fun calculateWhiteBalanceGains(whitePaper: ColorRGB): Triple<Float, Float, Float> {
        val max = maxOf(whitePaper.r, whitePaper.g, whitePaper.b).coerceAtLeast(1)
        return Triple(
            first = max.toFloat() / whitePaper.r.coerceAtLeast(1),
            second = max.toFloat() / whitePaper.g.coerceAtLeast(1),
            third = max.toFloat() / whitePaper.b.coerceAtLeast(1)
        )
    }

    // ---- 内部辅助函数 ----

    private fun srgbToLinear(c: Double): Double {
        return if (c <= 0.04045) {
            c / 12.92
        } else {
            ((c + 0.055) / 1.055).pow(2.4)
        }
    }

    private fun labF(t: Double): Double {
        val delta = 6.0 / 29.0
        return if (t > delta.pow(3)) {
            t.pow(1.0 / 3.0)
        } else {
            t / (3.0 * delta.pow(2)) + 4.0 / 29.0
        }
    }
}
