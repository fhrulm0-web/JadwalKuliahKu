# 001 — Smooth Permission Banner Dismissal and Collapse

- **Status**: DONE
- **Commit**: db3a229
- **Severity**: HIGH
- **Category**: Preventing a jarring change
- **Estimated scope**: 1 file (`app/src/main/java/com/jadwalkuliahku/app/ui/components/PermissionBanner.kt`), ~35 lines modified

## Problem

When the user taps the close button on the permission warning banner, `isDismissed` flips to `true` and the composable executes an immediate `return`. This causes the entire ~140dp tall banner (title, description, and action button) to instantaneously disappear from the viewport in a single frame. All content below the banner jerks upward abruptly, disorienting the user and breaking their reading flow.

```kotlin
// app/src/main/java/com/jadwalkuliahku/app/ui/components/PermissionBanner.kt:42-46 — current
var isDismissed by rememberSaveable { mutableStateOf(false) }

if (isDismissed || (!permissionsState.isExactAlarmMissing && !permissionsState.isNotificationMissing)) {
    return
}
```

and the presentation surface:

```kotlin
// app/src/main/java/com/jadwalkuliahku/app/ui/components/PermissionBanner.kt:69-74 — current
Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = weatherColors.level1Bg,
    border = BorderStroke(1.dp, weatherColors.level1Border)
) {
```

## Target

Wrap the banner card in Jetpack Compose's `AnimatedVisibility`. When dismissed or when permissions are granted, the banner must smoothly collapse vertically while fading out, allowing surrounding layout elements to glide into place.

```kotlin
/* target */
val isVisible = !isDismissed && (permissionsState.isExactAlarmMissing || permissionsState.isNotificationMissing)

AnimatedVisibility(
    visible = isVisible,
    enter = expandVertically(
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    ) + fadeIn(
        animationSpec = tween(durationMillis = 180, easing = LinearOutSlowInEasing)
    ),
    exit = shrinkVertically(
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    ) + fadeOut(
        animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)
    ),
    modifier = modifier
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = weatherColors.level1Bg,
        border = BorderStroke(1.dp, weatherColors.level1Border)
    ) {
        // existing Column and content
    }
}
```

Exact transition parameters:
- `expandVertically`: duration 200ms, easing `FastOutSlowInEasing` (Cubic 0.4, 0.0, 0.2, 1.0)
- `fadeIn`: duration 180ms, easing `LinearOutSlowInEasing` (Cubic 0.0, 0.0, 0.2, 1.0)
- `shrinkVertically`: duration 200ms, easing `FastOutSlowInEasing` (Cubic 0.4, 0.0, 0.2, 1.0)
- `fadeOut`: duration 150ms, easing `FastOutLinearInEasing` (Cubic 0.4, 0.0, 1.0, 1.0)
- Reduced motion fallback: When reduced motion is requested, use pure crossfade (`fadeIn(180)` / `fadeOut(150)`) with zero vertical height collapse displacement.

## Repo conventions to follow

- Jetpack Compose standard animation APIs: use `androidx.compose.animation.AnimatedVisibility`, `expandVertically`, `shrinkVertically`, `fadeIn`, `fadeOut`.
- Standard easing curves from `androidx.compose.animation.core.FastOutSlowInEasing`, `LinearOutSlowInEasing`, and `FastOutLinearInEasing`.
- Theme colors referenced from `LocalWeatherColors.current`.
- Preserve state preservation using `rememberSaveable { mutableStateOf(false) }`.

## Steps

1. In `app/src/main/java/com/jadwalkuliahku/app/ui/components/PermissionBanner.kt`, add the necessary Compose animation imports:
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
2. Remove the early `return` check at lines 44-46.
3. Compute `val isVisible = !isDismissed && (permissionsState.isExactAlarmMissing || permissionsState.isNotificationMissing)`.
4. Wrap the root `Surface` inside `AnimatedVisibility(visible = isVisible, enter = ..., exit = ..., modifier = modifier)`.
5. Ensure the inner `Surface` receives `modifier = Modifier.fillMaxWidth()` (moving the parent `modifier` parameter to `AnimatedVisibility`).

## Boundaries

- Do NOT touch `rememberAppPermissionsState()` or permission intent launchers in `PermissionUtils.kt`.
- Do NOT change the layout structure, typography, button styles, or dismiss callback (`isDismissed = true`) inside `BannerActionConfig` or `Surface`.
- Do NOT introduce external animation libraries (e.g. Lottie). Built-in Compose animation primitives only.
- If the signature or content of `PermissionBanner.kt` has drifted from commit `db3a229`, stop and report immediately.

## Verification

- **Mechanical**:
  - Run `./gradlew compileDebugKotlin` to verify type safety and import resolution.
  - Confirm zero deprecation warnings or missing symbols.
- **Feel check**:
  - Launch the app with ungranted exact alarm or notification permissions so the banner is visible.
  - Click the close ("X") button at top right of the banner.
  - Confirm the banner smoothly collapses vertically over 200ms while fading out over 150ms without visual hitching.
  - Confirm the content below slides upward gracefully to take its place without sudden 1-frame position jumping.
  - In Android Developer Options, set "Animator duration scale" to 5x or 10x; inspect in slow motion to confirm no border flickering or content clipping occurs during collapse.
  - Turn on "Remove animations" under Accessibility settings; confirm banner exits via gentle opacity fade with zero jarring layout bounce.
- **Done when**: Dismissing the banner produces a clean, jitter-free 200ms vertical collapse with no 1-frame jump.
