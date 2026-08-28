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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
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
import com.benson.colortool.data.model.PaintSuggestion

/**
 * 调色建议面板
 * 显示黑、白、红、绿、蓝各需要加多少，以及整体匹配度
 */
@Composable
fun PaintSuggestionPanel(
    suggestion: PaintSuggestion,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            text = "🎨 调色建议",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(12.dp))

        // 颜色建议行
        SuggestionRow(
            colorName = "黑色",
            color = Color(0xFF000000),
            amount = suggestion.black,
            textColor = MaterialTheme.colorScheme.onSurface
        )
        SuggestionRow(
            colorName = "白色",
            color = Color(0xFFFFFFFF),
            amount = suggestion.white,
            textColor = MaterialTheme.colorScheme.onSurface
        )
        SuggestionRow(
            colorName = "红色",
            color = Color(0xFFE94560),
            amount = suggestion.red,
            textColor = MaterialTheme.colorScheme.onSurface
        )
        SuggestionRow(
            colorName = "绿色",
            color = Color(0xFF16C79A),
            amount = suggestion.green,
            textColor = MaterialTheme.colorScheme.onSurface
        )
        SuggestionRow(
            colorName = "蓝色",
            color = Color(0xFF3498DB),
            amount = suggestion.blue,
            textColor = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 匹配度
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "📊 整体匹配度",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${suggestion.matchPercent}%",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    suggestion.matchPercent >= 90 -> Color(0xFF16C79A)
                    suggestion.matchPercent >= 70 -> Color(0xFFFFD700)
                    else -> Color(0xFFE94560)
                }
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { suggestion.matchPercent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = when {
                suggestion.matchPercent >= 90 -> Color(0xFF16C79A)
                suggestion.matchPercent >= 70 -> Color(0xFFFFD700)
                else -> Color(0xFFE94560)
            },
            trackColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
private fun SuggestionRow(
    colorName: String,
    color: Color,
    amount: Int,
    textColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 颜色圆点
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = colorName,
            fontSize = 13.sp,
            color = textColor,
            modifier = Modifier.width(40.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (amount > 0) "+$amount 份" else "无需调整",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (amount > 0) Color(0xFF16C79A) else textColor.copy(alpha = 0.5f)
        )
    }
}
