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
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import com.jadwalkuliahku.app.ui.theme.LocalWeatherColors

@Composable
fun AlertBanner(
    weatherAlert: WeatherAlert?,
    modifier: Modifier = Modifier
) {
    if (weatherAlert == null) return

    val colors = LocalWeatherColors.current

    val (bgColor, borderColor, textColor, title, icon) = when (weatherAlert.level) {
        WeatherAlertLevel.LEVEL_2 -> {
            AlertBannerConfig(
                bgColor = colors.level2Bg,
                borderColor = colors.level2Border,
                textColor = colors.level2Text,
                title = "Peringatan Cuaca Hari Ini",
                icon = Icons.Outlined.WarningAmber
            )
        }
        WeatherAlertLevel.LEVEL_1 -> {
            AlertBannerConfig(
                bgColor = colors.level1Bg,
                borderColor = colors.level1Border,
                textColor = colors.level1Text,
                title = "Waspada Cuaca Hari Ini",
                icon = Icons.Outlined.Info
            )
        }
        WeatherAlertLevel.LEVEL_0 -> {
            AlertBannerConfig(
                bgColor = colors.level0Bg,
                borderColor = colors.level0Border,
                textColor = colors.level0Text,
                title = "Cuaca Kondusif",
                icon = Icons.Outlined.CheckCircle
            )
        }
        WeatherAlertLevel.UNKNOWN -> {
            AlertBannerConfig(
                bgColor = colors.offlineBg,
                borderColor = colors.offlineBorder,
                textColor = colors.offlineText,
                title = "Prakiraan Cuaca Tidak Tersedia",
                icon = Icons.Outlined.CloudOff
            )
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier
                    .size(20.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor
                )
                Text(
                    text = weatherAlert.summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    modifier = Modifier.padding(top = 2.dp)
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
    val icon: ImageVector
)
