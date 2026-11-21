package com.jadwalkuliahku.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.model.CampusLocation
import com.jadwalkuliahku.app.domain.model.CampusPreferences
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.service.notification.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SettingsUiState(
    val campusPreferences: CampusPreferences = CampusPreferences(),
    val isSearching: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<CampusLocation> = emptyList(),
    val isSyncing: Boolean = false,
    val lastSyncFormatted: String = "Belum pernah disinkronkan",
    val feedbackMessage: String? = null,
    val isChangeLocationDialogVisible: Boolean = false
)

class SettingsViewModel(
    private val campusPreferencesRepository: CampusPreferencesRepository,
    private val weatherRepository: WeatherRepository,
    private val notificationHelper: NotificationHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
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
    }

    fun updateTravelBuffer(minutes: Int) {
        viewModelScope.launch {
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
    }

    fun dismissChangeLocationDialog() {
        _uiState.update {
            it.copy(
                isChangeLocationDialogVisible = false,
                searchQuery = "",
                searchResults = emptyList()
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()

        if (query.trim().length < 3) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }

        searchJob = viewModelScope.launch {
            delay(400) // Debounce
            _uiState.update { it.copy(isSearching = true) }
            try {
                val result = weatherRepository.searchCampusLocation(query = query.trim())
                if (result.isSuccess) {
                    _uiState.update {
                        it.copy(
                            searchResults = result.getOrDefault(emptyList()),
                            isSearching = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            searchResults = emptyList(),
                            isSearching = false
                        )
                    }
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
    }

    fun selectNewCampus(result: CampusLocation) {
        val campusName = result.name
        val lat = (Math.round(result.latitude * 100.0) / 100.0)
        val lon = (Math.round(result.longitude * 100.0) / 100.0)

        viewModelScope.launch {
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

        viewModelScope.launch {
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

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as JadwalKuliahApp)
                val container = application.container
                SettingsViewModel(
                    campusPreferencesRepository = container.campusPreferencesRepository,
                    weatherRepository = container.weatherRepository,
                    notificationHelper = container.notificationHelper
                )
            }
        }
    }
}
