# gdx-tests example

This example runs tests and assets from a local libGDX checkout. Check out the tag matching `libgdx` in `gradle/libs.versions.toml` (currently `1.14.2`). Set `includeGdxTests=true` and `gdxSourcePath` in `gradle.properties`, or pass both on the command line. Relative paths resolve from the repository root.

The standalone build compiles the suite against published libGDX libraries. Enabling the full `includeLibgdxSource` composite also includes these examples and requires a Gradle-compatible libGDX checkout.

| Platform | Gradle project | Representative task |
| --- | --- | --- |
| Desktop LWJGL2 | `:examples:gdx-tests:platforms:desktop:lwjgl2` | `gdx_tests_run_desktop` |
| Web builder | `:examples:gdx-tests:platforms:web:builder` | `gdx_tests_build_web` |

The desktop launcher intentionally uses LWJGL2 because the test wrapper depends on its input/current-context behavior.

To run these cases alongside Basic, Controllers and FreeType, open a picker such as `examples_run_js` or run `examples_check_all` to check JavaScript, WebAssembly and desktop TeaVM C. [Shared picker and checker](../README.md#run-and-check-examples-together)

## Running the Wasm picker

```sh
./gradlew -PincludeGdxTests=true -PgdxSourcePath=../libgdx \
  :examples:gdx-tests:platforms:web:builder:gdx_tests_build_web
```

With TeaVM 0.17.0 and libGDX 1.14.2, the example builds and starts its web server. In Chrome, the picker stops while reading `data/uiskin.json`. TeaVM generates an incorrect loop exit in `JsonReader.parse`, and Wasm reports an out-of-bounds array access.
