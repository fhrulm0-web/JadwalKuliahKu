package com.jadwalkuliahku.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAssessment
import com.jadwalkuliahku.app.domain.model.WeatherEvaluator
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.domain.usecase.EvaluateWeatherAlertUseCase
import com.jadwalkuliahku.app.ui.util.IndonesianDayUtils
import com.jadwalkuliahku.app.ui.util.RelativeTimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CourseWithWeather(
    val course: Course,
    val weatherAlert: WeatherAlert?,
    val weatherAssessment: WeatherAssessment? = null,
    val hourlyForecasts: List<HourlyForecast> = emptyList()
)

data class TodayUiState(
    val campusName: String = "",
    val currentDateText: String = "",
    val travelBufferMinutes: Int = 30,
    val courses: List<CourseWithWeather> = emptyList(),
    val overallAlert: WeatherAlert? = null,
    val overallAssessment: WeatherAssessment? = null,
    val isRefreshing: Boolean = false,
    val refreshFeedbackMessage: String? = null,
    val lastSyncText: String = "",
    val hourlyForecasts: List<HourlyForecast> = emptyList()
)

class TodayViewModel(
    private val courseRepository: CourseRepository,
    private val weatherRepository: WeatherRepository,
    private val campusPreferencesRepository: CampusPreferencesRepository,
    private val evaluateWeatherAlertUseCase: EvaluateWeatherAlertUseCase,
    private val dispatchers: AppDispatchers = DefaultAppDispatchers(),
    private val clock: () -> ZonedDateTime = { ZonedDateTime.now() },
    private val tickerIntervalMillis: Long = 30_000L
) : ViewModel() {

    private val _uiState = MutableStateFlow(TodayUiState())
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null

    init {
        observeTodayData()
        checkAndAutoRefreshIfStale()
    }

    private fun observeTodayData() {
        viewModelScope.launch(dispatchers.default) {
            val initialNow = clock()
            val initialDateText = formatDateIndonesian(initialNow.toLocalDate())

            _uiState.update {
                it.copy(
                    currentDateText = initialDateText
                )
            }

            combine(
                campusPreferencesRepository.campusPreferencesFlow,
                courseRepository.getCoursesByDayFlow(initialNow.dayOfWeek.value),
                weatherRepository.getAllForecastsFlow(),
                weatherRepository.getCurrentWeatherFlow()
            ) { prefs, courses, forecasts, currentWeather ->
                val now = clock()
                val currentDate = now.toLocalDate()
                val todayIso = currentDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val dateText = formatDateIndonesian(currentDate)

                val sortedCourses = courses.sortedBy { it.startTimeMinutes }

                val coursesWithWeather = sortedCourses.map { course ->
                    val buffer = prefs.travelBufferMinutes
                    val startMin = (course.startTimeMinutes - buffer).coerceAtLeast(0)
                    val startHour = startMin / 60
                    val endHour = (course.endTimeMinutes / 60).coerceAtMost(23)

                    val startIso = String.format(Locale.US, "%sT%02d:00", todayIso, startHour)
                    val endIso = String.format(Locale.US, "%sT%02d:00", todayIso, endHour)

                    val matchingForecasts = forecasts.filter { it.timestampIso in startIso..endIso }
                    val alert = evaluateWeatherAlertUseCase(matchingForecasts, course.isOfflineClass)

                    // Map schedule start time (HH:00) to corresponding HourlyForecast
                    val courseStartHour = (course.startTimeMinutes / 60).coerceIn(0, 23)
                    val courseStartIso = String.format(Locale.US, "%sT%02d:00", todayIso, courseStartHour)
                    val hourlyForecast = forecasts.find { it.timestampIso == courseStartIso || it.timestampIso.startsWith(courseStartIso) }
                        ?: matchingForecasts.firstOrNull()

                    val assessment = if (hourlyForecast != null) {
                        WeatherEvaluator.evaluateHourlyClass(
                            tempC = hourlyForecast.temperatureC,
                            precipProb = hourlyForecast.precipitationProb,
                            weatherCode = hourlyForecast.weatherCode,
                            windKmh = hourlyForecast.windSpeedKmh
                        )
                    } else null

                    // Centered surrounding window of 5-6 hours around travel buffer and class hours
                    val travelStartHour = startHour
                    val classEndHour = endHour
                    val centerHour = (travelStartHour + classEndHour) / 2
                    val minHour = (centerHour - 2).coerceAtLeast(0)
                    val windowStartIso = String.format(Locale.US, "%sT%02d:00", todayIso, minHour)
                    val courseHourlyForecasts = forecasts.filter { it.timestampIso >= windowStartIso }.take(6)

                    CourseWithWeather(
                        course = course,
                        weatherAlert = alert,
                        weatherAssessment = assessment,
                        hourlyForecasts = courseHourlyForecasts
                    )
                }

                val todayForecasts = forecasts.filter { it.timestampIso.startsWith(todayIso) }
                val currentHourIso = String.format(Locale.US, "%sT%02d:00", todayIso, now.hour)
                val upcomingHourly = forecasts.filter { it.timestampIso >= currentHourIso }.take(12)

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

                val overallAssessment = if (currentWeather != null) {
                    WeatherEvaluator.evaluateCurrent(
                        tempC = currentWeather.temperatureC,
                        weatherCode = currentWeather.weatherCode,
                        windKmh = currentWeather.windSpeedKmh,
                        precipitationMm = currentWeather.precipitationMm
                    )
                } else {
                    val currentHourForecast = forecasts.find { it.timestampIso.startsWith(currentHourIso) }
                        ?: todayForecasts.firstOrNull()
                    if (currentHourForecast != null) {
                        WeatherEvaluator.evaluateCurrent(
                            tempC = currentHourForecast.temperatureC,
                            weatherCode = currentHourForecast.weatherCode,
                            windKmh = currentHourForecast.windSpeedKmh,
                            precipitationMm = currentHourForecast.precipitationMm
                        )
                    } else null
                }

                val lastSyncText = RelativeTimeFormatter.format(
                    prefs.lastManualRefreshMillis,
                    now.toInstant().toEpochMilli()
                )

                TodayUiState(
                    campusName = prefs.campusName,
                    currentDateText = dateText,
                    travelBufferMinutes = prefs.travelBufferMinutes,
                    courses = coursesWithWeather,
                    overallAlert = overallAlert,
                    overallAssessment = overallAssessment,
                    lastSyncText = lastSyncText,
                    hourlyForecasts = upcomingHourly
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
            val prefs = campusPreferencesRepository.campusPreferencesFlow.first()
            if (!prefs.isConfigured) {
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        refreshFeedbackMessage = "Lokasi kampus belum diatur."
                    )
                }
                return@launch
            }

            val cooldownMs = 5 * 60 * 1000L
            if ((nowMillis - prefs.lastManualRefreshMillis) < cooldownMs) {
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
        return IndonesianDayUtils.formatDateFull(date)
    }

    fun onResume() {
        updateLastSyncText()
        checkAndAutoRefreshIfStale()
        startFreshnessTicker()
    }

    fun onPause() {
        stopFreshnessTicker()
    }

    fun checkAndAutoRefreshIfStale() {
        viewModelScope.launch(dispatchers.io) {
            val nowMillis = clock().toInstant().toEpochMilli()
            val prefs = campusPreferencesRepository.campusPreferencesFlow.first()
            if (!prefs.isConfigured) return@launch

            val isCacheEmpty = !weatherRepository.hasForecasts()
            val isCacheStale = (nowMillis - prefs.lastManualRefreshMillis) >= STALE_CACHE_THRESHOLD_MILLIS
            val isCooldownElapsed = (nowMillis - prefs.lastManualRefreshMillis) >= MANUAL_REFRESH_COOLDOWN_MILLIS

            if (isCacheEmpty || (isCacheStale && isCooldownElapsed)) {
                refreshWeatherSilently(prefs.latitude, prefs.longitude, nowMillis)
            }
        }
    }

    private suspend fun refreshWeatherSilently(latitude: Double, longitude: Double, nowMillis: Long) {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true) }
        try {
            val result = weatherRepository.fetchAndCacheForecast(latitude, longitude)
            if (result.isSuccess) {
                campusPreferencesRepository.updateLastManualRefresh(nowMillis)
            }
        } catch (_: Exception) {
            // Silently ignore network failures to preserve offline experience
        } finally {
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun startFreshnessTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch(dispatchers.default) {
            while (isActive) {
                delay(tickerIntervalMillis)
                val prefs = campusPreferencesRepository.campusPreferencesFlow.first()
                val nowMillis = clock().toInstant().toEpochMilli()
                val updatedText = RelativeTimeFormatter.format(prefs.lastManualRefreshMillis, nowMillis)
                _uiState.update { current ->
                    if (current.lastSyncText != updatedText) {
                        current.copy(lastSyncText = updatedText)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun stopFreshnessTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    fun updateLastSyncText() {
        viewModelScope.launch(dispatchers.default) {
            val prefs = campusPreferencesRepository.campusPreferencesFlow.first()
            val nowMillis = clock().toInstant().toEpochMilli()
            val updatedText = RelativeTimeFormatter.format(prefs.lastManualRefreshMillis, nowMillis)
            _uiState.update { current ->
                if (current.lastSyncText != updatedText) {
                    current.copy(lastSyncText = updatedText)
                } else {
                    current
                }
            }
        }
    }

    companion object {
        const val STALE_CACHE_THRESHOLD_MILLIS = 60 * 60 * 1000L // 60 minutes
        const val MANUAL_REFRESH_COOLDOWN_MILLIS = 5 * 60 * 1000L // 5 minutes

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as JadwalKuliahApp
                val container = app.container
                TodayViewModel(
                    courseRepository = container.courseRepository,
                    weatherRepository = container.weatherRepository,
                    campusPreferencesRepository = container.campusPreferencesRepository,
                    evaluateWeatherAlertUseCase = container.evaluateWeatherAlertUseCase,
                    dispatchers = container.dispatchers
                )
            }
        }
    }
}
