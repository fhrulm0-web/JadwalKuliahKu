package com.jadwalkuliahku.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import com.jadwalkuliahku.app.ui.theme.OutlineLight
import com.jadwalkuliahku.app.ui.theme.SurfaceHighlightLight
import com.jadwalkuliahku.app.ui.theme.TextMutedLight
import com.jadwalkuliahku.app.ui.theme.TextPrimaryLight

data class PrecipitationBarData(
    val label: String,
    val probability: Int
)

@Composable
fun PrecipitationBarChart(
    hourlyForecasts: List<HourlyForecast>,
    fallbackProbability: Int,
    modifier: Modifier = Modifier,
    currentHourIso: String = ""
) {
    val effectiveForecasts = if (currentHourIso.isNotBlank()) {
        val upcoming = hourlyForecasts.filter { it.timestampIso >= currentHourIso }
        if (upcoming.isNotEmpty()) upcoming else hourlyForecasts
    } else {
        hourlyForecasts
    }

    val barData: List<PrecipitationBarData> = remember(effectiveForecasts, fallbackProbability) {
        if (effectiveForecasts.isNotEmpty()) {
            effectiveForecasts.take(6).map { forecast ->
                val timeLabel = forecast.timestampIso.substringAfter("T").take(5)
                PrecipitationBarData(
                    label = timeLabel,
                    probability = forecast.precipitationProb.coerceIn(0, 100)
                )
            }
        } else {
            listOf(
                PrecipitationBarData("Saat Ini", fallbackProbability.coerceIn(0, 100))
            )
        }
    }

    val dashPathEffect = remember {
        PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceHighlightLight,
        border = BorderStroke(1.dp, OutlineLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Canvas for Bars + Dashed 70% Threshold Line
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val chartHeight = size.height
                val chartWidth = size.width
                val numBars = barData.size
                val barWidth = minOf(36.dp.toPx(), (chartWidth - 24.dp.toPx()) / (numBars * 1.5f).coerceAtLeast(1f))
                val totalBarsWidth = barWidth * numBars
                val spacing = ((chartWidth - totalBarsWidth) / (numBars + 1).coerceAtLeast(1)).coerceAtLeast(8.dp.toPx())

                // Dashed Warning Line at 70%
                val lineY = chartHeight * (1f - 0.70f)
                drawLine(
                    color = Color(0xFFDC2626).copy(alpha = 0.6f),
                    start = Offset(0f, lineY),
                    end = Offset(chartWidth, lineY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = dashPathEffect
                )

                // Draw Bars
                barData.forEachIndexed { index, item ->
                    val x = spacing + index * (barWidth + spacing)
                    val barHeight = (item.probability / 100f) * chartHeight
                    val y = chartHeight - barHeight

                    val barColor = when {
                        item.probability >= 70 -> Color(0xFFDC2626) // Red warning
                        item.probability >= 40 -> Color(0xFFD97706) // Amber caution
                        else -> Color(0xFF0284C7)                   // Sapphire safe
                    }

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // X-Axis Labels & Probabilities
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                barData.forEach { item ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${item.probability}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.probability >= 70) Color(0xFFDC2626) else TextPrimaryLight
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedLight
                        )
                    }
                }
            }
        }
    }
}
