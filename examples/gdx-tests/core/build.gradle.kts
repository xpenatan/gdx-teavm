plugins {
    id("java-library")
}

dependencies {
    implementation(project(":examples:basic:core"))
    implementation(project(":examples:freetype:core"))

    // Required
    implementation(variantOf(libs.gdxPlatform) { classifier("natives-desktop") })
    implementation(libs.gdxBackendLwjgl3)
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
