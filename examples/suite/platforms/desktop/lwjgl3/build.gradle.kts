import examples.ExamplePlatform
import java.util.Locale

plugins {
    id("application")
}

val examples = ExamplePlatform(project, "desktop")
sourceSets.main { java.srcDirs(examples.sources) }

val mainClassName = "com.github.xpenatan.gdx.teavm.examples.suite.DesktopSuiteLauncher"
val nativeImageName = "example-suite"
val desktopAssets = tasks.register<Sync>("stageDesktopAssets") {
    from(examples.assets)
    into(layout.buildDirectory.dir("desktop-assets"))
}
val assetsDir = layout.buildDirectory.dir("desktop-assets").get().asFile
val nativeOutputDir = layout.buildDirectory.dir("native/nativeCompile")
val isWindows = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)
val nativeExecutableName = if(isWindows) "$nativeImageName.exe" else nativeImageName
val nativeExecutable = nativeOutputDir.map { it.file(nativeExecutableName) }
val nativeImageOutputBase = nativeOutputDir.map { it.file(nativeImageName) }
val nativeImageArgsFile = layout.buildDirectory.file("tmp/nativeCompile/native-image.args")
val exampleExitAfterSeconds = providers.gradleProperty("exampleExitAfterSeconds")
val nativeImageThreads = providers.gradleProperty("nativeImageThreads").orElse("2")
val nativeImageBuilderMaxHeap = providers.gradleProperty("nativeImageBuilderMaxHeap").orElse("4g")

fun lwjglNativesClassifier(): String {
    val osName = System.getProperty("os.name").lowercase(Locale.ROOT)
    val architecture = System.getProperty("os.arch").lowercase(Locale.ROOT)
    val isX64 = architecture == "amd64" || architecture == "x86_64"
    val isX86 = architecture == "x86" || architecture == "i386"
    val isArm64 = architecture == "aarch64" || architecture == "arm64"
    val isArm32 = architecture.startsWith("arm") && !isArm64

    return when {
        osName.startsWith("windows") && isX64 -> "natives-windows"
        osName.startsWith("windows") && isX86 -> "natives-windows-x86"
        osName.startsWith("mac") && isX64 -> "natives-macos"
        osName.startsWith("mac") && isArm64 -> "natives-macos-arm64"
        osName.startsWith("linux") && isX64 -> "natives-linux"
        osName.startsWith("linux") && isArm64 -> "natives-linux-arm64"
        osName.startsWith("linux") && isArm32 -> "natives-linux-arm32"
        else -> throw GradleException(
            "Unsupported LWJGL native platform: ${System.getProperty("os.name")} $architecture"
        )
    }
}

val lwjglNatives = lwjglNativesClassifier()

application {
    mainClass.set(mainClassName)
}

dependencies {
    implementation(project(":examples:suite:core"))
    implementation(variantOf(libs.gdxPlatform) { classifier("natives-desktop") })
    implementation(libs.gdxBackendLwjgl3)
    implementation(variantOf(libs.gdxBox2dPlatform) { classifier("natives-desktop") })
    implementation(variantOf(libs.gdxFreetypePlatform) { classifier("natives-desktop") })
    implementation(libs.gdxControllersDesktop)

    runtimeOnly(variantOf(libs.lwjglCore) { classifier(lwjglNatives) })
    runtimeOnly(variantOf(libs.lwjglGlfw) { classifier(lwjglNatives) })
    runtimeOnly(variantOf(libs.lwjglJemalloc) { classifier(lwjglNatives) })
    runtimeOnly(variantOf(libs.lwjglOpenal) { classifier(lwjglNatives) })
    runtimeOnly(variantOf(libs.lwjglOpengl) { classifier(lwjglNatives) })
    runtimeOnly(variantOf(libs.lwjglStb) { classifier(lwjglNatives) })
}

tasks.register<JavaExec>("suite_desktop_run") {
    dependsOn("classes", desktopAssets)
    group = "examples-desktop"
    description = "Run the example suite on the current JVM"
    mainClass.set(mainClassName)
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = assetsDir
    doFirst { assetsDir.mkdirs() }
    jvmArgs("--enable-native-access=ALL-UNNAMED")

    if(System.getProperty("os.name").startsWith("Mac", ignoreCase = true)) {
        jvmArgs("-XstartOnFirstThread")
    }
    doFirst {
        if(exampleExitAfterSeconds.isPresent) {
            args("--exit-after-seconds=${exampleExitAfterSeconds.get()}")
        }
    }
}

tasks.named<JavaExec>("run") {
    dependsOn(desktopAssets)
    workingDir = assetsDir
    doFirst { assetsDir.mkdirs() }
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    if(System.getProperty("os.name").startsWith("Mac", ignoreCase = true)) {
        jvmArgs("-XstartOnFirstThread")
    }
}

// Native Image uses the same glTF/VisUI type lists as TeaVM. Scene2D skins and the
// JSON demonstrations also construct classes by name and assign their fields.
val exampleId = examples.catalog.focused?.id
fun includesCase(vararg ids: String) = exampleId == null || exampleId in ids
val reflectionLists = listOfNotNull(
    file("scene2d-skin-classes.txt").takeIf { includesCase("basic/audio", "basic/ui", "basic/vis-ui") },
    file("../../../gltf-preserved-classes.txt").takeIf { examples.uses("gltf") },
    file("../../../vis-ui-preserved-classes.txt").takeIf { examples.uses("vis-ui") }
)
val generateNativeImageMetadata = tasks.register("generateNativeImageMetadata") {
    inputs.files(reflectionLists)
    inputs.property("example", exampleId ?: "local")
    val resources = layout.buildDirectory.dir("generated/nativeImageResources")
    outputs.dir(resources)
    doLast {
        val types = reflectionLists.flatMap { it.readLines() }.toMutableSet()
        if(examples.uses("gltf")) types.add("com.badlogic.gdx.graphics.Pixmap")
        if(includesCase("basic/reflection")) types.add("com.badlogic.gdx.math.Vector2")
        if(includesCase("controllers/demo")) types.add("com.badlogic.gdx.controllers.desktop.JamepadControllerManager")
        if(includesCase("basic/json")) {
            types.addAll(listOf("Test1", "TestMapGraph").map {
                "com.github.xpenatan.gdx.teavm.examples.basic.tests.webgl.JsonTest\$$it"
            })
            types.addAll(listOf("ArrayMap", "IntIntMap", "IntMap", "LongMap", "ObjectFloatMap", "ObjectMap").map { "com.badlogic.gdx.utils.$it" })
            types.addAll(listOf("java.util.HashMap", "java.util.LinkedHashMap", "java.util.ArrayList"))
        }
        val output = resources.get().file("META-INF/native-image/gdx-teavm/suite/reflect-config.json").asFile
        output.parentFile.mkdirs()
        output.writeText(types.sorted().joinToString(",\n", "[\n", "\n]\n") {
            """  {"name":"$it","allDeclaredFields":true,"allDeclaredConstructors":true}"""
        })
    }
}
sourceSets.main { resources.srcDir(generateNativeImageMetadata) }

val nativeCompile = tasks.register<Exec>("nativeCompile") {
    dependsOn("classes")
    group = "build"
    description = "Compile the GraalVM Native Image example suite executable"
    inputs.files(sourceSets["main"].runtimeClasspath)
    inputs.property("nativeImageThreads", nativeImageThreads)
    inputs.property("nativeImageBuilderMaxHeap", nativeImageBuilderMaxHeap)
    outputs.file(nativeExecutable)

    doFirst {
        val graalvmHome = providers.environmentVariable("GRAALVM_HOME")
            .orElse(providers.environmentVariable("JAVA_HOME"))
            .orElse(providers.systemProperty("java.home"))
            .get()
        val nativeImageCommand = file("$graalvmHome/bin/${if(isWindows) "native-image.cmd" else "native-image"}")
        if(!nativeImageCommand.isFile) {
            throw GradleException(
                "Native Image was not found at ${nativeImageCommand.absolutePath}. " +
                    "Set GRAALVM_HOME or JAVA_HOME to a GraalVM JDK that includes Native Image."
            )
        }

        nativeOutputDir.get().asFile.mkdirs()
        val nativeImageArgs = listOf(
            "--no-fallback",
            "--parallelism=${nativeImageThreads.get()}",
            "-J-Xmx${nativeImageBuilderMaxHeap.get()}",
            "-O3",
            "-march=native",
            "--enable-native-access=ALL-UNNAMED",
            "-cp",
            sourceSets["main"].runtimeClasspath.asPath,
            "-o",
            nativeImageOutputBase.get().asFile.absolutePath,
            mainClassName
        )
        val argsFile = nativeImageArgsFile.get().asFile
        argsFile.parentFile.mkdirs()
        argsFile.writeText(nativeImageArgs.joinToString(System.lineSeparator()) { argument ->
            "\"${argument.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        })
        commandLine(nativeImageCommand.absolutePath, "@${argsFile.absolutePath}")
    }
}

val copySuiteAssetsToGraalVM = tasks.register<Copy>("copySuiteAssetsToGraalVM") {
    dependsOn(nativeCompile)
    from(desktopAssets)
    into(nativeOutputDir)
}

tasks.register("suite_desktop_graalvm_build") {
    dependsOn(copySuiteAssetsToGraalVM)
    group = "example-desktop-graalvm"
    description = "Build the optimized GraalVM Native Image example suite executable and copy its assets"
}

tasks.register<Exec>("suite_desktop_graalvm_run") {
    dependsOn(copySuiteAssetsToGraalVM)
    group = "example-desktop-graalvm"
    description = "Build and run example suite as an optimized GraalVM native executable"
    executable = nativeExecutable.get().asFile.absolutePath
    workingDir = nativeOutputDir.get().asFile

    doFirst {
        if(exampleExitAfterSeconds.isPresent) {
            args("--exit-after-seconds=${exampleExitAfterSeconds.get()}")
        }
    }
}
