package com.benson.colortool.ui.main

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

/**
 * 摄像头预览组件
 * @param onFrameBitmap 每帧分析回调，返回当前帧的Bitmap（已旋转到正确方向，用于取色）
 */
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onFrameBitmap: ((Bitmap) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            PreviewView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                scaleType = PreviewView.ScaleType.FILL_CENTER
                // 强制使用 TextureView 模式，避免 SurfaceView 画面穿透到状态栏后面
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
        },
        update = { previewView ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                // 图像分析，用于取色
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            onFrameBitmap?.let { callback ->
                                try {
                                    var bitmap = imageProxy.toBitmap()
                                    // 旋转Bitmap到正确方向（和PreviewView显示方向一致）
                                    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                                    if (rotationDegrees != 0) {
                                        val matrix = Matrix()
                                        matrix.postRotate(rotationDegrees.toFloat())
                                        bitmap = Bitmap.createBitmap(
                                            bitmap, 0, 0,
                                            bitmap.width, bitmap.height,
                                            matrix, true
                                        )
                                    }
                                    callback(bitmap)
                                } catch (_: Exception) {
                                    // 忽略转换错误
                                }
                            }
                            imageProxy.close()
                        }
                    }

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } catch (_: Exception) {
                    // 绑定失败
                }
            }, ContextCompat.getMainExecutor(context))
        }
    )
}
