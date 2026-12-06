# Generated iOS Project

Create this project with:

```bash
./gradlew ${IOS_GRADLE_PROJECT_PATH}:${IOS_GRADLE_TASK_PREFIX}_init_xcode
```

Generate or refresh the TeaVM C/assets with:

```bash
./gradlew ${IOS_GRADLE_PROJECT_PATH}:${IOS_GRADLE_TASK_PREFIX}_generate
```

Then open it with:

```bash
./gradlew ${IOS_GRADLE_PROJECT_PATH}:${IOS_GRADLE_TASK_PREFIX}_open_xcode
```

Select a simulator or a connected iPhone as the Xcode run destination. For a physical device, select your Apple development team in Signing & Capabilities.

The generated project builds the TeaVM CMake target first, then links its bundled static archive into the app. Native C extensions contributed by dependencies are included in that archive.

The default generated graphics API is ANGLE through MetalANGLEKit. Set the target's `graphicsApi` or Gradle property `gdx.teavm.ios.graphicsApi` to `gles` and run `${IOS_GRADLE_TASK_PREFIX}_regenerate_xcode` to generate the native OpenGL ES / GLKit project instead.
