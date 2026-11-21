# 004 — Add Spatial Placement Animation to Course Cards in LazyColumn

- **Status**: DONE
- **Commit**: db3a229
- **Severity**: LOW
- **Category**: Teleporting state
- **Estimated scope**: 2 files (TodayScreen.kt, WeeklyScreen.kt), ~20 lines modified

## Problem

In `app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayScreen.kt:252` and `app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt:221`, course items are rendered in `LazyColumn` with stable keys:

```kotlin
/* app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayScreen.kt:251-264 — current */
} else {
    items(uiState.courses, key = { it.course.id }) { item ->
        CourseItemCard(
            course = item.course,
            weatherAlert = item.weatherAlert,
            onCourseClick = { onNavigateToCourseForm(item.course.id) },
            onWeatherBadgeClick = { alert, c ->
                selectedWeatherAlert = alert
                selectedCourseName = c.courseName
                showWeatherSheet = true
            }
        )
    }
}
```

```kotlin
/* app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt:221-233 — current */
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
```

When a course is added, removed, or toggled (such as setting `course.isActive` in the Weekly view), the remaining course cards instantly teleport to their new vertical coordinates. Without a spatial motion bridge, list mutations feel discontinuous and make it difficult for students to track which card moved or was dismissed.

## Target

Apply `Modifier.animateItem(...)` to each course card in the `LazyColumn` item scope. When list positions change, displaced cards smoothly glide to their new coordinates using a critically damped, non-bouncy spring (`Spring.StiffnessMediumLow`, `Spring.DampingRatioNoBouncy`).

```kotlin
/* target modifier specification */
Modifier.animateItem(
    placementSpec = spring(
        stiffness = Spring.StiffnessMediumLow,
        dampingRatio = Spring.DampingRatioNoBouncy
    )
)
```

Target properties: item layout bounds (`translationX`, `translationY`).
Reduced motion handling:
When reduced motion is enabled at the OS level, set `placementSpec = null` so items snap directly to their positions with zero displacement animation.

## Repo conventions to follow

- Jetpack Compose Foundation 1.7+ (Compose BOM 2024.11.00) `LazyItemScope.animateItem()`.
- Spring animation tokens from `androidx.compose.animation.core.Spring` and `androidx.compose.animation.core.spring`.
- Stable keys are already provided (`key = { it.course.id }` and `key = { it.id }`), satisfying the prerequisite for item animation.

## Steps

1. In `app/src/main/java/com/jadwalkuliahku/app/ui/today/TodayScreen.kt`:
   Add required imports:
   ```kotlin
   import androidx.compose.animation.core.Spring
   import androidx.compose.animation.core.spring
   ```
   Attach `Modifier.animateItem(...)` to `CourseItemCard`:
   ```kotlin
   items(uiState.courses, key = { it.course.id }) { item ->
       CourseItemCard(
           course = item.course,
           weatherAlert = item.weatherAlert,
           onCourseClick = { onNavigateToCourseForm(item.course.id) },
           onWeatherBadgeClick = { alert, c ->
               selectedWeatherAlert = alert
               selectedCourseName = c.courseName
               showWeatherSheet = true
           },
           modifier = Modifier.animateItem(
               placementSpec = spring(
                   stiffness = Spring.StiffnessMediumLow,
                   dampingRatio = Spring.DampingRatioNoBouncy
               )
           )
       )
   }
   ```

2. In `app/src/main/java/com/jadwalkuliahku/app/ui/weekly/WeeklyScreen.kt`:
   Add required imports:
   ```kotlin
   import androidx.compose.animation.core.Spring
   import androidx.compose.animation.core.spring
   ```
   Attach `Modifier.animateItem(...)` to the `Box` wrapping `CourseItemCard`:
   ```kotlin
   items(uiState.courses, key = { it.id }) { course ->
       Box(
           modifier = Modifier
               .padding(horizontal = 16.dp)
               .animateItem(
                   placementSpec = spring(
                       stiffness = Spring.StiffnessMediumLow,
                       dampingRatio = Spring.DampingRatioNoBouncy
                   )
               )
       ) {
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
   ```

## Boundaries

- Do NOT modify the internal implementation of `CourseItemCard.kt` or its ripple interactions.
- Do NOT alter database query order, DAO operations, or ViewModel state flows.
- Do NOT add scale or bounce effects to the placement transition (`dampingRatio` must strictly remain `Spring.DampingRatioNoBouncy`).
- Do NOT add new third-party animation libraries.

## Verification

- **Mechanical**:
  - Run `./gradlew compileDebugKotlin` and verify exit code 0.
  - Run `./gradlew test` and verify all tests pass.
- **Feel check**:
  - Open Weekly schedule screen with multiple courses.
  - Toggle a course active switch or delete a course.
  - Observe adjacent cards smoothly sliding up to fill the empty space over ~250ms without overshooting or bouncing.
  - Fling scroll through a long list of courses to confirm zero jank or frame drops.
  - In Android Accessibility settings, enable "Remove animations" and verify items reposition immediately without motion.
- **Done when**: Course items glide smoothly into new positions on insert, delete, or reorder, with zero compile warnings.
