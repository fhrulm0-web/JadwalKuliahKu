package com.jadwalkuliahku.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Computer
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
fun WeatherBadge(
    weatherAlert: WeatherAlert?,
    isOfflineClass: Boolean = true,
    modifier: Modifier = Modifier,
    weatherAssessment: WeatherAssessment? = null
) {
    val colors = LocalWeatherColors.current

    val (bgColor, borderColor, textColor, label, icon) = when {
        !isOfflineClass -> {
            WeatherBadgeConfig(
                bgColor = colors.onlineBg,
                borderColor = colors.onlineBorder,
                textColor = colors.onlineText,
                label = "Kelas Daring",
                icon = Icons.Outlined.Computer
            )
        }
        weatherAssessment != null -> {
            when (weatherAssessment.level) {
                AlertLevel.BAHAYA -> {
                    WeatherBadgeConfig(
                        bgColor = colors.level2Bg,
                        borderColor = colors.level2Border,
                        textColor = colors.level2Text,
                        label = weatherAssessment.badgeText,
                        icon = Icons.Outlined.WarningAmber
                    )
                }
                AlertLevel.WASPADA -> {
                    WeatherBadgeConfig(
                        bgColor = colors.level1Bg,
                        borderColor = colors.level1Border,
                        textColor = colors.level1Text,
                        label = weatherAssessment.badgeText,
                        icon = Icons.Outlined.WarningAmber
                    )
                }
                AlertLevel.AMAN -> {
                    WeatherBadgeConfig(
                        bgColor = colors.level0Bg,
                        borderColor = colors.level0Border,
                        textColor = colors.level0Text,
                        label = weatherAssessment.badgeText,
                        icon = Icons.Outlined.CheckCircle
                    )
                }
            }
        }
        weatherAlert == null || weatherAlert.level == WeatherAlertLevel.UNKNOWN -> {
            WeatherBadgeConfig(
                bgColor = colors.offlineBg,
                borderColor = colors.offlineBorder,
                textColor = colors.offlineText,
                label = "Mode Offline",
                icon = Icons.Outlined.CloudOff
            )
        }
        weatherAlert.level == WeatherAlertLevel.LEVEL_2 -> {
            val details = if (weatherAlert.temperatureC > 0.0) {
                "Bahaya • ${weatherAlert.temperatureC.toInt()}°C • ${weatherAlert.precipitationProb}% Hujan"
            } else {
                "Bahaya Hujan Lebat"
            }
            WeatherBadgeConfig(
                bgColor = colors.level2Bg,
                borderColor = colors.level2Border,
                textColor = colors.level2Text,
                label = details,
                icon = Icons.Outlined.WarningAmber
            )
        }
        weatherAlert.level == WeatherAlertLevel.LEVEL_1 -> {
            val details = if (weatherAlert.temperatureC > 0.0) {
                "Waspada • ${weatherAlert.temperatureC.toInt()}°C • ${weatherAlert.precipitationProb}% Hujan"
            } else {
                "Waspada Hujan"
            }
            WeatherBadgeConfig(
                bgColor = colors.level1Bg,
                borderColor = colors.level1Border,
                textColor = colors.level1Text,
                label = details,
                icon = Icons.Outlined.WarningAmber
            )
        }
        else -> {
            val details = if (weatherAlert.temperatureC > 0.0) {
                "Aman • ${weatherAlert.temperatureC.toInt()}°C • ${weatherAlert.precipitationProb}% Hujan"
            } else {
                "Aman"
            }
            WeatherBadgeConfig(
                bgColor = colors.level0Bg,
                borderColor = colors.level0Border,
                textColor = colors.level0Text,
                label = details,
                icon = Icons.Outlined.CheckCircle
            )
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = textColor,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

private data class WeatherBadgeConfig(
    val bgColor: androidx.compose.ui.graphics.Color,
    val borderColor: androidx.compose.ui.graphics.Color,
    val textColor: androidx.compose.ui.graphics.Color,
    val label: String,
    val icon: ImageVector
)
