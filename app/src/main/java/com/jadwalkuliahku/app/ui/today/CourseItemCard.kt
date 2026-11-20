package com.jadwalkuliahku.app.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.ui.components.WeatherBadge
import com.jadwalkuliahku.app.ui.courseform.formatMinutesToTime
import com.jadwalkuliahku.app.ui.theme.IndigoPrimary
import com.jadwalkuliahku.app.ui.theme.OutlineLight
import com.jadwalkuliahku.app.ui.theme.SapphireBlue
import com.jadwalkuliahku.app.ui.theme.SurfaceCardLight
import com.jadwalkuliahku.app.ui.theme.SurfaceHighlightLight
import com.jadwalkuliahku.app.ui.theme.TextMutedLight
import com.jadwalkuliahku.app.ui.theme.TextPrimaryLight
import com.jadwalkuliahku.app.ui.theme.TextSecondaryLight

@Composable
fun CourseItemCard(
    course: Course,
    weatherAlert: WeatherAlert? = null,
    onCourseClick: (Course) -> Unit = {},
    onWeatherBadgeClick: ((WeatherAlert, Course) -> Unit)? = null,
    showActiveToggle: Boolean = false,
    onActiveToggle: ((Course, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val startTimeStr = formatMinutesToTime(course.startTimeMinutes)
    val endTimeStr = formatMinutesToTime(course.endTimeMinutes)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardLight,
        border = BorderStroke(1.dp, OutlineLight),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCourseClick(course) }
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header Row: Time pill and Weather badge / Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SurfaceHighlightLight,
                    border = BorderStroke(1.dp, OutlineLight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = SapphireBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "$startTimeStr - $endTimeStr",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimaryLight
                        )
                    }
                }

                if (showActiveToggle && onActiveToggle != null) {
                    Switch(
                        checked = course.isActive,
                        onCheckedChange = { onActiveToggle(course, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = IndigoPrimary,
                            checkedTrackColor = SapphireBlue.copy(alpha = 0.5f)
                        )
                    )
                } else {
                    Surface(
                        modifier = if (weatherAlert != null && onWeatherBadgeClick != null) {
                            Modifier.clickable { onWeatherBadgeClick(weatherAlert, course) }
                        } else Modifier,
                        color = androidx.compose.ui.graphics.Color.Transparent
                    ) {
                        WeatherBadge(
                            weatherAlert = weatherAlert,
                            isOfflineClass = course.isOfflineClass
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Course Name
            Text(
                text = course.courseName,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimaryLight
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Meta row: Room & Class Mode
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!course.room.isNullOrBlank()) {
                    Icon(
                        imageVector = Icons.Outlined.MeetingRoom,
                        contentDescription = null,
                        tint = TextSecondaryLight,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = course.room,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryLight
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Icon(
                    imageVector = if (course.isOfflineClass) Icons.Outlined.LocationOn else Icons.Outlined.Computer,
                    contentDescription = null,
                    tint = TextMutedLight,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (course.isOfflineClass) "Kuliah Luring" else "Kuliah Daring",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedLight
                )
            }
        }
    }
}
