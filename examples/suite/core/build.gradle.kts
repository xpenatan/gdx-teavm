plugins {
    id("java-library")
}

tasks.compileJava {
    options.encoding = "UTF-8"
}

dependencies {
    api(libs.gdxCore)
    api(libs.gdxControllersCore)

    implementation(libs.fleks)
    implementation(libs.gdxFreetypeCore)
    implementation(libs.gdxGltf)
    implementation(libs.visUi)
}
