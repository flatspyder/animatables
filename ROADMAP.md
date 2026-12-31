# Animatables roadmap

Make state changes easy to understand with small, theme-aware Compose Multiplatform APIs. Keep data, work and navigation in the host. Preserve focus, accessible labels and useful resting states when motion is disabled.

## Component design

Share motion where the timing and behavior match. Use `MotionContent` for layout changes and the two-stage text transition for labels. Keep accessibility policy in the component that knows whether a phrase is a status or decorative copy. Success and error share an entrance, and each draws its own symbol. Recipes can combine these components with a shared value such as `animateMetricAsState`.

## Phase 1 · Adoption

Review the visual README, task-based component guide, direct gallery links, contribution guide and changelog. Try localized action labels with stable sizing, replay an error mark and compare compact loading dots with a synchronized skeleton group.

Acceptance criteria
- Saving and retrying preserve the button width under the widest-label policy.
- Placeholders share one clock and settle when paused. Error feedback has a readable label.
- Each public component has a sample, API notes and reachable Android and web demos.

## Phase 2 · Everyday interactions

Review rotating and expandable text, staggered entrances, event-driven modifiers, interpolated numbers, elapsed time, page and step indicators, and gallery controls that update Kotlin examples.

Acceptance criteria
- Change values rapidly, reverse an expansion and try reduced motion during playback.
- Compare digit interpolation with place-value rolling. Timers display host time without starting a clock.
- Change playground settings, copy the example and switch components without carrying stale settings across.

## Phase 3 · Showcase and discovery

Review the six shared recipes under `#recipes`. The web gallery and Android catalog use the same Compose sample functions. The new APIs cover audio energy, seeking, styled streams, spoken ranges and task states.

| Open | Try | Look for |
| --- | --- | --- |
| `#VoiceNote` | Advance or pause recording | The audio meter settles when paused. |
| `#PlaybackWaveform` | Drag, tap or use arrow keys | The position follows the slider, including in a right-to-left layout. |
| `#StreamSummary` | Append two sentences | Lisbon stays emphasized as new words arrive. |
| `#LiveCaptionText` | Advance the spoken word | The rounded highlight moves without moving the text. |
| `#TaskTimeline` | Advance through failure and recovery | Completed steps stay visible and each stage has a text description. |
| `#UploadReport` | Advance to 100 percent | The ring and percentage move together, then give way to a check mark. |

Inspect a component with 130% text and a right-to-left layout. Copy the preview link and reload it. Compare a recorded action at 0.25× and 1× on browsers with canvas recording. Preparation time includes renderer setup and warm-up when needed. Hardware performance benchmarks remain in Phase 4.

## Phase 4 · Production readiness

Review public signatures, compatibility, and localization across every component. Generate Dokka v2 HTML API reference pages (`./gradlew :animatables:dokkaGenerate`, also packaged into Maven `-javadoc.jar` artifacts), maintain [COMPATIBILITY.md](COMPATIBILITY.md) and [MIGRATION.md](MIGRATION.md), and keep the `animatables-compose` skill synced with source. Run the automated stress harnesses and physical-device R8 profiling workflow in [BENCHMARKS.md](BENCHMARKS.md) covering long streams, simultaneous transitions, blur, and high-frequency audio updates. Revisit cross-platform verification and CI/CD separately after the current review.

## Further candidates

- Text and data — matching-character morphs and typewriter effects (`TextHighlight`, `AnimatedCurrency`, `AnimatedDelta`, and `AnimatedSparkline` are now implemented in source).
- Feedback and layout — cancellation, warning and retry states, image loading, collapsible sections and coordinated transitions.
- Foundations — motion intensity, lifecycle conventions, designer references, sample scaffolding and a machine-readable API index. Split specialist modules only if dependency or size measurements justify it.

## Review walkthrough

Build and serve the [gallery](web-gallery/README.md). The hashes below work on the local site. Use the same scenarios in the Android catalog where available.

| Open | Try | Look for |
| --- | --- | --- |
| `#AsyncActionButton` | Advance through all four states | Button edges and label center stay fixed. |
| `#ErrorMark` | Replay the error | A single cross is drawn. The resting state remains legible. |
| `#SkeletonGroup` | Pause and restart | Both rows change brightness together. |
| `#LoadingDots` | Toggle activity and reduce motion | The three dots remain visible and still. |
| `#RotatingText` | Advance through three prompts | The host controls the pace and the sequence wraps. |
| `#ExpandableText` | Use the disclosure button | The paragraph expands in place. Short text needs no button. |
| `#StaggeredContent` | Replay twice, then reduce motion | The itinerary appears in order or all at once. |
| `#AnimatedTimer` | Advance twice from 00:58 | The next minute reads 01:00. |
| `#AnimatedNumber` | Alternate between 125 and 840 | The displayed metric interpolates. The semantic label goes straight to the target. |
| `#NumberPopIn` | Choose Decimal and comma, then advance | Decimal alignment stays fixed. Copied Kotlin specifies the chosen separator. |
| `#AnimatedPageIndicator` and `#AnimatedStepIndicator` | Compare three and eight positions | The dot moves to one position. The bar fills through the current step. |

### Scope of this review

The first modifier set covers one-shot shake and pulse events. Skeletons share a subtle opacity pulse. Rotating text is indexed, and staggered content uses a short column with immediate removal on hide. The playground exposes selected parameters for numbers, indicators and completion feedback. General parameter editing, automatic rotation, shimmer gradients, staggered exits and further modifiers remain candidates for a later iteration.
