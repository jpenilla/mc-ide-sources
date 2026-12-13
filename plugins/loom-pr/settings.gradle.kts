// Loom PR #1690, built from sources/fabric-loom by tools/check-plugins.sh
pluginManagement {
    repositories {
        maven(uri("../../.cache/loom-pr"))
        maven("https://maven.fabricmc.net")
        gradlePluginPortal()
    }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

rootProject.name = "loom-pr"
