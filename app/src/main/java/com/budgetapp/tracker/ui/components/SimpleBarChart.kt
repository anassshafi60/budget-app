package com.budgetapp.tracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun SimpleBarChart(
    values: List<Double>,
    barColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    if (values.isEmpty() || values.all { it == 0.0 }) return

    val maxValue = values.max().coerceAtLeast(1.0)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        val barCount = values.size
        val spacing = size.width * 0.08f / barCount
        val barWidth = (size.width - spacing * (barCount + 1)) / barCount
        val chartHeight = size.height - spacing

        values.forEachIndexed { index, value ->
            val barHeight = (value / maxValue * chartHeight).toFloat()
            val left = spacing + index * (barWidth + spacing)
            val top = size.height - barHeight - spacing / 2
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
    }
}
