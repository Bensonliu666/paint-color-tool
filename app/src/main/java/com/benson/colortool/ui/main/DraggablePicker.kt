package com.benson.colortool.ui.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 可拖动的取色圆圈
 * @param radiusDp 圆圈半径
 * @param initialOffset 初始位置（相对于父容器）
 * @param xRangeMin x轴最小位置（相对于父容器，0表示不限制）
 * @param xRangeMax x轴最大位置（相对于父容器，0表示不限制）
 * @param fillColor 圆圈内填充颜色（null表示透明，显示底层画面）
 * @param onPositionChanged 位置变化回调
 */
@Composable
fun DraggablePicker(
    modifier: Modifier = Modifier,
    radiusDp: Int = 30,
    initialOffset: Offset = Offset.Zero,
    xRangeMin: Float = 0f,
    xRangeMax: Float = 0f,
    fillColor: Color? = null,
    onPositionChanged: (Offset) -> Unit = {}
) {
    var offset by remember { mutableStateOf(initialOffset) }
    var containerSize by remember { mutableStateOf(0 to 0) }
    var initialized by remember { mutableStateOf(false) }

    val radius = radiusDp.dp

    // 当范围和容器大小确定后，初始化位置（默认居中）
    LaunchedEffect(xRangeMin, xRangeMax, containerSize) {
        if (!initialized && xRangeMax > 0 && containerSize.first > 0 && containerSize.second > 0) {
            val centerX = (xRangeMin + xRangeMax) / 2f
            val centerY = containerSize.second / 2f
            offset = Offset(centerX, centerY)
            onPositionChanged(offset)
            initialized = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                containerSize = size.width to size.height
            }
    ) {
        Canvas(
            modifier = Modifier
                .size(radius * 2)
                .offset {
                    val xMin = if (xRangeMin > 0) xRangeMin else radius.toPx()
                    val xMax = if (xRangeMax > 0) xRangeMax else (containerSize.first - radius.toPx()).coerceAtLeast(radius.toPx())
                    val x = (offset.x - radius.toPx()).coerceIn(
                        xMin - radius.toPx(),
                        xMax - radius.toPx()
                    )
                    val y = (offset.y - radius.toPx()).coerceIn(
                        0f,
                        (containerSize.second - radius.toPx() * 2).coerceAtLeast(0f)
                    )
                    IntOffset(x.roundToInt(), y.roundToInt())
                }
                .pointerInput(radiusDp, xRangeMin, xRangeMax, initialized) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val xMin = if (xRangeMin > 0) xRangeMin else radius.toPx()
                        val xMax = if (xRangeMax > 0) xRangeMax else (containerSize.first - radius.toPx()).coerceAtLeast(radius.toPx())
                        val newX = (offset.x + dragAmount.x).coerceIn(xMin, xMax)
                        val newY = (offset.y + dragAmount.y).coerceIn(
                            radius.toPx(),
                            (containerSize.second - radius.toPx()).coerceAtLeast(radius.toPx())
                        )
                        offset = Offset(newX, newY)
                        onPositionChanged(offset)
                    }
                }
        ) {
            // 填充色（纯色模式下覆盖底层画面）
            if (fillColor != null) {
                drawCircle(color = fillColor)
            }
            // 外圈
            drawCircle(
                color = Color.White,
                style = Stroke(width = 4f),
                alpha = 0.9f
            )
            // 中心十字
            drawLine(
                color = Color.White,
                start = Offset(size.width / 2 - 8f, size.height / 2),
                end = Offset(size.width / 2 + 8f, size.height / 2),
                strokeWidth = 2f
            )
            drawLine(
                color = Color.White,
                start = Offset(size.width / 2, size.height / 2 - 8f),
                end = Offset(size.width / 2, size.height / 2 + 8f),
                strokeWidth = 2f
            )
        }
    }
}
