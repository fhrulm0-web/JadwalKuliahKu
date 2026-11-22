# JadwalKuliahKu

JadwalKuliahKu is a native Android college schedule management application built with Jetpack Compose and Material 3. Designed for university students, it unifies local weekly course schedule tracking with 48-hour hourly weather forecasting from Open-Meteo. The application evaluates worst-case weather conditions during class time windows (including customizable travel buffers), triggers precise local reminder notifications before class starts, and supports automated schedule extraction via ML Kit text recognition.

---

## Features

- Local-First Architecture: Fully offline-capable schedule storage using Room Database and Jetpack DataStore Preferences. No account creation or external backend server required.
- Weather-Aware Scheduling: Synchronizes 48-hour hourly forecasts from Open-Meteo and evaluates meteorological conditions during scheduled course hours and travel buffers.
- Deterministic 3-Level Weather Alerts: Automatically categorizes weather severity into Level 0 (Safe/Clear), Level 1 (Caution/Wind/Drizzle), and Level 2 (Warning/Heavy Rain/Thunderstorm) based on WMO standards.
- Exact Local Alarms: Schedules reliable pre-class reminder notifications via Android AlarmManager (`setExactAndAllowWhileIdle`) and BroadcastReceiver, functioning even when offline.
- Schedule Collision Detection: Automatically checks for time overlaps and conflicts across active courses during entry and edits.
- OCR & Text Schedule Import: Extracts course data from schedule photos and screenshots using Google ML Kit Text Recognition with an interactive candidate review interface.
- Material 3 Design System: Clean, high-contrast, accessible user interface adhering strictly to Google Material 3 standards, WCAG 2.1 AA guidelines, and zero decorative symbols or emoji glyphs.

---

## Tech Stack & Dependencies

| Component | Technology | Version / Specification |
|---|---|---|
| Language | Kotlin | 2.0+ (Kotlin Coroutines & Flow) |
| Platform | Android Native | Min SDK 26 (Android 8.0), Target SDK 35, Compile SDK 35 |
| UI Framework | Jetpack Compose | Material 3, Navigation Compose, Compose Icons Extended |
| Local Persistence | Room & DataStore | Room 2.6+ (SQLite), DataStore Preferences 1.1+ |
| Networking | Retrofit & OkHttp | Retrofit 2.11+, OkHttp 4.12+, Kotlinx Serialization JSON |
| Background Work | AndroidX WorkManager | WorkManager 2.9+ (Periodic Weather Sync Worker) |
| Reminders & Alarms | Android AlarmManager | Exact alarms (`setExactAndAllowWhileIdle`), NotificationManagerCompat |
| Machine Learning | Google ML Kit | ML Kit Text Recognition (On-device OCR) |
| Build System | Gradle Kotlin DSL | Gradle 8.9+, Version Catalog (`libs.versions.toml`), KSP |

---

## Quick Start

### Prerequisites

- Android Studio Koala Feature Drop (or newer)
- Java Development Kit (JDK) 21
- Android SDK Platform 35 and Build Tools installed
- Physical Android device or Android Emulator running Android 8.0 (API level 26) or higher

### Installation & Setup

1. Clone the repository:
   ```bash
   git clone https://github.com/your-username/JadwalKuliahKu.git
   cd JadwalKuliahKu
   ```

2. Verify local configuration:
   Ensure `local.properties` exists in the project root pointing to your Android SDK directory:
   ```properties
   sdk.dir=/path/to/android-sdk
   ```

3. Build the project:
   ```bash
   ./gradlew assembleDebug
   ```

4. Install and run on a connected device:
   ```bash
   ./gradlew installDebug
   ```

---

## Commands

| Command | Description |
|---|---|
| `./gradlew assembleDebug` | Compile and assemble the debug APK |
| `./gradlew bundleRelease` | Build the optimized release Android App Bundle (AAB) |
| `./gradlew testDebugUnitTest` | Run local JVM unit tests (Robolectric, MockK, Turbine) |
| `./gradlew connectedDebugAndroidTest` | Run instrumentation tests on a connected device or emulator |
| `./gradlew lintDebug` | Perform static code analysis with Android Lint |
| `./gradlew clean` | Remove previous build artifacts and outputs |

---

## Architecture & Codebase Structure

The project follows Clean Architecture and MVVM (Model-View-ViewModel) patterns with unidirectional data flow (UDF).

```
app/src/main/java/com/jadwalkuliahku/app/
├── JadwalKuliahApp.kt              # Application subclass and global container initialization
├── core/
│   ├── common/                     # Dispatchers (AppDispatchers), result wrappers, extensions
│   ├── database/                   # Room database (AppDatabase) configuration and migrations
│   ├── datastore/                  # User preferences, campus location, travel buffer settings
│   ├── di/                         # Dependency injection container (AppContainer)
│   ├── location/                   # Location search helper and device location utilities
│   └── network/                    # Retrofit client, OpenMeteoApi, PhotonGeocodingApi
├── data/
│   ├── course/                     # CourseEntity, CourseDao, CourseRepositoryImpl
│   └── weather/                    # WeatherCacheEntity, WeatherCacheDao, WeatherRepositoryImpl, DTOs
├── domain/
│   ├── model/                      # Course, WeatherAlert, HourlyForecast, CampusLocation
│   ├── parser/                     # ScheduleOcrParser, ScheduleTextParser, DeduplicationEngine
│   ├── repository/                 # Repository contracts (CourseRepository, WeatherRepository)
│   └── usecase/                    # EvaluateWeatherAlertUseCase, ValidateScheduleConflictUseCase
├── service/
│   ├── alarm/                      # CourseAlarmScheduler, CourseReminderReceiver, BootCompletedReceiver
│   ├── notification/               # NotificationHelper and notification channels
│   └── worker/                     # WeatherSyncWorker, SyncScheduler (periodic background sync)
└── ui/
    ├── MainActivity.kt             # Single activity host with Edge-to-Edge display
    ├── navigation/                 # Navigation graph and destination routing
    ├── theme/                      # Material 3 Color tokens, Typography, and Theme definition
    ├── components/                 # Shared widgets (WeatherBadge, AlertBanner, TimePicker, BarChart)
    ├── onboarding/                 # WelcomeScreen and LocationSetupScreen
    ├── today/                      # TodayScreen (chronological course feed and weather status)
    ├── weekly/                     # WeeklyScreen (Monday-Sunday schedules and day tabs)
    ├── courseform/                 # CourseFormScreen and ScheduleConflictDialog
    ├── settings/                   # SettingsScreen and campus location configuration
    └── importschedule/             # ImportScheduleBottomSheet and candidate editor
```

---

## Related Documentation

- Technical Specification: [SPEC.md](file:///D:/projekClient/JadwalKuliahKu/SPEC.md)
- Design System & Visual Hierarchy: [DESIGN.md](file:///D:/projekClient/JadwalKuliahKu/DESIGN.md)
- Module Capability Map: [CAPABILITY_MAP.md](file:///D:/projekClient/JadwalKuliahKu/CAPABILITY_MAP.md)
- UI/UX Design Audit & Guidelines: [UI_UX_DESIGN_AUDIT.md](file:///D:/projekClient/JadwalKuliahKu/docs/UI_UX_DESIGN_AUDIT.md)

---

## Contributing

1. Create a feature branch from `main`:
   ```bash
   git checkout -b feature/your-feature-name
   ```
2. Adhere to the established code conventions:
   - Idiomatic Kotlin with immutability and sealed interface UI states.
   - Conventional Commits in English without emojis or decorative glyphs.
   - Clean, professional design language adhering to WCAG 2.1 AA and Material 3 specifications.
3. Ensure all tests and lint checks pass:
   ```bash
   ./gradlew testDebugUnitTest && ./gradlew lintDebug
   ```
4. Submit a Pull Request targeting `main` with a clear explanation of changes and test evidence.

---

## License

This project is licensed under the Apache License 2.0. See the LICENSE file for details.
