# 006 — Smooth Transition for Course Time Range Guidance Banner and Timeline Badge

- **Status**: DONE
- **Commit**: db3a229
- **Severity**: MEDIUM
- **Category**: State indication & Preventing a jarring change
- **Estimated scope**: 1 file (`CourseTimeRangeSection.kt`), ~35 lines changed

## Problem

In `CourseTimeRangeSection.kt`, the duration between start time and end time determines validity (`val isInvalid = durationMinutes <= 0`).

When `isInvalid` flips between `false` and `true` (e.g. when adjusting the start time past the end time or clicking preset buttons):
1. At lines 203-255, the inline guidance banner hard-cuts with an abrupt visual snap between the valid state card (`SurfaceCardLight` with checkmark icon and "Total durasi: ...") and the error alert card (`errorContainer` with warning icon and "Jam selesai harus setelah...").
2. At lines 136-152, the center duration badge background instantly snaps between `SapphireBlue.copy(0.12f)` and `MaterialTheme.colorScheme.errorContainer`, while the border snaps between `SapphireBlue.copy(0.25f)` and `MaterialTheme.colorScheme.error`.

```kotlin
// app/src/main/java/com/jadwalkuliahku/app/ui/courseform/CourseTimeRangeSection.kt:136-152 — current
Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (isInvalid) MaterialTheme.colorScheme.errorContainer else SapphireBlue.copy(alpha = 0.12f),
    border = BorderStroke(
        1.dp,
        if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue.copy(alpha = 0.25f)
    )
) {
    Text(
        text = if (durationMinutes > 0) formatShortDuration(durationMinutes) else "!",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
    )
}
```

```kotlin
// app/src/main/java/com/jadwalkuliahku/app/ui/courseform/CourseTimeRangeSection.kt:203-255 — current
if (!isInvalid) {
    val sksLabel = getAcademicSksLabel(durationMinutes)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceCardLight,
        border = BorderStroke(1.dp, OutlineLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = TealSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Total durasi: ${formatDurationText(durationMinutes)}${if (sksLabel != null) " • $sksLabel" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryLight
            )
        }
    }
} else {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Jam selesai harus setelah ${formatMinutesToTime(startTimeMinutes)}. Ketuk jam selesai atau pilih preset SKS di bawah.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
```

## Target

1. Wrap the guidance banner branching logic in `AnimatedContent(targetState = isInvalid)` with a crossfade spec (`fadeIn(180ms)` together with `fadeOut(140ms)` using `FastOutSlowInEasing`).
2. Interpolate the timeline duration badge colors smoothly using `animateColorAsState` for container background, border, and text color over 180ms with `FastOutSlowInEasing`.

```kotlin
// target badge colors
val badgeContainerColor by animateColorAsState(
    targetValue = if (isInvalid) MaterialTheme.colorScheme.errorContainer else SapphireBlue.copy(alpha = 0.12f),
    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
    label = "badgeContainerColor"
)
val badgeBorderColor by animateColorAsState(
    targetValue = if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue.copy(alpha = 0.25f),
    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
    label = "badgeBorderColor"
)
val badgeTextColor by animateColorAsState(
    targetValue = if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue,
    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
    label = "badgeTextColor"
)
```

```kotlin
// target banner
AnimatedContent(
    targetState = isInvalid,
    transitionSpec = {
        fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)) togetherWith
            fadeOut(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
    },
    label = "GuidanceBannerTransition"
) { invalid ->
    if (!invalid) {
        val sksLabel = getAcademicSksLabel(durationMinutes)
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = SurfaceCardLight,
            border = BorderStroke(1.dp, OutlineLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = TealSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Total durasi: ${formatDurationText(durationMinutes)}${if (sksLabel != null) " • $sksLabel" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight
                )
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Jam selesai harus setelah ${formatMinutesToTime(startTimeMinutes)}. Ketuk jam selesai atau pilih preset SKS di bawah.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
```

## Repo conventions to follow

- Jetpack Compose `AnimatedContent` and `togetherWith` transition builder from `androidx.compose.animation.*`.
- Color transition interpolation via `animateColorAsState` with standard `FastOutSlowInEasing`.
- Reduced motion: instant cut when accessibility animation scale is set to zero.

## Steps

1. In `app/src/main/java/com/jadwalkuliahku/app/ui/courseform/CourseTimeRangeSection.kt`, add the required animation imports:
   ```kotlin
   import androidx.compose.animation.AnimatedContent
   import androidx.compose.animation.animateColorAsState
   import androidx.compose.animation.core.FastOutSlowInEasing
   import androidx.compose.animation.core.tween
   import androidx.compose.animation.fadeIn
   import androidx.compose.animation.fadeOut
   import androidx.compose.animation.togetherWith
   ```

2. Inside `CourseTimeRangeSection` (near line 58), define animated color states for the center timeline badge:
   ```kotlin
   val badgeContainerColor by animateColorAsState(
       targetValue = if (isInvalid) MaterialTheme.colorScheme.errorContainer else SapphireBlue.copy(alpha = 0.12f),
       animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
       label = "badgeContainerColor"
   )
   val badgeBorderColor by animateColorAsState(
       targetValue = if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue.copy(alpha = 0.25f),
       animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
       label = "badgeBorderColor"
   )
   val badgeTextColor by animateColorAsState(
       targetValue = if (isInvalid) MaterialTheme.colorScheme.error else SapphireBlue,
       animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
       label = "badgeTextColor"
   )
   ```

3. Update the duration badge `Surface` and `Text` at lines 136-152 to use `badgeContainerColor`, `badgeBorderColor`, and `badgeTextColor`:
   ```kotlin
   Surface(
       shape = RoundedCornerShape(12.dp),
       color = badgeContainerColor,
       border = BorderStroke(1.dp, badgeBorderColor)
   ) {
       Text(
           text = if (durationMinutes > 0) formatShortDuration(durationMinutes) else "!",
           style = MaterialTheme.typography.labelSmall,
           fontWeight = FontWeight.SemiBold,
           color = badgeTextColor,
           modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
       )
   }
   ```

4. Wrap the guidance banner if-else block at lines 203-255 in `AnimatedContent(targetState = isInvalid)` with the 180ms/140ms crossfade transition spec.

## Boundaries

- Do NOT modify time calculation logic, preset definitions in `AcademicPresets`, or duration format utilities (`IndonesianDayUtils`, `formatDurationText`).
- Do NOT touch start time or end time picker click listeners.
- Do NOT alter outer container margins, card elevation, or button dimensions.
- If lines around 136-152 or 203-255 in `CourseTimeRangeSection.kt` do not match the verbatim code snippet, STOP and report.

## Verification

- **Mechanical**: Run `./gradlew compileDebugKotlin` to verify compilation passes with zero errors.
- **Feel check**:
  - In `CourseFormScreen`, select start time 10:00 and end time 09:00. Confirm the guidance banner crossfades smoothly from teal to red without flickering.
  - Observe the center duration badge ("!"): confirm its background and border interpolate smoothly from blue to red over 180ms.
  - Click a "2 SKS" preset button: confirm the guidance banner crossfades back to the valid duration info and the badge color interpolates back to blue without abrupt snapping.
  - Enable system "Remove animations" accessibility setting; confirm state updates instantly without intermediate frame latency.
- **Done when**: Guidance banner and duration badge transition seamlessly between valid and invalid schedule states with zero jarring color pops.
