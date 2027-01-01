# Migration Guide

## From 0.1.0-alpha03 to the next release

Existing source calls continue to work. `AnimatedSparkline` retains the original entry point for compiled clients. A tuned spring now animates data updates. A Material Expressive spatial spring controls entrance and replay. The plot reserves space around peaks and valleys for the rebound. To retain the previous timing for both phases, pass the same spec twice.

```kotlin
val timing = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
AnimatedSparkline(samples, label, animationSpec = timing, revealSpec = timing)
```

`TaskStatus` remains unchanged. Existing timelines now recover in place. For changing lists, supply a unique `taskKey` that survives status changes and reordering. For standalone outcomes, pass `CheckStatus.Success`, `CheckStatus.Warning` or `CheckStatus.Error` to a single `StatusCheck` with a localized label. Keep the same replay key when changing outcomes. Set `status = null` to clear the outcome with a soft exit. Keep the composable mounted through that exit.

`LiveCaptionText` now pairs `primary` with `onPrimary` to distinguish spoken words on tinted surfaces. The default `ThinkingStates` remains centered. Pass `fromStart = true` beside a leading indicator for a consistent direction across short and long labels.

The original `StaggeredContent` overload keeps the 55 ms interval. Configure `staggerMillis`, `travel` and `reverse` independently. Hiding removes rows immediately unless you pass `animateExit = true`. An animated exit clears row semantics immediately and retains layout space until the last row leaves. `Modifier.shake(trigger)` still skips the initial composition and now retargets smoothly on repeated attempts.

## From 0.1.0-alpha02 to 0.1.0-alpha03

### 1. Upgrade toolchain and dependencies

Update your build toolchain to match the compatibility floor in [COMPATIBILITY.md](COMPATIBILITY.md):

| Dependency | `0.1.0-alpha02` | `0.1.0-alpha03` |
| --- | --- | --- |
| Kotlin | `2.4.21` | `2.5.0` |
| Android Gradle Plugin | `9.5.0` | `9.5.3` |
| Android `compileSdk` | `37.0` | `37.2` (`minorApiLevel = 2`) |
| Jetpack Compose (Android) | `1.12.1` | `1.13.1` |
| Jetpack Material 3 (Android) | `1.5.0-beta02` | `1.5.0` |
| Compose Multiplatform | `1.12.2` | `1.13.0` |
| Compose Multiplatform Material 3 | `1.12.0-alpha03` | `1.13.0` |

Both Jetpack Material 3 (`1.5.0`) and Compose Multiplatform Material 3 (`1.13.0`) have moved to stable artifacts, removing the previous `-beta02` / `-alpha03` prerelease constraint.

### 2. Review updates to existing components

All existing `0.1.0-alpha02` call sites remain source-compatible, with the following behavioral improvements and opt-in additions:

#### `AnimatedCountBadge`

- **Visual color change**: `AnimatedCountBadge` now uses `MaterialTheme.colorScheme.primaryContainer` and `onPrimaryContainer` instead of the default Material error badge palette, separating informational counts from error indicators.
- **Single-line protection**: The badge text enforces `maxLines = 1`. When placing an `AnimatedCountBadge` beside a text label in a `Row`, give the label `Modifier.weight(1f, fill = false)` so long labels wrap before compressing the badge.

#### `AsyncActionButton`

- **Opt-in widest-label sizing**: A new overload accepts `widthPolicy: ActionButtonWidth`. Pass `widthPolicy = ActionButtonWidth.WidestLabel` to measure and reserve the widest of your four localized labels (`label`, `workingLabel`, `successLabel`, `errorLabel`) automatically instead of hardcoding a fixed `Modifier.width(...)`:

```kotlin
AsyncActionButton(
    state = saveState,
    onClick = ::onSave,
    label = stringResource(Res.string.action_save),
    workingLabel = stringResource(Res.string.action_saving),
    successLabel = stringResource(Res.string.action_saved),
    errorLabel = stringResource(Res.string.action_retry_save),
    widthPolicy = ActionButtonWidth.WidestLabel,
)
```

- Existing calls using positional `progress` arguments continue to compile unchanged and keep `ActionButtonWidth.Current` as the default.

#### `NumberPopIn`

- **Start anchoring**: `NumberFlowAnchor.Start` has been added alongside `Center` and `Decimal`. Use `NumberFlowAnchor.Start` when a leading prefix (such as a currency symbol) should stay fixed at the reading-start edge (`0` in LTR, trailing edge in RTL) as the formatted width grows or shrinks.

#### `StreamingText`

- **Styled streams**: A new `StreamingText(text: AnnotatedString, ...)` overload preserves inline `SpanStyle` and `ParagraphStyle` formatting on the same single-paragraph fade path. Keep link click handling in the host. Existing `StreamingText(text: String, ...)` calls are unchanged.

#### `RefreshableContent`

- Built-in loading and error recovery notices have been redesigned with tonal Material 3 banners (occupying no vertical space when idle) while keeping the existing signature and content/scroll/focus retention contract (`hasContent = true` during refresh/failure/retry). Pass localized `error`, `loadingLabel`, `refreshingLabel`, and `retryLabel` strings from your app.

### 3. Adopt newly added components

`0.1.0-alpha03` adds components for placeholders, text disclosure, metrics, indicators, playback, captions, task timelines, and one-shot feedback modifiers:

| Scenario | New API | Notes |
| --- | --- | --- |
| Loading placeholders | `Skeleton`, `SkeletonGroup`, `LoadingDots` | Wrap multiple `Skeleton` items in `SkeletonGroup` to synchronize their pulse on one clock; `LoadingDots` supports custom `color` and `label`. |
| Failure outcome mark | `ErrorMark` | Shares the entrance and `replayKey` behavior of `SuccessCheck`; pair with localized recovery text. |
| Cycling phrases | `RotatingText` | Caller controls `index`; wraps cleanly and skips live-region spam. |
| Long paragraph disclosure | `ExpandableText` | Shows disclosure button only when text overflows `collapsedLines`; supports `style`, `color`, and localized `moreLabel`/`lessLabel`. |
| Short ordered reveal | `StaggeredContent` | Reveals a small non-interactive column in order (`MotionDurationScale`-aware); immediate removal when hidden. |
| Interpolated metrics | `AnimatedNumber`, `animateMetricAsState` | Use `animateMetricAsState` to drive a progress ring and label from one value; prefer `NumberPopIn` for exact decimal/large values. |
| Elapsed/countdown time | `AnimatedTimer` | Displays caller-owned nonnegative `seconds` (`mm:ss` or `h:mm:ss`) without an internal clock. |
| Page & step progress | `AnimatedPageIndicator`, `AnimatedStepIndicator` | Pass zero-based `current`, `count`, and a localized `label` describing the position. |
| One-shot feedback | `Modifier.shake(trigger)`, `Modifier.pulse(trigger)` | Triggered when `trigger` changes after initial composition. |
| Seekable audio track | `PlaybackWaveform` | Material slider with waveform track, `enabled` toggle, and RTL support; host owns playback and localized `label`. |
| Spoken caption highlight | `LiveCaptionText` | Highlights an inclusive UTF-16 `spokenRange` without reflowing surrounding text. |
| Multi-stage job progress | `TaskTimeline` (`TimelineTask`, `TaskStatus`) | Renders a short ordered list of immutable `TimelineTask` stages with localized descriptions, customizable `stepLabel`, and optional `taskContentDescription`. |
| Marker text highlight | `TextHighlight` (`findHighlightRanges`) | Sweeps a theme-aware highlight behind UTF-16 ranges or matching substrings without layout shift. |
| Minor-unit currency display | `AnimatedCurrency` (`CurrencyFormat`, `formatCurrency`) | Exact `Long` minor-unit currency formatting (no floating-point drift) with locale rules on `NumberPopIn`. |
| Directional delta badge | `AnimatedDelta` (`DeltaDirection`) | Combines directional glyph, caller-formatted text, and semantic theme color (never color alone). |
| Compact trend chart | `AnimatedSparkline` | Theme-aware Canvas sparkline with optional area fill/end dot, RTL mirroring, and localized `contentDescription`. |

### 4. Localization checklist when upgrading

Do not rely on default English strings in shipping consumer apps. Audit your call sites to pass localized strings from your app's resource system:

- `AsyncActionButton`: `label`, `workingLabel`, `successLabel`, `errorLabel`
- `CompletionSpinner` / `SuccessCheck` / `ErrorMark`: `label`, `completeLabel` / `pendingLabel`
- `ExpandableText`: `moreLabel`, `lessLabel`
- `LoadingDots`, `AudioWaveform`, `AudioLevelIcon`, `PlaybackWaveform`: `label` (or `null` when decorative inside an already labeled control)
- `AnimatedPageIndicator` / `AnimatedStepIndicator`: `label` (required)
- `AnimatedCountBadge`: `countDescription`
- `RefreshableContent`: `error`, `loadingLabel`, `refreshingLabel`, `retryLabel`
- `TaskTimeline`: `TimelineTask.name`, `TimelineTask.description`, plus optional `stepLabel` numeral formatter and `taskContentDescription`
- `NumberPopIn`: explicit locale `decimalSeparator`
- `AnimatedCurrency`: locale `CurrencyFormat` (`symbol`, `symbolPlacement`, `decimalSeparator`, `groupingSeparator`, `negativeStyle`) and optional `contentDescription`
- `AnimatedDelta` / `AnimatedSparkline` / `TextHighlight`: localized `contentDescription` (required on `AnimatedSparkline`) and caller-formatted text/prefix
