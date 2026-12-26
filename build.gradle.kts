plugins {
    alias(libs.plugins.application) apply false
    alias(libs.plugins.library) apply false
    alias(libs.plugins.compose) apply false
}

subprojects {
    group = "ing.fuyaoskyrocket.ui"
    version = providers.gradleProperty("fuyaoVersion").get()
    dependencyLocking { lockAllConfigurations() }
    plugins.withId("com.android.library") {
        apply(plugin = "maven-publish")
        extensions.configure<com.android.build.api.dsl.LibraryExtension> {
            compileSdk = 37
            compileSdkMinor = if (project.name == "core") 0 else 2
            defaultConfig.minSdk = 26
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
            publishing.singleVariant("release") { withSourcesJar() }
        }
        extensions.configure<PublishingExtension> {
            repositories.maven {
                name = "staging"
                url = providers.gradleProperty("fuyaoStagingRepository").orNull?.let { uri(it) }
                    ?: rootProject.layout.buildDirectory.dir("repository").get().asFile.toURI()
            }
            publications.create<MavenPublication>("release") {
                afterEvaluate { from(components["release"]) }
            }
        }
    }
}

project(":ui").tasks.matching { it.name == "publishReleasePublicationToStagingRepository" }.configureEach {
    dependsOn(":mochi:publishReleasePublicationToStagingRepository")
}

// The local repository also contains the matching application packaging plugin.
project(":core").tasks.matching { it.name == "publishReleasePublicationToStagingRepository" }.configureEach {
    dependsOn(gradle.includedBuild("apk").task(":publishAllPublicationsToStagingRepository"))
    dependsOn(":diagnostics:publishReleasePublicationToStagingRepository")
}

fun registerAudit(name: String, tool: String, vararg options: String) = tasks.register<Exec>(name) {
    group = "verification"
    commandLine("python3", "tools/$tool.py", *options)
}
registerAudit("verifyAssets", "assets")
registerAudit("verifyALWave", "alwave")
registerAudit("verifyComponents", "registry", "--check")
registerAudit("generateComponents", "registry")

val selectedGroups = providers.gradleProperty("groups").orElse("")
val selectedVersions = providers.gradleProperty("versions").orElse("")
val applyUpdate = providers.gradleProperty("applyUpdate").orNull == "true"
val crossMajor = providers.gradleProperty("crossMajor").orNull == "true"
val offline = gradle.startParameter.isOffline

tasks.register<Exec>("checkUpstream") {
    group = "maintenance"
    description = "Check registered Maven coordinates without changing product versions."
    commandLine("python3", "tools/upstream.py", "check", "--groups", selectedGroups.get())
    if (offline) args("--offline")
}
tasks.register<Exec>("updateUpstream") {
    group = "maintenance"
    description = "Preview selected groups or validate and apply them in isolation."
    commandLine("python3", "tools/upstream.py", "update", "--versions", selectedVersions.get())
    if (applyUpdate) args("--apply")
    if (crossMajor) args("--cross-major")
}
tasks.register<Exec>("rollbackUpstream") {
    group = "maintenance"
    description = "Restore the last validated change if the affected files are still unchanged."
    commandLine("python3", "tools/upstream.py", "rollback")
}
