package com.jadwalkuliahku.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jadwalkuliahku.app.domain.model.AlertLevel
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import com.jadwalkuliahku.app.domain.model.WeatherAssessment
import com.jadwalkuliahku.app.ui.theme.LocalWeatherColors

@Composable
fun AlertBanner(
    weatherAlert: WeatherAlert?,
    modifier: Modifier = Modifier,
    weatherAssessment: WeatherAssessment? = null
) {
    if (weatherAlert == null && weatherAssessment == null) return

    val colors = LocalWeatherColors.current

    val config = when {
        weatherAssessment != null -> {
            when (weatherAssessment.level) {
                AlertLevel.BAHAYA -> AlertBannerConfig(
                    bgColor = colors.level2Bg,
                    borderColor = colors.level2Border,
                    textColor = colors.level2Text,
                    title = weatherAssessment.title.ifBlank { "Peringatan Cuaca Hari Ini" },
                    description = weatherAssessment.description,
                    icon = Icons.Outlined.WarningAmber
                )
                AlertLevel.WASPADA -> AlertBannerConfig(
                    bgColor = colors.level1Bg,
                    borderColor = colors.level1Border,
                    textColor = colors.level1Text,
                    title = weatherAssessment.title.ifBlank { "Waspada Cuaca Hari Ini" },
                    description = weatherAssessment.description,
                    icon = Icons.Outlined.Info
                )
                AlertLevel.AMAN -> AlertBannerConfig(
                    bgColor = colors.level0Bg,
                    borderColor = colors.level0Border,
                    textColor = colors.level0Text,
                    title = weatherAssessment.title.ifBlank { "Cuaca Kondusif" },
                    description = weatherAssessment.description,
                    icon = Icons.Outlined.CheckCircle
                )
            }
        }
        weatherAlert != null -> {
            when (weatherAlert.level) {
                WeatherAlertLevel.LEVEL_2 -> AlertBannerConfig(
                    bgColor = colors.level2Bg,
                    borderColor = colors.level2Border,
                    textColor = colors.level2Text,
                    title = "Peringatan Cuaca Hari Ini",
                    description = weatherAlert.summaryText,
                    icon = Icons.Outlined.WarningAmber
                )
                WeatherAlertLevel.LEVEL_1 -> AlertBannerConfig(
                    bgColor = colors.level1Bg,
                    borderColor = colors.level1Border,
                    textColor = colors.level1Text,
                    title = "Waspada Cuaca Hari Ini",
                    description = weatherAlert.summaryText,
                    icon = Icons.Outlined.Info
                )
                WeatherAlertLevel.LEVEL_0 -> AlertBannerConfig(
                    bgColor = colors.level0Bg,
                    borderColor = colors.level0Border,
                    textColor = colors.level0Text,
                    title = "Cuaca Kondusif",
                    description = weatherAlert.summaryText,
                    icon = Icons.Outlined.CheckCircle
                )
                WeatherAlertLevel.UNKNOWN -> AlertBannerConfig(
                    bgColor = colors.offlineBg,
                    borderColor = colors.offlineBorder,
                    textColor = colors.offlineText,
                    title = "Prakiraan Cuaca Tidak Tersedia",
                    description = weatherAlert.summaryText,
                    icon = Icons.Outlined.CloudOff
                )
            }
        }
        else -> return
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = config.bgColor,
        border = BorderStroke(1.dp, config.borderColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = config.icon,
                contentDescription = null,
                tint = config.textColor,
                modifier = Modifier
                    .size(20.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = config.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = config.textColor
                )
                Text(
                    text = config.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = config.textColor,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

private data class AlertBannerConfig(
    val bgColor: androidx.compose.ui.graphics.Color,
    val borderColor: androidx.compose.ui.graphics.Color,
    val textColor: androidx.compose.ui.graphics.Color,
    val title: String,
    val description: String,
    val icon: ImageVector
)
