import examples.ExamplePlatform
import com.github.xpenatan.gdx.teavm.gradle.GlfwBuildType
import org.teavm.gradle.api.OptimizationLevel

plugins {
    id("com.github.xpenatan.gdx-teavm")
}

val examples = ExamplePlatform(project, "glfw")
sourceSets.main { java.srcDirs(examples.sources) }

dependencies {
    implementation(project(":examples:suite:core"))
    implementation(project(":extensions:c:gdx-freetype-c"))
    implementation(project(":extensions:c:gdx-controllers-glfw"))
}

if (examples.upstream != null) {
    dependencies { implementation(project(":examples:gdx-tests:core")) }
}

gdxTeaVM {
    assets.from(examples.assets)
    classpathAssets.addAll(examples.classpathAssets)

    nativeDefaults {
        mainClass = "com.github.xpenatan.gdx.teavm.examples.suite.GlfwSuiteLauncher"
        minHeapSizeMb = 64
        maxHeapSizeMb = 512
        optimization = OptimizationLevel.NONE
        obfuscated = false
        preservedClasses.addAll(examples.preservedClasses)
        if (examples.upstream != null && examples.catalog.focused == null) {
            outOfProcess = true
            processMemory = 2048
        }
    }

    glfw("suite") {
        outputDir.set(examples.dist("glfw"))
        buildType = GlfwBuildType.DEBUG
    }

    glfw("release") {
        optimization = OptimizationLevel.NONE
        obfuscated = false
        consoleLog = true
        buildType = GlfwBuildType.RELEASE
    }

    glfw("release_balanced") {
        optimization = OptimizationLevel.BALANCED
        obfuscated = false
        consoleLog = true
        buildType = GlfwBuildType.RELEASE
    }

    glfw("release_aggressive") {
        optimization = OptimizationLevel.AGGRESSIVE
        obfuscated = false
        consoleLog = true
        buildType = GlfwBuildType.RELEASE
    }
}

examples.manualBuilder("BuildGlfwSuite", "generate", "debug_build", "debug_run", "release_build", "release_run", "release_console_run")
