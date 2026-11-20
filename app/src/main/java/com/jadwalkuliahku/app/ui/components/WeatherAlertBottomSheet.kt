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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import com.jadwalkuliahku.app.ui.theme.IndigoPrimary
import com.jadwalkuliahku.app.ui.theme.OutlineLight
import com.jadwalkuliahku.app.ui.theme.SapphireBlue
import com.jadwalkuliahku.app.ui.theme.SurfaceCardLight
import com.jadwalkuliahku.app.ui.theme.SurfaceHighlightLight
import com.jadwalkuliahku.app.ui.theme.TextMutedLight
import com.jadwalkuliahku.app.ui.theme.TextPrimaryLight
import com.jadwalkuliahku.app.ui.theme.TextSecondaryLight
import com.jadwalkuliahku.app.ui.theme.WeatherLevel0Bg
import com.jadwalkuliahku.app.ui.theme.WeatherLevel0Border
import com.jadwalkuliahku.app.ui.theme.WeatherLevel0Text
import com.jadwalkuliahku.app.ui.theme.WeatherLevel1Bg
import com.jadwalkuliahku.app.ui.theme.WeatherLevel1Border
import com.jadwalkuliahku.app.ui.theme.WeatherLevel1Text
import com.jadwalkuliahku.app.ui.theme.WeatherLevel2Bg
import com.jadwalkuliahku.app.ui.theme.WeatherLevel2Border
import com.jadwalkuliahku.app.ui.theme.WeatherLevel2Text

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherAlertBottomSheet(
    alert: WeatherAlert,
    campusName: String,
    courseName: String? = null,
    travelBufferMinutes: Int = 30,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceCardLight,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Prakiraan Cuaca Kuliah",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (!courseName.isNullOrBlank()) "Detail Cuaca: $courseName" else "Analisis Cuaca Hari Ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedLight
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup Detail Cuaca",
                        tint = TextSecondaryLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subtitle chips row: Campus Location & Travel Buffer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceHighlightLight,
                    border = BorderStroke(1.dp, OutlineLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = SapphireBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = campusName.ifBlank { "Lokasi Kampus" },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryLight,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceHighlightLight,
                    border = BorderStroke(1.dp, OutlineLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Buffer: $travelBufferMinutes mnt",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryLight
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Alert Status Card
            val (alertBg, alertBorder, alertText, statusTitle) = when (alert.level) {
                WeatherAlertLevel.LEVEL_2 -> Quad(
                    WeatherLevel2Bg,
                    WeatherLevel2Border,
                    WeatherLevel2Text,
                    "Peringatan - Cuaca Ekstrem / Hujan Badai"
                )
                WeatherAlertLevel.LEVEL_1 -> Quad(
                    WeatherLevel1Bg,
                    WeatherLevel1Border,
                    WeatherLevel1Text,
                    "Waspada - Potensi Cuaca Mengganggu"
                )
                WeatherAlertLevel.LEVEL_0 -> Quad(
                    WeatherLevel0Bg,
                    WeatherLevel0Border,
                    WeatherLevel0Text,
                    "Aman - Kondisi Cuaca Kondusif"
                )
                WeatherAlertLevel.UNKNOWN -> Quad(
                    SurfaceHighlightLight,
                    OutlineLight,
                    TextSecondaryLight,
                    "Data Cuaca Belum Tersedia"
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = alertBg,
                border = BorderStroke(1.dp, alertBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = alertText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = alert.summaryText.ifBlank { "Prakiraan cuaca dalam kondisi normal." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = alertText.copy(alpha = 0.95f),
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section Title: 4-Hour Precipitation Forecast Chart
            Text(
                text = "Grafik Peluang Hujan (4 Jam Sekitar Kuliah)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimaryLight
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Precipitation Probability Bar Chart
            PrecipitationBarChart(
                peakProbability = alert.precipitationProb,
                level = alert.level,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Weather Metrics Grid (Temperature, Rainfall, Risk Level)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WeatherMetricItem(
                    icon = Icons.Outlined.Thermostat,
                    label = "Suhu",
                    value = "${alert.temperatureC.toInt()}°C",
                    modifier = Modifier.weight(1f)
                )
                WeatherMetricItem(
                    icon = Icons.Outlined.WaterDrop,
                    label = "Peluang Hujan",
                    value = "${alert.precipitationProb}%",
                    modifier = Modifier.weight(1f)
                )
                val riskLabel = when (alert.level) {
                    WeatherAlertLevel.LEVEL_2 -> "Tinggi"
                    WeatherAlertLevel.LEVEL_1 -> "Sedang"
                    WeatherAlertLevel.LEVEL_0 -> "Rendah"
                    WeatherAlertLevel.UNKNOWN -> "-"
                }
                WeatherMetricItem(
                    icon = Icons.Outlined.Shield,
                    label = "Risiko Cuaca",
                    value = riskLabel,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Primary Dismiss CTA
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IndigoPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "Mengerti",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun WeatherMetricItem(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceHighlightLight,
        border = BorderStroke(1.dp, OutlineLight)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SapphireBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMutedLight
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimaryLight
            )
        }
    }
}

@Composable
private fun PrecipitationBarChart(
    peakProbability: Int,
    level: WeatherAlertLevel,
    modifier: Modifier = Modifier
) {
    // 4 sample time columns around class window
    val sampleProbabilities = when (level) {
        WeatherAlertLevel.LEVEL_2 -> listOf(
            (peakProbability * 0.75).toInt().coerceIn(10, 100),
            peakProbability.coerceIn(70, 100),
            (peakProbability * 0.85).toInt().coerceIn(50, 100),
            (peakProbability * 0.40).toInt().coerceIn(10, 100)
        )
        WeatherAlertLevel.LEVEL_1 -> listOf(
            (peakProbability * 0.60).toInt().coerceIn(10, 80),
            peakProbability.coerceIn(40, 75),
            (peakProbability * 0.70).toInt().coerceIn(20, 80),
            (peakProbability * 0.30).toInt().coerceIn(5, 50)
        )
        else -> listOf(
            (peakProbability * 0.50).toInt().coerceIn(0, 30),
            peakProbability.coerceIn(0, 35),
            (peakProbability * 0.40).toInt().coerceIn(0, 30),
            (peakProbability * 0.20).toInt().coerceIn(0, 20)
        )
    }

    val labels = listOf("H-1 Jam", "Mulai", "Saat Kuliah", "Selesai")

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
                val numBars = sampleProbabilities.size
                val barWidth = 32.dp.toPx()
                val totalBarsWidth = barWidth * numBars
                val spacing = (chartWidth - totalBarsWidth) / (numBars + 1)

                // Dashed Warning Line at 70%
                val lineY = chartHeight * (1f - 0.70f)
                drawLine(
                    color = Color(0xFFDC2626).copy(alpha = 0.6f),
                    start = Offset(0f, lineY),
                    end = Offset(chartWidth, lineY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )

                // Draw Bars
                sampleProbabilities.forEachIndexed { index, prob ->
                    val x = spacing + index * (barWidth + spacing)
                    val barHeight = (prob / 100f) * chartHeight
                    val y = chartHeight - barHeight

                    val barColor = when {
                        prob >= 70 -> Color(0xFFDC2626) // Red warning
                        prob >= 40 -> Color(0xFFD97706) // Amber caution
                        else -> Color(0xFF0284C7)       // Sapphire safe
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
                sampleProbabilities.forEachIndexed { index, prob ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$prob%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (prob >= 70) Color(0xFFDC2626) else TextPrimaryLight
                        )
                        Text(
                            text = labels[index],
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedLight
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
