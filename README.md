# Animatables

[![Maven Central](https://img.shields.io/maven-central/v/com.singleoriginapps/animatables?label=Maven%20Central&color=blue)](https://central.sonatype.com/artifact/com.singleoriginapps/animatables)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin%20Multiplatform-Android%20%7C%20iOS%20%7C%20Desktop%20%7C%20Wasm-purple.svg)](https://kotlinlang.org)

Animatables is a Compose Multiplatform library providing theme-aware motion components based on Material 3 Expressive motion tokens.

[Web gallery](https://flatspyder.github.io/animatables/) · [Compatibility](COMPATIBILITY.md) · [Migration](MIGRATION.md) · [Benchmarks](BENCHMARKS.md) · [Roadmap](ROADMAP.md) · [Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md)

| [Action feedback](https://flatspyder.github.io/animatables/#AsyncActionButton) | [Audio waveform](https://flatspyder.github.io/animatables/#AudioWaveform) | [Place-value numbers](https://flatspyder.github.io/animatables/#NumberPopIn) |
| --- | --- | --- |
| ![Save action](artwork/AsyncActionButton.png) | ![Audio energy bars](artwork/AudioWaveform.png) | ![Formatted balance](artwork/NumberPopIn.png) |

## Choose a component

| Task | Start with | When to choose another component |
| --- | --- | --- |
| Replace a status | `AnimatedStatusText` | Use `TextStateSwap` to customize typography or replay the same label. |
| Show incoming words | `StreamingText` | Use `TextReveal` when the whole paragraph is already available. |
| Update an amount | `NumberPopIn` | Use `AnimatedCountBadge` for a compact count. |
| Load a screen | `LoadingContent` | Use `RefreshableContent` to keep existing content during refresh and retry. |
| Confirm a task | `CompletionSpinner` | Use `AsyncActionButton` when the action and feedback belong in one control. |

### Choosing a transition

- **Changing layout** — `MotionContent` takes a state and a composable slot. Use it to replace a summary with details, for example. The fade, slide and size transition also drive `AsyncActionButton`.
- **Changing label** — `TextStateSwap` lets the outgoing text clear before the next label enters. `AnimatedStatusText` uses it with Material body typography. Both expose one polite live region, so use them for meaningful changes such as “Saving” to “Saved”.
- **Cycling phrases** — `RotatingText` uses the same text transition and wraps a caller-supplied index. It skips live announcements. The host controls when to advance or pause.

For continuous progress, use `animateMetricAsState` to drive several views from the same value. The Upload Report recipe uses one animated fraction for the ring and percentage, with a quiet status label that changes to “Uploaded” on completion.

## Motion and interaction

For localized actions, add `widthPolicy = ActionButtonWidth.WidestLabel` to `AsyncActionButton` and omit the fixed width. Use a changing event ID for one-shot feedback (`Modifier.shake` / `Modifier.pulse`). The first composition stays still.

```kotlin
Text(message, modifier = Modifier.shake(validationAttempt))
Text(total, modifier = Modifier.pulse(updateId))
```

Advance `RotatingText` from the host. Supply seconds to `AnimatedTimer` from a clock you control. Pass a zero-based index and a localized position label to `AnimatedPageIndicator` or `AnimatedStepIndicator`. For exact formatted values, prefer `NumberPopIn` (or `AnimatedCurrency` for exact minor-unit amounts) over floating-point interpolation.

### In source for the next release

Keep one `StatusCheck` mounted. Pass `null` for the pending outline, then set `CheckStatus.Success`, `Warning` or `Error`. The circle comes into focus on entry and blurs back to the outline when cleared. Changing a visible outcome redraws the symbol in place. Only change `replayKey` to repeat the entrance. `SuccessCheck`, `WarningMark`, `ErrorMark` and `TaskTimeline` share the same drawing and motion.

```kotlin
StatusCheck(status = outcome, label = localizedOutcome)
AnimatedFraction(done, total, label = progressLabel)

val presses = remember { MutableInteractionSource() }
Button(
    onClick = onSubmit,
    interactionSource = presses,
    modifier = Modifier.pressScale(presses),
) { Text(submitLabel) }
Text(message, Modifier.shake(attempt).highlightOnChange(attempt).padding(8.dp))
```

Share the button’s interaction source so cancellation, keyboard input and focus stay with Material. Use `Modifier.breathe(active = processing)` for a subtle, pausable emphasis. These modifiers respect `AnimatablesMotion` and system motion preferences.

Pass a new list to `AnimatedSparkline` when the data changes. Keep `replayKey` stable so the existing curve moves into place. The default update spring leaves room for a small rebound at both extremes, even if the sample count changes. The initial sweep and explicit replays use Material Expressive spatial motion. Override either phase independently.

```kotlin
// Instant data changes with the default entrance.
AnimatedSparkline(samples, trendLabel, animationSpec = snap())

// Spring between trends after a timed entrance.
AnimatedSparkline(samples, trendLabel, revealSpec = tween(650))
```

Use `TaskTimeline(tasks, taskKey = { it.name })` if names are unique and stable across updates. For a fixed sequence, `TaskTimeline(tasks)` tracks rows by position. For a short list of non-interactive labels, `StaggeredContent(stops.size, visible = expanded, animateExit = true) { Text(stops[it]) }` keeps space for the rows until they finish leaving. Place the disclosure button outside the group.

---

## Interactive recipes

Open [Recipes](https://flatspyder.github.io/animatables/#recipes) in the web gallery. Try saving a draft offline, adding a styled sentence to a travel summary, pausing a voice note, updating a bank balance, refreshing an inbox and completing a file upload. Both the gallery and Android catalog show the same [Compose functions](catalog/src/shared/kotlin/com/singleoriginapps/animatables/samples/Recipes.kt). Select **Imports** to include dependencies in the copied code. Select **Simulation** to include the [sample data and actions](catalog/src/shared/kotlin/com/singleoriginapps/animatables/samples/RecipeScenarios.kt).

The next release adds [AI Conversation](https://flatspyder.github.io/animatables/#AiConversation) and [Voice Assistant](https://flatspyder.github.io/animatables/#VoiceAssistant). Try them in the [local gallery](web-gallery/README.md). AI Conversation places `ThinkingStates(fromStart = true)` beside the activity indicator. The shimmer stops at the first words. The stream key stays stable across appends and changes for a follow-up. Voice Assistant uses `LiveCaptionText` to mark each spoken word with the theme’s primary color while keeping the whole caption readable.

The examples use simulated events. Your app supplies real state, timestamps and audio samples. For inline styles use the `StreamingText(AnnotatedString)` overload. The host handles link interactions.

```kotlin
val summary = buildAnnotatedString {
    append("Next stop ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(destination) }
}
StreamingText(text = summary, streamKey = tripId)
```

In a detail view, open **Inspect layout and motion** to test larger text, change the layout direction, or copy the current configuration. Where the browser supports canvas recording, capture an action and replay it at quarter, half or full speed. The clip stays in memory in that tab.

## Supported Platforms

| Platform | Target | Details |
| :--- | :--- | :--- |
| **Android** | API 24+ (compile SDK 37.2) | Uses platform animation clock and ICU text handling. API 31+ uses native `RenderEffect` for soft-focus effects; API 24–30 falls back to travel and fade. |
| **iOS** | `iosArm64`, `iosSimulatorArm64` | Skia blur and platform Unicode segmentation. Observes system reduced motion. |
| **Desktop (JVM)** | Java 17+ (macOS, Linux, Windows) | Skia blur. Observes `AnimatablesMotion` preference. |
| **Web** | Kotlin/Wasm (`wasmJs`) | Skia blur. Observes CSS `prefers-reduced-motion`. |

See [COMPATIBILITY.md](COMPATIBILITY.md) for the full toolchain and dependency matrix (Kotlin 2.5.0, Compose 1.13.1, Material 3 1.5.0, Compose Multiplatform 1.13.0, AGP 9.5.3), and [MIGRATION.md](MIGRATION.md) for changes since `0.1.0-alpha02`.

---

## Download

Animatables is published to Maven Central under `com.singleoriginapps`.

### Compose Multiplatform

Add the dependency to your `commonMain` source set:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("com.singleoriginapps:animatables:0.1.0-alpha03")
        }
    }
}
```

### Android

For Android-only projects, add the dependency to `dependencies`:

```kotlin
dependencies {
    implementation("com.singleoriginapps:animatables:0.1.0-alpha03")
}
```

---

## Theme Setup

Components inherit colors, shapes, typography, and motion tokens directly from `MaterialTheme` (or `MaterialExpressiveTheme`). No custom theme wrapper is required:

```kotlin
MaterialTheme {
    AppContent()
}
```

---

## Usage

### Action button with state feedback

`AsyncActionButton` is a native Material button that coordinates `Idle`, `Working`, `Success`, and `Error` states. An anchored leading icon slot and vertical label transitions prevent button width shifts (supply localized labels from your app's string resources; pass `widthPolicy = ActionButtonWidth.WidestLabel` to size automatically for the widest localized label):

```kotlin
var state by remember { mutableStateOf(AsyncActionState.Idle) }

AsyncActionButton(
    state = state,
    onClick = {
        state = AsyncActionState.Working
        viewModel.save(
            onSuccess = { state = AsyncActionState.Success },
            onError = { state = AsyncActionState.Error },
        )
    },
    modifier = Modifier.width(220.dp),
    label = "Save changes",
    workingLabel = "Saving…",
    successLabel = "Saved",
    errorLabel = "Retry",
)
```

### Streamed text

`StreamingText` displays text updates with word-level opacity fades on a single measured paragraph layout, preserving native text wrapping and RTL shaping without layout reflow:

```kotlin
StreamingText(
    text = responseText,
    streamKey = messageId,
    style = MaterialTheme.typography.bodyLarge,
)
```

### Place-value rolling numbers

`NumberPopIn` rolls changed digits directionally while keeping unchanged digits stationary. Setting `anchor = NumberFlowAnchor.Decimal` maintains column alignment as values change:

```kotlin
NumberPopIn(
    value = "$1,250.00",
    anchor = NumberFlowAnchor.Decimal,
    style = MaterialTheme.typography.headlineMedium,
)
```

### Retained refresh and error recovery

`RefreshableContent` manages pull-to-refresh and initial loading states. Existing content, scroll position, and focus are retained while refreshing:

```kotlin
RefreshableContent(
    hasContent = items.isNotEmpty(),
    loading = isRefreshing,
    error = errorMessage,
    onRetry = { viewModel.refresh() },
    placeholder = { ListSkeleton() },
    empty = { Text("No items") },
) {
    ItemList(items)
}
```

### Audio activity and waveforms

`AudioActivityRing` displays an energy ring around an existing button without modifying its click handling or accessibility semantics. `AudioWaveform` resamples caller-supplied levels into an anchored 24-bar waveform:

```kotlin
// Energy halo around an existing recording button
AudioActivityRing(
    level = audioLevel, // Normalized 0f..1f
    active = isRecording,
) {
    FilledIconButton(onClick = ::toggleRecording) {
        Icon(Icons.Rounded.Mic, contentDescription = "Record")
    }
}

// 24-bar audio energy waveform
AudioWaveform(
    levels = frequencyLevels,
    active = isRecording,
    modifier = Modifier.fillMaxWidth().height(64.dp),
)
```

---

## Components

Entries marked *Next* are in source and will appear in the hosted gallery after deployment.

| Component | Description |
| :--- | :--- |
| [`AsyncActionButton`](https://flatspyder.github.io/animatables/#AsyncActionButton) | Native Material button coordinating `Idle`, `Working`, `Success`, and `Error` states with an anchored icon slot. |
| [`CompletionSpinner`](https://flatspyder.github.io/animatables/#CompletionSpinner) | Circular Material progress indicator (standard or wavy) that transitions into a completion mark. |
| [`SuccessCheck`](https://flatspyder.github.io/animatables/#SuccessCheck) | Standalone completion checkmark with animated stroke reveal and soft-focus accent. |
| [`StatusCheck`](https://flatspyder.github.io/animatables/#StatusCheck) *Next* | A pending outline and one circle for success, warning and error with in-place symbol changes. |
| [`WarningMark`](https://flatspyder.github.io/animatables/#WarningMark) *Next* | Draws an exclamation mark with a rounded dot and localized label. |
| [`ErrorMark`](https://flatspyder.github.io/animatables/#ErrorMark) | Two-stroke cross mark sharing `SuccessCheck`'s entrance and replay behavior for failed actions. |
| [`Shake`](https://flatspyder.github.io/animatables/#Shake) *Next* | Moves grouped content together on a new validation attempt. |
| [`IconSwap`](https://flatspyder.github.io/animatables/#IconSwap) | Scale and crossfade transition for replacing icons inside an existing control. |
| [`AnimatedStatusText`](https://flatspyder.github.io/animatables/#AnimatedStatusText) | Two-phase text transition for status string changes. |
| [`RotatingText`](https://flatspyder.github.io/animatables/#RotatingText) | Cycles caller-indexed phrases without automatic live-region announcements. |
| [`FadeOverflowText`](https://flatspyder.github.io/animatables/#FadeOverflowText) *Next* | Softens only the last visible line at its reading edge when text overflows. |
| [`ExpandableText`](https://flatspyder.github.io/animatables/#ExpandableText) | Paragraph disclosure showing a toggle only when text overflows `collapsedLines`. |
| [`StreamingText`](https://flatspyder.github.io/animatables/#StreamingText) | Word-level opacity fades for plain or `AnnotatedString` streamed text on one measured paragraph layout. |
| [`LiveCaptionText`](https://flatspyder.github.io/animatables/#LiveCaptionText) | Highlights an inclusive UTF-16 spoken range without shifting surrounding words. |
| [`TextHighlight`](https://flatspyder.github.io/animatables/#TextHighlight) | Sweeps a theme-aware marker highlight behind target words or ranges without layout shift. |
| [`ReasoningStream`](https://flatspyder.github.io/animatables/#ReasoningStream) | Scrollable viewport for activity log entries with scroll-coordinated edge masking. |
| [`ThinkingStates`](https://flatspyder.github.io/animatables/#ThinkingStates) | Activity label with a bounded luminance sweep during background processing. |
| [`ShimmerText`](https://flatspyder.github.io/animatables/#ShimmerText) | Text with an animated luminance sweep (continuous or finite two-sweep mode). |
| [`TextReveal`](https://flatspyder.github.io/animatables/#TextReveal) | Staggered entrance for multi-line text blocks. |
| [`TextStateSwap`](https://flatspyder.github.io/animatables/#TextStateSwap) | Two-phase text transition with vertical travel and soft focus. |
| [`NumberPopIn`](https://flatspyder.github.io/animatables/#NumberPopIn) | Place-value digit reels for numeric text with decimal, center, or start anchoring. |
| [`AnimatedNumber`](https://flatspyder.github.io/animatables/#AnimatedNumber) | Interpolates finite numeric metrics with a pure locale-aware formatter (`animateMetricAsState` shares progress across views). |
| [`AnimatedFraction`](https://flatspyder.github.io/animatables/#AnimatedFraction) *Next* | Rolls two integer values independently and announces one target ratio. |
| [`AnimatedCurrency`](https://flatspyder.github.io/animatables/#AnimatedCurrency) | Exact minor-unit `Long` currency display with locale formatting and place-value digit reels. |
| [`AnimatedDelta`](https://flatspyder.github.io/animatables/#AnimatedDelta) | Directional change badge pairing a glyph, caller-formatted text, and semantic theme color. |
| [`AnimatedSparkline`](https://flatspyder.github.io/animatables/#AnimatedSparkline) | Trend line with optional area fill and RTL mirroring. *Next* adds configurable springs and a dot that follows the stroke. |
| [`AnimatedTimer`](https://flatspyder.github.io/animatables/#AnimatedTimer) | Rolling elapsed or countdown time display (`mm:ss` / `h:mm:ss`) driven by host-supplied seconds. |
| [`AnimatedCountBadge`](https://flatspyder.github.io/animatables/#AnimatedCountBadge) | Directional rolling digit badge with capsule width adjustment and full screen reader value. |
| [`AnimatedPageIndicator`](https://flatspyder.github.io/animatables/#AnimatedPageIndicator) | Compact pager dot indicator with `fastSpatialSpec` dot motion and RTL support. |
| [`AnimatedStepIndicator`](https://flatspyder.github.io/animatables/#AnimatedStepIndicator) | Horizontal progress bar marking the current step in a caller-owned sequence. |
| [`TaskTimeline`](https://flatspyder.github.io/animatables/#TaskTimeline) | Short ordered list of immutable `TimelineTask` stages with localized status descriptions. *Next* adds stable keys for reordering. |
| [`AudioWaveform`](https://flatspyder.github.io/animatables/#AudioWaveform) | Anchored 24-bar audio energy display with fast attack and default release specs. |
| [`PlaybackWaveform`](https://flatspyder.github.io/animatables/#PlaybackWaveform) | Seekable Material slider with an RTL-aware waveform track. |
| [`AudioActivityRing`](https://flatspyder.github.io/animatables/#AudioActivityRing) | Level-reactive halo around a circular recording button that preserves host semantics. |
| [`AudioLevelIcon`](https://flatspyder.github.io/animatables/#AudioLevelIcon) | Compact 5-bar live audio indicator. |
| [`RefreshableContent`](https://flatspyder.github.io/animatables/#RefreshableContent) | Pull-to-refresh container with tonal status banners that retains content, scroll state, and focus during reloads. |
| [`LoadingContent`](https://flatspyder.github.io/animatables/#LoadingContent) | Placeholder container with minimum visible hold and appearance delay to prevent layout flicker. |
| [`LoadingDots`](https://flatspyder.github.io/animatables/#LoadingDots) | Compact inline three-dot sequential activity indicator. |
| [`Skeleton`](https://flatspyder.github.io/animatables/#Skeleton) | Rounded pulsing placeholder shape sized by the caller. |
| [`SkeletonGroup`](https://flatspyder.github.io/animatables/#SkeletonGroup) | Synchronizes multiple `Skeleton` placeholders on one pulse clock. |
| [`StaggeredContent`](https://flatspyder.github.io/animatables/#StaggeredContent) | Reveals a short column in order. *Next* adds `staggerMillis`, `travel`, `reverse` and opt-in `animateExit`. |
| [`ExpandableCard`](https://flatspyder.github.io/animatables/#ExpandableCard) | Disclosure card with animated height expansion and accessible header controls. |
| [`MotionContent`](https://flatspyder.github.io/animatables/#MotionContent) | In-place content replacement with vertical slide, fade, and size adjustment. |
| **`Modifier.shake` / `Modifier.pulse`** | One-shot event-driven feedback modifiers triggered when the key changes after initial composition. |
| **`Modifier.pressScale` / `highlightOnChange` / `breathe`** *Next* | Press feedback, a one-shot background tint and a pausable scale loop. |
| **`AnimatablesMotion`** | CompositionLocal provider to inspect or toggle motion app-wide. |

---

## Reduced Motion & Accessibility

* **System reduced motion**: Observes Android's Animator duration scale, iOS's `prefers-reduced-motion`, and CSS `prefers-reduced-motion`. When reduced motion is requested, transitions resolve immediately to their resting states without timing delays.
* **App-level control**: Motion can be disabled programmatically across a composition subtree:
  ```kotlin
  AnimatablesMotion(enabled = false) {
      AppContent()
  }
  ```
* **Localization**: Every user-facing string, action label, error prompt, and semantic description exposed by library components is caller-overridable. Default English labels are intended for prototyping only—supply localized strings (for example via `stringResource(...)`) and explicit locale formatting parameters in consumer apps.
* **Screen readers**: Accessibility semantics expose final meaningful states (such as full count badge values or complete streamed text) rather than intermediate animation frames.
* **Input handling**: Controls remain interactive during transitions; gestures and taps are not blocked.

---

## Samples

* **[Web Gallery](https://flatspyder.github.io/animatables/)**: Browser-based interactive catalog running via Kotlin/Wasm.
* **Android Catalog**: Run `./gradlew :catalog:installDebug` to install the demo app on a connected device.
* **Local Web Gallery**:
  ```sh
  ./gradlew :web-gallery:assembleGallery
  python3 -m http.server 8080 --directory web-gallery/build/dist/wasmJs/productionExecutable
  ```

---

## Building from Source

```sh
# Build library and catalog
./gradlew :animatables:assembleAndroidMain :catalog:assembleDebug

# Run unit and multiplatform tests
./gradlew :animatables:jvmTest :unicode-tests:wasmJsNodeTest

# Generate HTML API reference (Dokka v2) to animatables/build/dokka/html/
./gradlew :animatables:dokkaGenerate

# Run automated JVM / Android stress harnesses (see BENCHMARKS.md)
python3 scripts/run-benchmarks.py --mode jvm
python3 scripts/run-benchmarks.py --mode android
```

Maven publications bundle the generated Dokka HTML reference into each target's `-javadoc.jar`. See [BENCHMARKS.md](BENCHMARKS.md) for the full stress harness and physical-device R8 release profiling workflow.


---

## License

```
Copyright 2026 Single Origin Apps

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

Icons use Google Material Symbols Rounded as generated Kotlin vector graphics. See [Third-Party Notices](THIRD_PARTY_NOTICES.md).
