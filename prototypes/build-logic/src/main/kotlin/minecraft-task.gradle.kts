// For `variants`, `file` and `filled`: a task for each of Minecraft's jars. Compiling only needs the classes, so only the sync makes the sources.
plugins { java; eclipse; id("mod-changes") }

java.toolchain.languageVersion = JavaLanguageVersion.of(25)
val needed = minecraftLibraries()
val tools = MinecraftTools(project)
val changes = modChanges()
minecraftConfiguration().configure { extendsFrom(needed) }

fun MinecraftJar.setup(file: String) {
    configureMinecraft(minecraft, tools, needed, changes)
    jar = layout.buildDirectory.file("minecraft/$file")
}
tasks.register<MinecraftClassesJar>("minecraftClasses") { setup("minecraft.jar") }
tasks.register<MinecraftSourcesJar>("minecraftSources") { setup("minecraft-sources.jar") }
tasks.register<MinecraftMergedJar>("minecraftMerged") { setup("minecraft-merged.jar") }
