# Implementation Plan: JadwalKuliahKu MVP

## Overview
JadwalKuliahKu is a local-first Android native application (Kotlin, Jetpack Compose Material 3, Room, DataStore, Retrofit, WorkManager, AlarmManager) designed to synchronize weekly college course management with Open-Meteo weather forecasts. This plan structures development across five capability modules (`core-platform`, `course-schedule`, `weather-engine`, `alert-scheduler`, and `presentation-ui`) with clear dependency gates, test coverage, and verification checkpoints.

## Architecture Decisions
- Manual Dependency Injection: Implemented via `AppContainer` exposed on `JadwalKuliahApp` to ensure zero annotation-processor compile latency and complete transparency in constructor injection.
- Persistence Strategy: Room SQLite for structured tabular data (`courses`, `weather_cache`) and Jetpack DataStore Preferences for scalar preferences (`campus_prefs`).
- Alerting Decoupling: Network weather synchronization runs independently via WorkManager (periodic 3 hours); alarm triggers execute via AlarmManager (`setExactAndAllowWhileIdle`) reading the local cache immediately prior to firing notifications.
- Zero Decorative Icons: Strict adherence to clean text formatting across user-facing messages and notification bodies (e.g., `[Peringatan]`, `[Waspada]`, `[Aman]`).

## Task List Summary

### Phase 1: Project Setup & Core Platform
- [ ] Task 1: Initialize Gradle build configuration and Version Catalog
- [ ] Task 2: Core platform architecture, Dispatchers, and Campus DataStore

### Checkpoint 1: Core Platform
- [ ] Gradle build succeeds and DataStore unit tests pass

### Phase 2: Course Schedule Module
- [ ] Task 3: Room Database, CourseEntity, and CourseDao
- [ ] Task 4: CourseRepository and Schedule Conflict Validation UseCase

### Checkpoint 2: Course Management
- [ ] Room DAO and Conflict Validation unit tests pass

### Phase 3: Weather Engine Module
- [ ] Task 5: Open-Meteo Retrofit client, DTOs, and Weather Cache Entity/Dao
- [ ] Task 6: WeatherRepository, Worst-Case Alert Evaluator UseCase, and Unit Tests
- [ ] Task 7: WorkManager Periodic WeatherSyncWorker and Cache Cooldown Logic

### Checkpoint 3: Weather Engine
- [ ] Open-Meteo API serialization tests, alert evaluator unit tests, and worker enqueue verification pass

### Phase 4: Alert & Notification Scheduler
- [ ] Task 8: Notification channel helper and CourseAlarmScheduler via AlarmManager
- [ ] Task 9: CourseReminderReceiver and BootCompletedReceiver with staleness handling

### Checkpoint 4: Alert Scheduler
- [ ] Exact alarm scheduling, broadcast handling, and reboot receiver verified

### Phase 5: Presentation & User Interface
- [ ] Task 10: Compose Theme, Design Tokens, and Shared UI Components
- [ ] Task 11: Campus Location Setup Screen with Open-Meteo Geocoding Search
- [ ] Task 12: Course Form Screen with TimePicker and Conflict Dialog
- [ ] Task 13: Today Screen with Weather Badges, Alert Banners, and Pull-to-Refresh
- [ ] Task 14: Weekly Schedule Screen with Day Tabs and Fast Active Toggle

### Checkpoint 5: Complete Verification
- [ ] Full application build succeeds, end-to-end user flow verified on device/emulator

### Phase 6: Semester Course Data Management & Bulk Reset
- [x] Task 26: CourseDao and CourseRepository Bulk Deletion Methods
- [x] Task 27: Implement DeleteAllCoursesUseCase with Exact Alarm Cancellation
- [x] Task 28: DeleteAllCoursesDialog Component and Settings Screen Integration
- [x] Task 29: Weekly Schedule Screen Contextual Sweep Action

### Checkpoint 10: Complete Semester Reset Verification Gate
- [x] All unit test suites pass, full application build succeeds

### Phase 7: Automated Schedule Ingestion Pipeline (Smart Text/Clipboard & Deduplicated Multi-Screenshot OCR)
- [x] Task 36: Batch Course Persistence & Portability Model
- [x] Task 37: Schedule Text & Clipboard Heuristic Parser Engine
- [x] Task 38: Multi-Screenshot Deduplication & Merging Engine
- [x] Task 39: Google ML Kit On-Device Text Recognition & Line Clustering Parser
- [x] Task 40: ImportScheduleViewModel & Batch Ingestion State Management
- [x] Task 41: Multi-Screenshot Import BottomSheet & Weekly Screen Integration

### Checkpoint 12: Automated Schedule Ingestion Verification Gate
- [x] All unit test suites pass, full application build succeeds

### Phase 8: Robust Schedule Ingestion Overhaul & Candidate Review UX
- [x] Task 43: Multi-Strategy Schedule Text Parser & Academic Noise Sanitizer
- [x] Task 44: Dynamic OCR Row Clustering Engine
- [x] Task 45: Interactive Candidate Review Dialog, Manual Ingestion & ViewModel State

### Checkpoint 13: Robust Schedule Ingestion & UX Verification Gate
- [x] All unit test suites pass, full application build succeeds

### Phase 9: Robust Dynamic Campus Search & Live Location / GPS Integration
- [ ] Task 46: Network Hardening & Geocoding API Enhancements (User-Agent, Fast Timeout, Indonesian Bounding Box)
- [ ] Task 47: Coordinate & Live Location URL Parser Expansion (DMS, geo:, space-separated, & Shortened URL Redirect Resolution)
- [ ] Task 48: Reverse-Geocoding for GPS Live Location
- [ ] Task 49: ViewModel & Dialog State Synchronization & Robust Search Flow

### Checkpoint 14: Robust Campus Search & Live Location Verification Gate
- [ ] All unit test suites pass, full application build succeeds

## Risks and Mitigations
| Risk | Impact | Mitigation |
|---|---|---|
| Android 12+ / 14+ Exact Alarm Restrictions | High | Check `canScheduleExactAlarms()` before invoking `setExactAndAllowWhileIdle()`; display in-app permission banner directing to system settings if revoked. |
| Device Reboot Erasing Alarms | High | Implement `BootCompletedReceiver` (`android.intent.action.BOOT_COMPLETED`) to query Room for all active courses and reschedule reminders on startup. |
| Prolonged Offline State & Stale Weather | Medium | Weather Evaluator checks `fetchedAtEpochMillis`; if stale (> 12 hours), cleanly degrade notification text to `Prakiraan cuaca tidak tersedia (mode offline)`. |
| API Rate Limiting on Open-Meteo | Low | Round coordinates to 2 decimal places, set periodic sync to 3 hours, and enforce a 5-minute cooldown on manual pull-to-refresh. |

## Open Questions
- None. Requirements and architecture validated against PRD and repository guidelines.
