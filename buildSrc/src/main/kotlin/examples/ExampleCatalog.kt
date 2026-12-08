package examples

import java.io.File
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider

private fun supportsUpstream(platform: String) = platform == "web" || platform == "glfw"

data class Example(
    val id: String, val className: String, val platforms: List<String>,
    val coverage: String, val note: String, val assetPatterns: List<String>, val runtimeFeatures: List<String>,
    val upstream: Boolean
) {
    fun listedOn(platform: String) = !upstream || supportsUpstream(platform)
    fun supports(platform: String) = listedOn(platform) && platform in platforms
}

class ExampleCatalog(project: Project) {
    val suite = project.project(":examples:suite")
    val upstream = project.findProject(":examples:gdx-tests:core")
    private val upstreamFile = upstream?.file("catalog.json")
    val files = listOfNotNull(suite.file("catalog.json"), upstreamFile)
    private val entries = files.flatMap { file -> readExampleCatalog(file, upstream = file == upstreamFile) }.also { cases ->
        require(cases.distinctBy { it.id }.size == cases.size) { "Duplicate example ID in the catalog" }
    }
    val focused = project.providers.gradleProperty("example").orNull?.let { id ->
        entries.find { it.id == id } ?: throw GradleException("Unknown example '$id'. See examples/suite/catalog.json or enable gdx-tests.")
    }
    val selected = focused?.let { listOf(it) } ?: entries
    val scope = focused?.id ?: if (upstream == null) "local" else "with-gdx-tests"
    val webProfile = project.providers.gradleProperty("exampleWebProfile").orNull?.also {
        require(it in listOf("default", "strict", "release", "debug")) { "Unknown exampleWebProfile '$it'" }
    }
    val webCompiler = project.providers.gradleProperty("exampleWebCompiler").orNull?.also {
        require(it in listOf("in-process", "out-of-process")) { "Unknown exampleWebCompiler '$it'" }
    }

    fun dist(target: String): Provider<Directory> {
        val base = suite.layout.buildDirectory.dir("dist/$target/$scope")
        if (target !in listOf("js", "wasm") || (webProfile == null && webCompiler == null)) return base
        val variant = "${webProfile ?: "default"}/${webCompiler ?: "out-of-process"}"
        return base.map { it.dir(variant) }
    }

    fun supports(platform: String) = focused == null || focused.supports(platform)
    fun scopeFor(platform: String) = if (supportsUpstream(platform)) scope else focused?.id ?: "local"

    fun requireSupport(platform: String) {
        if (focused != null && !focused.supports(platform))
            throw GradleException("${focused.id} is unavailable on $platform. ${focused.note}".trimEnd())
    }

    fun assetRoot(example: Example): File {
        val root = if (example.upstream) {
            suite.rootProject.file(suite.providers.gradleProperty("gdxSourcePath").get()).resolve("tests/gdx-tests-android/assets")
        } else suite.file("assets")
        require(root.isDirectory) { "Missing example assets at $root." }
        return root
    }
}
