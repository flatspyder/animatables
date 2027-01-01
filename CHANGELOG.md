# Changelog

## 0.1.0-alpha04 — 2027-01-01

- Add `StatusCheck` and `WarningMark` with the same soft entrance and exit as `SuccessCheck`. Pass `null` for pending. Keep the circle in place when `TaskTimeline` transitions between failed and complete. Support stable task keys for reordering.
- Add `FadeOverflowText`, `AnimatedFraction` and `Shake`, plus `Modifier.pressScale`, `highlightOnChange` and `breathe`. Let repeated shakes continue from their current position and accept a custom amplitude.
- Give `StaggeredContent` separate fade and travel springs, configurable spacing between starts, travel distance, reverse order and optional staggered exits.
- Give `AnimatedSparkline` a Material Expressive entrance and a separate data spring with space for rebound. Keep the end dot on the curve when sample counts change. Add spring, smooth and instant options to the web gallery.
- Reuse sparkline buffers, skip reduced-motion waveform sampling and limit number recomposition to displayed changes.
- Generate a machine-readable `api-index.json` alongside the gallery. Include shared drawing helpers in preview checks.
- Add AI Conversation and Voice Assistant recipes to the Android catalog and Wasm gallery. Anchor `ThinkingStates` to a leading indicator with `fromStart`. Increase spoken-word contrast in `LiveCaptionText`.
- Use neutral gallery stages, representative preview frames and versioned image URLs in both themes.

## 0.1.0-alpha03 — 2026-12-31

### Production readiness & new components

- Add Dokka v2 (`2.3.1`) HTML API reference generation (`./gradlew :animatables:dokkaGenerate`) and bundle generated documentation into all multiplatform Maven `-javadoc.jar` artifacts.
- Add `TextHighlight` (plus `findHighlightRanges`), `AnimatedCurrency` (plus `CurrencyFormat`, `CurrencySymbolPlacement`, `CurrencyNegativeStyle`, `formatCurrency`), `AnimatedDelta` (plus `DeltaDirection`), and `AnimatedSparkline` with unit tests, device tests, and catalog/gallery demos.
- Harden Phase 1–3 APIs for localization, binary compatibility, and motion consistency: add `style`/`color` to `ExpandableText`, `enabled` to `PlaybackWaveform`, `color` to `LoadingDots`, `stepLabel`/`taskContentDescription` to `TaskTimeline` (with immutable non-data-class `TimelineTask`), `fastSpatialSpec` dot motion on `AnimatedPageIndicator`, and `MotionDurationScale`-aware stagger delays on `StaggeredContent`.
- Redesign `RefreshableContent` loading and recovery notices as tonal Material 3 banners and refresh the `RefreshInbox` / `RefreshSample` demos.
- Add [COMPATIBILITY.md](COMPATIBILITY.md) and [MIGRATION.md](MIGRATION.md) covering the upgrade from `0.1.0-alpha02`, platform/toolchain requirements, and caller-owned localization.
- Add Phase 4 performance stress harnesses (`PerformanceStressJvmTest`, `PerformanceStressTest`), `scripts/run-benchmarks.py`, and [BENCHMARKS.md](BENCHMARKS.md) covering long streams, simultaneous transitions, soft-focus blur, and high-frequency audio updates.
- Sync `skills/animatables-compose` with the current Kotlin `2.5.0` / Compose `1.13.1` / Material 3 `1.5.0` / Compose Multiplatform `1.13.0` toolchain and all new components.
- Align `:animatables` Android `compileSdk` with `37.2` (`minorApiLevel = 2`) for Compose `1.13.x` AAR metadata compatibility.

### Showcase & discovery

- Share transitions across layout changes, label changes and outcome marks. Give spoken words a padded, rounded highlight.
- Add `animateMetricAsState` for coordinated progress displays in Upload Report and custom layouts.
- Improve gallery typography, offline controls and example descriptions.
- Add `PlaybackWaveform`, `LiveCaptionText` and `TaskTimeline` plus an annotated-text overload for `StreamingText`.
- Share six interactive recipes between the web and Android viewers and link related gallery examples.
- Inspect layout direction, text scale and preparation time. Copy preview settings and replay short canvas recordings at slower speeds where supported.

### Everyday interactions & adoption

- Reserve the widest localized label with `ActionButtonWidth.WidestLabel`. Current-label sizing remains the default.
- Add `Skeleton`, `SkeletonGroup`, `LoadingDots` and `ErrorMark`.
- Add `RotatingText`, `ExpandableText`, `StaggeredContent`, `AnimatedNumber`, `AnimatedTimer`, `AnimatedPageIndicator` and `AnimatedStepIndicator`.
- Add event-driven `Modifier.shake` and `Modifier.pulse`.
- Share new examples between the catalog and gallery. Copy Kotlin matching the selected indicator count, spinner options and success icon slot.

See the [roadmap](ROADMAP.md) and [migration guide](MIGRATION.md) for scope, compatibility, and upgrade details.
