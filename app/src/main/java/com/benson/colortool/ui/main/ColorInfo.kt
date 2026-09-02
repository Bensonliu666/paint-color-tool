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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benson.colortool.data.model.ColorRGB
import com.benson.colortool.util.ColorUtils

/**
 * 颜色信息显示块
 * @param title 标题（参照色/对比色）
 * @param color 颜色值
 * @param name 色号或颜色名称（可选，显示在标题下方，如 "90YR 83/053"）
 */
@Composable
fun ColorInfoBlock(
    title: String,
    color: ColorRGB,
    modifier: Modifier = Modifier,
    name: String? = null
) {
    val cmyk = ColorUtils.rgbToCmyk(color)
    val lab = ColorUtils.rgbToLab(color)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        // 色号/颜色名称（从色卡选择时显示）
        if (!name.isNullOrBlank()) {
            Text(
                text = name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        // 颜色块
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(color.androidColor))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "RGB: ${color.r}, ${color.g}, ${color.b}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "CMYK: ${cmyk.cPercent}%, ${cmyk.mPercent}%, ${cmyk.yPercent}%, ${cmyk.kPercent}%",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "LAB: ${lab.l.toInt()}, ${lab.a.toInt()}, ${lab.b.toInt()}",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
