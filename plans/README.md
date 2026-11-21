# Animation Implementation Plans

This directory contains executable, self-contained animation implementation plans for JadwalKuliahKu, following the `improve-animations` specification and Emil Kowalski's 4-gate animation philosophy (Frequency, Purpose, Speed, Function).

Base commit: `db3a229`

## Plans Index

| Plan | Title | Severity | Category | Target File(s) | Status |
|---|---|---|---|---|---|
| [001](001-permission-banner-dismissal.md) | Smooth Permission Banner Dismissal and Collapse | HIGH | Preventing a jarring change | `app/.../components/PermissionBanner.kt` | TODO |
| [002](002-weekly-day-tab-transition.md) | Add Crossfade Transition on Weekly Day Tab Switch | MEDIUM | Teleporting state | `app/.../weekly/WeeklyScreen.kt` | TODO |
| [003](003-course-form-validation-banner.md) | Animate Course Form Validation Error Banner | HIGH | Preventing a jarring change | `app/.../courseform/CourseFormScreen.kt` | TODO |
| [004](004-course-item-card-placement.md) | Add Spatial Placement Animation to Course Cards in LazyColumn | LOW | Teleporting state | `app/.../today/TodayScreen.kt`<br>`app/.../weekly/WeeklyScreen.kt` | TODO |
| [005](005-welcome-screen-entrance.md) | Coordinated First-Run Welcome Screen Hero Entrance | MEDIUM | Delight budget | `app/.../onboarding/WelcomeScreen.kt` | TODO |
| [006](006-course-time-range-banner.md) | Smooth Transition for Course Time Range Guidance Banner and Timeline Badge | MEDIUM | State indication & Preventing a jarring change | `app/.../courseform/CourseTimeRangeSection.kt` | TODO |

## Recommended Execution Order

To minimize merge conflicts, test regressions, and blast radius, execute implementation plans via `/build` in this sequence:

1. **Plan 001** (`001-permission-banner-dismissal.md`)
   - Severity: HIGH
   - Justification: Completely isolated component (`PermissionBanner.kt`). Resolves an abrupt 140dp layout snap when dismissing system permission alerts. Zero risk of touching schedule or form data models.

2. **Plan 003** (`003-course-form-validation-banner.md`)
   - Severity: HIGH
   - Justification: Stabilizes `CourseFormScreen.kt` vertical structure on validation failure (54dp displacement) before implementing sub-component motion inside the form.

3. **Plan 006** (`006-course-time-range-banner.md`)
   - Severity: MEDIUM
   - Justification: Polishes `CourseTimeRangeSection.kt` within the course form. Follows Plan 003 cleanly by refining duration error crossfades and badge tint transitions.

4. **Plan 002** (`002-weekly-day-tab-transition.md`)
   - Severity: MEDIUM
   - Justification: Implements smooth 180ms/120ms crossfade on day selection in `WeeklyScreen.kt`, stabilizing the container before item-level animations are attached.

5. **Plan 004** (`004-course-item-card-placement.md`)
   - Severity: LOW
   - Justification: Attaches non-bouncy spring `Modifier.animateItem` to course cards in `TodayScreen.kt` and `WeeklyScreen.kt`. Builds directly on top of the container layout established in Plan 002.

6. **Plan 005** (`005-welcome-screen-entrance.md`)
   - Severity: MEDIUM
   - Justification: Self-contained first-run onboarding screen (`WelcomeScreen.kt`). Uses the allowed delight budget for coordinated 450ms hero entrance without altering any recurring daily workflows.

## Verification Protocol

Each plan specifies both mechanical tests and feel checks:

- **Mechanical Verification**:
  - Run `./gradlew compileDebugKotlin` to verify type safety and Compose compiler compatibility.
  - Run `./gradlew test` to ensure zero regression in view models, reducers, and repositories.
- **Feel Checks**:
  - Set Android Animator duration scale to 5x / 10x in Developer Options to inspect frame continuity in slow motion.
  - Enable "Remove animations" under Android Accessibility settings to confirm all transitions degrade gracefully to instant or pure crossfade states.
