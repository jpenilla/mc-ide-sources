// For `ready`: finished jars in a local repository. No tasks, no sync hook, no transforms.
plugins { java; id("mod-changes") }

java.toolchain.languageVersion = JavaLanguageVersion.of(25)
val needed = minecraftLibraries()
val access = modChanges()
val tools = MinecraftTools(project)
val minecraft = providers.of(MinecraftReady::class) { configureMinecraft(parameters, tools, needed, access) }
minecraftConfiguration().configure {
    extendsFrom(needed)
    dependencies.addLater(minecraft.map { project.dependencies.create(it) })
}
repositories.exclusiveContent {
    forRepository { repositories.maven(minecraftCache().resolve("ready")) { metadataSources { gradleMetadata() } } }
    filter { includeModule("net.minecraft", "client") }
}
