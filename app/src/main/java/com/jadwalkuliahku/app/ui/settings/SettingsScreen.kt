package com.jadwalkuliahku.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.EditLocation
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jadwalkuliahku.app.ui.components.AppLogo
import com.jadwalkuliahku.app.ui.components.DeleteAllCoursesDialog
import com.jadwalkuliahku.app.ui.components.TravelBufferSelector
import com.jadwalkuliahku.app.ui.components.rememberAppPermissionsState
import com.jadwalkuliahku.app.ui.theme.IndigoPrimary
import com.jadwalkuliahku.app.ui.theme.OutlineLight
import com.jadwalkuliahku.app.ui.theme.SapphireBlue
import com.jadwalkuliahku.app.ui.theme.SurfaceBgLight
import com.jadwalkuliahku.app.ui.theme.SurfaceCardLight
import com.jadwalkuliahku.app.ui.theme.SurfaceHighlightLight
import com.jadwalkuliahku.app.ui.theme.TextDisabledLight
import com.jadwalkuliahku.app.ui.theme.TextMutedLight
import com.jadwalkuliahku.app.ui.theme.TextPrimaryLight
import com.jadwalkuliahku.app.ui.theme.TextSecondaryLight
import com.jadwalkuliahku.app.ui.theme.WeatherLevel0Bg
import com.jadwalkuliahku.app.ui.theme.WeatherLevel0Border
import com.jadwalkuliahku.app.ui.theme.WeatherLevel0Text
import com.jadwalkuliahku.app.ui.theme.WeatherLevel2Bg
import com.jadwalkuliahku.app.ui.theme.WeatherLevel2Border
import com.jadwalkuliahku.app.ui.theme.WeatherLevel2Text

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionsState = rememberAppPermissionsState()

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedbackMessage()
        }
    }

    if (uiState.isChangeLocationDialogVisible) {
        ChangeLocationDialog(
            searchQuery = uiState.searchQuery,
            isSearching = uiState.isSearching,
            isDetectingLocation = uiState.isDetectingLocation,
            searchResults = uiState.searchResults,
            onQueryChanged = { viewModel.onSearchQueryChanged(it) },
            onDetectLocation = { viewModel.detectCurrentLocation() },
            onSelectCampus = { location, customName -> viewModel.selectNewCampus(location, customName) },
            onDismiss = { viewModel.dismissChangeLocationDialog() }
        )
    }

    if (uiState.isDeleteAllDialogVisible) {
        DeleteAllCoursesDialog(
            courseCount = uiState.totalCourseCount,
            onConfirm = { viewModel.confirmDeleteAllCourses() },
            onDismiss = { viewModel.dismissDeleteAllDialog() }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = SurfaceBgLight,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextPrimaryLight
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceBgLight
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(scrollState)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Section 1: Lokasi & Kampus
            PreferenceCategoryHeader(title = "LOKASI & KAMPUS")
            PreferenceGroupCard {
                val campus = uiState.campusPreferences
                val campusConfigured = campus.isConfigured

                PreferenceRow(
                    icon = Icons.Outlined.LocationOn,
                    title = if (campusConfigured) campus.campusName else "Lokasi Kampus Belum Diatur",
                    subtitle = if (campusConfigured) {
                        "Koordinat: ${campus.latitude}, ${campus.longitude}"
                    } else {
                        "Pilih kampus untuk prakiraan cuaca akurat"
                    },
                    trailing = {
                        OutlinedButton(
                            onClick = { viewModel.showChangeLocationDialog() },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, SapphireBlue),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditLocation,
                                contentDescription = null,
                                tint = SapphireBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ubah",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = SapphireBlue
                            )
                        }
                    },
                    onClick = { viewModel.showChangeLocationDialog() }
                )

                PreferenceDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SurfaceHighlightLight,
                            border = BorderStroke(1.dp, OutlineLight),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.AccessTime,
                                    contentDescription = null,
                                    tint = IndigoPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Estimasi Waktu Perjalanan",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimaryLight
                            )
                            Text(
                                text = "Waktu berangkat sebelum jam kuliah (${campus.travelBufferMinutes} menit)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryLight
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TravelBufferSelector(
                        selectedBuffer = campus.travelBufferMinutes,
                        onSelectBuffer = { viewModel.updateTravelBuffer(it) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 2: Pengingat & Alarm
            PreferenceCategoryHeader(title = "PENGINGAT & ALARM")
            PreferenceGroupCard {
                // Exact Alarm
                PreferenceRow(
                    icon = Icons.Outlined.Alarm,
                    title = "Alarm Presisi (AlarmManager)",
                    subtitle = if (permissionsState.isExactAlarmGranted) {
                        "Aktif • Jadwal kuliah memicu alarm tepat waktu"
                    } else {
                        "Belum Aktif • Diperlukan agar alarm tidak tertunda"
                    },
                    trailing = {
                        if (permissionsState.isExactAlarmGranted) {
                            StatusPill(label = "Aktif", isGranted = true)
                        } else {
                            OutlinedButton(
                                onClick = { permissionsState.openExactAlarmSettings() },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, SapphireBlue),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = "Buka Izin",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = SapphireBlue
                                )
                            }
                        }
                    }
                )

                PreferenceDivider()

                // Post Notifications
                PreferenceRow(
                    icon = Icons.Outlined.Notifications,
                    title = "Notifikasi Aplikasi",
                    subtitle = if (permissionsState.isNotificationGranted) {
                        "Aktif • Pengingat cuaca & jadwal kuliah diizinkan"
                    } else {
                        "Belum Aktif • Pemberitahuan sistem dinonaktifkan"
                    },
                    trailing = {
                        if (permissionsState.isNotificationGranted) {
                            StatusPill(label = "Aktif", isGranted = true)
                        } else {
                            OutlinedButton(
                                onClick = { permissionsState.openNotificationSettings() },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, SapphireBlue),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = "Buka Izin",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = SapphireBlue
                                )
                            }
                        }
                    }
                )

                PreferenceDivider()

                // Send test notification
                PreferenceRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Kirim Notifikasi Uji Coba",
                    subtitle = "Uji nada dering, getaran, dan saluran notifikasi",
                    trailing = {
                        OutlinedButton(
                            onClick = { viewModel.sendTestNotification() },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, OutlineLight),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = "Uji Coba",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = IndigoPrimary
                            )
                        }
                    },
                    onClick = { viewModel.sendTestNotification() }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 3: Sinkronisasi Cuaca
            PreferenceCategoryHeader(title = "SINKRONISASI CUACA")
            PreferenceGroupCard {
                PreferenceRow(
                    icon = Icons.Outlined.CloudSync,
                    title = "Pembaruan Cuaca Otomatis",
                    subtitle = "${uiState.lastSyncFormatted}\nOtomatis diperbarui tiap 3 jam melalui WorkManager",
                    trailing = {
                        Button(
                            onClick = { viewModel.triggerManualSync(force = false) },
                            enabled = !uiState.isSyncing,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IndigoPrimary,
                                contentColor = Color.White,
                                disabledContainerColor = SurfaceHighlightLight,
                                disabledContentColor = TextDisabledLight
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            if (uiState.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sinkron...",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sinkronkan",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section: Manajemen Data & Semester
            PreferenceCategoryHeader(title = "MANAJEMEN DATA & SEMESTER")
            PreferenceGroupCard {
                PreferenceRow(
                    icon = Icons.Outlined.DeleteSweep,
                    title = "Reset Jadwal Kuliah (Semester Baru)",
                    subtitle = if (uiState.totalCourseCount > 0) {
                        "Tersimpan ${uiState.totalCourseCount} mata kuliah. Hapus semua jadwal sekaligus saat pergantian semester."
                    } else {
                        "Tidak ada mata kuliah yang tersimpan."
                    },
                    trailing = {
                        OutlinedButton(
                            onClick = { viewModel.showDeleteAllDialog() },
                            enabled = uiState.totalCourseCount > 0,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.totalCourseCount > 0) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else OutlineLight
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                                disabledContentColor = TextDisabledLight
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Hapus Semua",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 4: Tentang Aplikasi
            PreferenceCategoryHeader(title = "TENTANG APLIKASI")
            PreferenceGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppLogo(size = 40.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "JadwalKuliahKu",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimaryLight
                        )
                        Text(
                            text = "Versi 1.0.0 • Local-First Native Android",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedLight
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SurfaceHighlightLight,
                        border = BorderStroke(1.dp, OutlineLight)
                    ) {
                        Text(
                            text = "v1.0.0",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = TextSecondaryLight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                PreferenceDivider()

                PreferenceRow(
                    icon = Icons.Outlined.Shield,
                    title = "Privasi & Sumber Data",
                    subtitle = "Data jadwal tersimpan secara lokal (Room & DataStore) tanpa pelacakan atau analitik pribadi. Cuaca bersumber dari Open-Meteo secara terbuka.",
                    trailing = null
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

@Composable
private fun PreferenceCategoryHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        ),
        color = SapphireBlue,
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun PreferenceGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardLight,
        border = BorderStroke(1.dp, OutlineLight)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun PreferenceRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(clickableModifier)
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = SurfaceHighlightLight,
            border = BorderStroke(1.dp, OutlineLight),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = if (trailing != null) 12.dp else 0.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = TextPrimaryLight
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryLight,
                    lineHeight = 18.sp
                )
            }
        }

        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
private fun PreferenceDivider(
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        color = OutlineLight,
        thickness = 1.dp,
        modifier = modifier.padding(start = 64.dp)
    )
}

@Composable
private fun StatusPill(
    label: String,
    isGranted: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isGranted) WeatherLevel0Bg else WeatherLevel2Bg
    val borderColor = if (isGranted) WeatherLevel0Border else WeatherLevel2Border
    val textColor = if (isGranted) WeatherLevel0Text else WeatherLevel2Text

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.defaultMinSize(minHeight = 32.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isGranted) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = textColor
            )
        }
    }
}
