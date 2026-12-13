// For `variants` and `file`: one task, setupMinecraft, that builds Minecraft's jars.
plugins { java; eclipse }

java.toolchain.languageVersion = JavaLanguageVersion.of(25)
val needed = minecraftLibraries()
val tools = MinecraftTools(project)
configurations.implementation { extendsFrom(needed) }

tasks.register<SetupMinecraft>("setupMinecraft") {
    val folder = layout.buildDirectory.dir("minecraft")
    configureMinecraft(minecraft, tools, needed)
    classes = folder.map { it.file("minecraft.jar") }
    sources = folder.map { it.file("minecraft-sources.jar") }
    if (providers.systemProperty("idea.active").orNull.toBoolean()) merged = folder.map { it.file("minecraft-merged.jar") }
}
