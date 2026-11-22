# Task List: JadwalKuliahKu MVP

## Phase 1: Project Setup & Core Platform

### Task 1: Initialize Gradle build configuration and Version Catalog
**Description:** Configure root and app-level Gradle build scripts with Gradle Version Catalog (`gradle/libs.versions.toml`), setting up Android SDK 35, Min SDK 26, Kotlin 2.0+, Jetpack Compose with Material 3, Room, DataStore, Retrofit, WorkManager, and Play Services Location dependencies.
**Acceptance criteria:**
- [x] Version catalog `gradle/libs.versions.toml` defines all required plugins and libraries with stable versions.
- [x] Root `build.gradle.kts` and `settings.gradle.kts` configured properly.
- [x] `app/build.gradle.kts` configures compileSdk 35, minSdk 26, targetSdk 35, compose compiler, and test dependencies.
**Verification:**
- [x] Build succeeds: `./gradlew help` and `./gradlew tasks`
**Dependencies:** None
**Files likely touched:**
- `gradle/libs.versions.toml`
- `build.gradle.kts`
- `settings.gradle.kts`
- `app/build.gradle.kts`
**Estimated scope:** Medium (4 files)

---

### Task 2: Core platform architecture, Dispatchers, and Campus DataStore
**Description:** Implement the base application class `JadwalKuliahApp`, `AppContainer` for manual dependency injection, coroutine dispatchers provider, and `CampusPreferencesRepository` using Jetpack DataStore Preferences for storing campus name, coordinates, travel buffer, and last refresh timestamp.
**Acceptance criteria:**
- [x] `AppDispatchers` interface and implementation provide IO, Default, and Main dispatchers.
- [x] `CampusPreferencesRepository` exposes Flow of campus configuration and functions to update location and refresh timestamps.
- [x] `AppContainer` initializes the DataStore instance and core utilities.
- [x] Unit tests verify DataStore read and write operations.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*CampusPreferencesRepositoryTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 1
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/JadwalKuliahApp.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/common/AppDispatchers.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/di/AppContainer.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/datastore/CampusPreferencesRepository.kt`
- `app/src/test/java/com/jadwalkuliahku/app/core/datastore/CampusPreferencesRepositoryTest.kt`
**Estimated scope:** Medium (5 files)

---

## Checkpoint 1: Core Platform
- [x] Core configuration builds cleanly without compilation warnings.
- [x] DataStore read and write flows pass all unit tests.

---

## Phase 2: Course Schedule Module

### Task 3: Room Database, CourseEntity, and CourseDao
**Description:** Set up the Room SQLite database (`AppDatabase`) and define `CourseEntity` with table name `courses` along with `CourseDao` covering CRUD operations, queries for all courses, courses by day of week, and active courses.
**Acceptance criteria:**
- [x] `CourseEntity` matches the exact schema defined in `SPEC.md` (`id`, `courseName`, `room`, `dayOfWeek`, `startTimeMinutes`, `endTimeMinutes`, `reminderOffsetMinutes`, `isOfflineClass`, `isActive`).
- [x] `CourseDao` provides methods for insert, update, delete, getById, getAllCoursesFlow, getCoursesByDayFlow, and getActiveCourses.
- [x] `AppDatabase` builds the Room database with appropriate converters and versioning.
- [x] In-memory Room database unit tests verify entity insertion, querying, and updating.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*CourseDaoTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 2
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/core/database/AppDatabase.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/course/CourseEntity.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/course/CourseDao.kt`
- `app/src/test/java/com/jadwalkuliahku/app/data/course/CourseDaoTest.kt`
**Estimated scope:** Medium (4 files)

---

### Task 4: CourseRepository and Schedule Conflict Validation UseCase
**Description:** Implement `CourseRepository` and `ValidateScheduleConflictUseCase` to detect time overlaps for active courses on the same day of the week, plus input validation logic ensuring `endTimeMinutes > startTimeMinutes`.
**Acceptance criteria:**
- [x] `CourseRepository` abstracts `CourseDao` operations and exposes clean domain flows.
- [x] `ValidateScheduleConflictUseCase` checks if a target interval `[start, end]` overlaps with any existing active course on the same `dayOfWeek` (excluding self on edit).
- [x] Comprehensive unit tests cover non-overlapping intervals, edge-adjacent intervals, partial overlaps, and fully enclosing intervals.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*ValidateScheduleConflictUseCaseTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 3
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/model/Course.kt`
- `app/src/main/java/com/jadwalkuliahku/app/domain/repository/CourseRepository.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/course/CourseRepositoryImpl.kt`
- `app/src/main/java/com/jadwalkuliahku/app/domain/usecase/ValidateScheduleConflictUseCase.kt`
- `app/src/test/java/com/jadwalkuliahku/app/domain/usecase/ValidateScheduleConflictUseCaseTest.kt`
**Estimated scope:** Medium (5 files)

---

## Checkpoint 2: Course Management
- [x] Room database operations verified with in-memory tests.
- [x] Conflict detection logic passes 100% of test cases including interval boundary edges.

---

## Phase 3: Weather Engine Module

### Task 5: Open-Meteo Retrofit client, DTOs, and Weather Cache Entity/Dao
**Description:** Define Retrofit contracts for Open-Meteo Forecast and Geocoding APIs using `kotlinx.serialization` with `ignoreUnknownKeys = true`, alongside `WeatherCacheEntity` and `WeatherCacheDao` in Room.
**Acceptance criteria:**
- [x] `OpenMeteoApi` defines endpoints `v1/forecast` and `v1/search` with appropriate query parameters.
- [x] DTO classes correctly deserialize Open-Meteo JSON responses.
- [x] `WeatherCacheEntity` matches table schema (`timestampIso`, `temperatureC`, `precipitationProb`, `precipitationMm`, `windSpeedKmh`, `weatherCode`, `fetchedAtEpochMillis`).
- [x] `WeatherCacheDao` provides batch upsert and time-range query methods.
- [x] JSON serialization unit test verifies parsing against real Open-Meteo payload fixtures.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*OpenMeteoDtoSerializationTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 2, Task 3
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/core/network/OpenMeteoApi.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/weather/dto/ForecastResponseDto.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/weather/dto/GeocodingResponseDto.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/weather/WeatherCacheEntity.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/weather/WeatherCacheDao.kt`
- `app/src/test/java/com/jadwalkuliahku/app/data/weather/OpenMeteoDtoSerializationTest.kt`
**Estimated scope:** Medium (6 files)

---

### Task 6: WeatherRepository, Worst-Case Alert Evaluator UseCase, and Unit Tests
**Description:** Implement `WeatherRepository` with cache fetching and coordinate rounding, and build `EvaluateWeatherAlertUseCase` that determines Level 2, Level 1, or Level 0 alert status across the course interval `[startTime - buffer, endTime]`, supporting offline class text and > 12h staleness fallback.
**Acceptance criteria:**
- [x] Coordinates are rounded to 2 decimal places before API dispatch.
- [x] `EvaluateWeatherAlertUseCase` correctly computes Level 2 (severe), Level 1 (caution), and Level 0 (safe) according to WMO codes, rain probability, wind speed, and precipitation volume.
- [x] Format strings for online and offline classes match specifications without decorative emojis.
- [x] Stale cache (> 12 hours) returns fallback string `Prakiraan cuaca tidak tersedia (mode offline)`.
- [x] Unit tests thoroughly exercise all alert boundary thresholds.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*EvaluateWeatherAlertUseCaseTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 5
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/model/WeatherAlert.kt`
- `app/src/main/java/com/jadwalkuliahku/app/domain/repository/WeatherRepository.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/weather/WeatherRepositoryImpl.kt`
- `app/src/main/java/com/jadwalkuliahku/app/domain/usecase/EvaluateWeatherAlertUseCase.kt`
- `app/src/test/java/com/jadwalkuliahku/app/domain/usecase/EvaluateWeatherAlertUseCaseTest.kt`
**Estimated scope:** Medium (5 files)

---

### Task 7: WorkManager Periodic WeatherSyncWorker and Cache Cooldown Logic
**Description:** Implement `WeatherSyncWorker` as a CoroutineWorker that reads campus coordinates from DataStore, fetches 48h forecast, stores it in Room, and schedules recurring sync every 3 hours with connected network constraint. Enforce 5-minute cooldown for manual refreshes.
**Acceptance criteria:**
- [x] `WeatherSyncWorker` fetches weather data when coordinates are present and updates `WeatherCacheDao` and last refresh timestamp.
- [x] `SyncScheduler` registers a `PeriodicWorkRequest` with a 3-hour interval and `NetworkType.CONNECTED` constraint.
- [x] Manual refresh logic respects the 5-minute cooldown threshold.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*WeatherSyncWorkerTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 6
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/service/worker/WeatherSyncWorker.kt`
- `app/src/main/java/com/jadwalkuliahku/app/service/worker/SyncScheduler.kt`
- `app/src/test/java/com/jadwalkuliahku/app/service/worker/WeatherSyncWorkerTest.kt`
**Estimated scope:** Small (3 files)

---

## Checkpoint 3: Weather Engine
- [x] Network DTO parsing matches Open-Meteo contract.
- [x] Alert evaluation accurately handles all WMO and threshold rules.
- [x] Periodic background sync worker configured properly.

---

## Phase 4: Alert & Notification Scheduler

### Task 8: Notification channel helper and CourseAlarmScheduler via AlarmManager
**Description:** Create `NotificationHelper` with high-importance notification channel configuration, and build `CourseAlarmScheduler` to calculate exact reminder trigger time and register with Android `AlarmManager` using `setExactAndAllowWhileIdle`.
**Acceptance criteria:**
- [x] Notification channel created with `IMPORTANCE_HIGH` for class reminders.
- [x] `CourseAlarmScheduler` handles Android 12+ `SCHEDULE_EXACT_ALARM` permissions check via `canScheduleExactAlarms()`.
- [x] Calculates the next upcoming alarm epoch millis for a given day of week and start time minus reminder offset.
- [x] Generates unique `PendingIntent` per course ID with `FLAG_UPDATE_CURRENT` and `FLAG_IMMUTABLE`.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*CourseAlarmSchedulerTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 4
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/service/notification/NotificationHelper.kt`
- `app/src/main/java/com/jadwalkuliahku/app/service/alarm/CourseAlarmScheduler.kt`
- `app/src/test/java/com/jadwalkuliahku/app/service/alarm/CourseAlarmSchedulerTest.kt`
**Estimated scope:** Small (3 files)

---

### Task 9: CourseReminderReceiver and BootCompletedReceiver with staleness handling
**Description:** Implement `CourseReminderReceiver` to receive alarm broadcasts, load latest cached weather, evaluate weather alert, and present the notification. Implement `BootCompletedReceiver` to reschedule all active course alarms when the device reboots.
**Acceptance criteria:**
- [x] `CourseReminderReceiver` reads course details and weather cache to construct notification title and body.
- [x] Notification format complies with clean text styling without emojis.
- [x] `BootCompletedReceiver` listens for `android.intent.action.BOOT_COMPLETED` and `android.intent.action.MY_PACKAGE_REPLACED` to reschedule alarms for all active courses.
- [x] `AndroidManifest.xml` declares receivers and permissions (`RECEIVE_BOOT_COMPLETED`, `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`).
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*ReminderReceiversTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 8, Task 6
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/service/alarm/CourseReminderReceiver.kt`
- `app/src/main/java/com/jadwalkuliahku/app/service/alarm/BootCompletedReceiver.kt`
- `app/src/main/AndroidManifest.xml`
- `app/src/test/java/com/jadwalkuliahku/app/service/alarm/ReminderReceiversTest.kt`
**Estimated scope:** Medium (4 files)

---

## Checkpoint 4: Alert Scheduler
- [x] Exact alarm computation accurately identifies next weekly occurrence.
- [x] Notification presentation handles online and offline modes cleanly.
- [x] Manifest registration for boot completion and alarm receivers complete.

---

## Phase 5: Presentation & User Interface

### Task 10: Compose Theme, Design Tokens, and Shared UI Components
**Description:** Set up Material 3 theme colors, typography, shapes, and reusable components: `WeatherBadge`, `AlertBanner`, `PermissionBanner`, and time picker helper.
**Acceptance criteria:**
- [x] Clean theme styling according with Material 3 guidelines.
- [x] `WeatherBadge` renders temperature and rain chance with appropriate color tokens.
- [x] `AlertBanner` displays Level 0, Level 1, Level 2 notices clearly with high contrast.
- [x] `PermissionBanner` checks `POST_NOTIFICATIONS` and `SCHEDULE_EXACT_ALARM` permissions and provides action buttons directing to settings.
**Verification:**
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 2
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/theme/Color.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/theme/Theme.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/theme/Type.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/components/WeatherBadge.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/components/AlertBanner.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/components/PermissionBanner.kt`
**Estimated scope:** Medium (6 files)

---

### Task 11: Campus Location Setup Screen with Open-Meteo Geocoding Search
**Description:** Implement `LocationSetupScreen` and `LocationSetupViewModel` allowing users to search campus location using Open-Meteo Geocoding API, debouncing queries, and saving the selected campus to DataStore (zero GPS/runtime permissions required).
**Acceptance criteria:**
- [x] Text query triggers Geocoding search with debouncing (400ms).
- [x] Search results display campus name, admin area/city, and country.
- [x] Empty state shown when no location matches query.
- [x] Selected campus location rounds coordinates to 2 decimals, persists to DataStore, and completes onboarding.
**Verification:**
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 10, Task 5
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/onboarding/LocationSetupViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/onboarding/LocationSetupScreen.kt`
**Estimated scope:** Small (2 files)

---

### Task 12: Course Form Screen with TimePicker and Conflict Dialog
**Description:** Build `CourseFormScreen` and `CourseFormViewModel` for creating and editing courses, enforcing `endTime > startTime` validation, and displaying a schedule conflict dialog when overlapping courses are detected.
**Acceptance criteria:**
- [x] Form contains inputs: Course Name (mandatory), Room (optional), Day of Week, Start Time, End Time, Reminder Offset (default 45 min), and Class Type toggle (Luring / Daring).
- [x] Prevents saving if End Time <= Start Time with clear inline error text.
- [x] Evaluates conflicts with existing courses and prompts confirmation dialog before saving if a conflict exists.
- [x] Saving updates Room database and schedules/reschedules the exact alarm.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*CourseFormViewModelTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 10, Task 4, Task 8
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/courseform/CourseFormViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/courseform/CourseFormScreen.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/courseform/ScheduleConflictDialog.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/courseform/CourseFormViewModelTest.kt`
**Estimated scope:** Medium (4 files)

---

### Task 13: Today Screen with Weather Badges, Alert Banners, and Pull-to-Refresh
**Description:** Implement `TodayScreen` and `TodayViewModel` showing the chronological list of courses for the current day, along with campus name header, last updated weather label, weather badges, alert banners, and pull-to-refresh with 5-minute cooldown.
**Acceptance criteria:**
- [x] Displays courses scheduled for current day of week sorted by `startTimeMinutes`.
- [x] Renders empty state message "Tidak ada jadwal kuliah hari ini" when no courses exist.
- [x] Displays weather badge and banner according to evaluated worst-case alert level.
- [x] Pull-to-refresh triggers manual weather sync if cooldown (5 min) has passed.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*TodayViewModelTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 10, Task 6, Task 12
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayScreen.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/today/CourseItemCard.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/today/TodayViewModelTest.kt`
**Estimated scope:** Medium (4 files)

---

### Task 14: Weekly Schedule Screen with Day Tabs and Fast Active Toggle
**Description:** Implement `WeeklyScreen` and `WeeklyViewModel` displaying full Monday-to-Sunday tabs with course cards and a fast Switch toggle to enable/disable reminder alarms without deleting courses.
**Acceptance criteria:**
- [x] Top day selector tabs allow switching between Monday (1) and Sunday (7).
- [x] Each course card contains an active Switch toggle; toggling updates Room and updates/cancels the AlarmManager reminder.
- [x] Floating action button (+) navigates to `CourseFormScreen`.
- [x] Edit and delete actions available on each course item.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*WeeklyViewModelTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 10, Task 4, Task 8
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/navigation/AppNavigation.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/MainActivity.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/weekly/WeeklyViewModelTest.kt`
**Estimated scope:** Medium (5 files)

---

## Checkpoint 5: Complete Verification
- [x] All unit and integration test suites pass cleanly.
- [x] Full application builds without errors (`./gradlew assembleDebug`).
- [x] Entire user flow (Onboarding -> Today -> Weekly -> Add/Edit Course -> Alarm & Weather Evaluation) verified.

---

# Weather Alert Threshold Refinement & Standardization

## Task 15: Refactor WeatherEvaluator with Unified Thresholds
**Description:** Refactor `WeatherEvaluator` to establish clear, unified threshold boundaries for hourly class forecasts and real-time banner assessments. Ensure rain weather codes (51-67, 80-82) only trigger Waspada when accompanied by precipitation probability >= 40% or precipitation amount >= 0.5mm, and fix Level 2 banner title to "Peringatan Cuaca Ekstrem".
**Acceptance criteria:**
- [x] Shared threshold constants defined (precip prob 40/70%, precip mm 0.5/5.0mm, wind 25/40 km/h, severe codes).
- [x] `evaluateHourlyClass` returns `AMAN` when precipProb < 40% even if weatherCode is 51 or 61.
- [x] `evaluateCurrent` returns `AMAN` ("Cuaca Kondusif") under calm conditions (wind < 25 km/h, precip < 0.5 mm).
- [x] `evaluateCurrent` returns title "Peringatan Cuaca Ekstrem" for `AlertLevel.BAHAYA`.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*WeatherEvaluatorTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/model/WeatherEvaluator.kt`
**Estimated scope:** Small (1 file)

## Task 16: Align EvaluateWeatherAlertUseCase with Unified Thresholds
**Description:** Harmonize `EvaluateWeatherAlertUseCase.calculateAlertLevel` with the unified threshold rules, removing slight rain (code 61) from Level 2, setting Level 2 rain threshold to >= 5.0mm, Level 1 to >= 0.5mm, and ensuring wind >= 40 km/h triggers Level 2.
**Acceptance criteria:**
- [x] Code 61 removed from `level2WeatherCodes`.
- [x] Precipitation >= 5.0mm or probability >= 70% triggers `WeatherAlertLevel.LEVEL_2`.
- [x] Precipitation in 0.5..<5.0mm or probability in 40..69% triggers `WeatherAlertLevel.LEVEL_1`.
- [x] Wind speed >= 40 km/h triggers `WeatherAlertLevel.LEVEL_2`.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*EvaluateWeatherAlertUseCaseTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 15
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/usecase/EvaluateWeatherAlertUseCase.kt`
**Estimated scope:** Small (1 file)

## Task 17: Add Weather Threshold Legend to WeatherAlertBottomSheet
**Description:** Add an informative and clean threshold guidance card in `WeatherAlertBottomSheet` to display the clear boundaries between Aman (<40%), Waspada (40-69%), and Bahaya (>=70% or severe storm).
**Acceptance criteria:**
- [x] Clean threshold guidance card displayed in the bottom sheet.
- [x] Typography and design tokens strictly match Material 3 specifications.
- [x] Zero decorative emojis used.
**Verification:**
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 15, Task 16
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/components/WeatherAlertBottomSheet.kt`
**Estimated scope:** Small (1 file)

## Task 18: Update Unit Tests across Weather Domain and Presentation
**Description:** Update test suites in `WeatherEvaluatorTest`, `EvaluateWeatherAlertUseCaseTest`, and `TodayViewModelTest` to test new boundary conditions, specifically asserting that 24% precipitation probability with rain codes evaluates to AMAN and 43% evaluates to WASPADA.
**Acceptance criteria:**
- [x] Test verifying 24% rain probability with code 61 returns `AlertLevel.AMAN` passes.
- [x] Test verifying 43% rain probability returns `AlertLevel.WASPADA` passes.
- [x] All boundary condition tests in `EvaluateWeatherAlertUseCaseTest` and `TodayViewModelTest` pass.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest`
- [x] Build succeeds: `./gradlew assembleDebug`
**Dependencies:** Task 15, Task 16, Task 17
**Files likely touched:**
- `app/src/test/java/com/jadwalkuliahku/app/domain/model/WeatherEvaluatorTest.kt`
- `app/src/test/java/com/jadwalkuliahku/app/domain/usecase/EvaluateWeatherAlertUseCaseTest.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/today/TodayViewModelTest.kt`
**Estimated scope:** Medium (3 files)

## Checkpoint 6: Verification & Final Quality Gate
- [x] All unit test suites pass (`./gradlew testDebugUnitTest`).
- [x] Application builds without error (`./gradlew assembleDebug`).
- [x] Graphify knowledge graph updated (`graphify update .`).

---

# Hourly Weather Forecast Chart Data Piping

## Task 19: Expose Upcoming and Surrounding Hourly Forecasts in TodayViewModel
**Description:** Update `CourseWithWeather` and `TodayUiState` in `TodayViewModel` to compute and expose a 5-6 hour surrounding forecast window for courses and upcoming hourly forecasts for the overall campus banner.
**Acceptance criteria:**
- [ ] `CourseWithWeather` holds `hourlyForecasts` representing a 5-6 hour centered window around course travel and lecture hours.
- [ ] `TodayUiState` holds `hourlyForecasts` representing upcoming hourly forecasts from the current hour.
**Verification:**
- [ ] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayViewModel.kt`
**Estimated scope:** Small (1 file)

## Task 20: Pipe Hourly Forecasts into WeatherAlertBottomSheet and PrecipitationBarChart
**Description:** Update `TodayScreen` to track and pass `selectedHourlyForecasts` to `WeatherAlertBottomSheet`, and ensure `WeatherAlertBottomSheet` falls back to `alert.hourlyForecasts` so `PrecipitationBarChart` always receives multi-hour data.
**Acceptance criteria:**
- [ ] `TodayScreen` sets `selectedHourlyForecasts` on banner click and course badge click.
- [ ] `WeatherAlertBottomSheet` passes non-empty hourly list to `PrecipitationBarChart`.
- [ ] `PrecipitationBarChart` displays 6 hourly bars instead of single `"Saat Ini"` bar when forecasts exist.
**Verification:**
- [ ] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 19
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayScreen.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/components/WeatherAlertBottomSheet.kt`
**Estimated scope:** Small (2 files)

## Task 21: Verify Hourly Forecast Data Propagation in TodayViewModelTest
**Description:** Update and expand unit tests in `TodayViewModelTest` to verify that `TodayUiState.hourlyForecasts` and `CourseWithWeather.hourlyForecasts` are properly populated and sorted.
**Acceptance criteria:**
- [ ] Unit tests asserting that course surrounding hourly forecasts and overall upcoming forecasts are non-empty pass.
**Verification:**
- [ ] Tests pass: `./gradlew testDebugUnitTest --tests "*TodayViewModelTest*"`
**Dependencies:** Task 19, Task 20
**Files likely touched:**
- `app/src/test/java/com/jadwalkuliahku/app/ui/today/TodayViewModelTest.kt`
**Estimated scope:** Small (1 file)

## Checkpoint 7: Complete Verification & Final Quality Gate
- [ ] All unit test suites pass (`./gradlew testDebugUnitTest`).
- [ ] Full application builds cleanly (`./gradlew assembleDebug`).
- [ ] Graphify knowledge graph updated (`graphify update .`).

---

# Real-Time UI Freshness Ticker & Smart Auto-Sync

## Task 22: Create RelativeTimeFormatter Utility and Unit Tests
**Description:** Extract timestamp delta formatting into an isolated, pure utility class `com.jadwalkuliahku.app.ui.util.RelativeTimeFormatter` to cleanly format time elapsed since last sync.
**Acceptance criteria:**
- [x] `lastSyncMillis <= 0L` returns `"Belum sinkron"`.
- [x] `diffMinutes < 1` returns `"Pembaruan: Baru saja"`.
- [x] `1 <= diffMinutes < 60` returns `"Pembaruan: $diffMinutes mnt lalu"`.
- [x] `60 <= diffMinutes < 1440` returns `"Pembaruan: ${diffMinutes / 60} jam lalu"`.
- [x] `diffMinutes >= 1440` returns `"Pembaruan: > 1 hari lalu"`.
- [x] Unit test suite in `RelativeTimeFormatterTest` passes across boundary conditions.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*RelativeTimeFormatterTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/util/RelativeTimeFormatter.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/util/RelativeTimeFormatterTest.kt`
**Estimated scope:** Small (2 files)

## Task 23: Implement In-Memory Freshness Ticker in TodayViewModel
**Description:** Add an in-memory coroutine ticker in `TodayViewModel` that combines preferences with a 30-second periodic ticker to keep `lastSyncText` live while screen is displayed.
**Acceptance criteria:**
- [x] `lastSyncText` updates automatically as virtual/real time elapses without re-querying Room or network.
- [x] Uses injectable `clock: () -> ZonedDateTime` and configurable `tickerIntervalMillis` for deterministic testing.
- [x] Unit tests in `TodayViewModelTest` assert that advancing virtual time transitions `lastSyncText` from `"Pembaruan: Baru saja"` to `"Pembaruan: 1 mnt lalu"`.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*TodayViewModelTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 22
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayViewModel.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/today/TodayViewModelTest.kt`
**Estimated scope:** Small (2 files)

## Task 24: Implement Smart Silent Auto-Refresh on App Resume
**Description:** Implement `checkAndAutoRefreshIfStale()` in `TodayViewModel` and connect it to `Lifecycle.Event.ON_RESUME` in `TodayScreen`.
**Acceptance criteria:**
- [x] When `TodayScreen` is resumed, immediately update relative time and check cache age.
- [x] If `now - lastManualRefreshMillis >= 60 minutes` and cooldown (5 minutes) passed and campus is configured, trigger silent refresh.
- [x] Silent refresh sets `isRefreshing = true` during fetch, updates `lastManualRefreshMillis` on success, and does not post snackbar messages on success or error.
- [x] Unit tests in `TodayViewModelTest` verify silent refresh behavior and cooldown enforcement.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*TodayViewModelTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 23
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayScreen.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/today/TodayViewModelTest.kt`
**Estimated scope:** Medium (3 files)

## Checkpoint 8: UI Freshness & Smart Sync Verification Gate
- [x] All unit test suites pass (`./gradlew testDebugUnitTest`).
- [x] Full application builds cleanly (`./gradlew assembleDebug`).
- [x] Graphify knowledge graph updated (`graphify update .`).

---

# Academic Time Input Usability & Dual-Mode Redesign

## Task 25: Redesign CourseTimePickerDialog with Material 3 Dual-Mode & Zero-Overlap Dialog Sizing
**Description:** Refactor `CourseTimePickerDialog` in `app/src/main/java/com/jadwalkuliahku/app/ui/courseform/CourseTimePickerDialog.kt` to eliminate concentric 24-hour dial number collision, default to digital `TimeInput` for high-precision entry, provide a mode toggle to `TimePicker`, and apply zero-overlap dialog sizing.
**Acceptance criteria:**
- [x] Dialog opens in digital `TimeInput` mode by default, presenting clear, large numeric entry boxes for hour and minute without dial clutter.
- [x] Dialog footer contains an accessible toggle button (`Icons.Outlined.Keyboard` / `Icons.Outlined.Schedule`) allowing instant switching between digital keypad and analog clock dial.
- [x] Dialog uses `DialogProperties(usePlatformDefaultWidth = false)` and `Modifier.widthIn(min = 328.dp, max = 348.dp)` with optimized horizontal padding, ensuring that when switched to 24-hour clock dial, concentric numbers (0-11 and 12-23) never collide or overlap.
- [x] Action buttons ("Batal" and "Pilih Waktu") meet accessibility standards (min 44dp height) and reliably invoke `onTimeSelected(hour, minute)` and `onDismiss`.
- [x] Unit / ViewModel tests pass and Kotlin compilation succeeds cleanly.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/courseform/CourseTimePickerDialog.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/courseform/CourseFormViewModelTest.kt`
**Estimated scope:** Small (2 files)

## Checkpoint 9: Time Picker Redesign Verification Gate
- [x] All unit test suites pass (`./gradlew testDebugUnitTest`).
- [x] Full application builds cleanly (`./gradlew assembleDebug`).

---

# Semester Course Data Management & Bulk Reset

## Task 26: CourseDao and CourseRepository Bulk Deletion Methods
**Description:** Implement `deleteAllCourses()` in `CourseDao` (`@Query("DELETE FROM courses")`) and expose it through `CourseRepository` / `CourseRepositoryImpl` with comprehensive in-memory Room and MockK unit tests.
**Acceptance criteria:**
- [x] `CourseDao.deleteAllCourses(): Int` deletes all rows and returns the deleted row count.
- [x] `CourseRepository.deleteAllCourses(): Int` delegates to DAO on `dispatchers.io`.
- [x] Unit tests in `CourseDaoTest` and `CourseRepositoryTest` pass.
**Verification:**
- [x] Tests pass: `cmd.exe /c "set `"JAVA_HOME=D:\.gradle\jdks\eclipse_adoptium-21-amd64-windows.2`" && gradlew.bat testDebugUnitTest --tests *CourseDaoTest* --tests *CourseRepositoryTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/data/course/CourseDao.kt`
- `app/src/main/java/com/jadwalkuliahku/app/domain/repository/CourseRepository.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/course/CourseRepositoryImpl.kt`
- `app/src/test/java/com/jadwalkuliahku/app/data/course/CourseDaoTest.kt`
- `app/src/test/java/com/jadwalkuliahku/app/data/course/CourseRepositoryTest.kt`
**Estimated scope:** Small (5 files)

## Task 27: Implement DeleteAllCoursesUseCase with Exact Alarm Cancellation
**Description:** Create `DeleteAllCoursesUseCase` to coordinate full schedule purge by retrieving active courses, cancelling their pending `AlarmManager` intents via `CourseAlarmScheduler.cancelCourseAlarm`, executing `CourseRepository.deleteAllCourses()`, and returning the count of deleted courses.
**Acceptance criteria:**
- [x] Queries active courses from `CourseRepository` and cancels alarms for each one before purging records.
- [x] Registered in `AppContainer` and `DefaultAppContainer`.
- [x] Unit tests in `DeleteAllCoursesUseCaseTest` verify alarm cancellation loop and repository delegation.
**Verification:**
- [x] Tests pass: `cmd.exe /c "set `"JAVA_HOME=D:\.gradle\jdks\eclipse_adoptium-21-amd64-windows.2`" && gradlew.bat testDebugUnitTest --tests *DeleteAllCoursesUseCaseTest*"`
**Dependencies:** Task 26
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/usecase/DeleteAllCoursesUseCase.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/di/AppContainer.kt`
- `app/src/test/java/com/jadwalkuliahku/app/domain/usecase/DeleteAllCoursesUseCaseTest.kt`
**Estimated scope:** Small (3 files)

## Task 28: DeleteAllCoursesDialog Component and Settings Screen Integration
**Description:** Build `DeleteAllCoursesDialog` with Material 3 destructive error styling and integrate the Semester Reset action into `SettingsScreen` and `SettingsViewModel`, displaying current course count, prompting confirmation, and showing feedback on success.
**Acceptance criteria:**
- [x] `DeleteAllCoursesDialog` displays course count warning and destructive "Hapus Semua" button.
- [x] `SettingsScreen` includes "MANAJEMEN DATA & SEMESTER" group with "Reset Jadwal Kuliah (Semester Baru)".
- [x] "Hapus Semua" button disabled if course count == 0.
- [x] Confirming deletion clears courses, cancels alarms, and displays feedback Snackbar.
- [x] Unit tests in `SettingsViewModelTest` verify dialog state and deletion flow.
**Verification:**
- [x] Tests pass: `cmd.exe /c "set `"JAVA_HOME=D:\.gradle\jdks\eclipse_adoptium-21-amd64-windows.2`" && gradlew.bat testDebugUnitTest --tests *SettingsViewModelTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** Task 27
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/components/DeleteAllCoursesDialog.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/settings/SettingsViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/settings/SettingsScreen.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/settings/SettingsViewModelTest.kt`
**Estimated scope:** Medium (4 files)

## Task 29: Weekly Schedule Screen Contextual Sweep Action
**Description:** Add a contextual sweep icon (`Icons.Outlined.DeleteSweep`) in `WeeklyScreen` TopAppBar actions when courses exist, connected to `WeeklyViewModel` to trigger `DeleteAllCoursesDialog` directly from the weekly view.
**Acceptance criteria:**
- [x] Top bar sweep icon displayed only when courses exist in database.
- [x] Clicking triggers `DeleteAllCoursesDialog`.
- [x] Confirming removes courses reactively and updates day counts and active day list.
- [x] Unit tests in `WeeklyViewModelTest` verify deletion trigger.
**Verification:**
- [x] Tests pass: `cmd.exe /c "set `"JAVA_HOME=D:\.gradle\jdks\eclipse_adoptium-21-amd64-windows.2`" && gradlew.bat testDebugUnitTest --tests *WeeklyViewModelTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** Task 28
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/weekly/WeeklyViewModelTest.kt`
**Estimated scope:** Small (3 files)

## Checkpoint 10: Complete Semester Reset Verification Gate
- [x] All unit test suites pass (`./gradlew testDebugUnitTest`).
- [x] Application builds without error (`./gradlew assembleDebug`).
- [x] Graphify knowledge graph updated (`graphify update .`).

---

# Versatile Campus Location & GPS System Overhaul

## Task 30: Photon Geocoding API, DTOs, and NetworkClient Integration
**Description:** Define Retrofit interface `PhotonGeocodingApi` and Kotlinx Serialization DTO models (`PhotonResponseDto`, `PhotonFeatureDto`, `PhotonPropertiesDto`, `PhotonGeometryDto`) targeting `https://photon.komoot.io/` for OpenStreetMap-powered POI campus discovery. Wire into `NetworkClient` and `AppContainer`.
**Acceptance criteria:**
- [x] DTOs properly parse GeoJSON responses containing Point coordinates and properties (name, street, district, city, state, country).
- [x] `PhotonGeocodingApi` defined with `@GET("api/")` supporting `q`, `limit`, and `lang`.
- [x] `NetworkClient` creates `PhotonGeocodingApi` instance.
- [x] `PhotonDtoSerializationTest` passes with sample Indonesian university GeoJSON payloads.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*PhotonDtoSerializationTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/core/network/PhotonGeocodingApi.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/network/NetworkClient.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/di/AppContainer.kt`
- `app/src/test/java/com/jadwalkuliahku/app/data/weather/PhotonDtoSerializationTest.kt`
**Estimated scope:** Small (4 files)

## Task 31: Smart Coordinate, Google Maps Link Parser, and Photon Integration in LocationSearchHelper
**Description:** Overhaul `LocationSearchHelper` to integrate `PhotonGeocodingApi` as primary POI provider, add support for parsing Google Maps share URLs and raw coordinates, and remove all 8 hard-coded preset campuses.
**Acceptance criteria:**
- [x] Google Maps URLs (`https://maps.app.goo.gl/...`, `https://www.google.com/maps?q=lat,lon`) and coordinate strings (`lat, lon`) parsed directly into `CampusLocation`.
- [x] Photon POI search queries executed and mapped to `CampusLocation` with detailed administrative hierarchy.
- [x] All 8 hard-coded `PRESET_CAMPUSES` removed from codebase.
- [x] Graceful fallback to Open-Meteo and Android Geocoder when offline or query yields no POI.
- [x] Unit tests in `LocationSearchHelperTest` pass.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*LocationSearchHelperTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** Task 30
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/core/location/LocationSearchHelper.kt`
- `app/src/test/java/com/jadwalkuliahku/app/core/location/LocationSearchHelperTest.kt`
**Estimated scope:** Medium (2 files)

## Task 32: DeviceLocationProvider for Hardware GPS / Network Location Detection
**Description:** Implement `DeviceLocationProvider` using standard Android `LocationManager` to provide suspendable one-shot current location coordinates (`Pair<Double, Double>?`), and declare `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` in `AndroidManifest.xml`.
**Acceptance criteria:**
- [x] `AndroidManifest.xml` declares `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION`.
- [x] `DeviceLocationProvider` retrieves last known or fresh location via GPS/Network provider without requiring GMS Play Services.
- [x] Unit tests in `DeviceLocationProviderTest` verify provider behavior and permission checks.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*DeviceLocationProviderTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/jadwalkuliahku/app/core/location/DeviceLocationProvider.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/di/AppContainer.kt`
- `app/src/test/java/com/jadwalkuliahku/app/core/location/DeviceLocationProviderTest.kt`
**Estimated scope:** Small (4 files)

## Task 33: Campus Renaming & Custom Labeling in CampusPreferences
**Description:** Ensure `CampusPreferences` and `CampusPreferencesRepository` support updating custom campus display name independently of geocoder raw query, keeping lat/lon intact, and verifying DataStore persistence.
**Acceptance criteria:**
- [x] Custom campus name can be updated without resetting coordinates or weather cache.
- [x] Unit tests in `CampusPreferencesRepositoryTest` verify custom naming flow.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*CampusPreferencesRepositoryTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/repository/CampusPreferencesRepository.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/datastore/CampusPreferencesRepositoryImpl.kt`
- `app/src/test/java/com/jadwalkuliahku/app/core/datastore/CampusPreferencesRepositoryTest.kt`
**Estimated scope:** Small (3 files)

## Task 34: Overhaul LocationSetupScreen & LocationSetupViewModel with GPS One-Tap & Custom Renaming
**Description:** Redesign onboarding `LocationSetupScreen` and `LocationSetupViewModel` to add a one-tap "Gunakan Lokasi Saat Ini (GPS)" button with Compose runtime permission launcher, and an editable "Nama Kampus" confirmation card before saving.
**Acceptance criteria:**
- [x] One-tap GPS button triggers runtime permission request and populates coordinates and detected area.
- [x] Selected location displays an editable text field for "Nama Kampus" so the student can customize their campus name.
- [x] Photon POI results displayed with rich address badges.
- [x] Unit tests in `LocationSetupViewModelTest` pass.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*LocationSetupViewModelTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** Tasks 31, 32, 33
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/onboarding/LocationSetupViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/onboarding/LocationSetupScreen.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/onboarding/LocationSetupViewModelTest.kt`
**Estimated scope:** Medium (3 files)

## Task 35: Overhaul ChangeLocationDialog in SettingsScreen with GPS One-Tap & Custom Renaming
**Description:** Update `ChangeLocationDialog` and `SettingsViewModel` in the Settings screen to provide the same one-tap GPS button, Photon POI suggestions, and custom campus name editor.
**Acceptance criteria:**
- [x] "Gunakan Lokasi Saat Ini (GPS)" available in settings dialog.
- [x] Photon POI search results available in settings.
- [x] Custom campus name editable before saving new location.
- [x] Unit tests in `SettingsViewModelTest` pass.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*SettingsViewModelTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** Task 34
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/settings/ChangeLocationDialog.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/settings/SettingsViewModel.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/settings/SettingsViewModelTest.kt`
**Estimated scope:** Medium (3 files)

## Checkpoint 11: Complete Versatile Campus Location & GPS Verification Gate
- [x] All unit test suites pass (`./gradlew testDebugUnitTest`).
- [x] Full application builds cleanly (`./gradlew assembleDebug`).
- [x] Graphify knowledge graph updated (`graphify update .`).

## Task 36: Batch Course Persistence & Portability Model
**Description:** Implement bulk insert and update capability in Room DAO and CourseRepository, along with CourseExportPayload and CourseCandidate domain models.
**Acceptance criteria:**
- [x] CourseDao supports `@Upsert suspend fun insertCourses(courses: List<CourseEntity>): List<Long>`.
- [x] CourseRepository and CourseRepositoryImpl provide `insertCourses(courses: List<Course>): List<Long>`.
- [x] CourseCandidate data model defined with deduplication metadata.
- [x] CourseExportPayload defined with `@Serializable` for JSON import/export.
- [x] Unit tests in `CourseRepositoryTest` and Room tests verify batch operations.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*CourseRepositoryTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/data/course/CourseDao.kt`
- `app/src/main/java/com/jadwalkuliahku/app/domain/repository/CourseRepository.kt`
- `app/src/main/java/com/jadwalkuliahku/app/data/course/CourseRepositoryImpl.kt`
- `app/src/main/java/com/jadwalkuliahku/app/domain/model/CourseCandidate.kt`
- `app/src/main/java/com/jadwalkuliahku/app/domain/model/CourseExportPayload.kt`
- `app/src/test/java/com/jadwalkuliahku/app/data/course/CourseRepositoryTest.kt`
**Estimated scope:** Small to Medium (6 files)

## Task 37: Schedule Text & Clipboard Heuristic Parser Engine
**Description:** Build a robust, deterministic text parser that parses unstructured schedule tables copied from SIAKAD web portals into structured CourseCandidates.
**Acceptance criteria:**
- [x] Parses Indonesian day names (Senin-Minggu, abbreviations Sn-Mg).
- [x] Parses varied time range formats (`08.00 - 10.30`, `08:00 - 09:40`, `08.00 s/d 10.00`, etc.).
- [x] Extracts course name and optional room tokens (`R. 301`, `Lab`, `Daring`, `Zoom`).
- [x] Unit tests verify diverse Indonesian SIAKAD table formats and edge cases.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*ScheduleTextParserTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** Task 36
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/parser/ScheduleTextParser.kt`
- `app/src/test/java/com/jadwalkuliahku/app/domain/parser/ScheduleTextParserTest.kt`
**Estimated scope:** Medium (2 files)

## Task 38: Multi-Screenshot Deduplication & Merging Engine
**Description:** Build `ScheduleDeduplicationEngine` that detects and merges overlapping courses across multiple scrolled screenshots.
**Acceptance criteria:**
- [x] Temporal matching: matches courses on same dayOfWeek with start/end time tolerance <= 15 minutes.
- [x] Text similarity: normalized Levenshtein similarity >= 75% for course titles.
- [x] Attribute merging: combines missing room/location attributes and preserves longest/most complete title.
- [x] Sets `isDuplicateMerged = true` and tracks `mergedFromCount`.
- [x] Comprehensive unit tests cover overlapping screenshots, cropped text, and distinct course preservation.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*ScheduleDeduplicationEngineTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** Task 36, 37
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/parser/ScheduleDeduplicationEngine.kt`
- `app/src/test/java/com/jadwalkuliahku/app/domain/parser/ScheduleDeduplicationEngineTest.kt`
**Estimated scope:** Medium (2 files)

## Task 39: Google ML Kit On-Device Text Recognition & Line Clustering Parser
**Description:** Integrate Google ML Kit Play Services Text Recognition and implement `ScheduleOcrParser` for spatial line/row clustering of screenshot text blocks.
**Acceptance criteria:**
- [x] Version catalog and app build.gradle.kts configure `play-services-mlkit-text-recognition`.
- [x] `ScheduleOcrParser` processes image URIs via ML Kit TextRecognizer.
- [x] Groups text blocks by horizontal/vertical alignment to reconstruct schedule rows.
- [x] Feeds clustered tokens into `ScheduleTextParser` and candidate generator.
- [x] Unit tests verify spatial row clustering on mocked text block structures.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*ScheduleOcrParserTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** Task 37, 38
**Files likely touched:**
- `gradle/libs.versions.toml`
- `app/build.gradle.kts`
- `app/src/main/java/com/jadwalkuliahku/app/domain/parser/ScheduleOcrParser.kt`
- `app/src/test/java/com/jadwalkuliahku/app/domain/parser/ScheduleOcrParserTest.kt`
**Estimated scope:** Medium (4 files)

## Task 40: ImportScheduleViewModel & Batch Ingestion State Management
**Description:** Build `ImportScheduleViewModel` managing multi-image selection, OCR progress state, clipboard parsing, candidate editing, duplicate merging notifications, and atomic batch database commitment with exact alarms.
**Acceptance criteria:**
- [x] Manages multi-screenshot URI list, progress state, and candidate state.
- [x] Integrates with `ScheduleOcrParser`, `ScheduleTextParser`, and `ScheduleDeduplicationEngine`.
- [x] Supports editing/toggling candidate items before import.
- [x] Confirms batch insertion into `CourseRepository` and schedules exact alarms via `CourseAlarmScheduler`.
- [x] Unit tests in `ImportScheduleViewModelTest` verify all states and actions.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*ImportScheduleViewModelTest*"`
- [x] Build succeeds: `compileDebugKotlin`
**Dependencies:** Tasks 36, 37, 38, 39
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/importschedule/ImportScheduleViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/service/alarm/CourseAlarmScheduler.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/importschedule/ImportScheduleViewModelTest.kt`
**Estimated scope:** Medium (3 files)

## Task 41: Multi-Screenshot Import BottomSheet & Weekly Screen Integration
**Description:** Implement Compose UI for `ImportScheduleBottomSheet` with multi-image photo picker (`PickMultipleVisualMedia`), text paste tab, deduplication banner, and candidate cards, linked from `WeeklyScreen`.
**Acceptance criteria:**
- [x] `ImportScheduleBottomSheet` provides photo picker with multi-image selection (up to 10 screenshots) and manual text paste area.
- [x] Displays deduplication status banner when overlapping courses are merged.
- [x] Displays editable course candidate cards with checkboxes and day/time tags.
- [x] `WeeklyScreen` TopAppBar includes an "Import Jadwal" icon/action.
- [x] Successful import dismisses sheet, refreshes weekly list, and shows confirmation snackbar.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest`
- [x] Build succeeds: `.\gradlew.bat assembleDebug`
**Dependencies:** Task 40
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/importschedule/ImportScheduleBottomSheet.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/importschedule/CourseCandidateCard.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt`
**Estimated scope:** Medium (3 files)

## Checkpoint 12: Automated Schedule Ingestion Verification Gate
- [x] All unit test suites pass (`./gradlew testDebugUnitTest`).
- [x] Full application builds cleanly (`./gradlew assembleDebug`).
- [x] Graphify knowledge graph updated (`graphify update .`).

## Phase 8: UI Hierarchy & Anti-Slop Polish

## Task 42: Settings Screen Hierarchical & Anti-Slop Redesign
**Description:** Redesign `SettingsScreen.kt` to establish clean visual hierarchy, eliminate generic AI-slop patterns (decorative boxed icon surfaces, loud electric blue headers, nested buttons inside clickable rows), and organize settings into 4 cohesive grouped cards (Kampus & Cuaca, Notifikasi & Alarm, Manajemen Data, and Tentang Aplikasi).
**Acceptance criteria:**
- [x] Merge location and weather sync into a unified "KAMPUS & CUACA" section with tabular coordinates, travel buffer selector, and sync status.
- [x] Remove nested buttons inside clickable rows, replacing them with standard directional chevrons for modal navigation.
- [x] Remove repetitive boxed icon surfaces and replace loud headers with muted, tracking-spaced category labels (`TextSecondaryLight`, tracking 0.8sp).
- [x] Retain all existing functionality: `ChangeLocationDialog` triggering, travel buffer update, permission settings redirection, test notification firing, manual sync, and `DeleteAllCoursesDialog`.
- [x] Unit tests pass: `SettingsViewModelTest` and any UI component tests.
- [x] App builds cleanly without compilation errors.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest`
- [x] Build succeeds: `.\gradlew.bat assembleDebug`
**Dependencies:** Task 35
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/settings/SettingsScreen.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/components/TravelBufferSelector.kt`
**Estimated scope:** Medium (2 files)

## Checkpoint 13: Settings Screen Redesign Verification Gate
- [x] All unit test suites pass (`./gradlew testDebugUnitTest`).
- [x] Full application builds cleanly (`./gradlew assembleDebug`).
- [x] Graphify knowledge graph updated (`graphify update .`).

## Phase 9: Robust Schedule Ingestion Overhaul & Candidate Review UX

### Task 43: Multi-Strategy Schedule Text Parser & Academic Noise Sanitizer
**Description:** Refactor `ScheduleTextParser` with a multi-strategy parsing architecture that handles Indonesian university feed/card layouts with dates, tabular KRS layouts with `@ Room` and `s.d` notations, timezone indicators (`WITA`, `WIB`, `WIT`), and filters academic noise (attendance check icons, meeting counters, credit labels, lecturer titles).
**Acceptance criteria:**
- [x] Strategy A parses tab/pipe-delimited KRS tables with columns (`No`, `Kode`, `Mata Kuliah`, `Nama Kelas`, `SKS`, `Jadwal`, `Dosen Pengajar`), resolving `@ Room` format and `s.d` time ranges.
- [x] Strategy B parses day-grouped feed cards (`Senin, 16 November 2026`) maintaining active day state across all courses under that day.
- [x] Timezone suffixes (`WITA`, `WIB`, `WIT`) and `s.d` / `s/d` / `-` time separators correctly parsed into start and end minutes.
- [x] Academic noise tokens (`check_circle`, `Pertemuan ke \d+`, `Hadir`, `Kehadiran Belum Tercatat`, `Total SKS`, lecturer academic degrees) are cleanly filtered from course names.
- [x] All test cases in `ScheduleTextParserTest` pass, including regression tests for the exact user samples.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*ScheduleTextParserTest*"`
- [x] Build succeeds: `.\gradlew.bat compileDebugKotlin`
**Dependencies:** Task 41
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/parser/ScheduleTextParser.kt`
- `app/src/test/java/com/jadwalkuliahku/app/domain/parser/ScheduleTextParserTest.kt`
**Estimated scope:** Medium (2 files)

---

### Task 44: Dynamic OCR Row Clustering Engine
**Description:** Upgrade `ScheduleOcrParser` line clustering by replacing the static 25px threshold with a dynamic clustering algorithm calculated from the median line height of recognized bounding boxes, preventing row fracturing on high-DPI smartphone screens.
**Acceptance criteria:**
- [x] Calculates median line bounding box height `H` dynamically across recognized lines.
- [x] Clusters horizontal text lines into rows using adaptive tolerance `(H * 0.6).toInt().coerceIn(16, 64)`.
- [x] Sorts clustered rows top-to-bottom and cells left-to-right.
- [x] Unit tests pass verifying clustering with varying line heights (small 20px, medium 40px, large 70px) and vertical drift.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*ScheduleOcrParserTest*"`
- [x] Build succeeds: `.\gradlew.bat compileDebugKotlin`
**Dependencies:** Task 43
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/domain/parser/ScheduleOcrParser.kt`
- `app/src/test/java/com/jadwalkuliahku/app/domain/parser/ScheduleOcrParserTest.kt`
**Estimated scope:** Small (2 files)

---

### Task 45: Interactive Candidate Review Dialog, Manual Ingestion & ViewModel State
**Description:** Implement `EditCandidateDialog` for in-place candidate editing, wire editing and manual course addition in `ImportScheduleViewModel`, update `CourseCandidateCard` with an explicit edit action, and provide manual candidate entry in `ImportScheduleBottomSheet`.
**Acceptance criteria:**
- [x] `EditCandidateDialog` allows modifying course title, day of week, start/end time, room, and online status.
- [x] `ImportScheduleViewModel` exposes `updateCandidate`, `removeCandidate`, and `addManualCandidate`.
- [x] `CourseCandidateCard` provides an edit action opening `EditCandidateDialog`.
- [x] `ImportScheduleBottomSheet` includes a "Tambah Jadwal Manual" button to quickly add omitted courses.
- [x] Unit tests in `ImportScheduleViewModelTest` verify candidate updates, removals, and manual additions.
**Verification:**
- [x] Tests pass: `.\gradlew.bat testDebugUnitTest --tests "*ImportScheduleViewModelTest*"`
- [x] Build succeeds: `.\gradlew.bat assembleDebug`
**Dependencies:** Task 43, Task 44
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/importschedule/EditCandidateDialog.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/importschedule/CourseCandidateCard.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/importschedule/ImportScheduleBottomSheet.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/importschedule/ImportScheduleViewModel.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/importschedule/ImportScheduleViewModelTest.kt`
**Estimated scope:** Medium (5 files)

---

## Checkpoint 14: Robust Schedule Ingestion Verification Gate
- [x] All unit test suites pass (`.\gradlew.bat testDebugUnitTest`).
- [x] Full application builds cleanly (`.\gradlew.bat assembleDebug`).

---

## Phase 9: Robust Dynamic Campus Search & Live Location / GPS Integration

### Task 46: Network Hardening & Geocoding API Enhancements (User-Agent, Fast Timeout, Indonesian Bounding Box)
**Description:** Configure custom User-Agent and dedicated fast timeouts (4s) in `NetworkClient` for geocoding, and add optional `bbox` parameter in `PhotonGeocodingApi` to constrain and prioritize Indonesian coordinates over foreign locations.
**Acceptance criteria:**
- [x] `NetworkClient` adds custom User-Agent `JadwalKuliahKu/1.0 (Android; id)` and dedicated OkHttpClient with 4s timeouts for geocoding.
- [x] `PhotonGeocodingApi` supports optional `bbox` query parameter (default bounding box for Indonesia: `95.0,-11.0,141.0,6.0`).
- [x] Unit tests verify serialization and query parameters.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*Photon*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** None
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/core/network/NetworkClient.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/network/PhotonGeocodingApi.kt`
- `app/src/test/java/com/jadwalkuliahku/app/data/weather/PhotonDtoSerializationTest.kt`
**Estimated scope:** Small (3 files)

---

### Task 47: Coordinate & Live Location URL Parser Expansion (DMS, geo:, space-separated, & Shortened URL Redirect Resolution)
**Description:** Expand `LocationSearchHelper.parseCoordinatesOrMapsUrl` to handle DMS coordinates, `geo:` URIs, space-separated coordinates, and resolve shortened Google Maps URLs (`maps.app.goo.gl` and `goo.gl/maps`) via redirect header resolution.
**Acceptance criteria:**
- [x] Parse coordinates in DMS format (e.g. `0°32'03.1"S 117°07'28.2"E`).
- [x] Parse `geo:` URI format (`geo:-0.534,117.124`).
- [x] Parse space-separated latitude and longitude.
- [x] Resolve shortened Google Maps links (`maps.app.goo.gl` and `goo.gl/maps`) to extract coordinates from target location headers.
- [x] Unit tests in `LocationSearchHelperTest` cover all coordinate and URL variants.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*LocationSearchHelperTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 46
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/core/location/LocationSearchHelper.kt`
- `app/src/test/java/com/jadwalkuliahku/app/core/location/LocationSearchHelperTest.kt`
**Estimated scope:** Small (2 files)

---

### Task 48: Reverse-Geocoding for GPS Live Location
**Description:** Implement `resolveLocationFromCoordinates` in `LocationSearchHelper` using Android `Geocoder` with Photon reverse-geocoding fallback (`reverse?lat=...&lon=...`) to provide meaningful location names instead of generic "Kampus Saya".
**Acceptance criteria:**
- [x] `PhotonGeocodingApi` includes reverse-geocoding endpoint.
- [x] `LocationSearchHelper` provides `resolveLocationFromCoordinates(lat, lon)` returning a `CampusLocation` with reverse-geocoded place/district/city name.
- [x] Unit tests verify reverse geocoding fallback behavior.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*LocationSearchHelperTest*"`
- [x] Build succeeds: `./gradlew compileDebugKotlin`
**Dependencies:** Task 46, Task 47
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/core/network/PhotonGeocodingApi.kt`
- `app/src/main/java/com/jadwalkuliahku/app/core/location/LocationSearchHelper.kt`
- `app/src/test/java/com/jadwalkuliahku/app/core/location/LocationSearchHelperTest.kt`
**Estimated scope:** Small (3 files)

---

### Task 49: ViewModel & Dialog State Synchronization & Robust Search Flow
**Description:** Synchronize search flow debounce and state management in `LocationSetupViewModel`, `SettingsViewModel`, and `ChangeLocationDialog` so that setting GPS does not lock search or suppress subsequent search queries.
**Acceptance criteria:**
- [x] `LocationSetupViewModel` uses reverse-geocoded location on GPS detection and keeps search input responsive.
- [x] Selecting a search result cleanly overrides the GPS selected location.
- [x] `SettingsViewModel` and `ChangeLocationDialog` allow smooth transitions between GPS detection and search without locking or hiding inputs.
- [x] `distinctUntilChanged` in search query flow does not suppress re-searches.
- [x] Unit tests in `LocationSetupViewModelTest` and `SettingsViewModelTest` pass.
**Verification:**
- [x] Tests pass: `./gradlew testDebugUnitTest --tests "*LocationSetupViewModelTest*" --tests "*SettingsViewModelTest*"`
- [x] Build succeeds: `./gradlew assembleDebug`
**Dependencies:** Task 48
**Files likely touched:**
- `app/src/main/java/com/jadwalkuliahku/app/ui/onboarding/LocationSetupViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/settings/SettingsViewModel.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/settings/ChangeLocationDialog.kt`
- `app/src/main/java/com/jadwalkuliahku/app/ui/onboarding/LocationSetupScreen.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/onboarding/LocationSetupViewModelTest.kt`
- `app/src/test/java/com/jadwalkuliahku/app/ui/settings/SettingsViewModelTest.kt`
**Estimated scope:** Medium (6 files)

---

## Checkpoint 15: Robust Campus Search & Live Location Verification Gate
- [x] All unit test suites pass (`./gradlew testDebugUnitTest`).
- [x] Full application builds cleanly (`./gradlew assembleDebug`).




