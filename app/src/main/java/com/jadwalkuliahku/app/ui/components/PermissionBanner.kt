package com.jadwalkuliahku.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jadwalkuliahku.app.ui.theme.LocalWeatherColors

@Composable
fun PermissionBanner(
    modifier: Modifier = Modifier
) {
    val permissionsState = rememberAppPermissionsState()
    var isDismissed by rememberSaveable { mutableStateOf(false) }

    val isVisible = !isDismissed && (permissionsState.isExactAlarmMissing || permissionsState.isNotificationMissing)

    val config = when {
        permissionsState.isExactAlarmMissing -> {
            BannerActionConfig(
                title = "Izin Alarm Presisi Diperlukan",
                description = "Aktifkan izin alarm agar pengingat jadwal kuliah dan evaluasi cuaca berbunyi tepat waktu.",
                icon = Icons.Outlined.Alarm,
                action = { permissionsState.openExactAlarmSettings() }
            )
        }
        else -> {
            BannerActionConfig(
                title = "Izin Notifikasi Diperlukan",
                description = "Aktifkan izin notifikasi untuk menerima pengingat jadwal kuliah dan peringatan cuaca.",
                icon = Icons.Outlined.Notifications,
                action = { permissionsState.openNotificationSettings() }
            )
        }
    }

    val weatherColors = LocalWeatherColors.current

    AnimatedVisibility(
        visible = isVisible,
        enter = expandVertically(
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 180, easing = LinearOutSlowInEasing)
        ),
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)
        ),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = weatherColors.level1Bg,
            border = BorderStroke(1.dp, weatherColors.level1Border)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = config.icon,
                            contentDescription = null,
                            tint = weatherColors.level1Text,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = config.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = weatherColors.level1Text
                        )
                    }

                    IconButton(
                        onClick = { isDismissed = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Tutup Peringatan",
                            tint = weatherColors.level1Text.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = config.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = weatherColors.level1Text.copy(alpha = 0.9f)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = config.action,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = weatherColors.level1Text,
                            contentColor = weatherColors.level1Bg
                        ),
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 8.dp
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = "Buka Pengaturan",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

private data class BannerActionConfig(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val action: () -> Unit
)
