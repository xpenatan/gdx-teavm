import examples.ExamplePlatform
import org.teavm.gradle.api.OptimizationLevel

plugins {
    id("com.github.xpenatan.gdx-teavm")
}

val examples = ExamplePlatform(project, "ios")
sourceSets.main { java.srcDirs(examples.sources) }

dependencies {
    implementation(project(":examples:suite:core"))
    implementation(project(":extensions:c:gdx-freetype-c"))
    implementation(project(":extensions:ios:gdx-controllers-ios"))
}

gdxTeaVM {
    assets.from(examples.assets)
    classpathAssets.addAll(examples.classpathAssets)

    ios {
        preservedClasses.addAll(examples.preservedClasses)
        if (examples.uses("controllers")) preservedClasses.add("com.badlogic.gdx.controllers.IosControllerManager")
        mainClass = "com.github.xpenatan.gdx.teavm.examples.suite.IOSSuiteLauncher"
        optimization = OptimizationLevel.NONE
        debugInformation = false
        obfuscated = false
        minHeapSizeMb = 16
        maxHeapSizeMb = 512
        bundleIdentifier = "com.github.xpenatan.gdxteavm.suite.ios"
    }
}
