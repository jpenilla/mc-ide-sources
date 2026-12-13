// Repository filled by a task: the IDEs see an ordinary library with sources, but a task makes the jars.
plugins { id("minecraft-filled") }

dependencies {
    "mods"("demo:lib:1.0")
    "mods"(project(":sibling"))
    "mods"(project(":tweaked"))
    "mods"(project(":converted"))
}
