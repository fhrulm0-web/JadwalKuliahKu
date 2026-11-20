# Capability Map: JadwalKuliahKu MVP

## Module Overview

| Module ID | Responsibility | Depends On |
|---|---|---|
| `core-platform` | Application initialization, DataStore (`campus_prefs`), Dispatchers, Network/Database base configurations, permissions helper | None |
| `course-schedule` | Room database setup, `CourseEntity`, `CourseDao`, `CourseRepository`, schedule conflict detection logic | `core-platform` |
| `weather-engine` | Open-Meteo Retrofit client (Forecast and Geocoding APIs), `WeatherCacheEntity`, `WeatherCacheDao`, `WeatherRepository`, periodic sync via WorkManager, worst-case weather evaluation algorithm | `core-platform` |
| `alert-scheduler` | Exact alarm scheduling via `AlarmManager` (`setExactAndAllowWhileIdle`), `CourseReminderReceiver`, `BootCompletedReceiver`, notification channel setup, notification builder with weather and offline/online differentiation | `course-schedule`, `weather-engine` |
| `presentation-ui` | Jetpack Compose (Material 3) UI: Campus Location Setup Screen (Open-Meteo Geocoding campus search), Today Tab (chronological courses, weather badges, alert banners, permission prompt), Weekly Tab (Monday-Sunday list, fast active toggle), Course Form (validation, conflict warning dialog) | `course-schedule`, `weather-engine`, `alert-scheduler` |

## Build Order

```
[core-platform]
       │
       ├──► [course-schedule] ───┐
       │                         │
       └──► [weather-engine] ────┼──► [alert-scheduler] ──► [presentation-ui]
```

Execution sequence:
1. `core-platform`
2. `course-schedule` and `weather-engine` (can be developed in parallel)
3. `alert-scheduler`
4. `presentation-ui`
