# Integration

This reference accompanies `com.singleoriginapps:animatables:0.1.0-alpha03` (use `0.1.0-SNAPSHOT` when building a local development snapshot without `RELEASE_VERSION`).

## Dependency setup

Inside the library checkout, build the project-local Maven repository:

```sh
./gradlew :animatables:publishAllPublicationsToProjectLocalRepository
```

In a consuming app's `settings.gradle.kts`, add that specific directory to the existing repositories block. Replace the example absolute path with the real checkout path. Keep `google()` and `mavenCentral()` for transitive AndroidX dependencies.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("/absolute/path/to/Animatables/build/repo")
            content { includeGroup("com.singleoriginapps") }
        }
    }
}
```

Then add:

```kotlin
implementation("com.singleoriginapps:animatables:0.1.0-alpha03") // or 0.1.0-SNAPSHOT for local builds
```

`0.1.0-alpha03` uses Kotlin 2.5.0, Jetpack Compose 1.13.1, Jetpack Material 3 1.5.0, Compose Multiplatform 1.13.0 (including Material 3 1.13.0), Android Gradle Plugin 9.5.3, Gradle 9.6.1, minimum Android API 24 (API 31+ for native `RenderEffect` blur), and compile SDK 37.2 (`minorApiLevel = 2`, required by Compose 1.13.x). Its own build targets Java 17 bytecode. Resolve dependency version conflicts in the host app deliberately rather than forcing an older Material artifact without `MaterialTheme.motionScheme`. The library checkout's `gradle/libs.versions.toml` and `COMPATIBILITY.md` are authoritative for the exact release being consumed.

To generate HTML API reference pages locally with Dokka v2 (also bundled into Maven `-javadoc.jar` artifacts):

```sh
./gradlew :animatables:dokkaGenerate
```

To run the automated JVM or Android stress harnesses (see `BENCHMARKS.md` for physical-device R8 release profiling with `:catalog:assembleRelease` and `adb shell dumpsys gfxinfo`):

```sh
python3 scripts/run-benchmarks.py --mode jvm
python3 scripts/run-benchmarks.py --mode android
```

In a multi-module checkout, a Gradle project dependency can reference `:animatables` directly. Keep repository configuration scoped to the consuming build.

## Component map

All functions are in `com.singleoriginapps.animatables`. Check source for optional parameters and their current defaults.

| Need | API | State belongs to |
| --- | --- | --- |
| Async action with working/success/retry feedback | `AsyncActionButton(state, onClick, label, ..., widthPolicy = ActionButtonWidth.WidestLabel)` | Caller; `AsyncActionState`, work, localized labels, errors, enabled/cancellation policy |
| Initial loading, retained refresh and error recovery | `RefreshableContent(hasContent, loading, placeholder, empty) { ... }` | Caller; retained data, localized error/labels and retry operation |
| Pulsing loading placeholders | `Skeleton(modifier, shape, active)` and `SkeletonGroup(active) { ... }` | Caller; loading state and parent semantics |
| Compact inline loading dots | `LoadingDots(modifier, active, label, color)` | Caller; activity state, tint, and localized `label` (or `null` when decorative) |
| Changing outcome (next release) | `StatusCheck(status, modifier, label, replayKey)` or standalone `WarningMark` | Keep one mark mounted, pass `null` for pending and localize each outcome |
| Clipped text (next release) | `FadeOverflowText(text, modifier, maxLines, fadeWidth)` | Bound the width and offer access to the full text |
| Integer ratio (next release) | `AnimatedFraction(numerator, denominator, ..., format, label)` | Supply a nonzero denominator and one localized spoken value |
| Press and change feedback (next release) | `Shake(trigger)`, `Modifier.pressScale(source)`, `highlightOnChange(value)`, `breathe(active)` | Share the clickable’s interaction source and pause prolonged motion |
| Standalone failure feedback mark | `ErrorMark(modifier, label, replayKey)` | Caller; failure state, localized `label`, recovery guidance |
| Large audio waveform | `AudioWaveform(levels, active)` | Caller; immutable normalized samples, capture, localized `label`, stop/pause |
| Seekable playback waveform slider | `PlaybackWaveform(peaks, progress, onSeek, modifier, label, enabled)` | Caller; normalized peaks, playback progress, seek handling, `enabled`, localized `label` |
| Compact audio activity | `AudioLevelIcon(level, active)` | Caller; normalized level, actual state and localized label |
| Activity around a recording button | `AudioActivityRing(level, active) { ... }` | Caller; button, recording semantics and interaction |
| App preference to disable optional motion | `AnimatablesMotion(enabled) { ... }` | App settings/state holder |
| Small in-place content swap with size reflow | `MotionContent(targetState) { state -> ... }` | Caller; render the supplied lambda value |
| Related detail revealed from a titled card | `ExpandableCard(expanded, onExpandedChange, title) { ... }` | Caller; keep expansion saveable if user-owned |
| Long paragraph disclosure | `ExpandableText(text, expanded, onExpandedChange, ..., moreLabel, lessLabel, style, color)` | Caller; expansion state, typography/color, and localized disclosure labels |
| Caller-indexed cycling phrases | `RotatingText(texts, index)` | Caller; phrase list, advancing/pausing index |
| Short ordered column reveal | `StaggeredContent(count, ..., visible, replayKey) { index -> ... }` | Caller; visibility and deliberate replay identity |
| Short status string replacement | `AnimatedStatusText(text)` | Caller; do not stream a new value every frame |
| Actual notification/item count | `AnimatedCountBadge(count)` | Caller; supply the actual count and localized `countDescription` |
| Interpolated metric & shared progress state | `AnimatedNumber(value, ..., format)` and `animateMetricAsState(value)` | Caller; finite target metric and pure locale-aware `format` |
| Elapsed or countdown timer display | `AnimatedTimer(seconds)` | Caller; nonnegative seconds from host clock |
| Page dots or step progress bar | `AnimatedPageIndicator(current, count, label)` and `AnimatedStepIndicator(current, count, label)` | Caller; zero-based index, count, and required localized `label` |
| One-shot validation/update feedback | `Modifier.shake(trigger)` and `Modifier.pulse(trigger)` | Caller; changing event ID/counter |
| Placeholder to loaded content | `LoadingContent(loading, placeholder = { ... }) { ... }` | Caller; loading state, data, error/retry |
| Material progress becoming a completion check | `CompletionSpinner(progress = { fraction }, style = CompletionSpinnerStyle.Wavy)` | Caller; progress/completion, localized labels, cancellation and pause/hide |
| Foreground completion feedback | `SuccessCheck(complete, modifier = Modifier.size(32.dp))` | Caller; real task state, localized labels and deliberate replay identity |
| Formatted metric with place-value continuity | `NumberPopIn(value, decimalSeparator = '.', anchor = NumberFlowAnchor.Center)` | Caller; formatted value, locale separator, anchor (`.Center`/`.Decimal`/`.Start`), replay identity |
| Deliberate text handoff | `TextStateSwap(text, replayKey = eventId)` | Caller; real label state |
| Icon swap inside a labeled control | `IconSwap(targetState) { state -> ... }` | Caller; keep button semantics/hit target on host |
| Short grouped introduction | `TextReveal(lines, replayKey = eventId)` | Caller; lines wrap naturally |
| Text luminance sweep | `ShimmerText(text, active = true, continuous = true)` | Caller; pause/stop, or `continuous = false` for two sweeps |
| Truthful activity state | `ThinkingStates(text, active = working)` | Caller; state changes only with actual work |
| Appended response text (plain or styled) | `StreamingText(text: String | AnnotatedString, streamKey = responseId)` | Caller; actual text/styles, link handling, pause/stop, stream identity |
| Spoken-word caption highlight | `LiveCaptionText(caption, spokenRange)` | Caller; caption text and inclusive UTF-16 spoken range |
| Sweeping marker highlight on target text | `TextHighlight(text, ranges)` or `TextHighlight(text, highlight)` | Caller; text, target UTF-16 ranges or query substring, `highlighted`, replay identity |
| Locale-aware minor-unit currency display | `AnimatedCurrency(minorUnits, ..., format = CurrencyFormat(...))` | Caller; exact `Long` minor units, locale `CurrencyFormat`, optional spoken `contentDescription` |
| Directional delta indicator | `AnimatedDelta(text, direction, ..., contentDescription)` | Caller; formatted delta string, `DeltaDirection`, optional prefix and localized `contentDescription` |
| Compact trend sparkline | `AnimatedSparkline(values, contentDescription)` | Caller; `List<Float>` series and required localized `contentDescription` |
| Compact activity transcript | `ReasoningStream(entries, maxVisibleEntries = 2)` | Caller; actual entries and expanded/pause controls |
| Multi-stage task progress list | `TaskTimeline(tasks, modifier, stepLabel, taskContentDescription)` | Caller; ordered `TimelineTask` list with `TaskStatus`, localized descriptions, step numerals and optional row semantics |

For navigation, anchored menus, tooltips, switches, checkboxes, tabs, snackbars, and modal sheets, begin with the native Material/Navigation components. Neither `MotionContent` nor `ExpandableCard` implements navigation lifecycle or predictive back.

## Actions, refresh and audio

```kotlin
AsyncActionButton(
    state = saveState,
    onClick = ::saveOrCancel,
    modifier = Modifier.width(240.dp),
    label = "Save changes",
    workingLabel = "Saving · cancel",
    successLabel = "Changes saved",
    errorLabel = "Retry save",
    progress = { saveProgress }, // Omit for indeterminate work.
)

RefreshableContent(
    hasContent = collection != null,
    loading = refreshing,
    error = refreshError,
    onRetry = ::refresh,
    placeholder = { CollectionSkeleton() },
    empty = { Text("No saved items") },
) {
    CollectionContent(collection!!)
}

AudioWaveform(levels = sampledLevels, active = recording, label = "Recording")
AudioLevelIcon(level = audioLevel, active = recording, label = "Recording")
AudioActivityRing(level = audioLevel, active = recording) {
    FilledIconButton(onClick = ::toggleRecording) {
        Icon(micPainter, contentDescription = if (recording) "Stop recording" else "Start recording")
    }
}
```

These are host integration examples: the state holders, callbacks, painter and collection/skeleton
composables come from the app. Import all new APIs and `AsyncActionState` from
`com.singleoriginapps.animatables`; `FilledIconButton`, `Icon` and `Text` are Material 3.

`AsyncActionButton` keeps a single native button with a fixed leading 20 dp indicator slot and an
equal trailing slot. Icons crossfade in place; labels stay centered on the whole button and enter
with an 8 dp vertical rise plus fade. Text length never moves the icon.
Pass `widthPolicy = ActionButtonWidth.WidestLabel` to measure and reserve the widest of the four
localized labels automatically, or set an explicit width modifier (for example `Modifier.width(240.dp)`).
The original overload defaults to `ActionButtonWidth.Current`, wrapping the current label and
preserving positional `progress` arguments. Long labels wrap. `enabled` remains caller-owned: the
motion never disables input, and the caller can disable duplicate submission or turn a working click
into cancellation. Set `AsyncActionState.Success` only when the operation succeeds; normalized
progress at 1 is still Working. Invalid progress is clamped (NaN becomes zero). Success and error do
not auto-reset. Put a useful failure explanation outside the retry button. Localize all four labels.

Keep previous data while refreshing. As long as `hasContent` stays true, refresh/error changes
retain the content subtree and do not reset a text field, scroll state or focus. Without content,
the existing 150 ms placeholder delay and 350 ms minimum hold apply; after loading, an error with
optional retry or the empty slot appears. During retry, loading hides the previous error. Clear
the caller's error after success. Refresh indicators settle to static partial tracks with motion
disabled. There is no data cache, request, automatic retry or navigation inside the container.

Audio levels are normalized 0..1; NaN is zero, infinities and other out-of-range values are clamped.
`AudioWaveform` linearly resamples ordered input to `barCount` (default 24, allowed 3..96). Empty
input is silence. It defaults to 240 × 72 dp; `AudioLevelIcon` defaults to 24 dp. Inactive waveform
and icon states are baselines. With reduced motion the active waveform/profile and ring stay fixed
even if the host continues providing samples. State labels remain accessible without per-sample
live announcements. These visuals contain no audio capture, microphone permission or sample clock.
For a decorative icon in an already labelled control, pass `label = null`. `AudioActivityRing`
adds a constant 12 dp on each side of the supplied circular button and handles no input/semantics.
Retain a native button with a localized action/state label and a stop/pause control in the host.

## Minimal usage

Install the theme once at the app boundary. If the app already has an Expressive theme, use it. This example intentionally keeps the domain state outside the components:

```kotlin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.singleoriginapps.animatables.AnimatablesMotion
import com.singleoriginapps.animatables.AnimatedCountBadge
import com.singleoriginapps.animatables.AnimatedStatusText
import com.singleoriginapps.animatables.ExpandableCard

@Composable
fun InboxSummary(unreadCount: Int, status: String, motionEnabled: Boolean) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    MaterialExpressiveTheme {
        AnimatablesMotion(enabled = motionEnabled) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedStatusText(text = status)
                AnimatedCountBadge(count = unreadCount)
                ExpandableCard(
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    title = "Inbox details",
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Unread messages remain available when animations are off.")
                }
            }
        }
    }
}
```

In a localized app, pass translated labels/state descriptions where the API exposes them and localize any surrounding user-facing strings. Do not assume an English default is sufficient for public app use.

## Choosing a state transition

Use stable immutable target values and render the parameter passed by `MotionContent`. Capturing the outer `targetState` inside its lambda makes outgoing and incoming content render the same new value and destroys the transition's identity.

```kotlin
MotionContent(targetState = selectedSummary) { summary ->
    Text(summary.title)
}
```

A state swap is suitable for a small result, label, or icon. Full destinations need the app's navigation machinery. A changing counter should remain readable and should not perform a celebratory bounce for every refresh.


## Explicit reveal and streaming effects

`TextReveal` treats each item in `lines` as a separate wrapping block. Its 500ms rise/fade/focus uses 12dp travel, 3dp blur, and 40ms line spacing capped at a 300ms stagger window. Keep ordinary revisits still unless the user explicitly requests replay.

`TextStateSwap` centers labels by default and hands off through 4dp travel and 2dp soft focus: the 150ms exit completes before the 150ms entrance begins. An explicitly supplied `TextStyle.textAlign` is retained. `AnimatedStatusText` uses this handoff as its convenience API. `ThinkingStates` centers its activity label, uses 8dp travel and 150ms phases with a 50ms incoming offset, and combines the transition with a bounded highlight. The next release adds `ThinkingStates(text, fromStart = true)` to anchor labels beside a leading indicator in both directions. Neither component generates status messages.

`IconSwap` uses a centered 250ms scale/focus handoff with a 2dp blur accent; preserve the host button's semantics and target. `SuccessCheck` stays full size and arrives through a 500ms upward fade with 40dp travel, 80° rotation, and 10dp soft focus. Its 500ms check stroke begins after an 80ms lead-in. Rapid reversal retargets the visible mark continuously rather than restarting its spatial position. Use `Modifier.size(...)` to choose a compact or larger presentation; the default size is 48dp. Blur is an API 31+ accent; earlier Android retains the other transformations and a sharp resting state.

Android soft-focus layers reserve temporary drawing outsets during blur and clear them at rest without changing measured layout. Skia uses its normal filtered layer path: expanded outsets in the current backend can cache the initial opacity and leave animated content invisible. Both adapters clear blur at rest; inspect repeated playback on each shipped target.

`CompletionSpinner` keeps the native Material circular indicator while pending (`CompletionSpinnerStyle.Standard` or `.Wavy`). Supply `progress = { fraction }` for determinate loading, or omit it for indeterminate loading. Either 100% or `complete = true` uses the same shared success entrance as `SuccessCheck`, with no shape morph. The initial completed spinner stays still; resetting both inputs returns to loading quietly. State is not latched. NaN progress is zero and out-of-range values are clamped. The completion fill/content use theme `primaryContainer`/`onPrimaryContainer`; customize `completeColor` and `completeContentColor` together for the host app’s meaning. Localize `label`/`completeLabel`. Motion disabled shows the target check immediately and indeterminate loading as a static partial indicator, preserving indeterminate semantics. Keep timers, cancellation and any long-running pause/hide control in the host.

Both `SuccessCheck` and `CompletionSpinner` accept an optional `successIcon: (@Composable () -> Unit)?`. Omitting it retains the delayed drawn check. Custom content is centered in half the indicator bounds, inherits `LocalContentColor`, and fades in after the same delay without changing its shape. The parent owns accessible outcome labels, so a decorative `Icon` should use `contentDescription = null`. Size the whole component using `Modifier.size(...)`; a compact success uses `Modifier.size(32.dp)`.

```kotlin
CompletionSpinner(
    progress = { uploadFraction },
    complete = uploadSucceeded,
    style = CompletionSpinnerStyle.Wavy,
    label = "Uploading",
    completeLabel = "Upload complete",
)
```

For a custom icon, supply the host’s `Painter` as `successPainter`:

```kotlin
SuccessCheck(
    complete = uploadSucceeded,
    modifier = Modifier.size(32.dp),
    label = "Upload complete",
    successIcon = {
        Icon(painter = successPainter, contentDescription = null)
    },
)
```

`Icon` is from Material 3; `size` and `dp` are the standard Compose layout/unit imports. The same slot works on `CompletionSpinner`.

`ShimmerText` continuously repeats two-second luminance sweeps by default. Provide a pause/stop control for ongoing motion. Set `continuous = false` for two sweeps, then ordinary static text. Light surfaces keep the stronger original/theme `onSurface` dark ink outside a lighter travelling spotlight with a broad bright plateau and short soft shoulders. Dark surfaces retain a brighter spotlight over shaded ink. Lightening moves ink toward `MaterialTheme.colorScheme.surface`; when the supplied color/alpha already exceeds 4.5:1 calculated contrast against that surface, shading is bounded to retain at least 4.5:1. A supplied color already at or below 4.5:1 is preserved rather than faded further. `SrcIn` retains caller glyph alpha. Verify the actual background when placed elsewhere. `ThinkingStates` uses the finite variant. `active = false` stops either mode immediately; Android/app-disabled animation leaves an ordinary readable label. `replayKey` restarts a deliberate event.

### Number flow

`NumberPopIn` starts with the exact value at rest. Subsequent changes roll changed digits in stable place-value columns, and unchanged places remain still. Repeated input retargets the current reels; replay requests a deliberate one-step roll/fade. The supplied string is not converted to floating point or reformatted. Scientific notation is displayed rather than interpreted.

Its optional parameters after `style` are `decimalSeparator: Char = '.'` and `anchor: NumberFlowAnchor = NumberFlowAnchor.Center`. Pass the locale's actual decimal separator; grouping characters alone cannot establish it. `Center` keeps the complete run centered. `Decimal` anchors the fraction boundary (or units-column edge for integers), keeping unchanged place columns at exact horizontal positions as the number gains or loses digits. `Start` anchors the reading-start edge (`0` in LTR, trailing edge in RTL) so prefixes such as currency symbols stay fixed as width changes. Give aligned numeric columns an adequate explicit width; values clip rather than automatically shrinking to fit.

```kotlin
NumberPopIn(
    value = "€ 1.234,50",
    modifier = Modifier.width(220.dp),
    decimalSeparator = ',',
    anchor = NumberFlowAnchor.Decimal,
)
```

`NumberFlowAnchor` is in `com.singleoriginapps.animatables`; `width` is the standard Compose layout modifier. Use number flow for readable value changes, not a repeated celebratory entrance on routine refreshes.

### Streaming paragraphs and activity

`StreamingText` accepts the complete current response (`String` or `AnnotatedString`) and displays an ordered sequence of word opacity fades: 480ms per word with a gentle settling curve, starts paced 60ms apart, with no travel or blur. The `AnnotatedString` overload preserves inline `SpanStyle` and `ParagraphStyle` formatting; interactive link handling stays in the host. It draws one native measured paragraph through the same word-opacity path throughout. There is no full native-text fallback or base/overlay handoff during append, layout, or settling. Whitespace, native wrapping, RTL shaping, and paragraph breaks remain part of that shared layout.

Appended batches join the existing queue; settled words do not restart and extending the current partial word preserves opacity. A non-prefix replacement resets presentation identity; change `streamKey` for another response. `animate = false` displays the full current text immediately. The accessible value is the full latest text, without live-region announcements for every token. Paginate very large transcripts in the host app. Longer streaming queues can exceed the 300ms group-entrance budget because this is paced incoming content; retain a host pause/stop control.

`ReasoningStream` shows the last `maxVisibleEntries` activity entries. A single measured column scrolls by actual displaced entry heights using a 500ms decelerating curve. Surviving entries keep a continuous path when other entries wrap or use larger text. The viewport clips to exactly the latest configured entries at rest, without extra vertical insets or a faded older entry. Full-strength top and bottom gradients share the same 28dp depth and a visibility envelope coordinated with the scroll. They reach full strength early and clear before the column settles; their depth does not collapse with remaining distance. Settled text has no residual mask or trailing fade animation. Expanded transcripts remain unmasked. Entries wrap, so the parameter is not an exact visual-line limit. Its semantic value contains the full supplied transcript.

`ReasoningStream.active = false` removes motion while still accepting updated entries. To pause updates, freeze the host's displayed snapshot and provide an expanded transcript view. Pass user-visible activity such as "Searching saved documents" rather than fabricated internal reasoning. Neither stream component owns a timer or network request.

For any effect with `replayKey`, keep the key stable through ordinary recomposition. Change it for a new event or an explicit Replay action. System duration scale zero and `AnimatablesMotion(false)` eliminate animation and choreography delays. Verify actual playback and the rendered disabled state: semantic text alone can remain present while a rendering defect makes glyphs invisible. Frame inspection should establish sequential fades, steady prefixes through append, stable number anchors, and sharp expanded activity content. Record pending checks honestly rather than treating these descriptions as evidence of passing tests.


## Placeholders, everyday interactions, captions & timelines

- **Placeholders & outcomes**: `Skeleton(modifier, shape, active)` renders a pulsing rounded placeholder sized by the caller. Wrap related skeletons in `SkeletonGroup(active)` so they share one pulse clock; set `active = false` to settle immediately and attach loading semantics to the parent container. `LoadingDots(modifier, active, label, color)` animates three dots in sequence (defaulting to `LocalContentColor.current`); localize `label` or pass `null` beside visible status text. `ErrorMark(modifier, label, replayKey)` reuses `SuccessCheck`'s entrance to draw a two-stroke cross with `errorContainer`/`onErrorContainer`; localize `label` and show recovery actions beside it.
- **Text & lists**: `RotatingText(texts, index, modifier, style)` swaps caller-indexed phrases (wrapping modulo `texts.size`) without live-region announcements. `ExpandableText(text, expanded, onExpandedChange, modifier, collapsedLines, moreLabel, lessLabel, style, color)` shows a Material `TextButton` only when `text` overflows `collapsedLines` and resizes in place; pass localized `moreLabel` and `lessLabel`. `StaggeredContent(count, modifier, visible, replayKey) { index -> ... }` reveals a short non-interactive column in order (`55ms` stagger scaled by `MotionDurationScale`) and removes hidden content immediately. The next release adds a configurable overload with `staggerMillis`, `travel`, `reverse` and `animateExit`. Opting into exits retains layout space until the last row leaves.
- **Metrics, timers & indicators**: `AnimatedNumber(value, modifier, style, format)` interpolates finite floats while exposing only the formatted target string to accessibility; use `animateMetricAsState(value)` to drive a progress indicator and percentage label from one shared animated value. Prefer `NumberPopIn` for exact decimal or large integer values. `AnimatedTimer(seconds, modifier, style)` formats caller-supplied nonnegative seconds as `mm:ss` or `h:mm:ss` via `NumberPopIn` with no internal timer. `AnimatedPageIndicator(current, count, label, modifier)` (fast spatial spec) and `AnimatedStepIndicator(current, count, label, modifier)` (critically damped fast effects spec so fill never overshoots into an unreached step) track a zero-based position with RTL support and require a localized `label`.
- **One-shot event modifiers**: `Modifier.shake(trigger)` and `Modifier.pulse(trigger)` stay still on initial composition and play once each time `trigger` changes (e.g., incrementing a validation attempt or update counter).
- **Audio seeking, captions & task timelines**: `PlaybackWaveform(peaks, progress, onSeek, modifier, label, enabled)` pairs a Material `Slider` with an RTL-aware waveform track (`enabled = false` disables seeking and dims the track); pass a localized `label` and keep playback/buffering in the host. `LiveCaptionText(caption, spokenRange, modifier, style)` draws a padded rounded highlight behind an inclusive UTF-16 `spokenRange` without shifting neighboring words while exposing the full caption to screen readers. `TaskTimeline(tasks, modifier, stepLabel, taskContentDescription)` renders a short ordered list of immutable `TimelineTask(name, status, description)` (`TaskStatus.Pending`, `Active`, `Complete`, `Failed`) with caller-localized descriptions, customizable `stepLabel` numeral formatting, and optional row-level `taskContentDescription`. The next release accepts a stable `taskKey` for lists that reorder.
- **Text highlights & financial/data visuals**:
  - `TextHighlight(text, ranges, ...)` and `TextHighlight(text, highlight, ..., ignoreCase = true)` (backed by `findHighlightRanges(text, query, ignoreCase)`) sweep a theme-aware marker highlight (`tertiaryContainer`/`onTertiaryContainer` by default) behind target ranges without shifting layout, preserving native wrapping, bidi/RTL direction, and instant resting state when motion is disabled.
  - `AnimatedCurrency(minorUnits, modifier, format, replayKey, style, anchor, contentDescription)` builds on `NumberPopIn` using exact `Long` minor units and `formatCurrency(minorUnits, format)` with zero floating-point drift. Configure `CurrencyFormat(symbol, symbolPlacement, symbolSeparator, fractionDigits, decimalSeparator, groupingSeparator, groupingSize, secondaryGroupingSize, minusSign, negativeStyle, showPlusSign, plusSign)` for the user's locale (`CurrencySymbolPlacement.Prefix/Suffix`, `CurrencyNegativeStyle.SignBeforeSymbol/SignAfterSymbol/AccountingParentheses`), and pass `contentDescription = { formatted -> ... }` when screen readers need a fuller localized phrase.
  - `AnimatedDelta(text, direction, modifier, contentDescription, prefix, style, ..., showContainer = true)` pairs a Material Symbols Rounded directional glyph (`DeltaDirection.Positive/Negative/Neutral`) with caller-formatted text, optional `prefix`, and semantic theme colors so meaning never relies on color alone.
  - `AnimatedSparkline(values, contentDescription, modifier, lineColor, strokeWidth, showAreaFill, areaFillColor, showEndDot, endDotRadius, mirrorInRtl = true, replayKey, animationSpec, revealSpec)` uses a tuned data spring and a separate Material Expressive reveal by default in the next release. Supply a new list and keep `replayKey` stable for updates. It supports optional gradient area fill, an end dot, RTL mirroring and immediate settling with motion disabled. Supply a localized `contentDescription`.

## Compose Multiplatform consumers

Use the same root coordinate in a KMP host; Gradle resolves Android, JVM, iOS or Wasm metadata:

```kotlin
kotlin {
    sourceSets.commonMain.dependencies {
        implementation("com.singleoriginapps:animatables:0.1.0-alpha03")
    }
}
```

Public component signatures and package names match Android. Keep an Expressive Material theme at the host boundary. The shared Material 3 API uses JetBrains Compose Multiplatform Material 3 `1.13.0`; Android selects Jetpack Material 3 `1.5.0`. Do not use Android-only Material APIs from common code. iOS and web reductions are observed automatically; desktop hosts must bridge their own motion preference with `AnimatablesMotion(enabled = ...)`. Motion opt-outs always retain the requested target state. Blur is an accent; platform fonts and Unicode versions can differ, so verify layout and semantics on each platform being shipped.


### Live audio energy

`AudioWaveform` defaults to 24 anchored, round-ended bars. Heights use fast theme effects for
rising energy and default effects for falling energy, without spatial bounce or lateral travel.
Supply 20–40ms RMS/peak envelopes or frequency-band energy with a stable gain and noise floor;
per-frame normalization hides silence and makes quiet input look loud. The host owns acquisition,
windowing, normalization and sampling. Samples are resampled to the requested bar count but are
not invented by the library. App/system motion-disabled profiles remain static.

The catalogs use 32ms measured spectral windows from a synthesized speech phrase for a visual-only
example. `scripts/generate-speech-waveform.py` regenerates this fixture from a WAV file (or an
installed macOS voice); intermediate audio stays in `catalog/build/`. No microphone or audio
playback is started by the component or the demo.
