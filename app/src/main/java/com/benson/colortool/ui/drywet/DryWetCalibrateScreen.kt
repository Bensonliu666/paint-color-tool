package com.benson.colortool.ui.drywet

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
import androidx.compose.material3.Slider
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
import androidx.compose.ui.unit.sp
import com.benson.colortool.data.model.ColorRGB
import com.benson.colortool.ui.main.CameraPreview
import com.benson.colortool.ui.main.DraggablePicker
import com.benson.colortool.ui.main.ManualInputDialog
import com.benson.colortool.util.ColorUtils

/**
 * 干湿油漆校准页面
 * 步骤1：对准湿油漆样本
 * 步骤2：对准干油漆样本
 * 计算干湿修正系数
 * 也可以直接用滑块调节比例
 */
@Composable
fun DryWetCalibrateScreen(
    onCalibrated: (Float) -> Unit,
    onBack: () -> Unit,
    currentFactor: Float = 1.5f
) {
    var step by remember { mutableStateOf(1) }
    var pickerOffset by remember { mutableStateOf(Offset.Zero) }
    var wetColor by remember { mutableStateOf<ColorRGB?>(null) }
    var dryColor by remember { mutableStateOf<ColorRGB?>(null) }
    var currentSampledColor by remember { mutableStateOf<ColorRGB?>(null) }
    var previewWidth by remember { mutableStateOf(0) }
    var previewHeight by remember { mutableStateOf(0) }
    var showManualInput by remember { mutableStateOf(false) }
    var manualOverride by remember { mutableStateOf(false) }
    // 滑块调节模式（用整数百分比，100=不变，200=更浅，避免浮点精度问题）
    var showSliderAdjust by remember { mutableStateOf(false) }
    var sliderPercent by remember { mutableStateOf((currentFactor * 100).toInt()) }

    fun sampleColor(bitmap: Bitmap, offset: Offset): ColorRGB? {
        if (offset == Offset.Zero || previewWidth <= 0 || previewHeight <= 0) return null
        // 坐标转换：屏幕坐标 -> bitmap坐标
        val scaleX = bitmap.width.toFloat() / previewWidth
        val scaleY = bitmap.height.toFloat() / previewHeight
        val bx = (offset.x * scaleX).coerceIn(0f, bitmap.width - 1f)
        val by = (offset.y * scaleY).coerceIn(0f, bitmap.height - 1f)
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
        if (w <= 0 || h <= 0) return null
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, xStart, yStart, w, h)
        return ColorUtils.averageColor(pixels)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .systemBarsPadding()
    ) {
        // 顶部步骤提示
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (showSliderAdjust) "直接调节干湿比例" else "步骤 $step / 2",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (showSliderAdjust) "拖动滑块调节干油漆显色比例，点确定应用"
                           else if (step == 1) "将取色点对准湿油漆样本，点下一步"
                           else "将取色点对准同一种油漆的干样本，点完成",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 摄像头预览（滑块模式下隐藏）
        if (!showSliderAdjust) {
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
                        if (!manualOverride) {
                            currentSampledColor = sampleColor(bitmap, pickerOffset)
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
            }
        } else {
            // 滑块模式下用空白填充
            Spacer(modifier = Modifier.weight(1f))
        }

        // 底部操作区
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showSliderAdjust) {
                // ===== 滑块调节模式 =====
                Text(
                    text = "干油漆显色比例",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$sliderPercent%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = sliderPercent.toFloat(),
                    onValueChange = { sliderPercent = it.toInt() },
                    valueRange = 100f..200f,
                    steps = 100
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "100%（不变）  ———  200%（更浅）",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(onClick = { showSliderAdjust = false }) {
                        Text("取消")
                    }
                    Button(onClick = {
                        onCalibrated((sliderPercent / 100f).coerceIn(1.0f, 2.0f))
                    }) {
                        Text("确定")
                    }
                }
            } else {
                // ===== 正常拍照校准模式 =====
                // 当前采样颜色（摄像头实时或手动输入）
                currentSampledColor?.let { color ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (step == 1) "湿样本采样:" else "干样本采样:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(color.androidColor))
                        )
                        Text(
                            text = "RGB: ${color.r}, ${color.g}, ${color.b}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // 显示已采样的颜色
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    wetColor?.let {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("湿油漆", style = MaterialTheme.typography.labelSmall)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(it.androidColor))
                            )
                        }
                    }
                    dryColor?.let {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("干油漆", style = MaterialTheme.typography.labelSmall)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(it.androidColor))
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onBack) {
                        Text("返回", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { showManualInput = true }) {
                        Text("手动输入", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = {
                        sliderPercent = (currentFactor * 100).toInt()
                        showSliderAdjust = true
                    }) {
                        Text("比例调整", fontSize = 12.sp)
                    }
                    if (step == 1) {
                        Button(
                            onClick = {
                                currentSampledColor?.let {
                                    wetColor = it
                                    step = 2
                                }
                            },
                            enabled = currentSampledColor != null
                        ) {
                            Text("下一步", fontSize = 12.sp)
                        }
                    } else {
                        Button(
                            onClick = {
                                currentSampledColor?.let { dry ->
                                    dryColor = dry
                                    wetColor?.let { wet ->
                                        // 计算干湿修正系数（干/湿的亮度比）
                                        val wetLum = wet.r * 0.299 + wet.g * 0.587 + wet.b * 0.114
                                        val dryLum = dry.r * 0.299 + dry.g * 0.587 + dry.b * 0.114
                                        val factor = if (wetLum > 0) (dryLum / wetLum).toFloat() else 1.5f
                                        onCalibrated(factor.coerceIn(1.0f, 2.0f))
                                    }
                                }
                            },
                            enabled = currentSampledColor != null
                        ) {
                            Text("完成", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // 手动输入弹窗
    if (showManualInput) {
        ManualInputDialog(
            initialColor = currentSampledColor ?: ColorRGB.WHITE,
            onConfirm = { color ->
                currentSampledColor = color
                manualOverride = true
                showManualInput = false
            },
            onDismiss = { showManualInput = false }
        )
    }
}
