import java.util.Properties

plugins {
    alias(libs.plugins.application)
    alias(libs.plugins.compose)
    id("ing.fuyaoskyrocket.ui.apk")
}

fuyaoApk {
    product.set("FuyaoUICatalog")
    productVersion.set(project.version.toString())
}

android {
    namespace = "ing.fuyaoskyrocket.ui.catalog"
    compileSdk = 37
    compileSdkMinor = 2
    defaultConfig {
        minSdk = 26
        targetSdk = 37
        buildConfigField("String", "MARKETING_VERSION", "\"${fuyaoApk.marketingVersion.get()}\"")
    }
    buildFeatures.buildConfig = true
    buildFeatures.compose = true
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
            manifestPlaceholders["appLabel"] = "Fuyao UI Catalog"
        }
        debug {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".beta"
            manifestPlaceholders["appLabel"] = "Fuyao UI Catalog Beta"
        }
        create("debugUnsigned") {
            initWith(getByName("debug"))
            signingConfig = null
            applicationIdSuffix = ".beta.unsigned"
            manifestPlaceholders["appLabel"] = "Fuyao UI Catalog Beta Unsigned"
            matchingFallbacks += "debug"
        }
        create("releaseUnsigned") {
            initWith(getByName("release"))
            signingConfig = null
            applicationIdSuffix = ".unsigned"
            manifestPlaceholders["appLabel"] = "Fuyao UI Catalog Unsigned"
            matchingFallbacks += "release"
        }
    }
}
dependencies {
    debugImplementation(project(":diagnostics"))
    add("debugUnsignedImplementation", project(":diagnostics"))
    implementation(project(":liquidglass"))
    implementation(project(":alwave"))
    implementation(libs.icons)
    implementation(libs.extended)
}
tasks.named("preBuild") {
    dependsOn(":verifyComponents", ":verifyAssets")
}

android.sourceSets.named("main") {
    assets.srcDir(layout.buildDirectory.dir("generated/updates").get().asFile)
}
