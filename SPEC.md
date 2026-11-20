# Technical Specification: JadwalKuliahKu (MVP v1.0)

## 1. Objective

JadwalKuliahKu is a native Android application designed for university students to unify local weekly course schedule management with 48-hour hourly weather forecasting from Open-Meteo. The system evaluates the worst-case weather conditions during each course time window (including travel buffer) and triggers high-precision local reminder notifications before class starts.

### Core Principles
- Local-First and Offline-Capable: All schedule data and cached weather forecasts reside on the device (Room and DataStore). No user authentication or backend server is required.
- Decoupled Alerting: Weather data synchronization (WorkManager) is strictly decoupled from alarm execution (AlarmManager). Course reminders trigger on schedule regardless of network availability.
- Zero-Configuration Weather Rules: Deterministic 3-level weather warning thresholds based on WMO standards and precipitation intensity without requiring manual calibration.

---

## 2. Tech Stack & Key Dependencies

- Language: Kotlin 2.0+
- Platform: Android Native (Min SDK 26 / Android 8.0, Target SDK 35, Compile SDK 35)
- UI: Jetpack Compose with Material 3, Compose Navigation, Compose Icons Extended
- Architecture: MVVM with Kotlin Coroutines and StateFlow / Flow
- Local Persistence: Room 2.6+ with SQLite, Jetpack DataStore Preferences 1.1+
- Networking: Retrofit 2.11+, OkHttp 4.12+, Kotlinx Serialization (`kotlinx.serialization.json`)
- Background Processing: AndroidX WorkManager 2.9+ (Coroutines Worker)
- Alarm & Notifications: Android AlarmManager (`setExactAndAllowWhileIdle`), BroadcastReceiver, NotificationManagerCompat
- Location Services: Geocoding via Open-Meteo Geocoding API (Zero GPS/runtime location permissions required)
- Dependency Management: Gradle Version Catalog (`gradle/libs.versions.toml`) with Kotlin DSL (`build.gradle.kts`)

---

## 3. Commands

- Build Debug APK:
  `./gradlew assembleDebug`
- Build Release Bundle:
  `./gradlew bundleRelease`
- Run Unit Tests:
  `./gradlew testDebugUnitTest`
- Run Connected Android Tests:
  `./gradlew connectedDebugAndroidTest`
- Check Code Style / Lint:
  `./gradlew lintDebug`
- Clean Build:
  `./gradlew clean`

---

## 4. Project Structure

```
app/
├── src/
│   ├── main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/com/jadwalkuliahku/app/
│   │   │   ├── JadwalKuliahApp.kt
│   │   │   ├── core/
│   │   │   │   ├── common/             # Result wrappers, Dispatchers, Extensions, TimeUtils
│   │   │   │   ├── datastore/          # CampusPreferencesRepository, DataStore keys
│   │   │   │   ├── network/            # Retrofit builder, OpenMeteoApi, Network interceptors
│   │   │   │   └── database/           # AppDatabase, TypeConverters, Migration schemes
│   │   │   ├── data/
│   │   │   │   ├── course/             # CourseEntity, CourseDao, CourseRepositoryImpl
│   │   │   │   └── weather/            # WeatherCacheEntity, WeatherCacheDao, WeatherRepositoryImpl, DTOs
│   │   │   ├── domain/
│   │   │   │   ├── model/              # Course, WeatherForecast, AlertLevel, CampusLocation
│   │   │   │   ├── repository/         # CourseRepository, WeatherRepository, CampusPrefsRepository
│   │   │   │   └── usecase/            # EvaluateWeatherAlertUseCase, ValidateScheduleConflictUseCase
│   │   │   ├── service/
│   │   │   │   ├── alarm/              # CourseAlarmScheduler, CourseReminderReceiver, BootCompletedReceiver
│   │   │   │   ├── notification/       # NotificationHelper, NotificationChannels
│   │   │   │   └── worker/             # WeatherSyncWorker, SyncScheduler
│   │   │   └── ui/
│   │   │       ├── MainActivity.kt
│   │   │       ├── navigation/         # NavGraph, Destinations
│   │   │       ├── theme/              # Color, Type, Shape, Theme
│   │   │       ├── components/         # WeatherBadge, AlertBanner, PermissionBanner, TimePickerField
│   │   │       ├── onboarding/         # LocationSetupScreen, LocationSetupViewModel
│   │   │       ├── today/              # TodayScreen, TodayViewModel, CourseItemCard
│   │   │       ├── weekly/             # WeeklyScreen, WeeklyViewModel, DayTabBar
│   │   │       └── courseform/         # CourseFormScreen, CourseFormViewModel, ConflictDialog
│   │   └── res/
│   │       ├── values/                 # strings.xml, colors.xml
│   │       └── drawable/               # App icons and vector assets
│   ├── test/                           # Local JVM Unit Tests (Robolectric, MockK, Turbine)
│   └── androidTest/                    # Instrumentation UI Tests (ComposeTestRule)
└── build.gradle.kts
```

---

## 5. Code Style & Conventions

### Style Rules
- Idiomatic Kotlin: Prefer immutability (`val`), expressions over statements, sealed interfaces for UI states, data classes for entities and domain models.
- Package naming: Lowercase single words without underscores (`com.jadwalkuliahku.app.*`).
- Class naming: PascalCase (`CourseViewModel`, `WeatherSyncWorker`).
- Function and variable naming: camelCase (`getHourlyForecast`, `startTimeMinutes`).
- Constants: UPPER_SNAKE_CASE (`EXTRA_COURSE_ID`, `PREFS_CAMPUS_NAME`).
- No decorative emojis or symbols in source code comments, logs, or commit messages.

### Reference Code Snippet
```kotlin
package com.jadwalkuliahku.app.domain.usecase

import com.jadwalkuliahku.app.data.weather.WeatherCacheEntity
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel

class EvaluateWeatherAlertUseCase {

    private val level2WeatherCodes = setOf(61, 63, 65, 66, 67, 81, 82, 95, 96, 99)
    private val level1WeatherCodes = setOf(45, 48, 51, 53, 55, 80)

    operator fun invoke(
        cachedForecasts: List<WeatherCacheEntity>,
        isOfflineClass: Boolean
    ): WeatherAlert {
        if (cachedForecasts.isEmpty()) {
            return WeatherAlert(
                level = WeatherAlertLevel.UNKNOWN,
                summaryText = "Prakiraan cuaca tidak tersedia (mode offline).",
                temperatureC = 0.0,
                precipitationProb = 0
            )
        }

        val worstEntry = cachedForecasts.maxByOrNull { entry ->
            when {
                entry.weatherCode in level2WeatherCodes || entry.precipitationProb >= 70 || entry.precipitationMm >= 2.0 -> 2
                entry.weatherCode in level1WeatherCodes || entry.precipitationProb in 40..69 || entry.windSpeedKmh >= 30.0 -> 1
                else -> 0
            }
        } ?: cachedForecasts.first()

        val highestLevel = when {
            worstEntry.weatherCode in level2WeatherCodes || worstEntry.precipitationProb >= 70 || worstEntry.precipitationMm >= 2.0 -> {
                WeatherAlertLevel.LEVEL_2
            }
            worstEntry.weatherCode in level1WeatherCodes || worstEntry.precipitationProb in 40..69 || worstEntry.windSpeedKmh >= 30.0 -> {
                WeatherAlertLevel.LEVEL_1
            }
            else -> {
                WeatherAlertLevel.LEVEL_0
            }
        }

        val summaryText = if (!isOfflineClass) {
            "Kelas Daring - Cuaca luar saat ini ${worstEntry.temperatureC.toInt()}C (${worstEntry.precipitationProb}% hujan)."
        } else {
            when (highestLevel) {
                WeatherAlertLevel.LEVEL_2 -> {
                    "[Peringatan] Potensi hujan lebat/petir (${worstEntry.precipitationProb}%, ${worstEntry.temperatureC.toInt()}C) saat kuliah. Siapkan jas hujan dan berangkat lebih awal."
                }
                WeatherAlertLevel.LEVEL_1 -> {
                    "[Waspada] Potensi gerimis/berangin (${worstEntry.precipitationProb}%, ${worstEntry.temperatureC.toInt()}C) selama jam kuliah. Bawa payung."
                }
                WeatherAlertLevel.LEVEL_0 -> {
                    "[Aman] Cuaca kondusif (${worstEntry.temperatureC.toInt()}C, peluang hujan ${worstEntry.precipitationProb}%) selama jam kuliah."
                }
                WeatherAlertLevel.UNKNOWN -> {
                    "Prakiraan cuaca tidak tersedia (mode offline)."
                }
            }
        }

        return WeatherAlert(
            level = highestLevel,
            summaryText = summaryText,
            temperatureC = worstEntry.temperatureC,
            precipitationProb = worstEntry.precipitationProb
        )
    }
}
```

---

## 6. Testing Strategy

### Test Pyramid
1. Unit Tests (JVM / Test runner):
   - Scope: `EvaluateWeatherAlertUseCase`, `ValidateScheduleConflictUseCase`, Time parsing utilities, DAO queries (with Room In-Memory DB), ViewModel state transitions.
   - Tools: JUnit 4, Kotlinx Coroutines Test, Turbine, Google Truth or MockK.
2. Integration Tests:
   - Scope: `WeatherRepository` with MockWebServer, `CourseAlarmScheduler` with simulated alarm states.
3. UI / Compose Tests:
   - Scope: Course input form validation rules, conflict dialog appearance, Today screen empty state rendering.
   - Tools: AndroidX Compose UI Test (`createComposeRule`).

### Coverage Expectations
- Business logic in domain use cases and validation engines: >= 90% branch coverage.
- Repositories and DataStores: >= 80% coverage.

---

## 7. Boundaries

### Always Do
- Validate inputs before persisting to Room: `endTimeMinutes > startTimeMinutes`, `courseName.isNotBlank()`.
- Check and handle `SCHEDULE_EXACT_ALARM` / `canScheduleExactAlarms()` on Android 12+ (SDK 31+) before setting alarms.
- Provide graceful degradation: Show "Prakiraan cuaca tidak tersedia (mode offline)" if weather cache is missing or stale (> 12 hours).
- Reschedule all active course reminders upon receiving `android.intent.action.BOOT_COMPLETED` and `android.intent.action.MY_PACKAGE_REPLACED`.
- Use `setExactAndAllowWhileIdle` for course reminder alarms.
- Round coordinates to 2 decimal places before calling Open-Meteo API to maximize cache efficiency.

### Ask First
- Changing Room database schema versions or altering existing entity columns.
- Introducing third-party libraries not listed in Section 2.
- Changing notification channel IDs or default reminder offsets.

### Never Do
- Never invoke network requests on the main/UI thread.
- Never request runtime location permissions (ACCESS_FINE_LOCATION/ACCESS_COARSE_LOCATION) or run GPS services (pure geocoding).
- Never hardcode API keys or secret credentials.
- Never drop or silence failed alarm notifications if weather fetch fails.

---

## 8. Success Criteria

1. High Reliability: Active course reminders trigger exactly at `startTimeMinutes - reminderOffsetMinutes` (verified on emulator and physical devices across app kills and reboots).
2. Efficient Network Usage: Normal operation triggers <= 8 Open-Meteo API requests per day via coordinate grid rounding and 3-hour WorkManager sync interval with 5-minute manual pull-to-refresh cooldown.
3. Fast First-Time Setup: A first-time user completes campus location setup and records their first course in under 90 seconds.
4. Robust Conflict Detection: Overlapping course schedules on the same weekday trigger a confirmation warning dialog prior to persistence.
5. Accurate Worst-Case Alerting: Evaluated time window `[startTime - 30m, endTime]` accurately reflects the highest alert level (Level 2 > Level 1 > Level 0) across all overlapping hourly slots.

---

## 9. Data Schema & Network Specifications

### Room Entities

#### `courses` (`CourseEntity`)
```kotlin
@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val courseName: String,
    val room: String?,
    val dayOfWeek: Int,                  // 1 = Monday, 7 = Sunday
    val startTimeMinutes: Int,          // Minutes from 00:00 (e.g. 08:30 -> 510)
    val endTimeMinutes: Int,            // Minutes from 00:00 (e.g. 10:10 -> 610)
    val reminderOffsetMinutes: Int = 45,// Default 45 minutes
    val isOfflineClass: Boolean,        // true = In-person, false = Online
    val isActive: Boolean = true        // Reminder enabled/disabled
)
```

#### `weather_cache` (`WeatherCacheEntity`)
```kotlin
@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val timestampIso: String, // YYYY-MM-DDTHH:00
    val temperatureC: Double,
    val precipitationProb: Int,           // 0 - 100
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val weatherCode: Int,                 // WMO standard code
    val fetchedAtEpochMillis: Long        // Staleness tracking
)
```

### DataStore Keys (`campus_prefs`)
- `campus_name`: String
- `latitude`: Double
- `longitude`: Double
- `travel_buffer_minutes`: Int (default: 30)
- `last_manual_refresh_millis`: Long (default: 0L)

### Open-Meteo API Interface
```kotlin
interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun getHourlyForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("hourly") hourly: String = "temperature_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 2
    ): ForecastResponseDto

    @GET
    suspend fun searchLocation(
        @Url url: String = "https://geocoding-api.open-meteo.com/v1/search",
        @Query("name") query: String,
        @Query("count") count: Int = 5,
        @Query("language") language: String = "id",
        @Query("format") format: String = "json"
    ): GeocodingResponseDto
}
```

---

## 10. Open Questions & Assumptions

### Assumptions Surfaced
1. Android Package Name: Set to `com.jadwalkuliahku.app`.
2. Dependency Injection: We will implement a clean, lightweight manual Dependency Injection / Service Locator container (`AppContainer`) to minimize build complexity, avoid annotation processor overhead in initial MVP builds, and maintain clean testability with constructor injection. (Hilt can be integrated if requested).
3. Notification Texts: All user-facing notification texts will use clean text headers (e.g. `[Peringatan]`, `[Waspada]`, `[Aman]`, `Kelas Daring`) strictly avoiding decorative emoji characters as mandated by repository formatting rules.
4. Timezone: Local device timezone is used for mapping current weekday and comparing against ISO timestamps returned by Open-Meteo (`timezone=auto`).
