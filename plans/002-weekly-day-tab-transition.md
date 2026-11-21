# 002 — Add Crossfade Transition on Weekly Day Tab Switch

- **Status**: DONE
- **Commit**: db3a229
- **Severity**: MEDIUM
- **Category**: Teleporting state
- **Estimated scope**: 1 file (WeeklyScreen.kt), ~35 lines modified

## Problem

In `app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt:163`, tapping day filter chips in the top `LazyRow` switches `uiState.selectedDayOfWeek`. Currently, the course list and empty state snap and teleport into view instantaneously without any visual transition:

```kotlin
/* app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt:162-234 — current */
// Courses or Empty state
if (uiState.courses.isEmpty()) {
    item {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCardLight,
            border = BorderStroke(1.dp, OutlineLight),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ... empty card content ...
            }
        }
    }
} else {
    items(uiState.courses, key = { it.id }) { course ->
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            CourseItemCard(
                course = course,
                showActiveToggle = true,
                onActiveToggle = { c, active ->
                    viewModel.toggleCourseActive(c, active)
                },
                onCourseClick = { onNavigateToCourseForm(it.id) }
            )
        }
    }
}
```

When switching between days, the sudden disappearance of the previous day's items and immediate appearance of the new day's items creates a jarring visual jump. Users cannot easily tell whether the list refreshed, causing cognitive friction during weekly schedule planning.

## Target

Wrap the schedule content area in `AnimatedContent` keyed by `uiState.selectedDayOfWeek`. When the user switches days, the previous day's schedule softly fades out over 120ms while the incoming day's schedule fades in over 180ms using `FastOutSlowInEasing`. The day chips remain pinned at the top for immediate access.

```kotlin
/* app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt — target transition specification */
AnimatedContent(
    targetState = uiState.selectedDayOfWeek,
    transitionSpec = {
        fadeIn(
            animationSpec = tween(
                durationMillis = 180,
                easing = FastOutSlowInEasing
            )
        ) togetherWith fadeOut(
            animationSpec = tween(
                durationMillis = 120,
                easing = FastOutSlowInEasing
            )
        )
    },
    label = "WeeklyDayScheduleCrossfade"
) { selectedDay ->
    // Schedule content for selectedDay
}
```

Reduced motion handling:
When system animations or reduced motion settings are enabled, replace the crossfade with an instant cut (`EnterTransition.None togetherWith ExitTransition.None`) or short 100ms fade.

## Repo conventions to follow

- Jetpack Compose animation primitives from `androidx.compose.animation`: `AnimatedContent`, `fadeIn`, `fadeOut`, `togetherWith`.
- Timing curve uses `androidx.compose.animation.core.FastOutSlowInEasing`.
- Day selection state is managed via `uiState.selectedDayOfWeek` collected via `collectAsStateWithLifecycle()`.
- Theme colors and tokens reference existing `com.jadwalkuliahku.app.ui.theme.*`.

## Steps

1. In `app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt`:
   Add required Compose animation imports:
   ```kotlin
   import androidx.compose.animation.AnimatedContent
   import androidx.compose.animation.core.FastOutSlowInEasing
   import androidx.compose.animation.core.tween
   import androidx.compose.animation.fadeIn
   import androidx.compose.animation.fadeOut
   import androidx.compose.animation.togetherWith
   ```

2. Refactor the body structure in `WeeklyScreen.kt` inside `Scaffold`:
   Keep the day selector tabs in a `LazyRow` at the top of a parent `Column`.
   Place `AnimatedContent` beneath the `LazyRow` to house the selected day's schedule:
   ```kotlin
   Column(
       modifier = Modifier
           .fillMaxSize()
           .padding(innerPadding)
   ) {
       // Day selector tabs (pinned at top)
       LazyRow(
           modifier = Modifier.fillMaxWidth(),
           contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
           horizontalArrangement = Arrangement.spacedBy(8.dp)
       ) {
           items(days) { (dayNum, dayName) ->
               val isSelected = uiState.selectedDayOfWeek == dayNum
               val courseCount = uiState.coursesCountByDay[dayNum] ?: 0
               FilterChip(
                   selected = isSelected,
                   onClick = { viewModel.selectDay(dayNum) },
                   label = {
                       Text(
                           text = if (courseCount > 0) "$dayName ($courseCount)" else dayName,
                           style = MaterialTheme.typography.labelMedium
                       )
                   },
                   colors = FilterChipDefaults.filterChipColors(
                       selectedContainerColor = IndigoPrimary,
                       selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                   )
               )
           }
       }

       // Animated schedule container
       AnimatedContent(
           targetState = uiState.selectedDayOfWeek,
           transitionSpec = {
               fadeIn(
                   animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
               ) togetherWith fadeOut(
                   animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
               )
           },
           modifier = Modifier.fillMaxSize(),
           label = "WeeklyDayScheduleCrossfade"
       ) { selectedDay ->
           val dayName = IndonesianDayUtils.getDayName(selectedDay)
           LazyColumn(
               state = listState,
               modifier = Modifier.fillMaxSize(),
               verticalArrangement = Arrangement.spacedBy(16.dp)
           ) {
               // Section Header
               item {
                   Row(
                       modifier = Modifier
                           .fillMaxWidth()
                           .padding(horizontal = 16.dp),
                       verticalAlignment = Alignment.CenterVertically,
                       horizontalArrangement = Arrangement.SpaceBetween
                   ) {
                       Text(
                           text = "Mata Kuliah $dayName",
                           style = MaterialTheme.typography.titleLarge,
                           color = TextPrimaryLight
                       )
                       Surface(
                           shape = RoundedCornerShape(12.dp),
                           color = SurfaceHighlightLight,
                           border = BorderStroke(1.dp, OutlineLight)
                       ) {
                           Text(
                               text = "${uiState.courses.size} Kuliah",
                               style = MaterialTheme.typography.labelMedium,
                               color = TextSecondaryLight,
                               modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                           )
                       }
                   }
               }

               // Courses or Empty state
               if (uiState.courses.isEmpty()) {
                   item {
                       WeeklyEmptyStateCard(
                           dayName = dayName,
                           onAddCourseClick = { onNavigateToCourseForm(0) }
                       )
                   }
               } else {
                   items(uiState.courses, key = { it.id }) { course ->
                       Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                           CourseItemCard(
                               course = course,
                               showActiveToggle = true,
                               onActiveToggle = { c, active ->
                                   viewModel.toggleCourseActive(c, active)
                               },
                               onCourseClick = { onNavigateToCourseForm(it.id) }
                           )
                       }
                   }
               }

               item { Spacer(modifier = Modifier.height(80.dp)) }
           }
       }
   }
   ```

## Boundaries

- Do NOT touch `WeeklyViewModel.kt` or domain models.
- Do NOT alter route definitions or navigation arguments in `AppNavigation.kt`.
- Do NOT add horizontal slide gestures that conflict with screen edge swipe navigation.
- Do NOT add new third-party animation dependencies.
- If existing code in `WeeklyScreen.kt` has drifted from commit `db3a229`, STOP and report before proceeding.

## Verification

- **Mechanical**:
  - Run `./gradlew compileDebugKotlin` and verify exit code 0.
  - Run `./gradlew test` and verify all unit tests pass.
- **Feel check**:
  - Launch app and navigate to Weekly schedule tab.
  - Tap Monday -> Tuesday -> Wednesday -> Thursday -> Friday in sequence.
  - Confirm the outgoing day content fades out over 120ms and the incoming day content fades in over 180ms.
  - Confirm day tabs remain fixed at the top and respond instantly without scroll hitch.
  - In Android Accessibility settings, enable "Remove animations" and verify the content transitions immediately without lag.
- **Done when**: Day selection changes transition cleanly via 180ms/120ms crossfade without UI jumping or compile errors.
