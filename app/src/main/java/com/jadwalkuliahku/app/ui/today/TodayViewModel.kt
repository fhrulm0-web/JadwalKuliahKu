package com.jadwalkuliahku.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.core.datastore.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.domain.usecase.EvaluateWeatherAlertUseCase
import com.jadwalkuliahku.app.service.worker.SyncScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CourseWithWeather(
    val course: Course,
    val weatherAlert: WeatherAlert?
)

data class TodayUiState(
    val campusName: String = "",
    val currentDateText: String = "",
    val dayOfWeek: Int = 1,
    val travelBufferMinutes: Int = 30,
    val courses: List<CourseWithWeather> = emptyList(),
    val overallAlert: WeatherAlert? = null,
    val isRefreshing: Boolean = false,
    val refreshFeedbackMessage: String? = null,
    val lastSyncText: String = "",
    val isLoading: Boolean = false
)

class TodayViewModel(
    private val courseRepository: CourseRepository,
    private val weatherRepository: WeatherRepository,
    private val campusPreferencesRepository: CampusPreferencesRepository,
    private val evaluateWeatherAlertUseCase: EvaluateWeatherAlertUseCase,
    private val syncScheduler: SyncScheduler,
    private val dispatchers: AppDispatchers = DefaultAppDispatchers(),
    private val clock: () -> ZonedDateTime = { ZonedDateTime.now() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(TodayUiState())
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    init {
        observeTodayData()
        autoFetchIfEmpty()
    }

    private fun autoFetchIfEmpty() {
        viewModelScope.launch(dispatchers.io) {
            val prefs = campusPreferencesRepository.campusPreferencesFlow.first()
            if (prefs.isConfigured) {
                val cached = weatherRepository.getAllForecasts()
                if (cached.isEmpty()) {
                    val result = weatherRepository.fetchAndCacheForecast(prefs.latitude, prefs.longitude)
                    if (result.isSuccess) {
                        campusPreferencesRepository.updateLastManualRefresh(System.currentTimeMillis())
                    }
                }
            }
        }
    }

    private fun observeTodayData() {
        viewModelScope.launch(dispatchers.default) {
            val now = clock()
            val dayOfWeek = now.dayOfWeek.value
            val dateText = formatDateIndonesian(now.toLocalDate())

            _uiState.update {
                it.copy(
                    currentDateText = dateText,
                    dayOfWeek = dayOfWeek,
                    isLoading = true
                )
            }

            combine(
                campusPreferencesRepository.campusPreferencesFlow,
                courseRepository.getCoursesByDayFlow(dayOfWeek),
                weatherRepository.getAllForecastsFlow(),
                weatherRepository.getCurrentWeatherFlow()
            ) { prefs, courses, forecasts, currentWeather ->
                val sortedCourses = courses.sortedBy { it.startTimeMinutes }
                val todayIso = now.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)

                val coursesWithWeather = sortedCourses.map { course ->
                    val buffer = prefs.travelBufferMinutes
                    val startMin = (course.startTimeMinutes - buffer).coerceAtLeast(0)
                    val startHour = startMin / 60
                    val endHour = (course.endTimeMinutes / 60).coerceAtMost(23)

                    val startIso = String.format(Locale.US, "%sT%02d:00", todayIso, startHour)
                    val endIso = String.format(Locale.US, "%sT%02d:00", todayIso, endHour)

                    val matchingForecasts = forecasts.filter { it.timestampIso in startIso..endIso }
                    val alert = evaluateWeatherAlertUseCase(matchingForecasts, course.isOfflineClass)
                    CourseWithWeather(course = course, weatherAlert = alert)
                }

                val todayForecasts = forecasts.filter { it.timestampIso.startsWith(todayIso) }
                val currentHourIso = String.format(Locale.US, "%sT%02d:00", todayIso, now.hour)

                val overallAlert = if (currentWeather != null) {
                    evaluateWeatherAlertUseCase.evaluateCurrentWeather(
                        currentWeather = currentWeather,
                        currentTimeMillis = now.toInstant().toEpochMilli(),
                        hourlyForecasts = todayForecasts
                    )
                } else {
                    val currentHourForecasts = forecasts.filter { it.timestampIso.startsWith(currentHourIso) }
                    if (currentHourForecasts.isNotEmpty()) {
                        evaluateWeatherAlertUseCase(
                            cachedForecasts = currentHourForecasts,
                            isOfflineClass = true,
                            currentTimeMillis = now.toInstant().toEpochMilli()
                        )
                    } else if (todayForecasts.isNotEmpty()) {
                        evaluateWeatherAlertUseCase(
                            cachedForecasts = todayForecasts,
                            isOfflineClass = true,
                            currentTimeMillis = now.toInstant().toEpochMilli()
                        )
                    } else {
                        evaluateWeatherAlertUseCase(
                            cachedForecasts = emptyList(),
                            isOfflineClass = true,
                            currentTimeMillis = now.toInstant().toEpochMilli()
                        )
                    }
                }

                val lastSyncText = formatLastSync(prefs.lastManualRefreshMillis)

                TodayUiState(
                    campusName = prefs.campusName,
                    currentDateText = dateText,
                    dayOfWeek = dayOfWeek,
                    travelBufferMinutes = prefs.travelBufferMinutes,
                    courses = coursesWithWeather,
                    overallAlert = overallAlert,
                    lastSyncText = lastSyncText,
                    isLoading = false
                )
            }.collect { newState ->
                _uiState.update { current ->
                    newState.copy(
                        isRefreshing = current.isRefreshing,
                        refreshFeedbackMessage = current.refreshFeedbackMessage
                    )
                }
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch(dispatchers.io) {
            val nowMillis = System.currentTimeMillis()
            val enqueued = syncScheduler.triggerManualSync(currentTimeMillis = nowMillis)

            if (!enqueued) {
                _uiState.update {
                    it.copy(refreshFeedbackMessage = "Pembaruan cuaca dibatasi tiap 5 menit.")
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isRefreshing = true,
                    refreshFeedbackMessage = "Memperbarui prakiraan cuaca..."
                )
            }

            try {
                val prefs = campusPreferencesRepository.campusPreferencesFlow.first()
                if (prefs.isConfigured) {
                    val result = weatherRepository.fetchAndCacheForecast(prefs.latitude, prefs.longitude)
                    if (result.isSuccess) {
                        campusPreferencesRepository.updateLastManualRefresh(nowMillis)
                        _uiState.update {
                            it.copy(
                                isRefreshing = false,
                                refreshFeedbackMessage = "Prakiraan cuaca berhasil diperbarui."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isRefreshing = false,
                                refreshFeedbackMessage = "Gagal memperbarui cuaca. Periksa koneksi internet."
                            )
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            refreshFeedbackMessage = "Lokasi kampus belum diatur."
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        refreshFeedbackMessage = "Gagal memperbarui cuaca. Periksa koneksi internet."
                    )
                }
            }
        }
    }

    fun clearFeedbackMessage() {
        _uiState.update { it.copy(refreshFeedbackMessage = null) }
    }

    private fun formatDateIndonesian(date: LocalDate): String {
        val days = arrayOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
        val months = arrayOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
        val dayName = days[date.dayOfWeek.value - 1]
        val monthName = months[date.monthValue - 1]
        return "$dayName, ${date.dayOfMonth} $monthName ${date.year}"
    }

    private fun formatLastSync(lastSyncMillis: Long): String {
        if (lastSyncMillis <= 0L) return "Belum sinkron"
        val diffMinutes = (System.currentTimeMillis() - lastSyncMillis) / (60 * 1000)
        return when {
            diffMinutes < 1 -> "Pembaruan: Baru saja"
            diffMinutes < 60 -> "Pembaruan: $diffMinutes mnt lalu"
            else -> "Pembaruan: ${diffMinutes / 60} jam lalu"
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as JadwalKuliahApp
                val container = app.container
                TodayViewModel(
                    courseRepository = container.courseRepository,
                    weatherRepository = container.weatherRepository,
                    campusPreferencesRepository = container.campusPreferencesRepository,
                    evaluateWeatherAlertUseCase = container.evaluateWeatherAlertUseCase,
                    syncScheduler = container.syncScheduler,
                    dispatchers = container.dispatchers
                )
            }
        }
    }
}
