package com.jadwalkuliahku.app.ui.importschedule

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.model.CourseCandidate
import com.jadwalkuliahku.app.domain.model.CourseExportPayload
import com.jadwalkuliahku.app.domain.model.toExportItem
import com.jadwalkuliahku.app.domain.parser.ScheduleDeduplicationEngine
import com.jadwalkuliahku.app.domain.parser.ScheduleOcrParser
import com.jadwalkuliahku.app.domain.parser.ScheduleTextParser
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.service.alarm.CourseAlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class ImportScheduleUiState(
    val selectedTab: Int = 0,
    val isProcessing: Boolean = false,
    val progressMessage: String? = null,
    val rawText: String = "",
    val candidates: List<CourseCandidate> = emptyList(),
    val mergedDuplicatesCount: Int = 0,
    val feedbackMessage: String? = null,
    val isImportSuccess: Boolean = false,
    val importedCount: Int = 0
)

class ImportScheduleViewModel(
    private val courseRepository: CourseRepository,
    private val alarmScheduler: CourseAlarmScheduler,
    private val textParser: ScheduleTextParser = ScheduleTextParser(),
    private val deduplicationEngine: ScheduleDeduplicationEngine = ScheduleDeduplicationEngine(),
    private val ocrParser: ScheduleOcrParser = ScheduleOcrParser(textParser),
    private val dispatchers: AppDispatchers = DefaultAppDispatchers()
) : ViewModel() {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val _uiState = MutableStateFlow(ImportScheduleUiState())
    val uiState: StateFlow<ImportScheduleUiState> = _uiState.asStateFlow()

    fun onTabSelected(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onRawTextChanged(text: String) {
        _uiState.update { it.copy(rawText = text) }
    }

    fun parseRawText() {
        val text = _uiState.value.rawText
        if (text.isBlank()) return

        viewModelScope.launch(dispatchers.default) {
            _uiState.update { it.copy(isProcessing = true, progressMessage = "Memproses teks jadwal...") }
            val extracted = textParser.parse(text)
            processAndApplyCandidates(extracted)
        }
    }

    fun processImageUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return

        viewModelScope.launch(dispatchers.default) {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    progressMessage = "Memproses 1 dari ${uris.size} tangkapan layar..."
                )
            }

            val allExtracted = mutableListOf<CourseCandidate>()
            uris.forEachIndexed { index, uri ->
                _uiState.update {
                    it.copy(progressMessage = "Memproses ${index + 1} dari ${uris.size} tangkapan layar...")
                }
                val extractedFromImage = ocrParser.parseFromImageUri(context, uri, sourceIndex = index)
                allExtracted.addAll(extractedFromImage)
            }

            processAndApplyCandidates(allExtracted)
        }
    }

    private suspend fun processAndApplyCandidates(extractedList: List<CourseCandidate>) {
        val deduplicated = deduplicationEngine.deduplicateAndMerge(extractedList)
        val duplicatesCount = (extractedList.size - deduplicated.size).coerceAtLeast(0)

        val existingCourses = courseRepository.getAllCoursesFlow().first()
        val checkedCandidates = deduplicated.map { candidate ->
            val conflict = existingCourses.find { existing ->
                existing.dayOfWeek == candidate.dayOfWeek &&
                        existing.startTimeMinutes < candidate.endTimeMinutes &&
                        candidate.startTimeMinutes < existing.endTimeMinutes
            }
            if (conflict != null) {
                candidate.copy(
                    hasDatabaseConflict = true,
                    conflictCourseName = conflict.courseName
                )
            } else {
                candidate
            }
        }

        _uiState.update {
            it.copy(
                isProcessing = false,
                progressMessage = null,
                candidates = checkedCandidates,
                mergedDuplicatesCount = duplicatesCount,
                feedbackMessage = if (checkedCandidates.isEmpty()) "Tidak ada mata kuliah yang terdeteksi." else null
            )
        }
    }

    fun toggleCandidateSelection(tempId: String) {
        _uiState.update { state ->
            val updated = state.candidates.map { candidate ->
                if (candidate.tempId == tempId) {
                    candidate.copy(isSelected = !candidate.isSelected)
                } else candidate
            }
            state.copy(candidates = updated)
        }
    }

    fun updateCandidate(updated: CourseCandidate) {
        _uiState.update { state ->
            val updatedList = state.candidates.map { candidate ->
                if (candidate.tempId == updated.tempId) updated else candidate
            }
            state.copy(candidates = updatedList)
        }
    }

    fun removeCandidate(tempId: String) {
        _uiState.update { state ->
            val updatedList = state.candidates.filterNot { it.tempId == tempId }
            state.copy(candidates = updatedList)
        }
    }

    fun addManualCandidate(candidate: CourseCandidate) {
        viewModelScope.launch(dispatchers.default) {
            val existingCourses = courseRepository.getAllCoursesFlow().first()
            val conflict = existingCourses.find { existing ->
                existing.dayOfWeek == candidate.dayOfWeek &&
                        existing.startTimeMinutes < candidate.endTimeMinutes &&
                        candidate.startTimeMinutes < existing.endTimeMinutes
            }
            val checked = if (conflict != null) {
                candidate.copy(
                    hasDatabaseConflict = true,
                    conflictCourseName = conflict.courseName
                )
            } else candidate

            _uiState.update { state ->
                state.copy(candidates = state.candidates + checked)
            }
        }
    }

    fun confirmImport() {
        val selectedCandidates = _uiState.value.candidates.filter { it.isSelected }
        if (selectedCandidates.isEmpty()) return

        viewModelScope.launch(dispatchers.io) {
            _uiState.update { it.copy(isProcessing = true, progressMessage = "Menyimpan jadwal...") }

            val coursesToInsert = selectedCandidates.map { it.toCourse() }
            courseRepository.insertCourses(coursesToInsert)

            val activeCourses = courseRepository.getActiveCourses()
            alarmScheduler.scheduleCourseAlarms(activeCourses)

            _uiState.update {
                it.copy(
                    isProcessing = false,
                    progressMessage = null,
                    isImportSuccess = true,
                    importedCount = selectedCandidates.size
                )
            }
        }
    }

    fun importFromJson(jsonString: String) {
        viewModelScope.launch(dispatchers.default) {
            try {
                _uiState.update { it.copy(isProcessing = true, progressMessage = "Membaca data file jadwal...") }
                val payload = json.decodeFromString<CourseExportPayload>(jsonString)
                val candidates = payload.courses.map { item ->
                    CourseCandidate(
                        courseName = item.courseName,
                        room = item.room,
                        dayOfWeek = item.dayOfWeek,
                        startTimeMinutes = item.startTimeMinutes,
                        endTimeMinutes = item.endTimeMinutes,
                        reminderOffsetMinutes = item.reminderOffsetMinutes,
                        isOfflineClass = item.isOfflineClass
                    )
                }
                processAndApplyCandidates(candidates)
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        progressMessage = null,
                        feedbackMessage = "Format file JSON tidak valid."
                    )
                }
            }
        }
    }

    suspend fun exportCurrentScheduleJson(campusName: String?): String {
        val courses = courseRepository.getActiveCourses()
        val payload = CourseExportPayload(
            campusName = campusName,
            courses = courses.map { it.toExportItem() }
        )
        return json.encodeToString(payload)
    }

    fun clearFeedbackMessage() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun resetImportState() {
        _uiState.update {
            ImportScheduleUiState()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as JadwalKuliahApp
                val container = app.container
                val textParser = ScheduleTextParser()
                ImportScheduleViewModel(
                    courseRepository = container.courseRepository,
                    alarmScheduler = container.courseAlarmScheduler,
                    textParser = textParser,
                    deduplicationEngine = ScheduleDeduplicationEngine(),
                    ocrParser = ScheduleOcrParser(textParser),
                    dispatchers = container.dispatchers
                )
            }
        }
    }
}
