# Animatables roadmap

Animatables helps people follow state changes in Compose Multiplatform apps. The host owns data, work, playback, permissions and navigation. Every component needs a readable resting state, a localized description where appropriate and a usable path with motion disabled.

## Delivered through 0.1.0-alpha03

| Area | Available today |
| --- | --- |
| Feedback and loading | Stable-width action labels, success and error marks, grouped skeletons, refresh with retained content, shake and pulse events |
| Text and layout | Indexed phrases, expandable text, staggered entrances, styled streams, spoken ranges and search highlights |
| Data and audio | Place-value numbers, currency, deltas, timers, indicators, sparklines, live audio levels and waveform seeking |
| Discovery | Android catalog, web gallery, six shared recipes, copyable examples, layout inspection and browser recording |
| Release tooling | [Compatibility matrix](COMPATIBILITY.md), [migration guide](MIGRATION.md), Dokka HTML and Maven documentation jars, JVM and Android [stress harnesses](BENCHMARKS.md) |

See the [changelog](CHANGELOG.md) for the release history and the [component guide](README.md#components) for API selection.

## In source for the next release

| Open in the [local gallery](web-gallery/README.md) | What to check |
| --- | --- |
| `#StatusCheck`, `#WarningMark`, `#TaskTimeline` | Cycle all three symbols, then replay. Recover a failed upload. The existing circle stays in place through recovery. Only a new mark or explicit replay travels. |
| `#AnimatedSparkline` | Replay the sweep and change trends mid-flight. The tip follows the path in either direction. Compare Expressive springs with a custom finite spec. |
| `#FadeOverflowText`, `#AnimatedFraction` | Switch to a fitting label and cross 9 to 10. Check the last line’s reading edge and the single spoken ratio at 130% text. |
| `#Shake`, `#StaggeredContent` | Press and cancel, retry twice, then disable motion during a replay. Feedback settles, controls keep focus and all rows remain readable. |
| `#AiConversation`, `#VoiceAssistant` | Append a reply, start a new turn and advance the spoken words. The reply keeps its prefix, the caption stays still and the processing pulse stops. |

The two assistant recipes bring the shared catalog to eight examples. They use simulated input. Real apps supply stream identity, response text, audio levels and spoken ranges.

## Remaining release checks

1. Run the [contributor checks](CONTRIBUTING.md) and inspect generated API docs and copied recipe code. Verify previous calls still compile against the new signatures.
2. Check interruptions, system animation scale zero, keyboard focus and screen-reader output across Android, desktop, iOS and Wasm. Include narrow widths, right-to-left paragraphs, larger text and both themes.
3. Profile an optimized Android build on hardware following [BENCHMARKS.md](BENCHMARKS.md). Record device and build details alongside frame timings. Keep CI and release automation work separate from device measurements.
4. Refresh gallery captures from the release build and verify source fingerprints before publishing.

## Later candidates

- Explore cancellation and retry outcomes, image loading, collapsible sections and staggered exits with focus-safe dismissal.
- Prototype matching-character transitions and typewriter effects for localized text.
- Evaluate motion intensity controls, lifecycle guidance, broader playground options and a machine-readable API index. Split modules only if dependency or size measurements justify it.
