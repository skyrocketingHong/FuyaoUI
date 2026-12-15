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
