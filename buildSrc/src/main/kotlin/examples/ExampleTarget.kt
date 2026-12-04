package examples

enum class ExampleTarget(val platform: String, val buildTask: String) {
    JS("web", ":examples:suite:examples_build_js"),
    WASM("web", ":examples:suite:examples_build_wasm"),
    GLFW("glfw", ":examples:suite:examples_build_teavm_c"),
    GRAALVM("desktop", ":examples:suite:examples_build_graalvm");

    companion object {
        val teaVM = listOf(JS, WASM, GLFW)
    }

    val id get() = name.lowercase()

    fun application(catalog: ExampleCatalog): java.io.File {
        val suite = catalog.suite
        val dist = suite.layout.buildDirectory.dir("dist/$id/${catalog.scope}").get().asFile
        return when (this) {
            GLFW -> dist.resolve("c/release/app_debug" + if (System.getProperty("os.name").startsWith("Windows")) ".exe" else "")
            GRAALVM -> suite.tasks.getByPath("platforms:desktop:lwjgl3:nativeCompile").outputs.files.singleFile
            else -> dist.resolve("webapp")
        }
    }
}
