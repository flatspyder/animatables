# Animatables web gallery

An HTML component gallery backed by the real `:animatables` Compose Multiplatform library. Play
cards directly to change state or replay finite effects. Short descriptions and example calls live in
`gallery-samples.json`. The generator reads signatures and usage notes from Kotlin declarations
and KDoc, and extracts the recipe bodies from the shared samples.

## Build and serve

From the repository root, with Python 3.9+ and JDK 17+:

```sh
./gradlew :web-gallery:assembleGallery
python3 -m http.server 8080 --bind 127.0.0.1 \
  --directory web-gallery/build/dist/wasmJs/productionExecutable
```

Open `http://localhost:8080`. Wasm loading requires HTTP. For development, use
`./gradlew :web-gallery:wasmJsBrowserDevelopmentRun`.

## Source and generated files

Commit these inputs:

- `index.template.html`: page structure and content slots.
- `gallery-samples.json`: component order, categories, sample calls and demo actions.
- `src/wasmJsMain/kotlin/Gallery.kt`: demonstrations of the shared library.
- `../catalog/src/shared/kotlin/`: deterministic speech-envelope samples shared with Android.
- `src/wasmJsMain/resources/`: handwritten CSS, JavaScript, HTML renderer and SVG mark.
- `scripts/`, Gradle configuration and dependency lockfiles: reproducible generation and automated
  checks.

The build generates `index.html`, `components-data.js`, `api-index.json` and `preview-sources.json` under
`build/generated/gallery/`. Component captures and their manifest also belong in that generated
directory. Do not place output files in source resources or commit them. Build products, preview
captures, measurement output and local development notes are excluded from Git.

Read `api-index.json` from the gallery root for a searchable inventory. Schema version 1 contains `package` and a `declarations` array with one entry per visible top-level common declaration. Each entry provides `name`, `kind`, `signature`, repository-relative `source` and an optional `gallery` fragment. Overloads have separate entries. Recipes, class members and hidden compatibility functions are excluded. Use Dokka for member documentation.

Google Fonts supplies DM Sans through the HTML header. Font binaries are not
bundled. System fallbacks keep text readable when those requests are unavailable.

Generate or verify the component content directly:

```sh
python3 web-gallery/scripts/generate-gallery.py
python3 web-gallery/scripts/generate-gallery.py --check
python3 web-gallery/scripts/generate-gallery.py --check-coverage
```

Both gallery generation and Android `preBuild` check that every public visual composable has web
sample metadata, a web dispatch case, and a registered, reachable Android demo. `AnimatablesMotion`
is exercised by each viewer's global motion control. Adding a component requires adding both demos.
The extractor handles this repository's documented public composables; it is not a general Kotlin
parser.

## Generate static card captures

Live cards work without captured images; a source-only build displays a Play prompt until captures
are generated. To generate the real resting-state images, build and serve the gallery first, then
run the optional browser tool:

```sh
npm install --prefix web-gallery --no-save --package-lock=false playwright
npm exec --prefix web-gallery -- playwright install chromium
node web-gallery/scripts/capture-previews.mjs http://127.0.0.1:8080/
./gradlew :web-gallery:assembleGallery
python3 web-gallery/scripts/generate-gallery.py --check --check-previews
```

The script writes to `build/generated/gallery/previews/`. The second build includes those images in
the distribution. A clean build removes captures; regenerate them when needed for deployment. None
of the npm installation files or browser captures belongs in Git.

To reuse an existing browser-tool installation, set `PLAYWRIGHT_MODULE` to its `index.mjs` path and
`PLAYWRIGHT_CHROMIUM_EXECUTABLE` to the Chromium executable instead of installing another copy.

The renderer's standalone capture route is `playground.html?component=NumberPopIn&motion=false`.
The script captures light and dark previews at device scale 2 on neutral surfaces. Set `previewStep` in `gallery-samples.json` to feature a specific frame, such as a spoken word in Voice Assistant. This only affects the static capture. Live demos still start at the beginning. Preview URLs include a source fingerprint so an updated image cannot reuse the previous cache entry. The standard viewport is 432 × 300 CSS pixels. A sample can specify a taller `height` in `gallery-samples.json`. For a manual capture, wait until
`html[data-rendered-component="NumberPopIn"]` appears. Source fingerprints prevent capturing an
outdated build. They include all Kotlin files in the common library package and shared samples, the viewer, renderer HTML, preview step and card geometry. Regenerate after dependency changes too.

## Layout and navigation

The unfiltered desktop gallery pairs AI Conversation with Voice Assistant, then puts Live Caption
Text, Animated Sparkline and Status Check in a compact row. Keep these five entries first in
`gallery-samples.json` so the grid, keyboard order and dialog navigation agree. The featured
dimensions apply by ID. Searches and category filters use equal columns. At narrower widths the
grid drops to two columns, then one.

Select the triangle to play a sample or the code icon to open its Kotlin and API notes.
The active play button shows the next action. Card controls stay outside the Compose canvas.

## Live preview behavior

One persistent renderer serves the cards; the optional API dialog uses a second renderer. A
component's sample states and graphics layers are prepared before queued input starts its visible
animation. Repeated input remains available during playback. Theme changes retain sample state, and
reduced motion presents target states directly.

Search and category filters combine. `/` focuses search. Component hashes such as `#StreamingText`
open details; Escape dismisses the dialog and restores focus. Static descriptions, examples and
setup links remain available if the live renderer cannot start.

## Try the new controls

Open `#AnimatedSparkline` and compare Spring, Smooth and Instant under **Data updates**. Change trends twice to see a shorter series. Replay controls the entrance.
Open `#NumberPopIn` and switch the decimal separator and anchor, then change the balance.
Open `#AnimatedStepIndicator` or `#AnimatedPageIndicator` and choose a count from two to eight.
The preview and Kotlin snippet follow these choices. The spinner and success icon options also
update the copied code. Reopening a component restores the default controls. Example state,
callbacks and custom icons belong to the host.

## Recipes and inspection

The `#recipes` route filters the gallery to eight shared Compose examples. Recipe entries in `gallery-samples.json` refer to functions in `Recipes.kt`. The generator extracts each state-hoisted composable and its imports for both hosts. Put demo state in a matching `<Name>Sample` function in `RecipeScenarios.kt`. The optional **Simulation** view includes that function. Keep both functions self-contained so the copied example can run outside the catalog. List the action for each stage in `steps`. The Android build generates the same strings and action labels under `catalog/build/`.

Try `#AiConversation` to append a reply and ask a follow-up, or `#VoiceAssistant` to advance from listening through processing and spoken captions. Both use simulated data and work without an AI service, audio permissions or playback.

Card and detail actions advance the same recipe. Previous and next follow the current search and category. Select a resting preview to activate it without advancing, or use **Play** to advance immediately.

Open **Inspect layout and motion** in a detail panel. The link includes component-specific selectors, layout direction and text size. The current action, operating system preferences and recording remain local. A link only works for people who can access the same host.

The preparation measurement starts when the viewer requests a configuration and ends after the renderer reports drawn frames. A cold request includes startup. The two-second recorder uses the preview canvas and the browser's MediaRecorder. It never requests camera or microphone access. Closing or changing the example releases its recording.

## Checks

```sh
./gradlew :web-gallery:testWasmTransfer :web-gallery:testPreviewRuntime
./gradlew :animatables:jvmTest :unicode-tests:wasmJsNodeTest
python3 web-gallery/scripts/test-gallery-coverage.py
node web-gallery/scripts/test-viewer-controls.mjs http://127.0.0.1:8080/
node web-gallery/scripts/test-viewer-controls.mjs http://127.0.0.1:8080/ action-audio
node web-gallery/scripts/test-viewer-controls.mjs http://127.0.0.1:8080/ everyday
node web-gallery/scripts/test-viewer-controls.mjs http://127.0.0.1:8080/ showcase
node web-gallery/scripts/test-gallery-layout.mjs http://127.0.0.1:8080/
node web-gallery/scripts/test-recipe-layout.mjs http://127.0.0.1:8080/
```

These check source behavior and loading contracts. Assess motion performance on representative
hardware with an optimized build.

The optional browser check uses the capture script's Playwright setup and overrides. It checks
visible pixels after repeated actions in every component, four complete text/icon cycles through
both card and detail controls, and the spinner's native detail-page options. Verification captures
are written beneath `build/generated/gallery/verification/`.
The `action-audio` subset checks repeated action changes, a coherent refresh/offline/retry journey
with a retained pinned place, and audio autoplay from simulated samples. It also verifies sample
pause/resume, mute, and static reduced-motion profiles.

## Static hosting

Publish the complete `build/dist/wasmJs/productionExecutable/` directory. `assembleGallery` produces
gzip sidecars and a payload-size manifest. Raw `.wasm` files require `application/wasm`; gzip files
can be ordinary files without a Content-Encoding header. The loader handles host-decoded gzip and
falls back to raw Wasm when needed.

Keep relative paths intact for hosting under a project subdirectory. Deployment artifacts belong in
the hosting workflow, not repository source history.
