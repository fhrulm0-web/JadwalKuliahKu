# 003 — Animate Course Form Validation Error Banner

- **Status**: DONE
- **Commit**: db3a229
- **Severity**: HIGH
- **Category**: Preventing a jarring change
- **Estimated scope**: 1 file (`CourseFormScreen.kt`), ~25 lines changed

## Problem

When saving a course with invalid or incomplete data (e.g. empty course name), `CourseFormViewModel` sets `uiState.validationError`. In `CourseFormScreen.kt:213-229`, this error banner is conditionally inserted into `LazyColumn` via `if (uiState.validationError != null) { item { Surface(...) } }`.

When the error appears, it instantly teleports into the composition, violently pushing down the three form section cards (`Informasi Mata Kuliah`, `Jadwal & Waktu Kuliah`, `Pengingat & Kehadiran`) by ~54dp. When the student types a character or dismisses the error, the banner instantly vanishes, causing the entire form to snap upwards with another jarring layout jump.

```kotlin
// app/src/main/java/com/jadwalkuliahku/app/ui/courseform/CourseFormScreen.kt:213-229 — current
// Validation error banner if any
if (uiState.validationError != null) {
    item {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = uiState.validationError ?: "",
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}
```

## Target

Keep an `item` unconditionally in the `LazyColumn` and wrap the error banner `Surface` in `AnimatedVisibility`. When `uiState.validationError != null`, expand vertically and fade in over 220ms with `FastOutSlowInEasing`. When the error clears, shrink vertically and fade out over 200ms with `FastOutSlowInEasing`.

```kotlin
// target
item {
    AnimatedVisibility(
        visible = uiState.validationError != null,
        enter = expandVertically(
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        ) + fadeIn(
            animationSpec = tween(durationMillis = 180, easing = LinearOutSlowInEasing)
        ),
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
        ) + fadeOut(
            animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)
        )
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = uiState.validationError ?: "",
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}
```

## Repo conventions to follow

- Jetpack Compose Material 3 animations via standard `androidx.compose.animation.*` primitives.
- Standard Android cubic-bezier easing curves: `FastOutSlowInEasing` (`cubic-bezier(0.4, 0.0, 0.2, 1.0)`), `LinearOutSlowInEasing`, `FastOutLinearInEasing`.
- Reduced motion: When accessibility animations are disabled, Compose `tween` specs gracefully snap or skip frame interpolation.

## Steps

1. In `app/src/main/java/com/jadwalkuliahku/app/ui/courseform/CourseFormScreen.kt`, add the required animation imports:
   ```kotlin
   import androidx.compose.animation.AnimatedVisibility
   import androidx.compose.animation.core.FastOutLinearInEasing
   import androidx.compose.animation.core.FastOutSlowInEasing
   import androidx.compose.animation.core.LinearOutSlowInEasing
   import androidx.compose.animation.core.tween
   import androidx.compose.animation.expandVertically
   import androidx.compose.animation.fadeIn
   import androidx.compose.animation.fadeOut
   import androidx.compose.animation.shrinkVertically
   ```

2. Replace the conditional `if (uiState.validationError != null)` block at lines 213-229 with an unconditional `item` containing `AnimatedVisibility`:
   ```kotlin
   // Validation error banner with smooth expansion and collapse
   item {
       AnimatedVisibility(
           visible = uiState.validationError != null,
           enter = expandVertically(
               animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
           ) + fadeIn(
               animationSpec = tween(durationMillis = 180, easing = LinearOutSlowInEasing)
           ),
           exit = shrinkVertically(
               animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
           ) + fadeOut(
               animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)
           )
       ) {
           Surface(
               shape = RoundedCornerShape(12.dp),
               color = MaterialTheme.colorScheme.errorContainer,
               border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
               modifier = Modifier.fillMaxWidth()
           ) {
               Text(
                   text = uiState.validationError ?: "",
                   color = MaterialTheme.colorScheme.onErrorContainer,
                   style = MaterialTheme.typography.bodyMedium,
                   modifier = Modifier.padding(14.dp)
               )
           }
       }
   }
   ```

## Boundaries

- Do NOT touch `CourseTimePickerDialog.kt`, `CourseTimeRangeSection.kt`, or `ScheduleConflictDialog.kt`.
- Do NOT change validation logic or error message contents in `CourseFormViewModel.kt`.
- Do NOT modify colors, padding, corner radius, or typography of the error `Surface`.
- If lines around 213-229 in `CourseFormScreen.kt` do not match the verbatim code snippet, STOP and report.

## Verification

- **Mechanical**: Run `./gradlew compileDebugKotlin` to verify compilation passes with zero errors.
- **Feel check**:
  - Open `CourseFormScreen` with blank fields and tap "Simpan Mata Kuliah". Confirm the error banner smoothly expands downward over 220ms instead of popping instantly.
  - Enter a valid course name to clear the error. Confirm the banner smoothly collapses upward over 200ms without layout stutter.
  - Rapidly tap save with invalid input; confirm the animation retargets cleanly without visual clipping or jerky restarts.
  - Under Android Developer Options / Accessibility, enable "Remove animations" and verify the banner switches cleanly without frame hanging.
- **Done when**: Validation error banner expands and collapses smoothly on validation state changes, eliminating all sudden vertical layout jumps.
