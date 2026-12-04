import examples.readExampleCatalog

plugins {
    id("java-library")
}

dependencies {
    api(libs.gdxCore)
}

if(providers.gradleProperty("includeLibgdxSource").map { it.toBoolean() }.getOrElse(false)) {
    dependencies { api(libs.gdxTests) }
} else {
    val testsDir = rootProject.file(providers.gradleProperty("gdxSourcePath").get()).resolve("tests/gdx-tests")
    sourceSets.main {
        java.srcDir(testsDir.resolve("src"))
        resources.srcDir(testsDir.resolve("res"))
    }
    dependencies {
        api(libs.gdxBox2dCore)
        api(libs.gdxBullet)
        api(libs.gdxFreetypeCore)
    }
}

val catalog = layout.projectDirectory.file("catalog.json")
val generatedCatalog = layout.buildDirectory.dir("generated/sources/exampleCatalog")
val generateUpstreamCatalog = tasks.register("generateUpstreamCatalog") {
    inputs.file(catalog)
    outputs.dir(generatedCatalog)
    doLast {
        val examples = readExampleCatalog(catalog.asFile, upstream = true)
        val output = generatedCatalog.get().file("com/badlogic/gdx/tests/UpstreamCatalog.java").asFile
        output.parentFile.mkdirs()
        output.bufferedWriter().use { writer ->
            writer.appendLine("package com.badlogic.gdx.tests;")
            writer.appendLine("final class UpstreamCatalog {")
            writer.appendLine("    static void addTests(java.util.ArrayList<TeaVMGdxTests.TeaVMInstancer> tests) {")
            for (example in examples) {
                if (example.platforms.isEmpty()) continue
                val type = example.className
                writer.appendLine("        TeaVMGdxTests.add(tests, \"${type.substringAfterLast('.')}\", $type::new);")
            }
            writer.appendLine("    }")
            writer.appendLine("}")
        }
    }
}
sourceSets.main { java.srcDir(generateUpstreamCatalog) }
