pluginManagement {
    includeBuild("apk")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "FuyaoUI"
include(":core", ":mochi", ":ui", ":liquidglass", ":alwave", ":diagnostics", ":catalog")
project(":liquidglass").projectDir = file("navigation/liquidglass")
