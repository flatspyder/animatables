# Compatibility

Animatables is an Android-first Compose Multiplatform library published under `com.singleoriginapps:animatables`. All public composables live in `commonMain` and share the same package (`com.singleoriginapps.animatables`) across targets.

## Supported platforms

| Platform | Target / Floor | Motion, blur & Unicode details |
| --- | --- | --- |
| **Android** | API 24+ (compile SDK 37.2) | Uses the platform Compose animation clock (observes Android Animator duration scale) and ICU text segmentation. API 31+ uses native `RenderEffect` for soft-focus blur accents; API 24–30 falls back cleanly to sharp travel and fade. |
| **iOS** | `iosArm64`, `iosSimulatorArm64` | Uses Skia blur and platform Unicode segmentation. Automatically observes system `prefers-reduced-motion`. |
| **Desktop (JVM)** | Java 17+ (macOS, Linux, Windows) | Uses Skia blur and JVM Unicode segmentation. Bridge OS or app motion preferences using `AnimatablesMotion(enabled = ...)`. |
| **Web** | Kotlin/Wasm (`wasmJs`, browser) | Uses Skia blur. Automatically observes CSS `prefers-reduced-motion`. If browser grapheme segmentation is unavailable, formatted values stay intact as readable literals. |

## Toolchain & dependency matrix

The repository's [`gradle/libs.versions.toml`](gradle/libs.versions.toml) is the authoritative version source for each release.

| Dependency / Tool | `0.1.0-alpha02` | Current unreleased (`0.1.0-SNAPSHOT`) |
| --- | --- | --- |
| **Kotlin** | `2.4.21` | `2.5.0` |
| **Gradle** | `9.x` | `9.6.1` |
| **Android Gradle Plugin** | `9.5.0` | `9.5.3` |
| **JVM bytecode target** | Java 17 | Java 17 |
| **Android `minSdk` / `compileSdk`** | `24` / `37.0` | `24` / `37.2` (minor API level 2 required by Compose 1.13.x) |
| **Jetpack Compose (Android)** | `1.12.1` | `1.13.1` |
| **Jetpack Material 3 (Android)** | `1.5.0-beta02` | `1.5.0` |
| **Compose Multiplatform** | `1.12.2` | `1.13.0` |
| **Compose Multiplatform Material 3** | `1.12.0-alpha03` | `1.13.0` |
| **AndroidX Activity Compose (catalog)** | `1.13.0` | `1.13.1` |
| **Dokka** | — | `2.3.1` |

### Material 3 Expressive theme requirement

Components inherit colors, shapes, typography, and `MaterialTheme.motionScheme` directly from the consuming app's `MaterialTheme` or `MaterialExpressiveTheme`.

- On **Android**, `:animatables` depends on `androidx.compose.material3:material3:1.5.0` (`api`) so Android consumers retain the Jetpack Material 3 Expressive implementation.
- On **JVM, iOS, and Wasm**, `:animatables` uses `org.jetbrains.compose.material3:material3:1.13.0` (`api`). Avoid calling Android-only Material APIs from `commonMain` code.
- Resolve Material 3 dependency versions deliberately in the host build rather than downgrading to an older Material 3 release lacking `MaterialTheme.motionScheme`.

## Localization & layout direction

- **Caller-owned localization**: Every user-facing string, action label, error prompt, and semantic description exposed by library components can be overridden by the caller. Default English values are provided for rapid prototyping only — production consumer apps should pass localized strings from their own resource system (for example `stringResource(...)`), and pass `null` for decorative labels when an ancestor already describes the control.
- **Locale-specific formatting**: Numeric and financial components accept explicit locale parameters (such as `decimalSeparator`, grouping separators, currency symbols, and custom formatting lambdas) rather than inferring locale conventions from punctuation.
- **Right-to-left (RTL) layouts**: Components honor `LocalLayoutDirection` for reading-start alignment, indicator ordering, playback seeking, text highlighting, and native paragraph shaping.

## API stability & documentation

- Animatables is pre-`1.0`. While in alpha/snapshot development, existing call sites are preserved with additive overloads and backward-compatible default parameters whenever possible. See [MIGRATION.md](MIGRATION.md) when upgrading between releases.
- HTML API reference pages are generated with Dokka v2 and bundled into each Maven publication's `-javadoc.jar`:

```sh
./gradlew :animatables:dokkaGenerate
```

Generated HTML pages are written to `animatables/build/dokka/html/`.
