# Examples

All 21 first-party examples live in one application under `suite/`. Basic, Controllers and FreeType are groups in its runtime picker. The optional `gdx-tests/` project uses an external libGDX checkout.

| Path under `suite/` | Contents |
| --- | --- |
| `catalog.json` | Case IDs, factories, supported platforms, checks, focused assets and runtime features |
| `core/` and `assets/` | All local demos, the picker and their shared assets |
| `platforms/web/` | JavaScript and Wasm launcher, Gradle plugin and manual TeaBuilder |
| `platforms/desktop/teavm-c/` | Native GLFW launcher, Gradle plugin and manual TeaBuilder |
| `platforms/desktop/lwjgl3/` | LWJGL3 launcher for the JVM and GraalVM Native Image |
| `platforms/android/` and `platforms/ios/` | Android and iOS TeaVM C launchers |
| `runner/` | The repository's JDK-based browser and native verifier |

The `:examples:suite` module declares the run, build and check tasks. Each platform build declares its targets and dependencies. A shared generator reads the catalog and writes both the picker entries and the verifier manifests. [Suite tasks](suite/build.gradle.kts) · [Catalog generator](../buildSrc/src/main/kotlin/examples/GenerateExampleCatalog.kt)

## Run and check examples together

Run the picker once and switch between Basic, Controllers and FreeType in the same application. Click a row or use the arrow keys and Enter. Press Escape or tap the upper-left corner to return to the list.

From the repository root, use a short task name such as `./gradlew examples_run_js` or its full path, `./gradlew :examples:suite:examples_run_js`.

| Platform | Open the picker | Build | Run automated checks |
| --- | --- | --- | --- |
| JavaScript | `examples_run_js` | `examples_build_js` | `examples_check_js` |
| WebAssembly | `examples_run_wasm` | `examples_build_wasm` | `examples_check_wasm` |
| Desktop TeaVM C (GLFW) | `examples_run_teavm_c` | `examples_build_teavm_c` | `examples_check_teavm_c` |
| GraalVM Native Image (LWJGL3) | `examples_run_graalvm` | `examples_build_graalvm` | `examples_check_graalvm` |

`./gradlew examples_check_all` checks JavaScript, WebAssembly and desktop TeaVM C and writes one combined report. `./gradlew examples_build_all` builds those three targets. The GraalVM tasks require a GraalVM Native Image JDK.

Add `-Pexample=group/id` to focus any task on one example. For example, `./gradlew examples_run_wasm -Pexample=basic/reflection` opens just the reflection case, and `./gradlew examples_check_teavm_c -Pexample=controllers/demo` checks the native controller demo.

The browser picker prints its local URL and accepts `-PteavmPluginPort=8081` to select a different port. TeaVM writes to `examples/suite/build/dist/<target>/<scope>`, where the target directory is `js`, `wasm` or `glfw`. A focused build can coexist with the full picker. To jump directly to a case in an already-built full picker, append `?example=basic/reflection` to its browser URL or pass `basic/reflection` to the native executable from its `c/release` directory.

Web verification uses the JDK, a local HTTP server and an installed Chrome, Chromium or Edge. Set `-PexampleBrowser=/path/to/browser` to choose the executable. Native verification needs the desktop C toolchain and an OpenGL 3.3 display. Each native case starts a fresh process. Each web case gets a fresh browser origin. The default per-case timeout is 90 seconds and can be changed with `-PexampleTimeout=30`.

The checker runs through the selected cases, prints each outcome and returns a failing Gradle result if any case fails. It prints the path to `TEST-examples.xml` under `examples/suite/build/reports/examples/`. Each executed case has a console log and browser failures also capture the canvas when available. A smoke check exercises creation, resize, five rendered frames and disposal. Cases with assertions can wait for work such as loading a model or generating a font. Physical input, listening tests and other manual checks are identified in the output.

### Check web compiler configurations

The matrix runs from the repository root with Python 3 and an installed Chrome, Chromium or Edge.

```sh
python examples/suite/check_web_matrix.py
python examples/suite/check_web_matrix.py --target wasm --compiler in-process --cache on --profile strict
```

The full matrix checks 32 combinations. It builds JavaScript and Wasm both in the Gradle process and in a separate TeaVM process, with Gradle's configuration cache on and off, under each of these profiles.

| Profile | Web compiler settings |
| --- | --- |
| `default` | Suite defaults, including no optimization and readable output |
| `strict` | Strict runtime checks |
| `release` | Balanced optimization and obfuscation |
| `debug` | Debug information, source maps and copied sources |

Each combination runs `basic/files` in the browser using assets produced by `stageExampleAssets`. Use `--example group/id` to select another automated case. Cache-enabled checks require one invocation to store the configuration and a second to reuse it and pass in the browser again. Each matrix run writes Gradle logs and JUnit reports per combination under `examples/suite/build/reports/web-matrix/`.

The existing Gradle tasks also accept the compiler and profile options directly. For example, `./gradlew examples_check_js -Pexample=basic/files -PexampleWebCompiler=out-of-process -PexampleWebProfile=debug` builds and checks that configuration once. Its generated web app lives under `examples/suite/build/dist/js/basic/files/debug/out-of-process/webapp`.

### Include upstream libGDX tests

Enable `includeGdxTests` and point `gdxSourcePath` at a libGDX checkout matching the pinned version. The same tasks also pick up the upstream catalog when `includeLibgdxSource` is enabled with a Gradle-compatible checkout. Stock libGDX 1.14.2 uses an older Gradle API. Use `includeGdxTests` with that tag to compile its test sources against the pinned libraries.

```sh
./gradlew examples_run_js -PincludeGdxTests=true -PgdxSourcePath=../libgdx
./gradlew examples_check_all -PincludeGdxTests=true -PgdxSourcePath=../libgdx
```

### Add an example

Put the listener in `suite/core` and its assets in `suite/assets`. Add one entry to its group in `suite/catalog.json`. The group supplies the ID prefix and Java package, so this entry in the `basic` group registers `basic/empty`.

```json
{ "id": "empty", "class": "EmptyApplicationTest" }
```

Each catalog lists its default `platforms`, `coverage` and focused `assets` at the top. A local example defaults to smoke coverage on all five platform families with no focused assets. An upstream example defaults to web and GLFW with the shared libGDX assets. Set `assets` to an array of glob patterns to package specific files, or set `platforms` to `[]` and explain the exclusion in `note`. A class in a subpackage can use a relative name such as `g3d.TextureRegion3DTest`. [Local catalog](suite/catalog.json) · [Upstream catalog](gdx-tests/core/catalog.json)

Use `"coverage": "check"` for a listener that implements `ExampleCheck`, or `"coverage": "manual"` for an interactive case. The optional `runtimeFeatures` array enables setup such as FreeType script loading or VisUI skin resources. Declare external dependencies with `libs.*` and local modules with `project(...)` in the owning Gradle build.

## CI runtime proofs

The main build workflow compiles the full first-party JavaScript, Wasm and desktop TeaVM C suites for every commit in a push to `master`, including intermediate commits in a multi-commit push. It also builds the pull request merge revision. Both web targets run the browser configuration matrix on the workflow revision and upload their logs and JUnit reports as `web-matrix-js` and `web-matrix-wasm`. The suite jobs gate publishing. [Main build workflow](../.github/workflows/build_and_upload.yml)

The `Runtime Examples` workflow builds the first-party suite once per platform and starts each supported case from `suite/catalog.json` in a fresh process. It runs a desktop JVM reference and TeaVM C on Linux, macOS and Windows (GLFW), the Android emulator and the iOS Simulator.

Download `runtime-examples-proof` and open `index.html` to see each example alongside its JVM reference. Each successful capture includes a screenshot, a two-second H.264 video, the application log and measured FPS. The GitHub FPS table shows the runtime result and frame comparison separately. An app that crashes during shutdown can show `FAIL` under **Runtime** and `MATCH` under **Frames vs JVM**, with its video available for inspection. Missing cases, incomplete or undecodable videos, failed suite checks and visual mismatches fail the workflow.

All runtimes render the same 640 × 360 view with the same random seed and fixed simulation step. After the suite check is ready, the recorder captures every fourth frame at eight frames per second. The comparison checks all 16 original frames before video compression. It averages 4 × 4 pixel blocks to tolerate rasterizer rounding, checks the whole frame and each 16 × 16 pixel tile, and saves a difference image for a mismatch. FPS comes from the real backend counter after capture. Physical controller input and audible playback remain hands-on checks.

## Other launchers and build styles

| From the repository root | What runs |
| --- | --- |
| `./gradlew :examples:suite:platforms:desktop:lwjgl3:suite_desktop_run` | LWJGL3 picker on the JVM |
| `./gradlew :examples:suite:platforms:desktop:lwjgl3:suite_desktop_graalvm_build -Pexample=basic/sprite-batch` | Focused desktop executable with a GraalVM Native Image JDK |
| `./gradlew :examples:suite:platforms:android:installDebug` | Install the picker on an Android device |
| `./gradlew :examples:suite:platforms:ios:gdx_teavm_ios_run_simulator` | Run the picker on the iOS simulator on macOS |
| `./gradlew :examples:suite:platforms:web:suite_web_builder_run` | Compile and serve the web picker with the Java builder API |
| `./gradlew :examples:suite:platforms:desktop:teavm-c:suite_glfw_builder_debug_run` | Compile and run the native picker with the Java builder API |

These launchers also accept `-Pexample=group/id` to start a single demo. Android is included when an Android SDK is available. The web launcher also provides the plugin's dev-server and release variants. Desktop TeaVM C provides release builds with different optimization levels. [Native build guide](suite/platforms/desktop/teavm-c/README.md) · [iOS build notes](suite/platforms/ios/README.md) · [Android controller verification](suite/platforms/android/README.md)

The TeaVM launchers compile one application-owned reflection policy. The Gradle plugin registers it through TeaVM's annotation processor. The manual builders use that same compiled policy and its generated service entry. [Suite reflection policy](suite/platforms/teavm/java/example/policy/SuiteReflectionPolicy.java) · [Reflection setup](../docs/usage.md#reflection)
