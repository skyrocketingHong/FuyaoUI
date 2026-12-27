import java.util.Properties

plugins {
    alias(libs.plugins.application)
    alias(libs.plugins.compose)
}

// Test the published AAR as a consumer without adding the test activity or
// Robolectric to any product variant.
android {
    namespace = "ing.fuyaoskyrocket.ui.regression"
    compileSdk = 37
    compileSdkMinor = 2
    defaultConfig {
        minSdk = 26
        targetSdk = 34
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures.compose = true
    testOptions.unitTests.isIncludeAndroidResources = true
}

val libraryVersion = Properties().apply {
    file("../../gradle.properties").inputStream().use { load(it) }
}.getProperty("fuyaoVersion")

dependencies {
    implementation("ing.fuyaoskyrocket.ui:ui:$libraryVersion")
    implementation(platform(libs.bom))
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation(libs.junit)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("org.robolectric:robolectric:4.16.1")
}

tasks.withType<Test>().configureEach { maxHeapSize = "2g" }
