import examples.ExamplePlatform
import org.teavm.gradle.api.OptimizationLevel
import org.teavm.gradle.api.SourceFilePolicy

plugins {
    id("com.github.xpenatan.gdx-teavm")
}

val examples = ExamplePlatform(project, "web")
sourceSets.main { java.srcDirs(examples.sources) }

dependencies {
    implementation(project(":examples:suite:core"))
    implementation(project(":extensions:web:gdx-freetype-web"))
    implementation(project(":extensions:web:gdx-controllers-web"))
}

if (examples.upstream != null) {
    dependencies { implementation(project(":examples:gdx-tests:core")) }
}

gdxTeaVM {
    assets.from(examples.assets)
    classpathAssets.addAll(examples.classpathAssets)

    webDefaults {
        mainClass = "com.github.xpenatan.gdx.teavm.examples.suite.WebSuiteLauncher"
        htmlTitle = "gdx-teavm examples"
        optimization = OptimizationLevel.NONE
        obfuscated = false
        preservedClasses.addAll(examples.preservedClasses)
        examples.catalog.webCompiler?.let { outOfProcess = it == "out-of-process" }
        when (examples.catalog.webProfile) {
            "strict" -> strict = true
            "release" -> {
                optimization = OptimizationLevel.BALANCED
                obfuscated = true
            }
            "debug" -> {
                debugInformation = true
                sourceMap = true
                sourceFilePolicy = SourceFilePolicy.COPY
            }
        }
    }

    js("suite") { outputDir.set(examples.dist("js")) }
    wasm("suite") { outputDir.set(examples.dist("wasm")) }

    js("devServer") {
        debugInformation = true
        sourceMap = true
        sourceFilePolicy = SourceFilePolicy.COPY
        devServer {
            enabled = true
            autoReload = true
        }
    }
    wasm("devServer") {
        devServer {
            enabled = true
            autoReload = true
        }
    }

    js("release") {
        optimization = OptimizationLevel.BALANCED
        obfuscated = true
        serverPort = 8181
    }

    wasm("release") {
        optimization = OptimizationLevel.BALANCED
        obfuscated = true
        serverPort = 8282
    }
}

examples.manualBuilder("BuildWebSuite", "build", "run")
