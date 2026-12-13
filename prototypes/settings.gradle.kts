pluginManagement { includeBuild("build-logic") }

rootProject.name = "mc-ide-sources-prototypes"

include("module", "ready", "filled", "variants", "file")
// Small mods with access changes, to depend on. base and lib are also published in mods/repo, which is checked in.
for (mod in listOf("base", "lib", "sibling", "tweaked", "converted")) {
    include(mod)
    project(":$mod").projectDir = file("mods/$mod")
}
