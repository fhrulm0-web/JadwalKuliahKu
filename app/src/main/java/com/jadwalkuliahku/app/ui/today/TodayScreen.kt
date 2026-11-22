package com.jadwalkuliahku.app.ui.today

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.ui.components.AlertBanner
import com.jadwalkuliahku.app.ui.components.PermissionBanner
import com.jadwalkuliahku.app.ui.components.WeatherAlertBottomSheet
import com.jadwalkuliahku.app.ui.theme.IndigoPrimary
import com.jadwalkuliahku.app.ui.theme.OutlineLight
import com.jadwalkuliahku.app.ui.theme.SapphireBlue
import com.jadwalkuliahku.app.ui.theme.SurfaceCardLight
import com.jadwalkuliahku.app.ui.theme.SurfaceHighlightLight
import com.jadwalkuliahku.app.ui.theme.TextMutedLight
import com.jadwalkuliahku.app.ui.theme.TextPrimaryLight
import com.jadwalkuliahku.app.ui.theme.TextSecondaryLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onNavigateToCourseForm: (courseId: Int) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onResume()
                Lifecycle.Event.ON_PAUSE -> viewModel.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var showWeatherSheet by remember { mutableStateOf(false) }
    var selectedWeatherAlert by remember { mutableStateOf<WeatherAlert?>(null) }
    var selectedCourseName by remember { mutableStateOf<String?>(null) }
    var selectedHourlyForecasts by remember { mutableStateOf<List<HourlyForecast>>(emptyList()) }

    LaunchedEffect(uiState.refreshFeedbackMessage) {
        val msg = uiState.refreshFeedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedbackMessage()
        }
    }

    if (showWeatherSheet && selectedWeatherAlert != null) {
        WeatherAlertBottomSheet(
            alert = selectedWeatherAlert!!,
            campusName = uiState.campusName,
            courseName = selectedCourseName,
            travelBufferMinutes = uiState.travelBufferMinutes,
            hourlyForecasts = selectedHourlyForecasts.ifEmpty { selectedWeatherAlert?.hourlyForecasts.orEmpty() },
            onDismiss = {
                showWeatherSheet = false
                selectedWeatherAlert = null
                selectedCourseName = null
                selectedHourlyForecasts = emptyList()
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = IndigoPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = uiState.campusName.ifBlank { "Kampus Belum Diatur" },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimaryLight
                            )
                        }
                        if (uiState.lastSyncText.isNotBlank()) {
                            Text(
                                text = uiState.lastSyncText,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedLight
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshWeather() },
                        enabled = !uiState.isRefreshing
                    ) {
                        if (uiState.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = SapphireBlue
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Perbarui Cuaca",
                                tint = TextPrimaryLight
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceCardLight
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToCourseForm(0) },
                containerColor = IndigoPrimary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Tambah Mata Kuliah"
                )
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refreshWeather() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }

                // Date Hero Header
                item {
                    Text(
                        text = uiState.currentDateText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimaryLight
                    )
                }

                // Permission Warning Banner
                item {
                    PermissionBanner()
                }

                // Overall Weather Alert Banner (Clickable to open Screen 5B Bottom Sheet)
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedWeatherAlert = uiState.overallAlert
                                selectedCourseName = null
                                selectedHourlyForecasts = uiState.hourlyForecasts
                                showWeatherSheet = true
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = androidx.compose.ui.graphics.Color.Transparent
                    ) {
                        AlertBanner(
                            weatherAlert = uiState.overallAlert,
                            weatherAssessment = uiState.overallAssessment
                        )
                    }
                }

                // Section Title: Courses for today
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Jadwal Hari Ini",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimaryLight
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceHighlightLight,
                            border = BorderStroke(1.dp, OutlineLight)
                        ) {
                            Text(
                                text = "${uiState.courses.size} Kuliah",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondaryLight,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Empty state or Course list
                if (uiState.courses.isEmpty()) {
                    item {
                        TodayEmptyCard(onAddCourseClick = { onNavigateToCourseForm(0) })
                    }
                } else {
                    items(uiState.courses, key = { it.course.id }) { item ->
                        CourseItemCard(
                            course = item.course,
                            weatherAlert = item.weatherAlert,
                            weatherAssessment = item.weatherAssessment,
                            onCourseClick = { onNavigateToCourseForm(item.course.id) },
                            onWeatherBadgeClick = { alert, c ->
                                selectedWeatherAlert = alert
                                selectedCourseName = c.courseName
                                selectedHourlyForecasts = item.hourlyForecasts.ifEmpty { alert.hourlyForecasts }
                                showWeatherSheet = true
                            },
                            modifier = Modifier.animateItem(
                                placementSpec = spring(
                                    stiffness = Spring.StiffnessMediumLow,
                                    dampingRatio = Spring.DampingRatioNoBouncy
                                )
                            )
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun TodayEmptyCard(
    onAddCourseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCardLight,
        border = BorderStroke(1.dp, OutlineLight)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceHighlightLight,
                border = BorderStroke(1.dp, OutlineLight),
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = TextMutedLight,
                    modifier = Modifier
                        .padding(14.dp)
                        .size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Tidak Ada Kuliah Hari Ini",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimaryLight
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Nikmati hari bebas kuliah Anda atau tambahkan jadwal kuliah pengganti.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMutedLight,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onAddCourseClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IndigoPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tambah Jadwal Kuliah",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
