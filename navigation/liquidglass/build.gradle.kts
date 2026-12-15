plugins {
    alias(libs.plugins.library)
    alias(libs.plugins.compose)
}
android {
    namespace = "ing.fuyaoskyrocket.ui.liquidglass"
    buildFeatures.compose = true
}
dependencies {
    api(project(":ui"))
    implementation(libs.backdrop)
    implementation(libs.shapes)
    implementation(libs.miuixMaterial)
    testImplementation(libs.junit)
}
