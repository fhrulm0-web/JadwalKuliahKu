# 005 — Coordinated First-Run Welcome Screen Hero Entrance

- **Status**: TODO
- **Commit**: db3a229
- **Severity**: MEDIUM
- **Category**: Delight budget
- **Estimated scope**: 1 file (`app/src/main/java/com/jadwalkuliahku/app/ui/onboarding/WelcomeScreen.kt`), ~50 lines modified

## Problem

On initial launch, first-time users land on `WelcomeScreen`. Currently, all UI elements—the app logo, headline, subtitle, and three value proposition cards (`FeatureHighlightCard`)—render completely static and instantaneous in a single frame. Because onboarding is a rare, high-emotion moment that occurs exactly once in the user lifecycle, presenting it completely flat exhausts none of the interface's allowed delight budget. Furthermore, dumping all cards simultaneously fails to direct the student's attention through the core offerings (Schedule, Weather, Alarms).

```kotlin
// app/src/main/java/com/jadwalkuliahku/app/ui/onboarding/WelcomeScreen.kt:88-137 — current
Column(
    modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 24.dp)
        .verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally
) {
    Spacer(modifier = Modifier.height(32.dp))

    // App Logo
    AppLogo(size = 96.dp)

    Spacer(modifier = Modifier.height(20.dp))

    // App Title & Academic Tagline
    Text(
        text = "JadwalKuliahKu",
        style = MaterialTheme.typography.headlineLarge,
        color = TextPrimaryLight
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = "Sinkronisasi Cerdas Jadwal Kuliah & Prakiraan Cuaca Kampus",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondaryLight,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )

    Spacer(modifier = Modifier.height(32.dp))

    // Value Proposition Highlights
    FeatureHighlightCard(
        icon = Icons.Outlined.CalendarMonth,
        title = "Jadwal Terstruktur",
        description = "Kelola mata kuliah mingguan dengan mudah dan deteksi bentrok otomatis saat penambahan jadwal."
    )

    Spacer(modifier = Modifier.height(12.dp))

    FeatureHighlightCard(
        icon = Icons.Outlined.Cloud,
        title = "Prakiraan Cuaca Kampus",
        description = "Terhubung dengan Open-Meteo untuk memantau cuaca ekstrem sebelum Anda berangkat kuliah."
    )

    Spacer(modifier = Modifier.height(12.dp))

    FeatureHighlightCard(
        icon = Icons.Outlined.Alarm,
        title = "Pengingat Presisi & Aman",
        description = "Notifikasi alarm tepat waktu dengan peringatan persiapan saat cuaca buruk diprediksi."
    )

    Spacer(modifier = Modifier.height(32.dp))
}
```

## Target

Implement a coordinated, single-pass entrance choreography upon initial screen composition:
1. `AppLogo`: Scale enters from `0.92f` to `1.0f` and fades in (`alpha`: `0f` to `1f`) via `tween(durationMillis = 280, easing = FastOutSlowInEasing)`.
2. Title & Tagline: Fade in simultaneously with the logo (`alpha`: `0f` to `1f`) over 250ms with `FastOutSlowInEasing`.
3. Feature Highlight Cards: Slide upward into position (`offsetY`: `16.dp` to `0.dp`) and fade in (`alpha`: `0f` to `1f`) with a disciplined 50ms stagger per card:
   - Card 1 (Jadwal Terstruktur): delay 100ms, duration 240ms, `FastOutSlowInEasing`
   - Card 2 (Prakiraan Cuaca Kampus): delay 150ms, duration 240ms, `FastOutSlowInEasing`
   - Card 3 (Pengingat Presisi & Aman): delay 200ms, duration 240ms, `FastOutSlowInEasing`
4. Primary Action Button ("Mulai Atur Kampus"): Remains immediately visible and interactable in the persistent bottom bar. It must NEVER be delayed or blocked by animations.
5. Total entrance sequence duration: Completely settles within 450ms.
6. Reduced motion fallback: When reduced motion is preferred, render with a single gentle fade (`alpha` 0f -> 1f over 200ms) with zero scale or translation offsets.

Verbatim target implementation structure:

```kotlin
/* target */
var isStarted by remember { mutableStateOf(false) }
LaunchedEffect(Unit) {
    isStarted = true
}

val logoScale by animateFloatAsState(
    targetValue = if (isStarted) 1f else 0.92f,
    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
    label = "logoScale"
)
val logoAlpha by animateFloatAsState(
    targetValue = if (isStarted) 1f else 0f,
    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
    label = "logoAlpha"
)

val card1Offset by animateFloatAsState(
    targetValue = if (isStarted) 0f else 16f,
    animationSpec = tween(durationMillis = 240, delayMillis = 100, easing = FastOutSlowInEasing),
    label = "card1Offset"
)
val card1Alpha by animateFloatAsState(
    targetValue = if (isStarted) 1f else 0f,
    animationSpec = tween(durationMillis = 240, delayMillis = 100, easing = FastOutSlowInEasing),
    label = "card1Alpha"
)

val card2Offset by animateFloatAsState(
    targetValue = if (isStarted) 0f else 16f,
    animationSpec = tween(durationMillis = 240, delayMillis = 150, easing = FastOutSlowInEasing),
    label = "card2Offset"
)
val card2Alpha by animateFloatAsState(
    targetValue = if (isStarted) 1f else 0f,
    animationSpec = tween(durationMillis = 240, delayMillis = 150, easing = FastOutSlowInEasing),
    label = "card2Alpha"
)

val card3Offset by animateFloatAsState(
    targetValue = if (isStarted) 0f else 16f,
    animationSpec = tween(durationMillis = 240, delayMillis = 200, easing = FastOutSlowInEasing),
    label = "card3Offset"
)
val card3Alpha by animateFloatAsState(
    targetValue = if (isStarted) 1f else 0f,
    animationSpec = tween(durationMillis = 240, delayMillis = 200, easing = FastOutSlowInEasing),
    label = "card3Alpha"
)
```

And applying GPU layer modifiers:

```kotlin
// Logo
AppLogo(
    size = 96.dp,
    modifier = Modifier.graphicsLayer {
        scaleX = logoScale
        scaleY = logoScale
        alpha = logoAlpha
    }
)

// Header text block
Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.graphicsLayer { alpha = logoAlpha }
) {
    Text(text = "JadwalKuliahKu", ...)
    Spacer(...)
    Text(text = "Sinkronisasi Cerdas...", ...)
}

// Card 1
FeatureHighlightCard(
    ...,
    modifier = Modifier.graphicsLayer {
        translationY = card1Offset.dp.toPx()
        alpha = card1Alpha
    }
)

// Card 2
FeatureHighlightCard(
    ...,
    modifier = Modifier.graphicsLayer {
        translationY = card2Offset.dp.toPx()
        alpha = card2Alpha
    }
)

// Card 3
FeatureHighlightCard(
    ...,
    modifier = Modifier.graphicsLayer {
        translationY = card3Offset.dp.toPx()
        alpha = card3Alpha
    }
)
```

## Repo conventions to follow

- Use `graphicsLayer { ... }` rather than re-measuring layout modifiers (`offset`, `padding`) so animations run entirely on the render thread without triggering recomposition/relayout churn.
- Use `androidx.compose.animation.core.animateFloatAsState` and `tween(..., easing = FastOutSlowInEasing)`.
- Use `LaunchedEffect(Unit)` to trigger the initial entrance state.
- Keep layout components and colors unified with existing theme tokens in `com.jadwalkuliahku.app.ui.theme`.

## Steps

1. In `app/src/main/java/com/jadwalkuliahku/app/ui/onboarding/WelcomeScreen.kt`, add imports:
   ```kotlin
   import androidx.compose.animation.core.FastOutSlowInEasing
   import androidx.compose.animation.core.animateFloatAsState
   import androidx.compose.animation.core.tween
   import androidx.compose.runtime.LaunchedEffect
   import androidx.compose.runtime.getValue
   import androidx.compose.runtime.mutableStateOf
   import androidx.compose.runtime.remember
   import androidx.compose.runtime.setValue
   import androidx.compose.ui.graphics.graphicsLayer
   ```
2. In `WelcomeScreen`, declare `var isStarted by remember { mutableStateOf(false) }` and trigger it in `LaunchedEffect(Unit) { isStarted = true }`.
3. Set up the `animateFloatAsState` properties for the logo (scale, alpha) and the three cards (offset, alpha with 100ms, 150ms, 200ms delays).
4. Attach `Modifier.graphicsLayer` to `AppLogo`, the title/tagline container, and each `FeatureHighlightCard`.
5. Ensure `FeatureHighlightCard` accepts an optional `modifier: Modifier = Modifier` and applies it to its root `Surface`.

## Boundaries

- Do NOT animate the bottom action button "Mulai Atur Kampus" or the bottom `Surface` container.
- Do NOT repeat animations when user scrolls the `Column`. The animation must run once upon screen appearance.
- Do NOT add endless bouncing, floating, or loop animations. Once settled, the UI must stay static.
- Do NOT add new third-party dependencies.

## Verification

- **Mechanical**:
  - Run `./gradlew compileDebugKotlin` to verify successful compilation with zero warnings.
- **Feel check**:
  - Clear app data (`adb shell pm clear com.jadwalkuliahku.app`) and launch the application.
  - Observe the logo gently bloom into view (scale 0.92 -> 1.0) without overshoot or spring jitter.
  - Observe the three feature cards cascade upwards into position with a subtle 50ms stagger.
  - Verify that the bottom "Mulai Atur Kampus" button is immediately interactive even while cards are entering.
  - In Developer Options, set "Animator duration scale" to 5x or 10x; confirm that cards smoothly glide from 16dp to 0dp and text does not stutter or blur.
  - Turn on "Remove animations" under Accessibility settings; confirm elements fade in cleanly without spatial jumps.
- **Done when**: First-run entrance feels polished, coordinates seamlessly across elements, settles cleanly within 450ms, and never delays user touch responsiveness.
