package com.jadwalkuliahku.app.ui.courseform

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jadwalkuliahku.app.ui.theme.IndigoPrimary
import com.jadwalkuliahku.app.ui.theme.OutlineLight
import com.jadwalkuliahku.app.ui.theme.SapphireBlue
import com.jadwalkuliahku.app.ui.theme.SurfaceCardLight
import com.jadwalkuliahku.app.ui.theme.SurfaceHighlightLight
import com.jadwalkuliahku.app.ui.theme.TextMutedLight
import com.jadwalkuliahku.app.ui.theme.TextPrimaryLight
import com.jadwalkuliahku.app.ui.theme.TextSecondaryLight
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CourseFormScreen(
    viewModel: CourseFormViewModel,
    courseId: Int = 0,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    LaunchedEffect(courseId) {
        if (courseId > 0) {
            viewModel.loadCourse(courseId)
        }
    }

    LaunchedEffect(uiState.isSaved, uiState.isDeleted) {
        if (uiState.isSaved || uiState.isDeleted) {
            onNavigateBack()
        }
    }

    if (uiState.showConflictDialog) {
        ScheduleConflictDialog(
            conflictingCourses = uiState.conflictingCourses,
            onConfirm = { viewModel.onConfirmSaveDespiteConflict() },
            onDismiss = { viewModel.onDismissConflictDialog() }
        )
    }

    if (showStartTimePicker) {
        CourseTimePickerDialog(
            title = "Pilih Jam Masuk Kuliah",
            initialHour = uiState.startTimeMinutes / 60,
            initialMinute = uiState.startTimeMinutes % 60,
            onTimeSelected = { h, m ->
                viewModel.onStartTimeChanged(h * 60 + m)
                showStartTimePicker = false
            },
            onDismiss = { showStartTimePicker = false }
        )
    }

    if (showEndTimePicker) {
        CourseTimePickerDialog(
            title = "Pilih Jam Selesai Kuliah",
            initialHour = uiState.endTimeMinutes / 60,
            initialMinute = uiState.endTimeMinutes % 60,
            onTimeSelected = { h, m ->
                viewModel.onEndTimeChanged(h * 60 + m)
                showEndTimePicker = false
            },
            onDismiss = { showEndTimePicker = false }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (courseId > 0) "Edit Mata Kuliah" else "Tambah Mata Kuliah",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimaryLight
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali",
                            tint = TextPrimaryLight
                        )
                    }
                },
                actions = {
                    if (courseId > 0) {
                        IconButton(onClick = { viewModel.deleteCourse() }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Hapus Mata Kuliah",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceCardLight
                )
            )
        },
        bottomBar = {
            Surface(
                color = SurfaceCardLight,
                border = BorderStroke(1.dp, OutlineLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = { viewModel.onSaveClicked() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndigoPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            text = if (courseId > 0) "Perbarui Mata Kuliah" else "Simpan Mata Kuliah",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(4.dp)) }

            // Validation error banner if any
            if (uiState.validationError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.validationError ?: "",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Card 1: Informasi Dasar Mata Kuliah
            item {
                FormGroupCard(
                    icon = Icons.Outlined.Book,
                    title = "Informasi Mata Kuliah",
                    subtitle = "Identitas mata kuliah dan ruang belajar"
                ) {
                    Text(
                        text = "Nama Mata Kuliah *",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = uiState.courseName,
                        onValueChange = { viewModel.onCourseNameChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = {
                            Text(
                                text = "Contoh: Pemrograman Mobile",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMutedLight
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceHighlightLight,
                            unfocusedContainerColor = SurfaceHighlightLight,
                            focusedBorderColor = SapphireBlue,
                            unfocusedBorderColor = OutlineLight
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Ruangan (Opsional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = uiState.room,
                        onValueChange = { viewModel.onRoomChanged(it) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.MeetingRoom,
                                contentDescription = null,
                                tint = SapphireBlue
                            )
                        },
                        placeholder = {
                            Text(
                                text = "Contoh: Lab Komputer 2 / Gedung B 301",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMutedLight
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SurfaceHighlightLight,
                            unfocusedContainerColor = SurfaceHighlightLight,
                            focusedBorderColor = SapphireBlue,
                            unfocusedBorderColor = OutlineLight
                        ),
                        singleLine = true
                    )
                }
            }

            // Card 2: Jadwal & Waktu Kuliah
            item {
                FormGroupCard(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "Jadwal & Waktu Kuliah",
                    subtitle = "Pilih hari kuliah dan durasi perkuliahan"
                ) {
                    Text(
                        text = "Hari Kuliah",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val days = listOf(
                        1 to "Senin",
                        2 to "Selasa",
                        3 to "Rabu",
                        4 to "Kamis",
                        5 to "Jumat",
                        6 to "Sabtu",
                        7 to "Minggu"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        days.forEach { (dayNum, dayName) ->
                            val isSelected = uiState.dayOfWeek == dayNum
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.onDayOfWeekChanged(dayNum) },
                                label = {
                                    Text(
                                        text = dayName,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndigoPrimary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Jam Masuk & Selesai",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Start Time Selector
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceHighlightLight,
                            border = BorderStroke(1.dp, OutlineLight),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showStartTimePicker = true }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Jam Mulai",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedLight
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccessTime,
                                        contentDescription = null,
                                        tint = SapphireBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = formatMinutesToTime(uiState.startTimeMinutes),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryLight
                                    )
                                }
                            }
                        }

                        // End Time Selector
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceHighlightLight,
                            border = BorderStroke(1.dp, OutlineLight),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showEndTimePicker = true }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Jam Selesai",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedLight
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccessTime,
                                        contentDescription = null,
                                        tint = SapphireBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = formatMinutesToTime(uiState.endTimeMinutes),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimaryLight
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Duration and Interval Indicator
                    val durationMinutes = uiState.endTimeMinutes - uiState.startTimeMinutes
                    if (durationMinutes > 0) {
                        val hours = durationMinutes / 60
                        val mins = durationMinutes % 60
                        val durationText = buildString {
                            append("Durasi Kuliah: ")
                            if (hours > 0) append("$hours jam ")
                            if (mins > 0) append("$mins menit")
                            if (hours == 0 && mins == 0) append("0 menit")
                        }.trim()

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SapphireBlue.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, SapphireBlue.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccessTime,
                                    contentDescription = null,
                                    tint = SapphireBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = durationText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SapphireBlue
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Jam selesai harus lebih akhir dari jam mulai.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Card 3: Pengingat & Format Kelas
            item {
                FormGroupCard(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Pengingat & Kehadiran",
                    subtitle = "Konfigurasi alarm dan tipe kehadiran kelas"
                ) {
                    Text(
                        text = "Waktu Pengingat Sebelum Masuk",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimaryLight
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val offsets = listOf(15, 30, 45, 60)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        offsets.forEach { offset ->
                            val isSelected = uiState.reminderOffsetMinutes == offset
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.onReminderOffsetChanged(offset) },
                                label = {
                                    Text(
                                        text = "$offset mnt",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndigoPrimary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Class Format Toggle (Luring vs Daring)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceHighlightLight,
                        border = BorderStroke(1.dp, OutlineLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (uiState.isOfflineClass) SapphireBlue.copy(alpha = 0.15f) else IndigoPrimary.copy(alpha = 0.15f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isOfflineClass) Icons.Outlined.LocationOn else Icons.Outlined.Computer,
                                        contentDescription = null,
                                        tint = if (uiState.isOfflineClass) SapphireBlue else IndigoPrimary,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = if (uiState.isOfflineClass) "Kuliah Tatap Muka (Luring)" else "Kuliah Online (Daring)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimaryLight
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (uiState.isOfflineClass) "Evaluasi cuaca kampus dan buffer perjalanan aktif" else "Prakiraan cuaca opsional, fokus pada link/ruang virtual",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMutedLight
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Switch(
                                checked = uiState.isOfflineClass,
                                onCheckedChange = { viewModel.onClassTypeChanged(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = IndigoPrimary,
                                    checkedTrackColor = SapphireBlue.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun FormGroupCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardLight,
        border = BorderStroke(1.dp, OutlineLight)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceHighlightLight,
                    border = BorderStroke(1.dp, OutlineLight),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimaryLight
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCardLight,
            border = BorderStroke(1.dp, OutlineLight),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimaryLight,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(16.dp))

                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = SurfaceHighlightLight,
                        selectorColor = IndigoPrimary,
                        timeSelectorSelectedContainerColor = IndigoPrimary,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        timeSelectorUnselectedContainerColor = SurfaceHighlightLight,
                        timeSelectorUnselectedContentColor = TextPrimaryLight
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, OutlineLight)
                    ) {
                        Text(
                            text = "Batal",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimaryLight
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            onTimeSelected(timePickerState.hour, timePickerState.minute)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndigoPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Pilih",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

fun formatMinutesToTime(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return String.format(Locale.ROOT, "%02d:%02d", hours, minutes)
}
