package com.benson.colortool.util

import com.benson.colortool.data.model.ColorRGB
import com.benson.colortool.data.model.PaintSuggestion
import kotlin.math.roundToInt

/**
 * 油漆调色计算器
 * 计算对比色需要加/减多少黑、白、红、绿、蓝才能接近参照色
 *
 * 算法说明：
 * - 基于 RGB 差值计算各原色的增减
 * - 黑色和白色基于亮度差计算
 * - 这是简化版算法，优先保证实时性能
 */
object PaintCalculator {

    // 计算时的缩放系数，让建议数值更直观
    private const val SCALE = 1

    /**
     * 计算调色建议
     * @param reference 参照色（目标色）
     * @param current 当前对比色
     * @return 调色建议
     */
    fun calculate(reference: ColorRGB, current: ColorRGB): PaintSuggestion {
        // RGB 差值（参照 - 当前，正数表示需要加）
        val dR = reference.r - current.r
        val dG = reference.g - current.g
        val dB = reference.b - current.b

        // 亮度差（参照 - 当前）
        val refLuminance = luminance(reference)
        val curLuminance = luminance(current)
        val dLum = refLuminance - curLuminance

        // 黑白计算：
        // 如果参照更亮，需要加白；如果更暗，需要加黑
        val white = if (dLum > 0) (dLum * SCALE).roundToInt() else 0
        val black = if (dLum < 0) (-dLum * SCALE).roundToInt() else 0

        // 红绿蓝计算：
        // 只考虑正差值（需要加的颜色），负差值由黑白或其他颜色平衡
        val red = (dR.coerceAtLeast(0).toDouble() * SCALE).roundToInt()
        val green = (dG.coerceAtLeast(0).toDouble() * SCALE).roundToInt()
        val blue = (dB.coerceAtLeast(0).toDouble() * SCALE).roundToInt()

        // 匹配度
        val matchPercent = ColorUtils.matchPercent(reference, current)

        return PaintSuggestion(
            black = black,
            white = white,
            red = red,
            green = green,
            blue = blue,
            matchPercent = matchPercent
        )
    }

    /**
     * 计算相对亮度 (0-255)
     * 使用 ITU-R BT.601 公式
     */
    private fun luminance(rgb: ColorRGB): Double {
        return rgb.r * 0.299 + rgb.g * 0.587 + rgb.b * 0.114
    }
}
