plugins {
    alias(libs.plugins.library)
    alias(libs.plugins.compose)
}
android {
    namespace = "ing.fuyaoskyrocket.ui"
    buildFeatures.compose = true
    sourceSets.named("main") {
        kotlin.srcDirs("../themes", "../rendering", "../navigation/src")
    }
}
dependencies {
    api(project(":core"))
    api(platform(libs.bom))
    api(libs.foundation)
    api(libs.activity)
    implementation(libs.navigation)
    implementation(libs.materialKolor)
    api(libs.material3)
    implementation(libs.material)
    implementation(libs.icons)
    implementation(libs.extended)
    implementation(libs.miuixIcons)
    implementation(libs.miuix)
    implementation(libs.preferences)
    testImplementation(libs.junit)
}
