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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        debug { applicationIdSuffix = ".debug" }
        create("releaseUnsigned") {
            initWith(getByName("release"))
            applicationIdSuffix = ".unsigned"
            matchingFallbacks += "release"
        }
        create("debugUnsigned") {
            initWith(getByName("debug"))
            signingConfig = null
            applicationIdSuffix = ".debug.unsigned"
            matchingFallbacks += "debug"
        }
    }
}
dependencies {
    implementation(project(":liquidglass"))
    implementation(libs.icons)
}
