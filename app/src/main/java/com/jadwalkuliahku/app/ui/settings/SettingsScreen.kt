package com.jadwalkuliahku.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteSweep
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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)
        ) {

            // Section 1: Kampus & Cuaca
            SettingsCategoryHeader(title = "KAMPUS & CUACA")
            SettingsGroupCard {
                val campus = uiState.campusPreferences
                val campusConfigured = campus.isConfigured

                // Row 1: Lokasi Kampus
                SettingsRow(
                    icon = Icons.Outlined.LocationOn,
                    title = if (campusConfigured) campus.campusName else "Lokasi Kampus Belum Diatur",
                    subtitle = if (campusConfigured) {
                        "${campus.latitude}°, ${campus.longitude}°"
                    } else {
                        "Pilih kampus untuk prakiraan cuaca akurat"
                    },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Ubah",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = SapphireBlue
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = SapphireBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    onClick = { viewModel.showChangeLocationDialog() }
                )

                SettingsDivider()

                // Row 2: Estimasi Waktu Perjalanan
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Estimasi Waktu Perjalanan",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Pengingat alarm dipicu ${campus.travelBufferMinutes} menit sebelum kuliah dimulai",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TravelBufferSelector(
                        selectedBuffer = campus.travelBufferMinutes,
                        onSelectBuffer = { viewModel.updateTravelBuffer(it) }
                    )
                }

                SettingsDivider()

                // Row 3: Pembaruan Cuaca Otomatis
                SettingsRow(
                    icon = Icons.Outlined.CloudSync,
                    title = "Pembaruan Cuaca Otomatis",
                    subtitle = "${uiState.lastSyncFormatted}\nOtomatis per 3 jam melalui WorkManager",
                    trailing = {
                        Button(
                            onClick = { viewModel.triggerManualSync(force = false) },
                            enabled = !uiState.isSyncing,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IndigoPrimary,
                                contentColor = Color.White,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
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

            // Section 2: Notifikasi & Alarm
            SettingsCategoryHeader(title = "NOTIFIKASI & ALARM")
            SettingsGroupCard {
                // Exact Alarm
                SettingsRow(
                    icon = Icons.Outlined.Alarm,
                    title = "Alarm Presisi (AlarmManager)",
                    subtitle = if (permissionsState.isExactAlarmGranted) {
                        "Aktif • Jadwal kuliah memicu alarm tepat waktu"
                    } else {
                        "Belum Aktif • Diperlukan agar alarm tidak tertunda"
                    },
                    trailing = {
                        if (permissionsState.isExactAlarmGranted) {
                            SettingsStatusPill(label = "Aktif", isGranted = true)
                        } else {
                            SettingsActionButton(
                                label = "Buka Izin",
                                onClick = { permissionsState.openExactAlarmSettings() }
                            )
                        }
                    }
                )

                SettingsDivider()

                // Post Notifications
                SettingsRow(
                    icon = Icons.Outlined.Notifications,
                    title = "Notifikasi Aplikasi",
                    subtitle = if (permissionsState.isNotificationGranted) {
                        "Aktif • Pengingat cuaca & jadwal kuliah diizinkan"
                    } else {
                        "Belum Aktif • Pemberitahuan sistem dinonaktifkan"
                    },
                    trailing = {
                        if (permissionsState.isNotificationGranted) {
                            SettingsStatusPill(label = "Aktif", isGranted = true)
                        } else {
                            SettingsActionButton(
                                label = "Buka Izin",
                                onClick = { permissionsState.openNotificationSettings() }
                            )
                        }
                    }
                )

                SettingsDivider()

                // Send test notification
                SettingsRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Kirim Notifikasi Uji Coba",
                    subtitle = "Verifikasi nada dering, getaran, dan saluran notifikasi",
                    trailing = {
                        SettingsActionButton(
                            label = "Uji Coba",
                            onClick = { viewModel.sendTestNotification() },
                            color = IndigoPrimary
                        )
                    },
                    onClick = { viewModel.sendTestNotification() }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 3: Manajemen Data
            SettingsCategoryHeader(title = "MANAJEMEN DATA")
            SettingsGroupCard {
                SettingsRow(
                    icon = Icons.Outlined.DeleteSweep,
                    iconTint = if (uiState.totalCourseCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    title = "Reset Jadwal Kuliah (Semester Baru)",
                    subtitle = if (uiState.totalCourseCount > 0) {
                        "Tersimpan ${uiState.totalCourseCount} mata kuliah. Hapus semua data saat pergantian semester."
                    } else {
                        "Tidak ada mata kuliah yang tersimpan."
                    },
                    trailing = {
                        OutlinedButton(
                            onClick = { viewModel.showDeleteAllDialog() },
                            enabled = uiState.totalCourseCount > 0,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.totalCourseCount > 0) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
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
            SettingsCategoryHeader(title = "TENTANG APLIKASI")
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppLogo(size = 36.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "JadwalKuliahKu",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Versi 1.0.0 • Local-First Architecture",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "v1.0.0",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                SettingsDivider()

                SettingsRow(
                    icon = Icons.Outlined.Shield,
                    title = "Privasi & Sumber Data",
                    subtitle = "Data jadwal tersimpan 100% lokal di perangkat (Room & DataStore) tanpa pelacakan atau analitik pribadi. Cuaca bersumber dari Open-Meteo secara terbuka.",
                    trailing = null
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

@Composable
private fun SettingsCategoryHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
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
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = if (trailing != null) 12.dp else 0.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun SettingsDivider(
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        thickness = 1.dp,
        modifier = modifier.padding(start = 54.dp)
    )
}

@Composable
private fun SettingsStatusPill(
    label: String,
    isGranted: Boolean,
    modifier: Modifier = Modifier
) {
    val weatherColors = com.jadwalkuliahku.app.ui.theme.LocalWeatherColors.current
    val bgColor = if (isGranted) weatherColors.level0Bg else weatherColors.level2Bg
    val borderColor = if (isGranted) weatherColors.level0Border else weatherColors.level2Border
    val textColor = if (isGranted) weatherColors.level0Text else weatherColors.level2Text

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.defaultMinSize(minHeight = 32.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isGranted) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(13.dp)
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

@Composable
private fun SettingsActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = color
        )
    }
}
