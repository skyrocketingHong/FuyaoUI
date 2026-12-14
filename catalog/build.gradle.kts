import java.util.Properties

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
        versionCode = 2
        versionName = project.version.toString()
    }
    buildFeatures.compose = true
    buildFeatures.resValues = true
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    val privateFile = rootProject.file("signing.properties")
    val releaseKey = if (privateFile.isFile) {
        val props = Properties().apply { privateFile.inputStream().use { load(it) } }
        fun required(key: String) = requireNotNull(props.getProperty(key)?.takeIf(String::isNotBlank)) {
            "Missing $key in signing.properties"
        }
        signingConfigs.create("privateRelease") {
            storeFile = rootProject.file(required("storeFile"))
            storePassword = required("storePassword")
            keyAlias = required("keyAlias")
            keyPassword = required("keyPassword")
        }
    } else signingConfigs.getByName("debug")
    buildTypes {
        release {
            signingConfig = releaseKey
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        debug {
            applicationIdSuffix = ".debug"
        }
        create("releaseUnsigned") {
            initWith(getByName("release"))
            signingConfig = null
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
        release { resValue("string", "app_name", "FuyaoUI Catalog") }
        debug { resValue("string", "app_name", "FuyaoUI Catalog Debug") }
    }
}
dependencies {
    implementation(project(":liquidglass"))
    implementation(libs.icons)
    implementation(libs.navigation)
}
tasks.named("preBuild") {
    dependsOn(":verifyComponents", ":verifyAssets")
}

android.sourceSets.named("main") {
    assets.srcDir(rootProject.file("LICENSES"))
    assets.srcDir(layout.buildDirectory.dir("generated/updates").get().asFile)
}
