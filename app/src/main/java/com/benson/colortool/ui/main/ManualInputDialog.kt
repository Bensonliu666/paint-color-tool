package com.benson.colortool.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.benson.colortool.data.model.ColorRGB

/**
 * 手动输入 RGB 颜色的弹窗
 * @param initialColor 初始颜色
 * @param onConfirm 确认回调
 * @param onDismiss 取消回调
 */
@Composable
fun ManualInputDialog(
    initialColor: ColorRGB,
    onConfirm: (ColorRGB) -> Unit,
    onDismiss: () -> Unit
) {
    var rText by remember { mutableStateOf(initialColor.r.toString()) }
    var gText by remember { mutableStateOf(initialColor.g.toString()) }
    var bText by remember { mutableStateOf(initialColor.b.toString()) }

    val previewColor = try {
        ColorRGB(
            r = rText.toIntOrNull()?.coerceIn(0, 255) ?: 0,
            g = gText.toIntOrNull()?.coerceIn(0, 255) ?: 0,
            b = bText.toIntOrNull()?.coerceIn(0, 255) ?: 0
        )
    } catch (_: Exception) {
        ColorRGB.BLACK
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("手动输入颜色") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 颜色预览
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(
                            color = Color(previewColor.androidColor),
                            shape = RoundedCornerShape(8.dp)
                        )
                )
                Spacer(modifier = Modifier.height(16.dp))

                // RGB 输入框
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    OutlinedTextField(
                        value = rText,
                        onValueChange = { rText = it.filter { char -> char.isDigit() }.take(3) },
                        label = { Text("R") },
                        modifier = Modifier.width(70.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = gText,
                        onValueChange = { gText = it.filter { char -> char.isDigit() }.take(3) },
                        label = { Text("G") },
                        modifier = Modifier.width(70.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bText,
                        onValueChange = { bText = it.filter { char -> char.isDigit() }.take(3) },
                        label = { Text("B") },
                        modifier = Modifier.width(70.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "范围: 0-255",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(previewColor) }) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
