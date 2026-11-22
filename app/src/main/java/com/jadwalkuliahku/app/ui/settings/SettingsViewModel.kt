package com.jadwalkuliahku.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.core.location.LocationSearchHelper
import com.jadwalkuliahku.app.domain.model.CampusLocation
import com.jadwalkuliahku.app.domain.model.CampusPreferences
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.domain.usecase.DeleteAllCoursesUseCase
import com.jadwalkuliahku.app.service.notification.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

data class SettingsUiState(
    val campusPreferences: CampusPreferences = CampusPreferences(),
    val isSearching: Boolean = false,
    val isDetectingLocation: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<CampusLocation> = emptyList(),
    val isSyncing: Boolean = false,
    val lastSyncFormatted: String = "Belum pernah disinkronkan",
    val feedbackMessage: String? = null,
    val isChangeLocationDialogVisible: Boolean = false,
    val totalCourseCount: Int = 0,
    val isDeleteAllDialogVisible: Boolean = false
)

@OptIn(FlowPreview::class)
class SettingsViewModel(
    private val campusPreferencesRepository: CampusPreferencesRepository,
    private val weatherRepository: WeatherRepository,
    private val notificationHelper: NotificationHelper,
    private val courseRepository: CourseRepository? = null,
    private val deleteAllCoursesUseCase: DeleteAllCoursesUseCase? = null,
    private val locationSearchHelper: LocationSearchHelper? = null,
    private val deviceLocationProvider: com.jadwalkuliahku.app.core.location.DeviceLocationProvider? = null,
    private val dispatchers: AppDispatchers = DefaultAppDispatchers()
) : ViewModel() {

    constructor(
        campusPreferencesRepository: CampusPreferencesRepository,
        weatherRepository: WeatherRepository,
        notificationHelper: NotificationHelper,
        dispatchers: AppDispatchers
    ) : this(
        campusPreferencesRepository = campusPreferencesRepository,
        weatherRepository = weatherRepository,
        notificationHelper = notificationHelper,
        courseRepository = null,
        deleteAllCoursesUseCase = null,
        locationSearchHelper = null,
        deviceLocationProvider = null,
        dispatchers = dispatchers
    )

    constructor(
        campusPreferencesRepository: CampusPreferencesRepository,
        weatherRepository: WeatherRepository,
        notificationHelper: NotificationHelper,
        locationSearchHelper: LocationSearchHelper?,
        dispatchers: AppDispatchers
    ) : this(
        campusPreferencesRepository = campusPreferencesRepository,
        weatherRepository = weatherRepository,
        notificationHelper = notificationHelper,
        courseRepository = null,
        deleteAllCoursesUseCase = null,
        locationSearchHelper = locationSearchHelper,
        deviceLocationProvider = null,
        dispatchers = dispatchers
    )

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val searchQueryFlow = MutableStateFlow("")

    init {
        viewModelScope.launch(dispatchers.default) {
            campusPreferencesRepository.campusPreferencesFlow.collect { prefs ->
                val syncFormatted = if (prefs.lastManualRefreshMillis > 0L) {
                    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
                    "Sinkronisasi Terakhir: " + sdf.format(Date(prefs.lastManualRefreshMillis))
                } else {
                    "Belum pernah disinkronkan"
                }

                _uiState.update { current ->
                    current.copy(
                        campusPreferences = prefs,
                        lastSyncFormatted = syncFormatted
                    )
                }
            }
        }

        viewModelScope.launch(dispatchers.default) {
            searchQueryFlow
                .debounce(400L)
                .filter { it.trim().length >= 2 }
                .collect { debouncedQuery ->
                    performSearch(debouncedQuery.trim())
                }
        }

        if (courseRepository != null) {
            viewModelScope.launch(dispatchers.default) {
                courseRepository.getAllCoursesFlow().collect { courses ->
                    _uiState.update { it.copy(totalCourseCount = courses.size) }
                }
            }
        }
    }

    fun updateTravelBuffer(minutes: Int) {
        viewModelScope.launch(dispatchers.io) {
            campusPreferencesRepository.updateTravelBuffer(minutes)
            _uiState.update { it.copy(feedbackMessage = "Estimasi perjalanan diubah menjadi $minutes menit.") }
        }
    }

    fun showChangeLocationDialog() {
        _uiState.update {
            it.copy(
                isChangeLocationDialogVisible = true,
                searchQuery = "",
                searchResults = emptyList()
            )
        }
        searchQueryFlow.value = ""
    }

    fun dismissChangeLocationDialog() {
        _uiState.update {
            it.copy(
                isChangeLocationDialogVisible = false,
                searchQuery = "",
                searchResults = emptyList()
            )
        }
        searchQueryFlow.value = ""
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchResults = if (query.trim().length < 2) emptyList() else it.searchResults,
                isSearching = false
            )
        }
        searchQueryFlow.value = query
    }

    private suspend fun performSearch(query: String) {
        _uiState.update { it.copy(isSearching = true) }
        try {
            val results = if (locationSearchHelper != null) {
                locationSearchHelper.search(query)
            } else {
                val result = weatherRepository.searchCampusLocation(query = query)
                result.getOrDefault(emptyList())
            }
            _uiState.update {
                it.copy(
                    searchResults = results,
                    isSearching = false
                )
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            _uiState.update {
                it.copy(
                    searchResults = emptyList(),
                    isSearching = false
                )
            }
        }
    }

    fun detectCurrentLocation() {
        val provider = deviceLocationProvider ?: return
        viewModelScope.launch(dispatchers.io) {
            _uiState.update { it.copy(isDetectingLocation = true) }
            val coords = provider.getCurrentLocation()
            if (coords != null) {
                val (lat, lon) = coords
                val resolved = locationSearchHelper?.resolveLocationFromCoordinates(lat, lon)
                val detected = resolved ?: CampusLocation(
                    id = System.currentTimeMillis(),
                    name = "Kampus Saya",
                    latitude = lat,
                    longitude = lon,
                    subLabel = String.format(Locale.US, "GPS: %.4f, %.4f", lat, lon)
                )
                _uiState.update {
                    it.copy(
                        isDetectingLocation = false,
                        searchResults = listOf(detected)
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isDetectingLocation = false,
                        feedbackMessage = "Tidak dapat mendeteksi lokasi GPS. Pastikan GPS aktif dan izin diberikan."
                    )
                }
            }
        }
    }

    fun selectNewCampus(result: CampusLocation, customName: String? = null) {
        val campusName = customName?.trim()?.ifEmpty { result.name } ?: result.name
        val lat = round(result.latitude * 100.0) / 100.0
        val lon = round(result.longitude * 100.0) / 100.0

        viewModelScope.launch(dispatchers.io) {
            campusPreferencesRepository.updateCampusLocation(campusName, lat, lon)
            _uiState.update {
                it.copy(
                    campusPreferences = it.campusPreferences.copy(
                        campusName = campusName,
                        latitude = lat,
                        longitude = lon
                    ),
                    isChangeLocationDialogVisible = false,
                    feedbackMessage = "Lokasi kampus berhasil diubah ke $campusName."
                )
            }
            triggerManualSync(force = true)
        }
    }

    fun triggerManualSync(force: Boolean = false) {
        val prefs = _uiState.value.campusPreferences
        if (!prefs.isConfigured) {
            _uiState.update { it.copy(feedbackMessage = "Lokasi kampus belum diatur.") }
            return
        }

        val now = System.currentTimeMillis()
        val cooldownMs = 5 * 60 * 1000L
        if (!force && (now - prefs.lastManualRefreshMillis) < cooldownMs) {
            val remainingSec = ((cooldownMs - (now - prefs.lastManualRefreshMillis)) / 1000).toInt()
            val remainingMin = (remainingSec / 60) + 1
            _uiState.update { it.copy(feedbackMessage = "Sinkronisasi baru saja dilakukan. Tunggu $remainingMin menit untuk menyinkronkan kembali.") }
            return
        }

        viewModelScope.launch(dispatchers.io) {
            _uiState.update { it.copy(isSyncing = true) }
            try {
                val result = weatherRepository.fetchAndCacheForecast(prefs.latitude, prefs.longitude)
                if (result.isSuccess) {
                    campusPreferencesRepository.updateLastManualRefresh(now)
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            feedbackMessage = "Prakiraan cuaca berhasil diperbarui."
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            feedbackMessage = "Gagal menyinkronkan cuaca. Pastikan koneksi internet aktif."
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        feedbackMessage = "Gagal menyinkronkan cuaca. Pastikan koneksi internet aktif."
                    )
                }
            }
        }
    }

    fun sendTestNotification() {
        notificationHelper.showTestNotification(
            title = "JadwalKuliahKu: Uji Coba Pengingat",
            message = "[Uji Coba] Saluran notifikasi dan alarm berfungsi dengan baik. Prakiraan cuaca siap disinkronkan."
        )
        _uiState.update { it.copy(feedbackMessage = "Notifikasi uji coba telah dikirim.") }
    }

    fun clearFeedbackMessage() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun showDeleteAllDialog() {
        _uiState.update { it.copy(isDeleteAllDialogVisible = true) }
    }

    fun dismissDeleteAllDialog() {
        _uiState.update { it.copy(isDeleteAllDialogVisible = false) }
    }

    fun confirmDeleteAllCourses() {
        val useCase = deleteAllCoursesUseCase ?: return
        viewModelScope.launch(dispatchers.io) {
            val deletedCount = useCase()
            _uiState.update {
                it.copy(
                    isDeleteAllDialogVisible = false,
                    feedbackMessage = "Semua mata kuliah ($deletedCount) berhasil dihapus."
                )
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as JadwalKuliahApp)
                val container = application.container
                SettingsViewModel(
                    campusPreferencesRepository = container.campusPreferencesRepository,
                    weatherRepository = container.weatherRepository,
                    notificationHelper = container.notificationHelper,
                    courseRepository = container.courseRepository,
                    deleteAllCoursesUseCase = container.deleteAllCoursesUseCase,
                    locationSearchHelper = container.locationSearchHelper,
                    deviceLocationProvider = container.deviceLocationProvider,
                    dispatchers = container.dispatchers
                )
            }
        }
    }
}
