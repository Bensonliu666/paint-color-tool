package com.benson.colortool.data.model

/**
 * RGB 颜色
 */
data class ColorRGB(
    val r: Int,
    val g: Int,
    val b: Int
) {
    init {
        require(r in 0..255) { "R must be in 0..255, got $r" }
        require(g in 0..255) { "G must be in 0..255, got $g" }
        require(b in 0..255) { "B must be in 0..255, got $b" }
    }

    val androidColor: Int get() = android.graphics.Color.rgb(r, g, b)

    companion object {
        val WHITE = ColorRGB(255, 255, 255)
        val BLACK = ColorRGB(0, 0, 0)
        val RED = ColorRGB(255, 0, 0)
        val GREEN = ColorRGB(0, 255, 0)
        val BLUE = ColorRGB(0, 0, 255)
    }
}

/**
 * CMYK 颜色
 */
data class ColorCMYK(
    val c: Double,  // 0.0 - 1.0
    val m: Double,
    val y: Double,
    val k: Double
) {
    val cPercent: Int get() = (c * 100).toInt()
    val mPercent: Int get() = (m * 100).toInt()
    val yPercent: Int get() = (y * 100).toInt()
    val kPercent: Int get() = (k * 100).toInt()
}

/**
 * LAB 颜色（D65 白点）
 */
data class ColorLAB(
    val l: Double,
    val a: Double,
    val b: Double
)

/**
 * 调色建议
 */
data class PaintSuggestion(
    val black: Int,      // 正数=加，负数=减
    val white: Int,
    val red: Int,
    val green: Int,
    val blue: Int,
    val matchPercent: Int  // 0-100
)

/**
 * 色卡条目
 */
data class ColorCardItem(
    val id: Long = 0,
    val name: String,
    val color: ColorRGB,
    val createdAt: Long = System.currentTimeMillis()
)
