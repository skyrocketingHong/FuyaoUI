plugins {
    alias(libs.plugins.library)
    alias(libs.plugins.compose)
}

android {
    namespace = "ing.fuyaoskyrocket.ui.diagnostics"
    buildFeatures.compose = true
}

dependencies {
    implementation(project(":ui"))
}
