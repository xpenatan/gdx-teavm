import examples.ExampleCatalog
import examples.ExampleTarget
import examples.ExampleTarget.GLFW
import examples.ExampleTarget.GRAALVM
import examples.ExampleTarget.JS
import examples.ExampleTarget.WASM
import examples.GenerateExampleCatalog

val catalog = ExampleCatalog(project)
val generated = catalog.suite.tasks.named<GenerateExampleCatalog>("generateExampleCatalog")

tasks.register<JavaExec>("serve_js") {
    dependsOn(":examples:suite:examples_build_js")
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.github.xpenatan.gdx.teavm.examples.runner.ExampleWebServer"
    args(JS.application(catalog), providers.gradleProperty("teavmPluginPort").getOrElse("8080"))
}

tasks.register<JavaExec>("serve_wasm") {
    dependsOn(":examples:suite:examples_build_wasm")
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.github.xpenatan.gdx.teavm.examples.runner.ExampleWebServer"
    args(WASM.application(catalog), providers.gradleProperty("teavmPluginPort").getOrElse("8080"))
}

fun JavaExec.verifyExamples(targets: List<ExampleTarget>) {
    dependsOn(generated)
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.github.xpenatan.gdx.teavm.examples.runner.ExampleVerifier"

    val reportGroup = targets.joinToString("-") { it.id }
    val scope = targets.singleOrNull()?.let { catalog.scopeFor(it.platform) } ?: catalog.scope
    val reportDir = providers.gradleProperty("exampleReportDir").orNull?.let { file(it) }
        ?: catalog.suite.layout.buildDirectory.dir("reports/examples/$reportGroup/$scope").get().asFile
    args(
        reportDir,
        providers.gradleProperty("exampleTimeout").getOrElse("90"),
        providers.gradleProperty("exampleBrowser").getOrElse("")
    )
    for (target in targets) {
        if (targets.size == 1 || catalog.supports(target.platform)) dependsOn(target.buildTask)
        val manifest = generated.get().destination.file("${target.platform}/cases.txt").get().asFile
        args(target.id, manifest, target.application(catalog))
    }
}

tasks.register<JavaExec>("check_js") { verifyExamples(listOf(JS)) }
tasks.register<JavaExec>("check_wasm") { verifyExamples(listOf(WASM)) }
tasks.register<JavaExec>("check_teavm_c") { verifyExamples(listOf(GLFW)) }
tasks.register<JavaExec>("check_graalvm") { verifyExamples(listOf(GRAALVM)) }
tasks.register<JavaExec>("check_all") { verifyExamples(ExampleTarget.teaVM) }
