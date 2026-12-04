import examples.ExamplePlatform
import org.teavm.gradle.api.OptimizationLevel

plugins {
    alias(libs.plugins.androidApplication)
    id("com.github.xpenatan.gdx-teavm")
}

val examples = ExamplePlatform(project, "android")

tasks.withType<JavaCompile>().configureEach {
    if (name == "compileGdxTeaVMAndroidJava") source(examples.sources.asFileTree)
}

dependencies {
    teavm(project(":examples:suite:core"))
    teavm(project(":extensions:c:gdx-freetype-c"))
    teavm(project(":extensions:android:gdx-controllers-android"))
}

val generatedAndroidDir = layout.buildDirectory.dir("generated/gdx-teavm/android")
val generatedAndroidCMakeFile = generatedAndroidDir.map { it.file("CMakeLists.txt") }
val androidCxxDir = rootProject.layout.buildDirectory.dir("android-cxx/suite/" + examples.catalog.scopeFor("android"))

android {
    namespace = "com.github.xpenatan.gdx.teavm.examples.suite.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.github.xpenatan.gdx.teavm.examples.suite.android"
        minSdk = 21
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        externalNativeBuild {
            cmake {
                arguments += "-DANDROID_STL=c++_static"
            }
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = false
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            isJniDebuggable = true
            externalNativeBuild {
                cmake {
                    arguments += "-DCMAKE_BUILD_TYPE=Debug"
                }
            }
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
        release {
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            isJniDebuggable = false
            isMinifyEnabled = false
            isShrinkResources = false
            externalNativeBuild {
                cmake {
                    arguments += "-DCMAKE_BUILD_TYPE=Release"
                }
            }
            ndk {
                debugSymbolLevel = "NONE"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = generatedAndroidCMakeFile.get().asFile
            buildStagingDirectory = androidCxxDir.get().asFile
        }
    }

    sourceSets {
        getByName("main") {
            // preBuild runs gdx_teavm_android_generate before Android merges these assets.
            assets.srcDir(generatedAndroidDir.get().dir("c/release/assets").asFile)
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

gdxTeaVM {
    assets.from(examples.assets)
    classpathAssets.addAll(examples.classpathAssets)

    android {
        preservedClasses.addAll(examples.preservedClasses)
        if (examples.uses("controllers")) preservedClasses.add("com.badlogic.gdx.controllers.android.AndroidControllers")
        mainClass = "com.github.xpenatan.gdx.teavm.examples.suite.AndroidSuiteLauncher"
        optimization = OptimizationLevel.NONE
        debugInformation = false
        obfuscated = false
        minHeapSizeMb = 16
        maxHeapSizeMb = 512
    }
}

tasks.matching {
    it.name.startsWith("externalNativeBuildClean")
}.configureEach {
    onlyIf("generated gdx-teavm Android CMake source exists") {
        generatedAndroidCMakeFile.get().asFile.isFile && androidCxxDir.get().asFile.isDirectory
    }
}

tasks.named("clean").configure {
    doFirst {
        project.delete(androidCxxDir)
        project.delete(layout.projectDirectory.dir(".cxx"))
    }
}
