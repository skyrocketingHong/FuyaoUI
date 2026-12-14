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
            compileSdkMinor = 2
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
                url = rootProject.layout.buildDirectory.dir("repository").get().asFile.toURI()
            }
            publications.create<MavenPublication>("release") {
                afterEvaluate { from(components["release"]) }
            }
        }
    }
}
