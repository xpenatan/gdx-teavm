package examples

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

abstract class GenerateExampleCatalog : DefaultTask() {
    @get:OutputDirectory abstract val destination: DirectoryProperty

    private val selection: List<Example>

    init {
        val catalog = ExampleCatalog(project)
        selection = catalog.selected
        inputs.files(catalog.files)
        inputs.property("selection", catalog.scope)
        destination.convention(project.layout.buildDirectory.dir("generated/catalog/${catalog.scope}"))
    }

    @TaskAction fun generate() {
        for (platform in listOf("web", "glfw", "desktop", "android", "ios")) {
            val directory = destination.dir(platform).get().asFile
            val cases = selection.filter { it.listedOn(platform) }
            val runnable = cases.filter { platform in it.platforms }
            val factories = runnable.joinToString(",\n") {
                val name = it.className.substringAfterLast('.')
                """            new ExampleCase("${it.id}", "$name", ${it.className}::new)"""
            }
            val source = directory.resolve("com/github/xpenatan/gdx/teavm/examples/suite/GeneratedExamples.java")
            source.parentFile.mkdirs()
            source.writeText("""
                |package com.github.xpenatan.gdx.teavm.examples.suite;
                |
                |import com.github.xpenatan.gdx.teavm.examples.shared.ExampleCase;
                |
                |final class GeneratedExamples {
                |    static final boolean FREE_TYPE = ${runnable.any { "freetype" in it.runtimeFeatures }};
                |
                |    static ExampleCase[] cases() {
                |        return new ExampleCase[] {
                |$factories
                |        };
                |    }
                |}
                |
            """.trimMargin())
            directory.resolve("cases.txt").bufferedWriter().use { manifest ->
                for (case in cases) {
                    val supported = platform in case.platforms
                    val status = if (supported) case.coverage else "skip"
                    val note = if (supported) case.note else case.note.ifBlank { "Not qualified for $platform." }
                    manifest.appendLine("${case.id}|$status|${note.lineSequence().joinToString(" ")}")
                }
            }
        }
    }
}
