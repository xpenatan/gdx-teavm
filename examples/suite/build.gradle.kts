import examples.ExampleCatalog
import examples.ExampleTarget
import examples.GenerateExampleCatalog

val catalog = ExampleCatalog(project)

tasks.register<GenerateExampleCatalog>("generateExampleCatalog")
catalog.focused?.let { example ->
    tasks.register<Sync>("stageExampleAssets") {
        if (example.assetPatterns.isNotEmpty()) {
            from(catalog.assetRoot(example)) { include(example.assetPatterns) }
        }
        into(layout.buildDirectory.dir("generated/assets/${catalog.scope}"))
    }
}

tasks.register("examples_run_js") {
    group = "examples-teavm"
    description = "Run the JavaScript example picker or the selected example."
    dependsOn("runner:serve_js")
}

tasks.register("examples_run_wasm") {
    group = "examples-teavm"
    description = "Run the WebAssembly example picker or the selected example."
    dependsOn("runner:serve_wasm")
}

tasks.register("examples_run_teavm_c") {
    group = "examples-teavm"
    description = "Run the desktop TeaVM C (GLFW) example picker or the selected example."
    dependsOn("platforms:desktop:teavm-c:gdx_teavm_glfw_suite_run")
}

tasks.register("examples_run_graalvm") {
    group = "examples-teavm"
    description = "Run the GraalVM Native Image example picker or the selected example."
    dependsOn("platforms:desktop:lwjgl3:suite_desktop_graalvm_run")
}

tasks.register("examples_build_js") {
    group = "examples-teavm"
    description = "Build the JavaScript example picker or the selected example."
    dependsOn("platforms:web:gdx_teavm_web_js_suite_build")
}

tasks.register("examples_build_wasm") {
    group = "examples-teavm"
    description = "Build the WebAssembly example picker or the selected example."
    dependsOn("platforms:web:gdx_teavm_web_wasm_suite_build")
}

tasks.register("examples_build_teavm_c") {
    group = "examples-teavm"
    description = "Build the desktop TeaVM C (GLFW) example picker or the selected example."
    dependsOn("platforms:desktop:teavm-c:gdx_teavm_glfw_suite_build")
}

tasks.register("examples_build_graalvm") {
    group = "examples-teavm"
    description = "Build the GraalVM Native Image example picker or the selected example."
    dependsOn("platforms:desktop:lwjgl3:suite_desktop_graalvm_build")
}

tasks.register("examples_build_all") {
    group = "examples-teavm"
    description = "Build the examples for JavaScript, WebAssembly and desktop TeaVM C."
    dependsOn(provider {
        val supported = ExampleTarget.teaVM.filter { catalog.supports(it.platform) }
        require(supported.isNotEmpty()) {
            "No TeaVM target supports ${catalog.focused?.id}. ${catalog.focused?.note.orEmpty()}".trimEnd()
        }
        supported.map { it.buildTask }
    })
}

tasks.register("examples_check_js") {
    group = "verification"
    description = "Run the JavaScript example checks and write a JUnit report."
    dependsOn("runner:check_js")
}

tasks.register("examples_check_wasm") {
    group = "verification"
    description = "Run the WebAssembly example checks and write a JUnit report."
    dependsOn("runner:check_wasm")
}

tasks.register("examples_check_teavm_c") {
    group = "verification"
    description = "Run the desktop TeaVM C (GLFW) example checks and write a JUnit report."
    dependsOn("runner:check_teavm_c")
}

tasks.register("examples_check_graalvm") {
    group = "verification"
    description = "Run the GraalVM Native Image example checks and write a JUnit report."
    dependsOn("runner:check_graalvm")
}

tasks.register("examples_check_all") {
    group = "verification"
    description = "Check JavaScript, WebAssembly and desktop TeaVM C and write a combined JUnit report."
    dependsOn("runner:check_all")
}
