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
    api(libs.navigation)
    implementation(project(":mochi"))
    implementation(libs.materialKolor)
    api(libs.material3)
    implementation(libs.material)
    implementation(libs.icons)
    implementation(libs.extended)
    // A host that already calls miuix must compile against the versions present in
    // the APK. Constraints align direct dependencies without adding a compile dependency.
    constraints {
        api(libs.miuix)
        api(libs.preferences)
        api(libs.miuixIcons)
        api(libs.miuixGlass)
        api(libs.miuixBlur)
    }
    implementation(libs.miuixIcons)
    implementation(libs.miuix)
    implementation(libs.miuixGlass)
    implementation(libs.miuixBlur)
    implementation(libs.preferences)
    testImplementation(libs.junit)
}

val noticeAssets = layout.buildDirectory.dir("generated/fuyaoNotices")
val prepareNotices = tasks.register<Sync>("prepareNotices") {
    from(rootProject.file("LICENSES")) { into("fuyaoui") }
    from(rootProject.file("NOTICE")) { into("fuyaoui") }
    into(noticeAssets)
}
android.sourceSets.named("main") {
    assets.srcDir(noticeAssets.get().asFile)
}
tasks.named("preBuild") { dependsOn(prepareNotices) }
