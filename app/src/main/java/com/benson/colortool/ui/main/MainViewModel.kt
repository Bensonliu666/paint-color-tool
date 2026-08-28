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

data class MainUiState(
    val referenceColor: ColorRGB = ColorRGB(255, 255, 255),
    val currentColor: ColorRGB = ColorRGB(0, 0, 0),
    val isDryMode: Boolean = false,
    val pickerRadiusDp: Int = 30,
    val isAverageMode: Boolean = true,
    val cameraPermissionGranted: Boolean = false,
    val isLeftImageMode: Boolean = false,
    val leftImageBitmap: Bitmap? = null,
    val dryWetFactor: Float = 0.85f,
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
                _uiState.value = _uiState.value.copy(dryWetFactor = factor)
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
        if (state.isDryMode) {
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
        val coerced = factor.coerceIn(0.5f, 1.0f)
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
        _uiState.value = _uiState.value.copy(referenceColor = color)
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

    fun setLeftImageMode(enabled: Boolean, bitmap: Bitmap? = null) {
        _uiState.value = _uiState.value.copy(
            isLeftImageMode = enabled,
            leftImageBitmap = bitmap
        )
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
