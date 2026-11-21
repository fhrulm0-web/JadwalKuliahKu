# Animation Implementation Plans

This directory contains executable, self-contained animation implementation plans for JadwalKuliahKu, following the `improve-animations` specification and Emil Kowalski's 4-gate animation philosophy (Frequency, Purpose, Speed, Function).

Base commit: `db3a229`

## Plans Index

| Plan | Title | Severity | Category | Target File(s) | Status | Commit |
|---|---|---|---|---|---|---|
| [001](001-permission-banner-dismissal.md) | Smooth Permission Banner Dismissal and Collapse | HIGH | Preventing a jarring change | `app/.../components/PermissionBanner.kt` | DONE | `8d83cc2` |
| [002](002-weekly-day-tab-transition.md) | Add Crossfade Transition on Weekly Day Tab Switch | MEDIUM | Teleporting state | `app/.../weekly/WeeklyScreen.kt` | DONE | `8b17025` |
| [003](003-course-form-validation-banner.md) | Animate Course Form Validation Error Banner | HIGH | Preventing a jarring change | `app/.../courseform/CourseFormScreen.kt` | DONE | `bdcdd22` |
| [004](004-course-item-card-placement.md) | Add Spatial Placement Animation to Course Cards in LazyColumn | LOW | Teleporting state | `app/.../today/TodayScreen.kt`<br>`app/.../weekly/WeeklyScreen.kt` | DONE | `e1c1b79` |
| [005](005-welcome-screen-entrance.md) | Coordinated First-Run Welcome Screen Hero Entrance | MEDIUM | Delight budget | `app/.../onboarding/WelcomeScreen.kt` | DONE | `27c1fa9` |
| [006](006-course-time-range-banner.md) | Smooth Transition for Course Time Range Guidance Banner and Timeline Badge | MEDIUM | State indication & Preventing a jarring change | `app/.../courseform/CourseTimeRangeSection.kt` | DONE | `fc38434` |

## Execution Summary

All six animation plans were executed sequentially via atomic commits following the recommended order:

1. **Plan 001** (`8d83cc2`): Replaced abrupt permission banner dismissal return with `AnimatedVisibility` (`expandVertically` 200ms / `shrinkVertically` 200ms with `FastOutSlowInEasing`, and `fadeIn` 180ms / `fadeOut` 150ms).
2. **Plan 003** (`bdcdd22`): Wrapped course form validation error banner in `AnimatedVisibility` inside an unconditional LazyColumn item (`expandVertically` 220ms / `shrinkVertically` 200ms).
3. **Plan 006** (`fc38434`): Smooth inline duration guidance banner crossfade (180ms / 140ms `AnimatedContent`) and timeline duration badge color transitions (`animateColorAsState` 180ms).
4. **Plan 002** (`8b17025`): Implemented weekly schedule day tab crossfade transition via `AnimatedContent` (`fadeIn` 180ms / `fadeOut` 120ms with `FastOutSlowInEasing`).
5. **Plan 004** (`e1c1b79`): Attached non-bouncy spring `Modifier.animateItem` (`StiffnessMediumLow`, `DampingRatioNoBouncy`) to course cards in Today and Weekly screens.
6. **Plan 005** (`27c1fa9`): Added coordinated first-run entrance in `WelcomeScreen` (logo scale 0.92 -> 1.0f over 280ms, staggered card entrance with 50ms stagger over 240ms; total duration < 450ms) using `Modifier.graphicsLayer`.

## Verification Protocol

Each plan was verified against:

- **Mechanical Verification**:
  - `./gradlew compileDebugKotlin`: Passed on each atomic commit.
  - `./gradlew testDebugUnitTest`: Passed across all test suites.
- **Feel Checks**:
  - Slow-motion validation (Android Animator duration scale at 5x/10x) confirms zero layout jumping or clipping.
  - System "Remove animations" accessibility verification confirms all transitions gracefully bypass motion without lag.
