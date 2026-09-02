package com.benson.colortool.ui.whitebalance

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.benson.colortool.data.model.ColorRGB
import com.benson.colortool.ui.main.CameraPreview
import com.benson.colortool.ui.main.DraggablePicker
import com.benson.colortool.ui.main.ManualInputDialog
import com.benson.colortool.util.ColorUtils

/**
 * 白平衡校准页面
 * 用户对准白纸，点击校准按钮
 */
@Composable
fun WhiteBalanceScreen(
    onCalibrated: (Triple<Float, Float, Float>) -> Unit,
    onBack: () -> Unit
) {
    var pickerOffset by remember { mutableStateOf(Offset.Zero) }
    var latestFrame by remember { mutableStateOf<Bitmap?>(null) }
    var sampledColor by remember { mutableStateOf<ColorRGB?>(null) }
    var showManualInput by remember { mutableStateOf(false) }
    var manualOverride by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
    ) {
        // 顶部提示
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "请将摄像头对准纯白纸，让白纸尽量布满中心区域",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // 摄像头预览 + 取色点
        var previewWidth by remember { mutableStateOf(0) }
        var previewHeight by remember { mutableStateOf(0) }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .onSizeChanged {
                    previewWidth = it.width
                    previewHeight = it.height
                }
        ) {
            CameraPreview(
                onFrameBitmap = { bitmap ->
                    latestFrame = bitmap
                    if (!manualOverride && pickerOffset != Offset.Zero && previewWidth > 0 && previewHeight > 0) {
                        // 坐标转换：屏幕坐标 -> bitmap坐标
                        val scaleX = bitmap.width.toFloat() / previewWidth
                        val scaleY = bitmap.height.toFloat() / previewHeight
                        val bx = (pickerOffset.x * scaleX).coerceIn(0f, bitmap.width - 1f)
                        val by = (pickerOffset.y * scaleY).coerceIn(0f, bitmap.height - 1f)
                        // 取色半径和圆圈大小一致（40dp），按比例转换
                        val r = (40 * ((scaleX + scaleY) / 2f)).toInt().coerceAtLeast(1)
                        val x = bx.toInt()
                        val y = by.toInt()
                        val xStart = (x - r).coerceAtLeast(0)
                        val xEnd = (x + r).coerceAtMost(bitmap.width - 1)
                        val yStart = (y - r).coerceAtLeast(0)
                        val yEnd = (y + r).coerceAtMost(bitmap.height - 1)
                        val w = xEnd - xStart + 1
                        val h = yEnd - yStart + 1
                        if (w > 0 && h > 0) {
                            val pixels = IntArray(w * h)
                            bitmap.getPixels(pixels, 0, w, xStart, yStart, w, h)
                            sampledColor = ColorUtils.averageColor(pixels)
                        }
                    }
                }
            )
            DraggablePicker(
                radiusDp = 40,
                xRangeMax = if (previewWidth > 0) previewWidth.toFloat() else 0f,
                onPositionChanged = {
                    pickerOffset = it
                    manualOverride = false
                }
            )
            // 中心参考框
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(200.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.1f))
            )
        }

        // 底部操作区
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 显示当前采样颜色
            sampledColor?.let { color ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("采样颜色:", color = MaterialTheme.colorScheme.onSurface)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(color.androidColor))
                    )
                    Text(
                        "RGB: ${color.r}, ${color.g}, ${color.b}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onBack) {
                    Text("返回")
                }
                OutlinedButton(onClick = { showManualInput = true }) {
                    Text("手动输入")
                }
                Button(
                    onClick = {
                        sampledColor?.let { color ->
                            val gains = ColorUtils.calculateWhiteBalanceGains(color)
                            onCalibrated(gains)
                        }
                    },
                    enabled = sampledColor != null
                ) {
                    Text("拍照校准")
                }
            }
        }
    }

    // 手动输入弹窗
    if (showManualInput) {
        ManualInputDialog(
            initialColor = sampledColor ?: ColorRGB.WHITE,
            onConfirm = { color ->
                sampledColor = color
                manualOverride = true
                showManualInput = false
            },
            onDismiss = { showManualInput = false }
        )
    }
}
