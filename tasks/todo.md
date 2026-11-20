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
- [ ] All unit and integration test suites pass cleanly.
- [ ] Full application builds without errors (`./gradlew assembleDebug`).
- [ ] Entire user flow (Onboarding -> Today -> Weekly -> Add/Edit Course -> Alarm & Weather Evaluation) verified.
