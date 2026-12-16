plugins {
    alias(libs.plugins.library)
    alias(libs.plugins.compose)
}

android {
    namespace = "ing.fuyaoskyrocket.ui.alwave"
    buildFeatures.compose = true
    sourceSets.named("main") {
        kotlin.srcDir("upstream/src/main/kotlin")
        resources.srcDir("upstream/src/main/resources")
    }
}

dependencies {
    api(project(":ui"))
    testImplementation(libs.junit)
}

val waveNotices = layout.buildDirectory.dir("generated/notices")
val prepareWaveNotices = tasks.register<Sync>("prepareWaveNotices") {
    from("upstream/src/main/resources/META-INF")
    from("upstream/THIRD_PARTY_NOTICES.md")
    into(waveNotices.map { it.dir("fuyaoui/alwave") })
}
android.sourceSets.named("main") { assets.srcDir(waveNotices.get().asFile) }
tasks.named("preBuild") { dependsOn(prepareWaveNotices, rootProject.tasks.named("verifyALWave")) }
