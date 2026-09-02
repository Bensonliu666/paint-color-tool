package com.benson.colortool.ui.main

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.benson.colortool.data.local.SettingsRepository
import com.benson.colortool.data.model.ColorRGB
import com.benson.colortool.util.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 左半屏模式：相机 / 相册 / 纯色
 */
enum class LeftMode { CAMERA, ALBUM, COLOR }

data class MainUiState(
    val referenceColor: ColorRGB = ColorRGB(255, 255, 255),
    val currentColor: ColorRGB = ColorRGB(0, 0, 0),
    val isDryMode: Boolean = false,
    val pickerRadiusDp: Int = 30,
    val isAverageMode: Boolean = false,
    val cameraPermissionGranted: Boolean = false,
    val leftMode: LeftMode = LeftMode.CAMERA,
    val leftImageBitmap: Bitmap? = null,
    val manualColor: ColorRGB = ColorRGB.BLACK,
    val referenceColorName: String? = null,
    val dryWetFactor: Float = 1.5f,
    val whiteBalanceGains: Triple<Float, Float, Float> = Triple(1f, 1f, 1f),
    val isWhiteBalanceCalibrated: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        // 加载保存的设置
        viewModelScope.launch {
            settingsRepository.dryMode.collect { isDry ->
                _uiState.value = _uiState.value.copy(isDryMode = isDry)
            }
        }
        viewModelScope.launch {
            settingsRepository.pickerRadius.collect { radius ->
                _uiState.value = _uiState.value.copy(pickerRadiusDp = radius)
            }
        }
        viewModelScope.launch {
            settingsRepository.dryWetFactor.collect { factor ->
                // 旧版本保存的 factor 可能 < 1.0（方向错误），自动修正到新范围
                val corrected = if (factor < 1.0f) 1.5f else factor.coerceIn(1.0f, 2.0f)
                _uiState.value = _uiState.value.copy(dryWetFactor = corrected)
            }
        }
        viewModelScope.launch {
            settingsRepository.whiteBalanceGains.collect { gains ->
                _uiState.value = _uiState.value.copy(whiteBalanceGains = gains)
            }
        }
        viewModelScope.launch {
            settingsRepository.isWhiteBalanceCalibrated.collect { calibrated ->
                _uiState.value = _uiState.value.copy(isWhiteBalanceCalibrated = calibrated)
            }
        }
    }

    /**
     * 获取应用了白平衡和干湿修正后的对比色
     */
    fun getCorrectedCurrentColor(): ColorRGB {
        val state = _uiState.value
        var color = ColorUtils.applyWhiteBalance(state.currentColor, state.whiteBalanceGains)
        if (!state.isDryMode) {
            // 湿油漆模式：对比色显示干了以后的颜色（变浅，factor > 1）
            color = ColorRGB(
                r = (color.r * state.dryWetFactor).toInt().coerceIn(0, 255),
                g = (color.g * state.dryWetFactor).toInt().coerceIn(0, 255),
                b = (color.b * state.dryWetFactor).toInt().coerceIn(0, 255)
            )
        }
        return color
    }

    /**
     * 获取应用了白平衡后的参照色
     */
    fun getCorrectedReferenceColor(): ColorRGB {
        val state = _uiState.value
        return ColorUtils.applyWhiteBalance(state.referenceColor, state.whiteBalanceGains)
    }

    fun setDryWetFactor(factor: Float) {
        val coerced = factor.coerceIn(1.0f, 2.0f)
        _uiState.value = _uiState.value.copy(dryWetFactor = coerced)
        viewModelScope.launch {
            settingsRepository.setDryWetFactor(coerced)
        }
    }

    fun setWhiteBalanceGains(gains: Triple<Float, Float, Float>) {
        _uiState.value = _uiState.value.copy(
            whiteBalanceGains = gains,
            isWhiteBalanceCalibrated = true
        )
        viewModelScope.launch {
            settingsRepository.setWhiteBalanceGains(gains)
        }
    }

    fun updateReferenceColor(color: ColorRGB) {
        // 普通取色（相机/相册）不显示色号名称
        _uiState.value = _uiState.value.copy(
            referenceColor = color,
            referenceColorName = null
        )
    }

    fun updateCurrentColor(color: ColorRGB) {
        _uiState.value = _uiState.value.copy(currentColor = color)
    }

    fun setDryMode(isDry: Boolean) {
        _uiState.value = _uiState.value.copy(isDryMode = isDry)
        viewModelScope.launch {
            settingsRepository.setDryMode(isDry)
        }
    }

    fun setPickerRadius(radiusDp: Int) {
        val coerced = radiusDp.coerceIn(15, 80)
        _uiState.value = _uiState.value.copy(pickerRadiusDp = coerced)
        viewModelScope.launch {
            settingsRepository.setPickerRadius(coerced)
        }
    }

    fun setAverageMode(isAverage: Boolean) {
        _uiState.value = _uiState.value.copy(isAverageMode = isAverage)
    }

    fun setCameraPermissionGranted(granted: Boolean) {
        _uiState.value = _uiState.value.copy(cameraPermissionGranted = granted)
    }

    /**
     * 切换到相机模式
     */
    fun switchToCameraMode() {
        _uiState.value = _uiState.value.copy(leftMode = LeftMode.CAMERA)
    }

    /**
     * 切换到相册模式（不弹框，由界面"导入照片"按钮触发选图）
     */
    fun switchToAlbumMode() {
        _uiState.value = _uiState.value.copy(leftMode = LeftMode.ALBUM)
    }

    /**
     * 切换到纯色模式，参照色固定为手动输入的颜色
     */
    fun switchToColorMode() {
        _uiState.value = _uiState.value.copy(
            leftMode = LeftMode.COLOR,
            referenceColor = _uiState.value.manualColor
        )
    }

    /**
     * 设置相册图片并切换到相册模式
     */
    fun setLeftImageBitmap(bitmap: Bitmap) {
        _uiState.value = _uiState.value.copy(
            leftMode = LeftMode.ALBUM,
            leftImageBitmap = bitmap
        )
    }

    /**
     * 更新手动输入的颜色（纯色模式下同时更新参照色）
     */
    fun updateManualColor(color: ColorRGB) {
        val isColorMode = _uiState.value.leftMode == LeftMode.COLOR
        _uiState.value = _uiState.value.copy(
            manualColor = color,
            referenceColor = if (isColorMode) color else _uiState.value.referenceColor,
            referenceColorName = null  // 手动输入的颜色不显示色号
        )
    }

    /**
     * 从色卡选择颜色设为参照色。
     * 切换到纯色模式，并记录色号/颜色名称（用于在参照色下方显示）。
     * @param color 颜色值
     * @param name 色号或颜色名称（如 "90YR 83/053"），可为空
     */
    fun setReferenceFromColorCard(color: ColorRGB, name: String?) {
        _uiState.value = _uiState.value.copy(
            leftMode = LeftMode.COLOR,
            manualColor = color,
            referenceColor = color,
            referenceColorName = name
        )
    }

    /**
     * 清除参照色的色号/名称（普通取色时不显示）
     */
    fun clearReferenceColorName() {
        _uiState.value = _uiState.value.copy(referenceColorName = null)
    }

    /**
     * 从Bitmap的指定位置取平均颜色
     */
    fun pickColorFromBitmap(
        bitmap: Bitmap,
        centerX: Float,
        centerY: Float,
        radiusPx: Int
    ): ColorRGB {
        val x = centerX.toInt().coerceIn(0, bitmap.width - 1)
        val y = centerY.toInt().coerceIn(0, bitmap.height - 1)
        val r = radiusPx.coerceAtLeast(1)

        val xStart = (x - r).coerceAtLeast(0)
        val xEnd = (x + r).coerceAtMost(bitmap.width - 1)
        val yStart = (y - r).coerceAtLeast(0)
        val yEnd = (y + r).coerceAtMost(bitmap.height - 1)

        val width = xEnd - xStart + 1
        val height = yEnd - yStart + 1
        if (width <= 0 || height <= 0) return ColorRGB.BLACK

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, xStart, yStart, width, height)
        return ColorUtils.averageColor(pixels)
    }
}
