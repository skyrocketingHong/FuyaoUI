pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    versionCatalogs {
        create("libs") { from(files("../../gradle/libs.versions.toml")) }
    }
    repositories {
        exclusiveContent {
            forRepository {
                maven {
                    url = uri(providers.gradleProperty("fuyaoRepository").orNull
                        ?: rootDir.resolve("../../build/repository"))
                }
            }
            filter { includeGroup("ing.fuyaoskyrocket.ui") }
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "FuyaoTitleTests"
