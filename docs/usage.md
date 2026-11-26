# gdx-teavm Usage Guide

This guide covers the two supported ways to build with `gdx-teavm`:

- The Gradle plugin, recommended for normal application projects.
- The manual builder API, useful for custom build launchers and backend development.

## Repositories

For releases:

```kotlin
repositories {
    mavenCentral()
}
```

For snapshots:

```kotlin
repositories {
    mavenCentral()
    maven("https://central.sonatype.com/repository/maven-snapshots/")
}
```

If Gradle cannot resolve TeaVM artifacts from Central, add the TeaVM repository:

```kotlin
maven("https://teavm.org/maven/repository/")
```

For plugin resolution, put the repositories in `pluginManagement` in `settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        mavenCentral()
        maven("https://central.sonatype.com/repository/maven-snapshots/")
    }
}
```

The gdx-teavm plugin marker is published to Maven with the library artifacts, so Gradle Plugin Portal is not required for this plugin.

> **Snapshot plugin:** When using the `-SNAPSHOT` version of the Gradle plugin, also add `maven("https://central.sonatype.com/repository/maven-snapshots/")` inside `pluginManagement { repositories { ... } }` in your root `settings.gradle.kts`. Adding it only to `repositories` in `build.gradle.kts` does not enable plugin resolution.

## Recommended: Gradle Plugin

Apply the plugin to the module that should produce TeaVM output.

```kotlin
plugins {
    id("com.github.xpenatan.gdx-teavm") version "<latest-release>"
}
```

For normal projects, always use the latest released version listed in the [README status table](../README.md#status). Use `-SNAPSHOT` only when you need work-in-progress changes; snapshot builds also require the snapshot repository configured above.

The extension block is named `gdxTeaVM`.

```kotlin
gdxTeaVM {
    assets("assets")
    classpathAssets("com/example/game/assets")

    webDefaults {
        mainClass = "com.example.game.teavm.WebLauncher"
    }

    js {}
    wasm {}
}
```

### Automatic Backend Dependencies

The plugin adds the required backend dependency for every declared target. For example, `js {}` or `wasm {}` adds `backend-web`, `glfw {}` adds `backend-glfw`, `ios {}` adds `backend-ios`, and `android {}` adds `backend-android`.

For regular Java modules, those dependencies are added to both `implementation` and TeaVM's generation configuration. This means a standalone plugin module can compile launchers that import `WebApplication` or `GLFWApplication` without manually declaring the backend artifacts.

Android uses a dedicated integration path: `backend-android` is added to TeaVM's configuration, and the plugin registers generated runtime bridge sources with the Android compile. The Android Gradle Plugin owns APK packaging, install tasks, build types, signing, manifests, resources, and native CMake execution. Apply `gdx-teavm` to a real Android application module and declare an `android {}` target there; the plugin generates the TeaVM C/CMake payload, while Android Gradle tasks build and install the APK.

### Shared Defaults And Named Targets

`webDefaults {}` and `nativeDefaults {}` are optional convention blocks. They never declare targets or create tasks. A target can inherit them, override individual values, or omit them and configure everything in its own platform block. Values resolve in this order:

1. A value set in the target block.
2. A value set in `webDefaults {}` or `nativeDefaults {}`.
3. The plugin's built-in value.

The original unnamed blocks remain supported and are the simplest choice when a module has one configuration of a target. A name is required only when creating an additional independent variant:

```kotlin
import com.github.xpenatan.gdx.teavm.gradle.GlfwBuildType
import org.teavm.gradle.api.OptimizationLevel

gdxTeaVM {
    assets(rootProject.file("assets"))

    // Shared by every JS and Wasm target in this module.
    webDefaults {
        mainClass = "com.example.game.teavm.WebLauncher"
        htmlTitle = "My Game"
        htmlWidth = 1280
        htmlHeight = 720
        obfuscated = false
    }

    // Unnamed development targets keep the original task names.
    js {
        serverPort = 8080
        devServer {
            enabled = true
            autoBuild = true
            autoReload = true
        }
    }

    wasm {
        serverPort = 8081
        outOfProcess = true
        processMemory = 1024
    }

    // Named release targets have independent properties, output, and tasks.
    js("release") {
        optimization = OptimizationLevel.BALANCED
        obfuscated = true
        serverPort = 8180
    }

    wasm("release") {
        optimization = OptimizationLevel.BALANCED
        obfuscated = true
        outOfProcess = true
        processMemory = 2048
        serverPort = 8181
    }

    // Shared by every TeaVM C/native target in this module. This module's
    // native variants both use the same GLFW launcher.
    nativeDefaults {
        mainClass = "com.example.game.teavm.GlfwLauncher"
        minHeapSizeMb = 64
        maxHeapSizeMb = 512
    }

    glfw {
        buildType = GlfwBuildType.DEBUG
        debugInformation = true
    }

    glfw("release") {
        buildType = GlfwBuildType.RELEASE
        optimization = OptimizationLevel.BALANCED
        obfuscated = true
    }
}
```

This example creates these public lifecycle tasks:

| Target block | Tasks |
| --- | --- |
| `js {}` | `gdx_teavm_web_js_build`, `gdx_teavm_web_js_run` |
| `js("release") {}` | `gdx_teavm_web_js_release_build`, `gdx_teavm_web_js_release_run` |
| `wasm {}` | `gdx_teavm_web_wasm_build`, `gdx_teavm_web_wasm_run` |
| `wasm("release") {}` | `gdx_teavm_web_wasm_release_build`, `gdx_teavm_web_wasm_release_run` |
| `glfw {}` | `gdx_teavm_glfw_generate`, `gdx_teavm_glfw_build`, `gdx_teavm_glfw_run` |
| `glfw("release") {}` | `gdx_teavm_glfw_release_generate`, `gdx_teavm_glfw_release_build`, `gdx_teavm_glfw_release_run` |

Named JS, Wasm, GLFW, and iOS targets are supported. Their names are normalized to lowercase snake case for task names, so `js("previewBuild")` produces the segment `preview_build`. Names within one platform type must remain unique after normalization. Repeating the exact same named block configures the same target again rather than creating another one.

Named output is isolated by default under `build/dist/<platform>/<name>`. For example, `wasm("release")` writes under `build/dist/wasm/release`, while the unnamed Wasm target remains under `build/dist/wasm`. If two web run tasks may be active at the same time, give them different `serverPort` values.

iOS named variants use the same action suffixes as the unnamed target, with the normalized name inserted before the action; for example, `ios("simulator")` creates `gdx_teavm_ios_simulator_generate`, `gdx_teavm_ios_simulator_init_xcode`, `gdx_teavm_ios_simulator_build_simulator`, and the rest of the existing iOS lifecycle. Android remains a single unnamed `android {}` target because build variants and lifecycle tasks are owned by the Android Gradle Plugin; it can still inherit `nativeDefaults {}`.

## Web Targets

Use `js {}` for JavaScript and `wasm {}` for Wasm.

```kotlin
import org.teavm.gradle.api.OptimizationLevel

gdxTeaVM {
    assets("assets")

    webDefaults {
        mainClass = "com.example.game.teavm.WebLauncher"
        htmlTitle = "My Game"
        htmlWidth = 1280
        htmlHeight = 720
        serverPort = 8080
        optimization = OptimizationLevel.BALANCED
        obfuscated = true
    }

    js {
        targetFileName = "app.js"
        devServer {
            enabled = true
            autoBuild = true
            autoReload = true
        }
    }

    wasm {
        targetFileName = "app.wasm"
        optimization = OptimizationLevel.BALANCED
        copyRuntime = true
        modularRuntime = false
        devServer {
            enabled = true
            autoBuild = true
            autoReload = true
        }
    }
}
```

Generated tasks:

| Task | Description |
| --- | --- |
| `gdx_teavm_web_js_build` | Build the JavaScript web app |
| `gdx_teavm_web_js_run` | Build and serve the JavaScript web app, or use TeaVM's JS dev server when enabled |
| `gdx_teavm_web_wasm_build` | Build the Wasm web app |
| `gdx_teavm_web_wasm_run` | Build and serve the Wasm web app, or use TeaVM's WasmGC dev server when enabled |

For a named target, insert its normalized name before `build` or `run`. For example, `wasm("release") {}` creates `gdx_teavm_web_wasm_release_build` and `gdx_teavm_web_wasm_release_run`.

By default, each run task builds its target and serves the result with `JettyServer`. Setting `devServer.enabled` to `true`, as shown above, makes the same task and URL use TeaVM's persistent development server instead.

Web output ownership can be split between gdx-teavm and another frontend build. Set `generateIndexHtml` to `false` to leave an existing `index.html` untouched, and set `copyAssets` to `false` to leave configured assets and support scripts untouched. `copyLoadingAsset` controls the loading logo independently. These settings do not disable TeaVM JavaScript or Wasm compilation. TeaVM's persistent development-server workflow requires `generateIndexHtml` because it serves the generated entry page.

`autoBuild` defaults to `true` and rebuilds after source, resource, asset, or static-file changes. Set it to `false` for a serve-only session. `autoReload` independently refreshes connected pages after successful rebuilds. Compilation failures leave the previous application running while the task waits for another change.

The development server supplies the source maps, Java sources, and debug metadata used by browser tools; the corresponding target properties still control normal build output. Keep the run task active for the development session and stop it with Ctrl+C or the IDE stop action. See the [development-server property reference](plugin-properties.md#development-server-properties) for all options.

### Checking Browser Debugging

1. Run `./gradlew gdx_teavm_web_js_run` or `./gradlew gdx_teavm_web_wasm_run`.
2. Open `http://localhost:8080`, using the configured `serverPort` if it differs.
3. Open the browser's developer tools, find the Java launcher under Sources, set a breakpoint, and reload the page.
4. Edit and save a project file. The active run task rebuilds it; `autoReload = true` also refreshes the page.
5. Stop the active Gradle run task with Ctrl+C, or the IDE's stop action, when finished.

The development server exposes Java sources and mappings to browser developer tools. Browser developer tools remain the common debugging path for Wasm.

### Debugging JavaScript in IntelliJ IDEA

TeaVM's IntelliJ debugger supports the JavaScript target, not Wasm. The Gradle run task continues to own compilation and the application server; IntelliJ's TeaVM debug server is only the bridge between IntelliJ and Chrome.

1. Install [TeaVM Integration](https://plugins.jetbrains.com/plugin/9779-teavm-integration) in IntelliJ IDEA and install the [TeaVM debugger agent](https://chromewebstore.google.com/detail/teavm-debugger-agent/jmfipnkacgdmdhapfciejmfgfhfonfgl) in Chrome.
2. Run `gdx_teavm_web_js_run` normally and leave the Gradle task active. Do not create a TeaVM development-server configuration in IntelliJ because the Gradle task already provides it.
3. In **Run > Edit Configurations**, add **TeaVM debug server**, leave its listen port at `2357`, and start that configuration with IntelliJ's Debug action.
4. Open the application URL in Chrome, click the TeaVM debugger-agent teapot icon to attach the tab, set a breakpoint in Java source, and reload the page.
5. IntelliJ should stop at the Java source location. If the breakpoint does not bind, verify that `<application-url>/app.js.teavmdbg` returns HTTP 200, then attach the Chrome agent again and reload.

TeaVM debugging provides Java source breakpoints, stepping, fields, and mapped local variables where metadata is available. Generated `app.js` frames and `js:` temporary variables can still appear, and Java expression watches are more limited than in a normal JVM debug session.

## Native Targets

Declare `glfw {}` for desktop native backend tasks. An experimental `ios {}` block is also available for WIP TeaVM C payloads. Each native target block contains its own TeaVM C settings, so plugin targets can keep different launcher classes, heap sizes, optimization levels, and backend-specific options.

```kotlin
import com.github.xpenatan.gdx.teavm.gradle.GlfwBuildType
import org.teavm.gradle.api.OptimizationLevel

gdxTeaVM {
    assets("assets")

    nativeDefaults {
        minHeapSizeMb = 64
        maxHeapSizeMb = 512
    }

    glfw {
        mainClass = "com.example.game.teavm.GlfwLauncher"
        optimization = OptimizationLevel.BALANCED
        buildType = GlfwBuildType.DEBUG
        consoleLog = false
    }

    ios {
        mainClass = "com.example.game.teavm.IosLauncher"
        optimization = OptimizationLevel.NONE
        xcodeProjectDir = layout.buildDirectory.dir("dist/ios/xcode")
    }
}
```

Generated native plugin tasks:

| Task | Description |
| --- | --- |
| `gdx_teavm_glfw_generate` | Generate the C project |
| `gdx_teavm_glfw_build` | Generate and build using `glfw.buildType` |
| `gdx_teavm_glfw_run` | Generate, build, and run using `glfw.buildType` |
| `gdx_teavm_ios_generate` | Generate the experimental iOS C/assets |
| `gdx_teavm_ios_prepare_angle` | Download and extract the MetalANGLEKit frameworks used by `ios.graphicsApi=angle` |
| `gdx_teavm_ios_init_xcode` | Create the experimental iOS Xcode project if missing |
| `gdx_teavm_ios_regenerate_xcode` | Regenerate the experimental iOS Xcode project, overwriting manual project edits |
| `gdx_teavm_ios_open_xcode` | Create the experimental iOS Xcode project if missing and open it in Xcode |
| `gdx_teavm_ios_build_simulator` | Generate and build the experimental iOS app for the simulator |
| `gdx_teavm_ios_run_simulator` | Generate, build, install, and launch the experimental iOS app on a simulator |

Named GLFW and iOS targets insert their normalized name before the action suffix. For example, `glfw("release") {}` creates `gdx_teavm_glfw_release_generate`, `gdx_teavm_glfw_release_build`, and `gdx_teavm_glfw_release_run`.

## Android Target

Android builds use a real Android application module, not a generated Android project. The Android module applies both `com.android.application` and `com.github.xpenatan.gdx-teavm`, owns normal Android settings, and points Android's external native build at the generated TeaVM CMake project.

The TeaVM launcher lives in `src/native/java` so it is used for TeaVM C generation. The gdx-teavm plugin registers this folder with Android's main Java source model so Android Studio imports it as source code, mirrors the `teavm` dependencies onto Android's compile-only IDE classpath, and excludes the folder from Android's APK Java compile. This keeps imports and completion working after a Gradle sync without packaging the launcher into the APK.

The Android runtime bridge is provided by `backend-android`. The plugin adds generated Java sources for `com.github.xpenatan.gdx.teavm.android.TeaAndroidActivity` and `TeaAndroidView` to the Android app compile, so projects can use a minimal Activity subclass for the default full-screen app case.

During Gradle configuration, the plugin also writes a tiny bootstrap `CMakeLists.txt` into `build/generated/gdx-teavm/android` when the real TeaVM native payload is not there yet. This lets Android Studio sync a fresh project before `gdx_teavm_android_generate` has run. Normal Android build tasks still replace that bootstrap project with the real TeaVM-generated C/CMake output before compilation.

```kotlin
plugins {
    id("com.android.application")
    id("com.github.xpenatan.gdx-teavm")
}

val generatedAndroidCMakeFile = layout.buildDirectory.file("generated/gdx-teavm/android/CMakeLists.txt")
val androidCxxDir = rootProject.layout.buildDirectory.dir("android-cxx/my-game-android")

android {
    namespace = "com.example.game.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.game.android"
        minSdk = 21
        targetSdk = 36
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = false
        }
    }

    externalNativeBuild {
        cmake {
            path = generatedAndroidCMakeFile.get().asFile
            buildStagingDirectory = androidCxxDir.get().asFile
        }
    }

    sourceSets {
        getByName("main") {
            assets.srcDir(file("../assets"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {
    add("teavm", project(":core"))
}

gdxTeaVM {
    android {
        mainClass = "com.example.game.teavm.AndroidLauncher"
    }
}
```

Generated Android plugin task:

| Task | Description |
| --- | --- |
| `gdx_teavm_android_generate` | Generate the TeaVM C/CMake payload for the Android module |

There is no `gdx_teavm_android_run` task. Android Debug, Release, install, launch, signing, and emulator/device behavior use standard Android Gradle Plugin and ADB tooling.

Common Android tasks:

| Task | Description |
| --- | --- |
| `assembleDebug` | Generate TeaVM C, build native Debug code, and package a debug APK |
| `assembleRelease` | Generate TeaVM C, build native Release code, and package release APKs |
| `installDebug` | Build and install the debug APK on the visible device or emulator |

The Android module should point assets at the normal asset source directory. The gdx-teavm Android generation step does not copy game assets into the generated native payload.

Default Activity subclass:

```java
package com.example.game.android;

import com.github.xpenatan.gdx.teavm.android.TeaAndroidActivity;

public class MainActivity extends TeaAndroidActivity {
}
```

Manifest entry:

```xml
<activity
    android:name="com.example.game.android.MainActivity"
    android:configChanges="keyboard|keyboardHidden|navigation|orientation|screenSize"
    android:exported="true"
    android:screenOrientation="landscape">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>
```

For embedded usage, add `TeaAndroidView` to your own Activity or layout instead of using the default full-screen Activity:

```java
TeaAndroidView gdxView = new TeaAndroidView(this);
container.addView(gdxView);
```

Forward the host Activity lifecycle to the view:

```java
@Override
protected void onPause() {
    gdxView.onPause();
    super.onPause();
}

@Override
protected void onResume() {
    super.onResume();
    gdxView.onResume();
}

@Override
protected void onDestroy() {
    gdxView.dispose();
    super.onDestroy();
}
```

Only one active `TeaAndroidView` is supported per process for now because libGDX globals such as `Gdx.app`, `Gdx.graphics`, and the TeaVM Android application instance are process-global.

### Testing The Basic Android Example

Start a visible emulator from Android Studio Device Manager, or plug in a real Android device. Then verify that ADB sees one device in the `device` state:

```shell
adb devices -l
```

Build the debug APK:

```shell
./gradlew :examples:basic:platforms:android:assembleDebug
```

Install it on the connected device or running emulator:

```shell
./gradlew :examples:basic:platforms:android:installDebug
```

Launch it from the Android launcher as `gdx-teavm basic`, or start the Activity directly with ADB:

```shell
adb shell am start -n com.github.xpenatan.gdx.teavm.examples.basic.android/com.github.xpenatan.gdx.teavm.examples.basic.android.MainActivity
```

Build the release APKs:

```shell
./gradlew :examples:basic:platforms:android:assembleRelease
```

The basic Android demo enables ABI APK splits and disables the universal APK. Debug and release outputs use one APK per ABI:

| Build type | ABI | APK |
| --- | --- | --- |
| Debug | `arm64-v8a` | `examples/basic/platforms/android/build/outputs/apk/debug/android-arm64-v8a-debug.apk` |
| Debug | `armeabi-v7a` | `examples/basic/platforms/android/build/outputs/apk/debug/android-armeabi-v7a-debug.apk` |
| Debug | `x86` | `examples/basic/platforms/android/build/outputs/apk/debug/android-x86-debug.apk` |
| Debug | `x86_64` | `examples/basic/platforms/android/build/outputs/apk/debug/android-x86_64-debug.apk` |
| Release | `arm64-v8a` | `examples/basic/platforms/android/build/outputs/apk/release/android-arm64-v8a-release.apk` |
| Release | `armeabi-v7a` | `examples/basic/platforms/android/build/outputs/apk/release/android-armeabi-v7a-release.apk` |
| Release | `x86` | `examples/basic/platforms/android/build/outputs/apk/release/android-x86-release.apk` |
| Release | `x86_64` | `examples/basic/platforms/android/build/outputs/apk/release/android-x86_64-release.apk` |

For Play Store distribution, prefer `bundleRelease` and upload the generated Android App Bundle so Play can serve the right ABI split to each device:

```shell
./gradlew :examples:basic:platforms:android:bundleRelease
```

Generated TeaVM C output is written under `examples/basic/platforms/android/build/generated/gdx-teavm/android`. Android CMake/Ninja staging is configured under the root build folder at `build/android-cxx/examples-basic-platforms-android` so AGP's native intermediates do not create an untracked `.cxx` folder in the Android module root.

The Android app module uses Java 8 source and target compatibility for APK-side Java code. This avoids Android Gradle Plugin's Java 9+ `androidJdkImage` transform, which can fail when Gradle is running on newer JDKs. The TeaVM launcher source in `src/native/java` is compiled separately for TeaVM generation.

## Plugin Properties

See the [plugin property reference](plugin-properties.md) for every `gdxTeaVM` property, grouped by shared settings and by target backend.

## Manual Builder API

The builder API is based on `TeaBuilder` and a concrete backend. TeaVM async support is enabled by default. Call `setAsyncEnabled(false)` to opt out for an application that does not use async operations.

### Web Builder

```kotlin
dependencies {
    implementation("com.github.xpenatan.gdx-teavm:backend-web:-SNAPSHOT")
    implementation(project(":core"))
}
```

```java
import com.github.xpenatan.gdx.teavm.backends.shared.config.AssetFileHandle;
import com.github.xpenatan.gdx.teavm.backends.shared.config.builder.TeaBuilder;
import com.github.xpenatan.gdx.teavm.backends.web.config.backend.WebBackend;
import java.io.File;
import org.teavm.vm.TeaVMOptimizationLevel;

public class BuildWeb {
    public static void main(String[] args) {
        WebBackend backend = new WebBackend()
                .setHtmlTitle("My Game")
                .setHtmlWidth(1280)
                .setHtmlHeight(720)
                .setLogoPath("images/loading.png")
                .setStartJettyAfterBuild(true);

        new TeaBuilder(backend)
                .addAssets(new AssetFileHandle("assets"))
                .setMainClass("com.example.game.teavm.WebLauncher")
                .setOutputName("app")
                .setOptimizationLevel(TeaVMOptimizationLevel.SIMPLE)
                .setObfuscated(false)
                .build(new File("build/dist"));
    }
}
```

`setLogoPath(...)` sets the default asset path requested by `WebPreloadApplicationListener`. Assets added with
`TeaBuilder.addAssets(...)` are copied by the regular asset pipeline. When `copyLoadingAsset` is enabled, the builder
also tries to copy `logoPath` as a classpath resource. A custom preload listener can override the compiled default
without changing the builder configuration:

```java
WebPreloadApplicationListener preload = new WebPreloadApplicationListener();
preload.startupLogo = "images/alternate-loading.png";
new WebApplication(game, preload, config);
```

For Wasm with the builder:

```java
WebBackend backend = new WebBackend()
        .setWebAssembly(true)
        .setStartJettyAfterBuild(true);
```

The manual web backend exposes the same independent output controls as the Gradle plugin:

```java
WebBackend backend = new WebBackend()
        .setGenerateIndexHtml(false)
        .setCopyAssets(false)
        .setCopyLoadingAsset(true);
```

This continues compiling the JavaScript or Wasm application, leaves an existing `index.html` and ordinary assets or support scripts untouched, and still refreshes the loading logo. Asset planning and manifest generation continue when `copyAssets` is false. Set `copyLoadingAsset(false)` as well to leave the logo untouched.

### GLFW Builder

```kotlin
dependencies {
    implementation("com.github.xpenatan.gdx-teavm:backend-glfw:-SNAPSHOT")
    implementation(project(":core"))
}
```

```java
import com.github.xpenatan.gdx.teavm.backends.glfw.config.backend.TeaGLFWBackend;
import com.github.xpenatan.gdx.teavm.backends.shared.config.AssetFileHandle;
import com.github.xpenatan.gdx.teavm.backends.shared.config.builder.TeaBuilder;
import java.io.File;
import org.teavm.vm.TeaVMOptimizationLevel;

public class BuildGlfw {
    public static void main(String[] args) {
        TeaGLFWBackend backend = new TeaGLFWBackend()
                .setBuildType(TeaGLFWBackend.NativeBuildType.DEBUG)
                .setBuildExecutableAfterBuild(false)
                .setRunExecutableAfterBuild(false);

        new TeaBuilder(backend)
                .addAssets(new AssetFileHandle("assets"))
                .setMainClass("com.example.game.teavm.GlfwLauncher")
                .setOptimizationLevel(TeaVMOptimizationLevel.FULL)
                .setMinHeapSize(64 * 1024 * 1024)
                .setMaxHeapSize(512 * 1024 * 1024)
                .setMinDirectBuffersSize(64 * 1024 * 1024)
                .build(new File("build/dist"));
    }
}
```

### iOS Plugin Target

iOS is experimental. The Gradle plugin exposes `ios {}` for TeaVM C/assets generation, Xcode project initialization, and simulator build/run tasks. Xcode and simulator tasks require macOS.

```kotlin
gdxTeaVM {
    ios {
        mainClass = "com.example.game.teavm.IosLauncher"
        graphicsApi = "angle"
    }
}
```

Use `gdx_teavm_ios_init_xcode` to create the Xcode project from the templates under `backend-ios`. The default `graphicsApi` is `angle`, which downloads libGDX's pinned MetalANGLEKit bundle and renders GLES through Metal. Set `graphicsApi` to `gles` to generate the older native OpenGL ES / GLKit project.

## Assets

All build paths share the same asset planner/copy logic.

- Disk assets are copied as libGDX internal assets.
- Classpath assets are copied and marked as classpath assets in the generated preload manifest.
- Web targets compile the preload manifest into the TeaVM output through a generated runtime class instead of writing an `assets/preload.txt` file.
- Native targets copy assets directly and do not create a preload manifest file.
- The manifest stores enough file type information for runtime loading to preserve `Gdx.files.internal(...)` and `Gdx.files.classpath(...)` behavior.

Builder examples:

```java
teaBuilder.addAssets(new AssetFileHandle("assets"));
teaBuilder.addAssets(new AssetFileHandle("com/example/game/skin", FileType.Classpath));
```

Plugin examples:

```kotlin
gdxTeaVM {
    assets("assets")
    classpathAssets("com/example/game/skin")
}
```

Libraries can contribute runtime files with `META-INF/gdx-teavm.properties`:

```properties
resources=runtime/file.js
classpath-resources=com/example/library/shaders
ignore-resources=unused/file.txt
```

## Reflection

Applications configure reflection with TeaVM's `ReflectionPolicy` or `SimpleReflectionPolicy`, for both the Gradle plugin and manual builder. gdx-teavm does not automatically register a policy or scan packages. Your application policy can explicitly reuse the former library defaults with `GdxReflectionHelper`.

**Also preserve the classes you use through reflection:** add them to the Gradle target's `preservedClasses`, or call `TeaBuilder.addPreservedClass(...)` in a manual builder. The policy grants access to members; it does not keep the classes available by itself. See [class preservation](#class-preservation) for both configurations.

For example, this Java policy enables JSON fields and a no-argument constructor for one model:

```java
package com.example.compiler;

import org.teavm.extension.Autoregistered;
import org.teavm.extension.spi.reflection.SimpleReflectionPolicy;

@Autoregistered
public class GameReflectionPolicy extends SimpleReflectionPolicy {
    @Override
    protected void setup() {
        selectClass("com.example.game.Player")
                .foundByName()
                .reflectableFields(named("health"))
                .reflectableMethods(method -> method.isConstructor()
                        && withParameterCount(0).test(method));
    }
}
```

To expose a particular constructor use `method.isConstructor() && withSignature(String.class).test(method)`. Fields, constructors, and ordinary methods are separate grants. To allow all members of a selected class explicitly, use `.reflectableMembers(member -> true)`.

TeaVM combines matching grants. An exact class rule cannot remove permissions granted by a package rule or another policy.

### Reusing the former defaults

Import `com.github.xpenatan.gdx.teavm.backends.shared.config.reflection.GdxReflectionHelper` and call it inside your `SimpleReflectionPolicy`:

```java
@Override
protected void setup() {
    GdxReflectionHelper.applyDefaults(this::selectClasses);
    // Add application-specific rules here.
}
```

This grants name lookup and all fields, methods, and constructors (including non-public members) for the former `DEFAULT_REFLECTION_PATTERNS`: `com.badlogic.gdx.scenes.scene2d.**`, `net.mgsx.gltf.data.**`, and the libGDX `Array`, `ArrayMap`, `IntIntMap`, `IntMap`, `IntSet`, `LongMap`, `ObjectFloatMap`, `ObjectIntMap`, `ObjectMap`, `ObjectSet`, and `Queue` classes, including their nested classes. The immutable list is available as `GdxReflectionHelper.DEFAULT_REFLECTION_PATTERNS`.

The helper works with both build styles using the existing backend dependency. Register your policy as below and preserve the classes your application needs through `preservedClasses` or `addPreservedClass(...)`. The helper does not preserve classes or force initialization. These broad grants are additive, so omit the helper and select members yourself when you need narrower access. Application models and other library types still need their own rules.

### Registering a policy

Use the registration method that matches the example's build style:

| Build style | Policy registration | Explicit processor dependency |
| --- | --- | --- |
| gdx-teavm Gradle plugin | Java policy annotated with `@Autoregistered` | None; the plugin configures it |
| Manual `TeaBuilder` | Policy named in a `META-INF/services/org.teavm.extension.spi.reflection.ReflectionPolicy` resource | None; no annotation processing needed |

Put the policy directly in the TeaVM platform project, beside its launcher:

- Web, desktop TeaVM C, and iOS: `src/main/java/com/example/compiler/GameReflectionPolicy.java`.
- Android TeaVM: `src/native/java/com/example/compiler/GameReflectionPolicy.java`, alongside the native launcher.

For Java projects using the gdx-teavm Gradle plugin, use `@Autoregistered` as above. TeaVM's plugin supplies the annotation processor automatically. The gdx-teavm Android compile task also configures it automatically. During Java compilation, the processor generates the service registration file. No handwritten service file, separate policy module, or explicit `annotationProcessor` dependency is needed.

For a manual builder, put the policy in the builder platform's `src/main/java`, omit the `@Autoregistered` annotation and its import, and create this file:

```text
src/main/resources/META-INF/services/org.teavm.extension.spi.reflection.ReflectionPolicy
```

Its contents are the policy's fully qualified class name, one provider per line:

```text
com.example.compiler.GameReflectionPolicy
```

The builder's existing backend dependency supplies the policy API. Its `JavaExec` runtime classpath includes the compiled policy and service file. No additional dependency is needed. The builder runs after Java compilation, so it cannot enable annotation processing for that compilation; the service file registers the policy directly. See the [web builder policy](../examples/basic/platforms/web/builder/src/main/java/example/policy/BasicReflectionPolicy.java), its [service file](../examples/basic/platforms/web/builder/src/main/resources/META-INF/services/org.teavm.extension.spi.reflection.ReflectionPolicy), and the [web plugin policy](../examples/basic/platforms/web/plugin/src/main/java/example/policy/BasicReflectionPolicy.java).

Use a public policy class with a public no-argument constructor. Java annotation processing does not process Kotlin policies; use a service file, or configure Kotlin `kapt` if automatic registration is preferred. Register each policy once; do not also add a manual service descriptor for an annotation-registered policy in the same source set.

### Class preservation

These are independent settings:

- Preservation keeps a concrete class reachable for compilation.
- `foundByName()` grants discovery through `Class.forName` / `ClassReflection.forName`.
- Member predicates grant access to the selected fields, constructors, and methods.

Configure preservation alongside the reflection policy. Classes already reachable through ordinary code may be retained without an explicit entry, but do not rely on a policy rule alone to keep a class. Include types instantiated through JSON deserialization, generic collection element types, and classes looked up by name. Preserving only the root model may be insufficient: for glTF loading, preserve the data model classes used by the asset as well. The [basic web plugin example](../examples/basic/platforms/web/plugin/build.gradle.kts) lists the glTF data classes in `webDefaults.preservedClasses`.

Manual builder:

```java
new TeaBuilder(backend)
        .setMainClass("com.example.Launcher")
        .addPreservedClass("com.example.game.Player")
        .addPreservedClass(GameSettings.class)
        .build(new File("build/web"));
```

Gradle plugin:

```kotlin
gdxTeaVM {
    js {
        mainClass = "com.example.Launcher"
        preservedClasses.add("com.example.game.Player")
    }
}
```

The builder accepts concrete binary class names, including nested names such as `com.example.Outer$Inner`. It deduplicates registrations and rejects null, blank, and wildcard names. It does not scan packages or grant reflection access. Target `preservedClasses` is also available for Wasm/native targets and their defaults.

**Pinned-version limitation:** verification with TeaVM `0.16.0-dev-6` found that a preserved, policy-approved class referenced only by its runtime name can still fail `ClassReflection.forName`. The policy is loaded and grants lookup, but the generated lookup table lacks the class name. Preservation is not a workaround for this compiler issue, and the migration's full runtime acceptance remains pending a TeaVM fix.

### Migrating existing applications

Remove `reflection(...)`, `reflection.add(...)`, `reflectionEnabled`, `reflectionDefaults`, `reflectionScan`, and `reflectionDebug` from Gradle configuration. Remove builder `addReflectionClass(...)` and `setReflectionListener(...)`. These APIs and their underlying registry have been deleted; no deprecated wrappers remain.

Replace class/package registrations with an explicitly registered TeaVM policy. Add explicit preservation for types previously discovered by the scanner that have no other reachability path. Do not mechanically preserve every class in a package.

There are no automatic scene2d, collection, or glTF grants. For `Json`, expose the model fields and constructors it needs. For `Skin`, expose fields and no-argument constructors of the style types in the skin, including relevant inherited fields; applications using skin methods such as style copying may also need the corresponding methods/constructors. For reflection-backed pools, expose the pooled type's no-argument constructor. Grant access to collection subclasses or dynamically named library types when your application's serialization requires it.

The application-owned [basic example policy](../examples/basic/platforms/web/plugin/src/main/java/example/policy/BasicReflectionPolicy.java) demonstrates these choices. Each TeaVM platform keeps its own policy beside its launcher. These rules are never installed by a backend dependency alone.
