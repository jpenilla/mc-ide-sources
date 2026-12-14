// Finished module: Gradle prepares both jars when it looks up Minecraft, so IDEs see a normal library. No tasks. Like ForgeGradle 7.
plugins { id("minecraft-ready") }

dependencies {
    "mods"("demo:lib:1.0")
    "mods"(project(":sibling"))
    "mods"(project(":tweaked"))
    // Not ":converted": a task makes its access transformer, which is too late here.
}
