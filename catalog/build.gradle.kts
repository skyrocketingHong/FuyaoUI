plugins {
    alias(libs.plugins.application)
    alias(libs.plugins.compose)
}
android {
    namespace = "ing.fuyaoskyrocket.ui.catalog"
    compileSdk = 37
    compileSdkMinor = 2
    defaultConfig {
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = project.version.toString()
    }
    buildFeatures.compose = true
    buildFeatures.resValues = true
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildTypes {
        release {
            resValue("string", "app_name", "FuyaoUI Catalog")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "FuyaoUI Catalog Debug")
        }
        create("releaseUnsigned") {
            initWith(getByName("release"))
            applicationIdSuffix = ".unsigned"
            resValue("string", "app_name", "FuyaoUI Catalog Unsigned")
            matchingFallbacks += "release"
        }
        create("debugUnsigned") {
            initWith(getByName("debug"))
            signingConfig = null
            applicationIdSuffix = ".debug.unsigned"
            resValue("string", "app_name", "FuyaoUI Catalog Debug Unsigned")
            matchingFallbacks += "debug"
        }
    }
}
dependencies {
    implementation(project(":liquidglass"))
    implementation(libs.icons)
}
tasks.named("preBuild") {
    dependsOn(":verifyComponents", ":verifyAssets")
}

android.sourceSets.named("main") {
    assets.srcDir(rootProject.file("LICENSES"))
    assets.srcDir(layout.buildDirectory.dir("generated/updates").get().asFile)
}
