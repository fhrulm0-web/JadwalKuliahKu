package com.jadwalkuliahku.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.model.CampusLocation
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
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
import kotlin.math.round

data class LocationSetupUiState(
    val query: String = "",
    val searchResults: List<CampusLocation> = emptyList(),
    val selectedLocation: CampusLocation? = null,
    val travelBufferMinutes: Int = 30,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val hasSearched: Boolean = false,
    val isSaved: Boolean = false
)

@OptIn(FlowPreview::class)
class LocationSetupViewModel(
    private val weatherRepository: WeatherRepository,
    private val campusPreferencesRepository: CampusPreferencesRepository,
    private val dispatchers: AppDispatchers = DefaultAppDispatchers()
) : ViewModel() {

    private val _uiState = MutableStateFlow(LocationSetupUiState())
    val uiState: StateFlow<LocationSetupUiState> = _uiState.asStateFlow()

    private val searchQueryFlow = MutableStateFlow("")

    init {
        viewModelScope.launch(dispatchers.default) {
            searchQueryFlow
                .debounce(400L)
                .distinctUntilChanged()
                .filter { it.trim().length >= 2 }
                .collect { debouncedQuery ->
                    performSearch(debouncedQuery.trim())
                }
        }
    }

    fun onQueryChanged(newQuery: String) {
        _uiState.update {
            it.copy(
                query = newQuery,
                errorMessage = null,
                searchResults = if (newQuery.trim().length < 2) emptyList() else it.searchResults,
                hasSearched = if (newQuery.trim().length < 2) false else it.hasSearched
            )
        }
        searchQueryFlow.value = newQuery
    }

    fun searchImmediately(query: String) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            viewModelScope.launch(dispatchers.io) {
                performSearch(trimmed)
            }
        }
    }

    private suspend fun performSearch(query: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        try {
            val result = weatherRepository.searchCampusLocation(query = query)
            if (result.isSuccess) {
                val results = result.getOrDefault(emptyList())
                _uiState.update {
                    it.copy(
                        searchResults = results,
                        isLoading = false,
                        hasSearched = true
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasSearched = true,
                        errorMessage = "Gagal memuat hasil pencarian lokasi. Periksa koneksi internet."
                    )
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            _uiState.update {
                it.copy(
                    isLoading = false,
                    hasSearched = true,
                    errorMessage = "Gagal memuat hasil pencarian lokasi. Periksa koneksi internet."
                )
            }
        }
    }

    fun onLocationSelected(location: CampusLocation) {
        _uiState.update { it.copy(selectedLocation = location) }
    }

    fun onTravelBufferChanged(minutes: Int) {
        _uiState.update { it.copy(travelBufferMinutes = minutes) }
    }

    fun saveCampusLocation() {
        val selected = _uiState.value.selectedLocation ?: return
        viewModelScope.launch(dispatchers.io) {
            val roundedLat = round(selected.latitude * 100.0) / 100.0
            val roundedLon = round(selected.longitude * 100.0) / 100.0
            campusPreferencesRepository.updateCampusLocation(
                name = selected.name,
                latitude = roundedLat,
                longitude = roundedLon
            )
            campusPreferencesRepository.updateTravelBuffer(_uiState.value.travelBufferMinutes)
            val nowMillis = System.currentTimeMillis()
            val fetchResult = weatherRepository.fetchAndCacheForecast(roundedLat, roundedLon)
            if (fetchResult.isSuccess) {
                campusPreferencesRepository.updateLastManualRefresh(nowMillis)
            }
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as JadwalKuliahApp
                val container = app.container
                LocationSetupViewModel(
                    weatherRepository = container.weatherRepository,
                    campusPreferencesRepository = container.campusPreferencesRepository,
                    dispatchers = container.dispatchers
                )
            }
        }
    }
}
