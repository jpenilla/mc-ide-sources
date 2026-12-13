pluginManagement {
    includeBuild("build-logic")
    // build-logic's own dependencies are looked up here too.
    repositories { gradlePluginPortal(); maven("https://maven.fabricmc.net") }
}

rootProject.name = "mc-ide-sources-prototypes"

include("files", "variants")
