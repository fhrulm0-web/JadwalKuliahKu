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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jadwalkuliahku.app.ui.theme.IndigoPrimary
import com.jadwalkuliahku.app.ui.theme.OutlineLight
import com.jadwalkuliahku.app.ui.theme.SapphireBlue
import com.jadwalkuliahku.app.ui.theme.SurfaceCardLight
import com.jadwalkuliahku.app.ui.theme.SurfaceHighlightLight
import com.jadwalkuliahku.app.ui.theme.TealSecondary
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

                    Spacer(modifier = Modifier.height(18.dp))

                    CourseTimeRangeSection(
                        startTimeMinutes = uiState.startTimeMinutes,
                        endTimeMinutes = uiState.endTimeMinutes,
                        onStartTimeClick = { showStartTimePicker = true },
                        onEndTimeClick = { showEndTimePicker = true },
                        onPresetClick = { presetMinutes ->
                            viewModel.applyDurationPreset(presetMinutes)
                        }
                    )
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

data class AcademicDurationPreset(
    val sks: Int,
    val durationMinutes: Int,
    val label: String,
    val description: String
)

val AcademicPresets = listOf(
    AcademicDurationPreset(sks = 1, durationMinutes = 50, label = "1 SKS", description = "50 mnt"),
    AcademicDurationPreset(sks = 2, durationMinutes = 100, label = "2 SKS", description = "100 mnt"),
    AcademicDurationPreset(sks = 3, durationMinutes = 150, label = "3 SKS", description = "150 mnt"),
    AcademicDurationPreset(sks = 4, durationMinutes = 200, label = "4 SKS", description = "200 mnt")
)

@Composable
private fun CourseTimeRangeSection(
    startTimeMinutes: Int,
    endTimeMinutes: Int,
    onStartTimeClick: () -> Unit,
    onEndTimeClick: () -> Unit,
    onPresetClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val durationMinutes = endTimeMinutes - startTimeMinutes
    val isInvalid = durationMinutes <= 0

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Jam Masuk & Selesai",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimaryLight
        )
        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceHighlightLight,
            border = BorderStroke(
                1.dp,
                if (isInvalid) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else OutlineLight
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // 1. Interactive Timeline Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Start Time Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCardLight,
                        border = BorderStroke(1.dp, OutlineLight),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .clickable(onClick = onStartTimeClick)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AccessTime,
                                    contentDescription = null,
                                    tint = SapphireBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "JAM MULAI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedLight,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatMinutesToTime(startTimeMinutes),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimaryLight
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Ketuk untuk atur",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = SapphireBlue
                            )
                        }
                    }

                    // Center Timeline Indicator & Duration Badge
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isInvalid) MaterialTheme.colorScheme.errorContainer else SapphireBlue.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue.copy(alpha = 0.25f)
                            )
                        ) {
                            Text(
                                text = if (durationMinutes > 0) formatShortDuration(durationMinutes) else "!",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // End Time Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCardLight,
                        border = BorderStroke(
                            1.dp,
                            if (isInvalid) MaterialTheme.colorScheme.error else OutlineLight
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .clickable(onClick = onEndTimeClick)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AccessTime,
                                    contentDescription = null,
                                    tint = if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "JAM SELESAI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isInvalid) MaterialTheme.colorScheme.error else TextMutedLight,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatMinutesToTime(endTimeMinutes),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isInvalid) MaterialTheme.colorScheme.error else TextPrimaryLight
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Ketuk untuk atur",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. Inline Guidance Banner
                if (!isInvalid) {
                    val sksLabel = getAcademicSksLabel(durationMinutes)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceCardLight,
                        border = BorderStroke(1.dp, OutlineLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = TealSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Total durasi: ${formatDurationText(durationMinutes)}${if (sksLabel != null) " • $sksLabel" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondaryLight
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Jam selesai harus setelah ${formatMinutesToTime(startTimeMinutes)}. Ketuk jam selesai atau pilih preset SKS di bawah.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Academic Preset Duration Chips
                Text(
                    text = "Preset Durasi SKS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondaryLight
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Atur jam selesai otomatis sesuai bobot SKS:",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = TextMutedLight
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AcademicPresets.forEach { preset ->
                        val isSelected = durationMinutes == preset.durationMinutes
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) IndigoPrimary else SurfaceCardLight,
                            border = BorderStroke(1.dp, if (isSelected) IndigoPrimary else OutlineLight),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { onPresetClick(preset.durationMinutes) }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else TextPrimaryLight
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else TextMutedLight
                                )
                            }
                        }
                    }
                }
            }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SurfaceHighlightLight,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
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
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimaryLight
                        )
                        Text(
                            text = "Format waktu 24 jam",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedLight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = SurfaceHighlightLight,
                        selectorColor = IndigoPrimary,
                        timeSelectorSelectedContainerColor = IndigoPrimary,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        timeSelectorUnselectedContainerColor = SurfaceHighlightLight,
                        timeSelectorUnselectedContentColor = TextPrimaryLight,
                        periodSelectorSelectedContainerColor = IndigoPrimary,
                        periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        periodSelectorUnselectedContainerColor = SurfaceHighlightLight,
                        periodSelectorUnselectedContentColor = TextSecondaryLight
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, OutlineLight),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Batal",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimaryLight
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = {
                            onTimeSelected(timePickerState.hour, timePickerState.minute)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndigoPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Pilih Waktu",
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

fun formatDurationText(durationMinutes: Int): String {
    if (durationMinutes <= 0) return "0 menit"
    val hours = durationMinutes / 60
    val mins = durationMinutes % 60
    return buildString {
        if (hours > 0) append("$hours jam ")
        if (mins > 0) append("$mins menit")
        if (hours == 0 && mins == 0) append("0 menit")
    }.trim()
}

fun formatShortDuration(durationMinutes: Int): String {
    if (durationMinutes <= 0) return "--"
    val hours = durationMinutes / 60
    val mins = durationMinutes % 60
    return if (hours > 0 && mins > 0) {
        "${hours}j ${mins}m"
    } else if (hours > 0) {
        "${hours} jam"
    } else {
        "$mins mnt"
    }
}

fun getAcademicSksLabel(durationMinutes: Int): String? {
    return when (durationMinutes) {
        50 -> "1 SKS"
        100 -> "2 SKS"
        150 -> "3 SKS"
        200 -> "4 SKS"
        else -> null
    }
}
