# Animatables roadmap

Animatables helps people follow state changes in Compose Multiplatform apps. The host owns data, work, playback, permissions and navigation. Every component needs a readable resting state, a localized description where appropriate and a usable path with motion disabled.

## Delivered through 0.1.0-alpha04

| Area | Available today |
| --- | --- |
| Feedback and loading | Stable-width action labels, success and error marks, grouped skeletons, refresh with retained content, shake and pulse events |
| Text and layout | Indexed phrases, expandable text, staggered entrances, styled streams, spoken ranges and search highlights |
| Data and audio | Place-value numbers, currency, deltas, timers, indicators, sparklines, live audio levels and waveform seeking |
| Discovery | Android catalog, web gallery, six shared recipes, copyable examples, layout inspection and browser recording |
| Release tooling | [Compatibility matrix](COMPATIBILITY.md), [migration guide](MIGRATION.md), Dokka HTML and Maven documentation jars, JVM and Android [stress harnesses](BENCHMARKS.md) |

See the [changelog](CHANGELOG.md) for the release history and the [component guide](README.md#components) for API selection.

## Added in 0.1.0-alpha04

| Open in the [web gallery](https://flatspyder.github.io/animatables/) | What to check |
| --- | --- |
| `#StatusCheck`, `#WarningMark`, `#TaskTimeline` | Start from pending, cycle all three symbols and clear the outcome. Verify soft focus on entry and exit. Recover a failed upload. The existing circle stays in place through recovery. Only a new mark or explicit replay travels. |
| `#AnimatedSparkline` | Replay the sweep and change trends mid-flight. The tip follows the path in either direction. Compare Spring, Smooth and Instant on the same data. The third series has fewer samples. |
| `#FadeOverflowText`, `#AnimatedFraction` | Switch to a fitting label and cross 9 to 10. Check the last line’s reading edge and the single spoken ratio at 130% text. |
| `#Shake`, `#StaggeredContent` | Press and cancel, retry twice, then toggle the itinerary during an exit. Disable motion and check that the requested state appears immediately. |
| `#AiConversation`, `#VoiceAssistant` | Append a reply, start a new turn and advance the spoken words. Check that status labels start beside the indicator in both layout directions. The reply keeps its prefix, the caption stays still and the processing pulse stops. |

The two assistant recipes bring the shared catalog to eight examples. They use simulated input. Real apps supply stream identity, response text, audio levels and spoken ranges.

### API review and performance

- Keep the original positional calls for `StaggeredContent` and `TaskTimeline` and the compiled sparkline entry point. Use optional task keys to carry settled marks through list changes. Non-interactive groups can opt into a reverse exit with immediate removal from accessibility semantics.
- Reuse sparkline geometry between updates, limit metric recomposition to changes in the formatted text and skip audio sample reads under reduced motion. The [rendered-frame tests](BENCHMARKS.md#rendered-frame-regression-tests) check visible rebound, interrupted transitions and system animation scale zero.
- The gallery now shows overloads and generates a [machine-readable API index](web-gallery/README.md). Capture checks include shared drawing helpers. The [contributor guide](CONTRIBUTING.md#review-public-apis) covers state ownership, parameter order, lifecycle and custom motion.

## Remaining release checks

1. Inspect Dokka HTML with the Android SDK available. Recheck the gallery index, copied recipes and previous call forms if signatures change.
2. Check interruptions, system animation scale zero, keyboard focus and screen-reader output across Android, desktop, iOS and Wasm. Include narrow widths, right-to-left paragraphs, larger text and both themes.
3. Profile an optimized Android build on hardware following [BENCHMARKS.md](BENCHMARKS.md). Record device and build details alongside frame timings. Keep CI and release automation work separate from device measurements.
4. Regenerate and verify both themes from the final release commit if sources or dependencies change.

## Later candidates

- Explore cancellation and retry outcomes, image loading and collapsible sections with focus handoff for interactive content.
- Prototype matching-character transitions and typewriter effects for localized text.
- Evaluate motion intensity controls and shared playground options for comparing typography and spacing. Split modules only if dependency or size measurements justify it.
