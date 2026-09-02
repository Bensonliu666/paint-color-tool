package com.benson.colortool.data.model

/**
 * 在线色卡颜色条目（从 colortell 拉取，仅缓存在本地）
 * @param brand 品牌：DULUX / PANTONE
 * @param series 子系列：CP5调色系统 / 哑光系列 / TPG / TPX / XG
 * @param code 色号，如 "90YR 83/053"
 * @param hex 十六进制颜色值，如 "F2E6DE"
 * @param uid 网站唯一ID
 */
data class OnlineColor(
    val brand: String,
    val series: String,
    val code: String,
    val hex: String,
    val uid: String
) {
    val r: Int get() = hex.substring(0, 2).toInt(16)
    val g: Int get() = hex.substring(2, 4).toInt(16)
    val b: Int get() = hex.substring(4, 6).toInt(16)

    val colorRGB: ColorRGB get() = ColorRGB(r, g, b)

    /** 显示名称：多乐士用色号，PANTONE 用色号 */
    val displayName: String get() = code
}
