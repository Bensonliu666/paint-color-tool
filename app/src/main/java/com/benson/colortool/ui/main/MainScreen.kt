package com.benson.colortool.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.benson.colortool.data.model.ColorRGB
import kotlinx.coroutines.launch
import com.benson.colortool.ui.colorcard.ColorCardScreen
import com.benson.colortool.ui.drywet.DryWetCalibrateScreen
import com.benson.colortool.ui.whitebalance.WhiteBalanceScreen
import com.benson.colortool.util.PaintCalculator

private enum class Screen { MAIN, WHITE_BALANCE, DRY_WET_CALIBRATE, COLOR_CARD }

@Composable
fun MainScreen(
    onRequestCameraPermission: () -> Unit = {}
) {
    val viewModel: MainViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // 修正后的颜色（应用白平衡和干湿修正）
    val correctedReference = viewModel.getCorrectedReferenceColor()
    val correctedCurrent = viewModel.getCorrectedCurrentColor()

    // 计算调色建议
    val suggestion = remember(correctedReference, correctedCurrent) {
        PaintCalculator.calculate(correctedReference, correctedCurrent)
    }

    // 手动输入弹窗状态（纯色模式下由左半屏"输入颜色"按钮触发）
    var showManualInput by remember { mutableStateOf(false) }

    // 保存到色卡弹窗
    var showSaveCardDialog by remember { mutableStateOf(false) }
    var saveCardColor by remember { mutableStateOf<ColorRGB?>(null) }
    var saveCardName by remember { mutableStateOf("") }
    val db = remember { com.benson.colortool.data.local.AppDatabase.getDatabase(context) }
    val scope = rememberCoroutineScope()

    // 当前页面
    var currentScreen by remember { mutableStateOf(Screen.MAIN) }

    // 摄像头权限
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setCameraPermissionGranted(granted)
    }

    // 相册选图
    val imagePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (bitmap != null) {
                    viewModel.setLeftImageBitmap(bitmap)
                }
            } catch (_: Exception) {
                // 忽略错误
            }
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.setCameraPermissionGranted(granted)
        if (!granted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // 取色点位置
    var refPickerOffset by remember { mutableStateOf(Offset.Zero) }
    var curPickerOffset by remember { mutableStateOf(Offset.Zero) }

    // 摄像头帧Bitmap缓存
    var latestFrame by remember { mutableStateOf<Bitmap?>(null) }

    // 根据当前页面渲染
    when (currentScreen) {
        Screen.WHITE_BALANCE -> {
            WhiteBalanceScreen(
                onCalibrated = { gains ->
                    viewModel.setWhiteBalanceGains(gains)
                    currentScreen = Screen.MAIN
                },
                onBack = { currentScreen = Screen.MAIN }
            )
            return
        }
        Screen.DRY_WET_CALIBRATE -> {
            DryWetCalibrateScreen(
                onCalibrated = { factor ->
                    viewModel.setDryWetFactor(factor)
                    currentScreen = Screen.MAIN
                },
                onBack = { currentScreen = Screen.MAIN },
                currentFactor = uiState.dryWetFactor
            )
            return
        }
        Screen.COLOR_CARD -> {
            ColorCardScreen(
                onColorSelected = { color, name ->
                    // 点击色卡色号 → 记录色号/名称并切换到纯色模式（参照色显示在纯色取色圆圈）
                    viewModel.setReferenceFromColorCard(color, name)
                    currentScreen = Screen.MAIN
                },
                onBack = { currentScreen = Screen.MAIN }
            )
            return
        }
        Screen.MAIN -> { /* 继续渲染主页面 */ }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        // 顶部功能栏（zIndex确保在摄像头画面上面）
        TopBar(
            modifier = Modifier.zIndex(1f),
            onPickerSizeIncrease = { viewModel.setPickerRadius(uiState.pickerRadiusDp + 5) },
            onPickerSizeDecrease = { viewModel.setPickerRadius(uiState.pickerRadiusDp - 5) },
            pickerRadius = uiState.pickerRadiusDp,
            leftMode = uiState.leftMode,
            onPickImage = { imagePickerLauncher.launch("image/*") },
            onSwitchToCamera = { viewModel.switchToCameraMode() },
            onSwitchToAlbum = { viewModel.switchToAlbumMode() },
            onSwitchToColor = { viewModel.switchToColorMode() },
            onWhiteBalance = { currentScreen = Screen.WHITE_BALANCE },
            onDryWetCalibrate = { currentScreen = Screen.DRY_WET_CALIBRATE },
            onColorCard = { currentScreen = Screen.COLOR_CARD }
        )

        // 取色画面区（左右分屏，共用一个摄像头）
        var captureAreaWidth by remember { mutableStateOf(0) }
        var captureAreaHeight by remember { mutableStateOf(0) }
        val halfWidth = captureAreaWidth / 2f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
                .onSizeChanged {
                    captureAreaWidth = it.width
                    captureAreaHeight = it.height
                }
        ) {
            // 全屏摄像头预览（只有一个）
            if (uiState.cameraPermissionGranted) {
                CameraPreview(
                    modifier = Modifier.fillMaxSize(),
                    onFrameBitmap = { bitmap ->
                        latestFrame = bitmap
                        val sampleRadius = if (uiState.isAverageMode) uiState.pickerRadiusDp else 1
                        // 坐标转换比例：屏幕坐标 -> bitmap坐标
                        val scaleX = if (captureAreaWidth > 0) bitmap.width.toFloat() / captureAreaWidth else 1f
                        val scaleY = if (captureAreaHeight > 0) bitmap.height.toFloat() / captureAreaHeight else 1f
                        val bitmapSampleRadius = (sampleRadius * ((scaleX + scaleY) / 2f)).toInt().coerceAtLeast(1)
                        // 参照取色点：只有在相机模式下才从摄像头取色
                        if (uiState.leftMode == LeftMode.CAMERA && refPickerOffset != Offset.Zero) {
                            val bx = (refPickerOffset.x * scaleX).coerceIn(0f, bitmap.width - 1f)
                            val by = (refPickerOffset.y * scaleY).coerceIn(0f, bitmap.height - 1f)
                            val color = viewModel.pickColorFromBitmap(
                                bitmap = bitmap,
                                centerX = bx,
                                centerY = by,
                                radiusPx = bitmapSampleRadius
                            )
                            viewModel.updateReferenceColor(color)
                        }
                        // 对比取色点
                        if (curPickerOffset != Offset.Zero) {
                            val bx = (curPickerOffset.x * scaleX).coerceIn(0f, bitmap.width - 1f)
                            val by = (curPickerOffset.y * scaleY).coerceIn(0f, bitmap.height - 1f)
                            val color = viewModel.pickColorFromBitmap(
                                bitmap = bitmap,
                                centerX = bx,
                                centerY = by,
                                radiusPx = bitmapSampleRadius
                            )
                            viewModel.updateCurrentColor(color)
                        }
                    }
                )
            }

            // 左半屏图片覆盖（相册模式）
            val leftBitmap = uiState.leftImageBitmap
            if (uiState.leftMode == LeftMode.ALBUM && leftBitmap != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(with(LocalDensity.current) { halfWidth.toDp() })
                        .fillMaxHeight()
                ) {
                    Image(
                        bitmap = leftBitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
                // 从图片取色（计算Fit缩放后的图片实际位置和缩放比例）
                LaunchedEffect(refPickerOffset, leftBitmap, uiState.isAverageMode, uiState.pickerRadiusDp, halfWidth, captureAreaHeight) {
                    if (refPickerOffset != Offset.Zero && halfWidth > 0 && captureAreaHeight > 0) {
                        val sampleRadius = if (uiState.isAverageMode) uiState.pickerRadiusDp else 1
                        // 计算Fit缩放后的图片显示尺寸和偏移
                        val imgRatio = leftBitmap.width.toFloat() / leftBitmap.height
                        val viewRatio = halfWidth / captureAreaHeight
                        val (imgDisplayW, imgDisplayH) = if (imgRatio > viewRatio) {
                            // 图片更宽，宽度填满，高度按比例，垂直居中
                            halfWidth to halfWidth / imgRatio
                        } else {
                            // 图片更高，高度填满，宽度按比例，水平居中
                            captureAreaHeight * imgRatio to captureAreaHeight.toFloat()
                        }
                        val imgOffsetX = (halfWidth - imgDisplayW) / 2f
                        val imgOffsetY = (captureAreaHeight - imgDisplayH) / 2f
                        val scale = imgDisplayW / leftBitmap.width
                        // 屏幕坐标 -> 图片像素坐标
                        val bx = ((refPickerOffset.x - imgOffsetX) / scale).coerceIn(0f, leftBitmap.width - 1f)
                        val by = ((refPickerOffset.y - imgOffsetY) / scale).coerceIn(0f, leftBitmap.height - 1f)
                        val bitmapSampleRadius = (sampleRadius * scale).toInt().coerceAtLeast(1)
                        val color = viewModel.pickColorFromBitmap(
                            bitmap = leftBitmap,
                            centerX = bx,
                            centerY = by,
                            radiusPx = bitmapSampleRadius
                        )
                        viewModel.updateReferenceColor(color)
                    }
                }
            }

            // 纯色模式：左半屏顶部显示"输入颜色"按钮
            if (uiState.leftMode == LeftMode.COLOR) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .width(with(LocalDensity.current) { halfWidth.toDp() })
                        .padding(top = 8.dp, start = 8.dp, end = 8.dp)
                ) {
                    Button(
                        onClick = { showManualInput = true },
                        modifier = Modifier.fillMaxWidth().height(36.dp)
                    ) {
                        Text("输入颜色", fontSize = 12.sp)
                    }
                }
            }

            // 相册模式：左半屏顶部显示"导入照片"按钮（点击才弹出照片选择框）
            if (uiState.leftMode == LeftMode.ALBUM) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .width(with(LocalDensity.current) { halfWidth.toDp() })
                        .padding(top = 8.dp, start = 8.dp, end = 8.dp)
                ) {
                    Button(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth().height(36.dp)
                    ) {
                        Text("导入照片", fontSize = 12.sp)
                    }
                }
            }

            // 中间分隔线
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary)
            )

            // 参照取色点（限制在左半屏，纯色模式下圆圈内填充手动颜色）
            DraggablePicker(
                radiusDp = uiState.pickerRadiusDp,
                xRangeMin = 0f,
                xRangeMax = halfWidth,
                fillColor = if (uiState.leftMode == LeftMode.COLOR)
                    Color(uiState.manualColor.androidColor) else null,
                onPositionChanged = { offset ->
                    refPickerOffset = offset
                }
            )

            // 对比取色点（限制在右半屏）
            DraggablePicker(
                radiusDp = uiState.pickerRadiusDp,
                xRangeMin = halfWidth,
                xRangeMax = captureAreaWidth.toFloat(),
                onPositionChanged = { offset ->
                    curPickerOffset = offset
                }
            )
        }

        // 颜色信息区
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ColorInfoBlock(
                    title = "参照色",
                    color = correctedReference,
                    name = uiState.referenceColorName
                )
                // 只保留保存按钮，取消手动输入按钮
                OutlinedButton(
                    onClick = {
                        saveCardColor = correctedReference
                        saveCardName = "参照色"
                        showSaveCardDialog = true
                    },
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("保存", fontSize = 10.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(120.dp)
                    .align(Alignment.CenterVertically)
                    .background(MaterialTheme.colorScheme.outline)
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ColorInfoBlock(
                    title = "对比色",
                    color = correctedCurrent
                )
                // 干湿模式切换
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text(
                        text = if (uiState.isDryMode) "干油漆" else "湿油漆",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    androidx.compose.material3.Switch(
                        checked = uiState.isDryMode,
                        onCheckedChange = { viewModel.setDryMode(it) }
                    )
                }
                OutlinedButton(
                    onClick = {
                        saveCardColor = correctedCurrent
                        saveCardName = "对比色"
                        showSaveCardDialog = true
                    },
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("保存", fontSize = 10.sp)
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        // 取色模式设置栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "取色模式",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (uiState.isAverageMode) "平均取色" else "精准取色",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                androidx.compose.material3.Switch(
                    checked = uiState.isAverageMode,
                    onCheckedChange = { viewModel.setAverageMode(it) },
                    modifier = Modifier.scale(0.8f)
                )
            }
        }

        // 调色建议区
        PaintSuggestionPanel(
            suggestion = suggestion,
            modifier = Modifier.fillMaxWidth()
        )
    }

    // 手动输入弹窗（纯色模式下使用，更新手动颜色和参照色）
    if (showManualInput) {
        ManualInputDialog(
            initialColor = uiState.manualColor,
            onConfirm = { color ->
                viewModel.updateManualColor(color)
                showManualInput = false
            },
            onDismiss = { showManualInput = false }
        )
    }

    // 保存到色卡弹窗
    if (showSaveCardDialog && saveCardColor != null) {
        val color = saveCardColor!!
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSaveCardDialog = false },
            title = { Text("保存到色卡") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(color.androidColor))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("RGB: ${color.r}, ${color.g}, ${color.b}")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = saveCardName,
                        onValueChange = { saveCardName = it },
                        label = { Text("颜色名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        db.colorCardDao().insertColorCard(
                            com.benson.colortool.data.local.ColorCardEntity(
                                name = saveCardName,
                                r = color.r,
                                g = color.g,
                                b = color.b
                            )
                        )
                    }
                    showSaveCardDialog = false
                }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveCardDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun TopBar(
    modifier: Modifier = Modifier,
    onPickerSizeIncrease: () -> Unit,
    onPickerSizeDecrease: () -> Unit,
    pickerRadius: Int,
    leftMode: LeftMode,
    onPickImage: () -> Unit,
    onSwitchToCamera: () -> Unit,
    onSwitchToAlbum: () -> Unit,
    onSwitchToColor: () -> Unit,
    onWhiteBalance: () -> Unit,
    onDryWetCalibrate: () -> Unit,
    onColorCard: () -> Unit
) {
    // 按钮文字：显示当前模式名称
    val switchButtonText = when (leftMode) {
        LeftMode.CAMERA -> "相机"
        LeftMode.ALBUM -> "相册"
        LeftMode.COLOR -> "纯色"
    }
    val onSwitchClick = when (leftMode) {
        // 相机模式下点击 → 切到相册模式（不弹框，由"导入照片"按钮触发选图）
        LeftMode.CAMERA -> onSwitchToAlbum
        LeftMode.ALBUM -> onSwitchToColor
        LeftMode.COLOR -> onSwitchToCamera
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(Color(0xFF1A1A2E)) // 不透明深色背景，防止被SurfaceView穿透
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("调色", fontSize = 12.sp, color = Color.White)
            Text("工具", fontSize = 12.sp, color = Color.White)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 色卡按钮
            OutlinedButton(
                onClick = onColorCard,
                modifier = Modifier.height(36.dp)
            ) {
                Text("色卡", fontSize = 10.sp, color = Color.White)
            }
            Spacer(modifier = Modifier.width(4.dp))
            // 白平衡按钮
            OutlinedButton(
                onClick = onWhiteBalance,
                modifier = Modifier.height(36.dp)
            ) {
                Text("白平衡", fontSize = 10.sp, color = Color.White)
            }
            Spacer(modifier = Modifier.width(4.dp))
            // 干湿校准按钮
            OutlinedButton(
                onClick = onDryWetCalibrate,
                modifier = Modifier.height(36.dp)
            ) {
                Text("干湿校", fontSize = 10.sp, color = Color.White)
            }
            Spacer(modifier = Modifier.width(4.dp))
            // 三态切换按钮：相机→相册→纯色→相机
            OutlinedButton(
                onClick = onSwitchClick,
                modifier = Modifier.height(36.dp)
            ) {
                Text(switchButtonText, fontSize = 10.sp, color = Color.White)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Button(
                onClick = onPickerSizeDecrease,
                modifier = Modifier.size(36.dp)
            ) {
                Text("-")
            }
            Spacer(modifier = Modifier.width(4.dp))
            Button(
                onClick = onPickerSizeIncrease,
                modifier = Modifier.size(36.dp)
            ) {
                Text("+")
            }
        }
    }
}
