plugins {
    id("java-library")
}

dependencies {
    api(libs.gdxCore)
    api(libs.gdxControllersCore)

    implementation(libs.fleks)
    implementation(libs.gdxFreetypeCore)
    implementation(libs.gdxGltf)
    implementation(libs.visUi)
}
