package com.jadwalkuliahku.app.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jadwalkuliahku.app.domain.model.HourlyForecast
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

private data class WeatherAlertStatusConfig(
    val bgColor: Color,
    val borderColor: Color,
    val textColor: Color,
    val title: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherAlertBottomSheet(
    alert: WeatherAlert,
    campusName: String,
    courseName: String? = null,
    travelBufferMinutes: Int = 30,
    hourlyForecasts: List<HourlyForecast> = emptyList(),
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val weatherColors = com.jadwalkuliahku.app.ui.theme.LocalWeatherColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Drag handle pill bar
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(36.dp)
                    .height(4.dp),
                shape = RoundedCornerShape(2.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            ) {}

            Spacer(modifier = Modifier.height(16.dp))

            // Header Row: Title & Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (!courseName.isNullOrBlank()) "Detail Cuaca Kuliah" else "Detail Cuaca Kampus",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!courseName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = courseName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subtitle / Campus Location Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = campusName.ifBlank { "Kampus Belum Diatur" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Buffer: $travelBufferMinutes mnt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Alert Status Card
            val statusConfig = when (alert.level) {
                WeatherAlertLevel.LEVEL_2 -> WeatherAlertStatusConfig(
                    weatherColors.level2Bg,
                    weatherColors.level2Border,
                    weatherColors.level2Text,
                    "Peringatan - Cuaca Ekstrem / Hujan Badai"
                )
                WeatherAlertLevel.LEVEL_1 -> WeatherAlertStatusConfig(
                    weatherColors.level1Bg,
                    weatherColors.level1Border,
                    weatherColors.level1Text,
                    "Waspada - Potensi Cuaca Mengganggu"
                )
                WeatherAlertLevel.LEVEL_0 -> WeatherAlertStatusConfig(
                    weatherColors.level0Bg,
                    weatherColors.level0Border,
                    weatherColors.level0Text,
                    "Aman - Kondisi Cuaca Kondusif"
                )
                WeatherAlertLevel.UNKNOWN -> WeatherAlertStatusConfig(
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.outlineVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    "Data Cuaca Belum Tersedia"
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = statusConfig.bgColor,
                border = BorderStroke(1.dp, statusConfig.borderColor)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = statusConfig.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = statusConfig.textColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = alert.summaryText.ifBlank { "Prakiraan cuaca dalam kondisi normal." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = statusConfig.textColor.copy(alpha = 0.95f),
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Section Title: Precipitation Forecast Chart
            val chartTitle = if (!courseName.isNullOrBlank()) {
                "Grafik Peluang Hujan (Sekitar Jam Kuliah)"
            } else {
                "Grafik Peluang Hujan (Prakiraan Per Jam)"
            }
            Text(
                text = chartTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Precipitation Probability Bar Chart with real hourly forecast data
            val currentHourIso = remember {
                val now = java.time.LocalDateTime.now()
                String.format(java.util.Locale.US, "%04d-%02d-%02dT%02d:00", now.year, now.monthValue, now.dayOfMonth, now.hour)
            }
            val effectiveHourly = if (hourlyForecasts.isNotEmpty()) {
                hourlyForecasts
            } else {
                alert.hourlyForecasts
            }
            PrecipitationBarChart(
                hourlyForecasts = effectiveHourly,
                fallbackProbability = alert.precipitationProb,
                currentHourIso = if (courseName.isNullOrBlank()) currentHourIso else "",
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

            Spacer(modifier = Modifier.height(16.dp))

            // Weather Threshold Guidance Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Pedoman Ambang Batas Cuaca",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ThresholdGuideRow(
                        levelLabel = "Aman (< 40%)",
                        description = "Cuaca kondusif, cerah atau berawan. Nyaman untuk mobilitas.",
                        indicatorColor = weatherColors.level0Text
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ThresholdGuideRow(
                        levelLabel = "Waspada (40% - 69%)",
                        description = "Potensi gerimis atau angin kencang. Siapkan payung atau jas hujan.",
                        indicatorColor = weatherColors.level1Text
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ThresholdGuideRow(
                        levelLabel = "Bahaya (>= 70%)",
                        description = "Potensi hujan lebat atau badai petir. Hati-hati di jalan, berangkat lebih awal.",
                        indicatorColor = weatherColors.level2Text
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Primary Dismiss CTA
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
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
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ThresholdGuideRow(
    levelLabel: String,
    description: String,
    indicatorColor: Color
) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(8.dp),
            shape = RoundedCornerShape(4.dp),
            color = indicatorColor
        ) {}
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = levelLabel,
                style = MaterialTheme.typography.labelSmall,
                color = indicatorColor
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
