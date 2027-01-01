# Performance Benchmarks & Stress Harnesses

The JVM and Android stress harnesses cover four workloads. Use the physical-device procedure below to measure frame timing for an optimized Android release. See the [roadmap](ROADMAP.md#remaining-release-checks) for remaining release checks.

## Verification boundaries

- **Automated JVM/Skia & Android debug stress harnesses** verify behavioral stability, bounded recomposition counts, step-latency regressions, resting pixel parity, and blur-layer clearance under heavy workloads. They do **not** establish production GPU frame smoothness.
- **Physical-device R8 release profiling** (using `:catalog:assembleRelease` or a consumer app with R8 enabled on real Android hardware) is required before making any claim about 60 Hz / 120 Hz smoothness or production jank budgets.
- Generated JSON and Markdown benchmark reports belong under `animatables/build/reports/benchmarks/` or `.local/` and are never committed to tracked source.

## Stress scenarios

| Scenario | Components exercised | Stress workload & invariants |
| --- | --- | --- |
| **Long streams** | `StreamingText` (`String` & `AnnotatedString`), `ReasoningStream` | 60 incremental 7-word appends (420 words each) with inline `SpanStyle` runs + 56 wrapped activity entries scrolling in a 240 dp viewport (`maxVisibleEntries = 3`). Verifies bounded recompositions, complete final text with zero dropped words/entries, and resting pixel parity with non-animated rendering. |
| **Simultaneous transitions** | `NumberPopIn` (×3), `AnimatedCountBadge` (×3), `MotionContent` (×2), `ExpandableCard` (×2), `TextStateSwap` (×2), `ShimmerText` (×2) | 14 concurrently mounted components retargeted across 24 rapid mid-flight waves (every 48 ms) followed by full settlement. Verifies zero crashes and exact final semantic state on every component. |
| **Soft-focus blur** | `TextReveal`, `SuccessCheck`, `IconSwap` | 12 replay cycles mixing mid-flight interruptions and full settles. Verifies API 31+ `RenderEffect` blur (and pre-API 31 sharp fallback / Skia `BlurEffect` on JVM) activates during transitions, clears to `null` at rest (`radius = 0f`), and matches `AnimatablesMotion(false)` sharp resting pixels. |
| **High-frequency audio updates** | `AudioWaveform` (24 & 48 bars), `PlaybackWaveform` | 120 frames at 32 ms cadence (3.84 s of modulated speech bursts, silence gaps, and clamped invalid inputs `NaN` / out-of-range) paired with 60 rapid seeks and an RTL/LTR flip. Verifies inactive baseline restoration and exact final seek state. |

## Maintained harnesses

- **JVM/Skia headless Compose stress harness**: [`PerformanceStressJvmTest.kt`](animatables/src/jvmTest/kotlin/com/singleoriginapps/animatables/PerformanceStressJvmTest.kt)
  - Drives real Compose Multiplatform composition, layout, virtual-clock coroutine delays, animation frames, and Skia rendering via `ImageComposeScene`.
  - Emits `jvm-stress-report.json` and `jvm-stress-report.md` under `animatables/build/reports/benchmarks/` (override with `-Danimatables.benchmark.outputDir=...`).
- **Android Compose instrumented stress & `FrameMetrics` harness**: [`PerformanceStressTest.kt`](animatables/src/androidDeviceTest/kotlin/com/singleoriginapps/animatables/PerformanceStressTest.kt)
  - Drives the same four scenarios inside an Android `ComponentActivity` with `createAndroidComposeRule`, verifying rendered pixels and accessibility semantics while attaching `Window.OnFrameMetricsAvailableListener` (API 24+) and `Choreographer.FrameCallback`.
  - Emits `android-stress-report.json` and `android-stress-report.md` into the instrumentation output directory (`additionalTestOutputDir` or app external files `animatables-benchmarks/`), recording device metadata, debuggable/emulator classification, per-step latency percentiles, recomposition/draw counts, heap delta, and `FrameMetrics` jank counts.

### Rendered-frame regression tests

[`MotionComponentsJvmTest.kt`](animatables/src/jvmTest/kotlin/com/singleoriginapps/animatables/MotionComponentsJvmTest.kt) uses the same virtual clock for focused pixel checks. Run `./gradlew :animatables:jvmTest` to include these with the stress suite. The tests check the timeline circle during recovery, the fraction separator during a carry, the direction of the overflow fade, independent sparkline specs, interrupted outcomes and the return to rest after feedback. The sparkline regression follows the end dot through full-range reversals at 16 ms intervals. In a 200 × 120 pixel plot it requires 8–12 pixels of overshoot, both with and without a change in sample count. Other checks cover keyed reordering, mid-exit reversal, zero animation scale and a reduced-motion waveform with no sample reads.

## Running automated stress checks

### Quick runner script

```bash
# Run the headless JVM/Skia stress suite (writes to animatables/build/reports/benchmarks/)
python3 scripts/run-benchmarks.py --mode jvm

# Run on a connected Android device/emulator and pull JSON/Markdown reports
python3 scripts/run-benchmarks.py --mode android

# Run both JVM and Android (skips Android cleanly if no device is connected)
python3 scripts/run-benchmarks.py --mode all

# Filter to a single scenario (long_streams | simultaneous_transitions | soft_focus_blur | high_frequency_audio)
python3 scripts/run-benchmarks.py --mode jvm --scenario long_streams

# Save reports under gitignored .local/benchmarks/ instead of build/
python3 scripts/run-benchmarks.py --mode all --local
```

### Direct Gradle commands

```bash
# 1. Run JVM/Skia stress harness
./gradlew :animatables:jvmTest \
  --tests com.singleoriginapps.animatables.PerformanceStressJvmTest \
  --rerun-tasks

# 2. Verify Android device stress tests compile (no device required)
./gradlew :animatables:compileAndroidDeviceTest

# 3. Run Android stress & FrameMetrics harness on a connected device or emulator
./gradlew :animatables:connectedAndroidDeviceTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.singleoriginapps.animatables.PerformanceStressTest \
  --rerun-tasks
```

## Measuring physical-device R8 release frame timing

Debug instrumentation APKs disable R8 and add Compose test synchronization overhead. To measure real production frame pacing on physical Android hardware:

1. Connect a physical Android device (test at both API 31+ for `RenderEffect` blur and a lower API if verifying the sharp fallback) with USB debugging enabled and animations enabled (`animator_duration_scale = 1.0`).
2. Build and install an R8-optimized release APK of the catalog (or your consuming app):

```bash
./gradlew :catalog:assembleRelease
adb install -r catalog/build/outputs/apk/release/catalog-release.apk
```

3. Reset frame statistics before exercising a scenario in the catalog (for example, Stream Summary, Voice Note, Playback Waveform, or Soft-Focus Reveal/Success demos), then capture `gfxinfo`:

```bash
adb shell dumpsys gfxinfo com.singleoriginapps.animatables.catalog reset
# Exercise the target scenario on the device for 10–15 seconds, then dump frame stats:
adb shell dumpsys gfxinfo com.singleoriginapps.animatables.catalog framestats > .local/gfxinfo-release.txt
```

4. Record the device model, Android version, refresh rate, build revision (`git rev-parse --short HEAD`), R8 enabled status, scenario exercised, and observed 50th/90th/95th/99th percentile frame times and janky frame percentage in your local release notes (`.local/`). For deeper GPU/RenderThread breakdown, capture a Perfetto trace (`adb shell perfetto` or Android Studio System Trace) against the release build.
