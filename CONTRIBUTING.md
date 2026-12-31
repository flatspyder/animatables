# Contributing to Animatables

Start with a concrete state change. Describe the user action, the final readable state and why existing Material components or Animatables APIs do not cover it. Check the [roadmap](ROADMAP.md) for related work.

## Library

- Place each public composable in a matching file under `animatables/src/commonMain/kotlin/com/singleoriginapps/animatables`. Document the purpose in the first KDoc paragraph and follow with usage and accessibility guidance.
- Hoist work and state. Use the host theme, honor `rememberMotionEnabled()`, allow callers to localize labels and keep transient frames out of accessibility announcements.
- Preserve existing calls when extending APIs. Include an example of interrupted motion or a rapid reversal and check the result with motion disabled.

## Examples

1. Add a sample to `web-gallery/gallery-samples.json`. Use a short action label and Kotlin that matches the preview.
2. Register the component and snippet in the catalog's `DemoRegistry.kt`. Route the sample from `DemoContent.kt` and the web viewer's `Gallery.kt`. Shared demos live under `catalog/src/shared`.
3. Update the README and changelog. Keep generated gallery output under `build/`. See the [gallery guide](web-gallery/README.md) for snapshot generation.

## Local checks

```sh
python3 -B web-gallery/scripts/test-gallery-coverage.py
python3 web-gallery/scripts/generate-gallery.py
node web-gallery/scripts/test-preview-runtime.mjs
./gradlew :animatables:jvmTest :web-gallery:assembleGallery
python3 scripts/check-public-content.py
```

Include the checks you ran, any limitations and a short recording or screenshots of changed motion in your review request. Mention any public API or dependency changes.
