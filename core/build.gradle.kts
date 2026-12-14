plugins { alias(libs.plugins.library) }
android { namespace = "ing.fuyaoskyrocket.ui.core" }
dependencies {
    api(libs.splash)
    testImplementation(libs.junit)
}
