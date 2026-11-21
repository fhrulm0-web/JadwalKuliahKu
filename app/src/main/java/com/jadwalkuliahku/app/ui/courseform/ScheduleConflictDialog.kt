package com.jadwalkuliahku.app.ui.courseform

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.ui.theme.IndigoPrimary
import com.jadwalkuliahku.app.ui.theme.OutlineLight
import com.jadwalkuliahku.app.ui.theme.SurfaceCardLight
import com.jadwalkuliahku.app.ui.theme.SurfaceHighlightLight
import com.jadwalkuliahku.app.ui.theme.TextPrimaryLight
import com.jadwalkuliahku.app.ui.theme.TextSecondaryLight
import com.jadwalkuliahku.app.ui.theme.WeatherLevel1Bg
import com.jadwalkuliahku.app.ui.theme.WeatherLevel1Border
import com.jadwalkuliahku.app.ui.theme.WeatherLevel1Text
import com.jadwalkuliahku.app.ui.util.formatMinutesToTime

@Composable
fun ScheduleConflictDialog(
    conflictingCourses: List<Course>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        containerColor = SurfaceCardLight,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WeatherLevel1Bg,
                    border = BorderStroke(1.dp, WeatherLevel1Border),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = WeatherLevel1Text,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Jadwal Bentrok",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimaryLight
                    )
                    Text(
                        text = "Konflik Waktu Terdeteksi",
                        style = MaterialTheme.typography.bodySmall,
                        color = WeatherLevel1Text
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Waktu kuliah yang Anda pilih bertabrakan dengan mata kuliah aktif lain di hari yang sama:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryLight
                )
                Spacer(modifier = Modifier.height(14.dp))

                conflictingCourses.forEach { course ->
                    val startStr = formatMinutesToTime(course.startTimeMinutes)
                    val endStr = formatMinutesToTime(course.endTimeMinutes)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceHighlightLight,
                        border = BorderStroke(1.dp, OutlineLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = course.courseName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimaryLight
                                )
                                if (!course.room.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = course.room,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryLight
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = WeatherLevel1Bg,
                                border = BorderStroke(1.dp, WeatherLevel1Border)
                            ) {
                                Text(
                                    text = "$startStr - $endStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WeatherLevel1Text,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Pilih 'Tetap Simpan' jika memang ada dispensasi kelas ganda, atau 'Batal & Sesuaikan' untuk mengubah jam.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryLight
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IndigoPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Tetap Simpan",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, OutlineLight)
            ) {
                Text(
                    text = "Batal & Sesuaikan",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimaryLight
                )
            }
        }
    )
}
