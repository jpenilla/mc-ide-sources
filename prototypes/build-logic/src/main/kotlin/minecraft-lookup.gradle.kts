// For C: builds Minecraft when Gradle looks it up.
plugins { java }

java.toolchain.languageVersion = JavaLanguageVersion.of(25)
val needed = minecraftLibraries()
val tools = MinecraftTools(project)
configurations.implementation { extendsFrom(needed) }

val lookup = providers.of(MinecraftLookup::class) { configureMinecraft(parameters, tools, needed) }
configurations.configureEach {
    resolutionStrategy.eachDependency { if (requested.group == "net.minecraft") lookup.get() }
}

repositories.maven(minecraftCache().resolve("repo")) { content { includeGroup("net.minecraft") } }
val transformer = providers.fileContents(layout.projectDirectory.file("src/main/resources/META-INF/accesstransformer.cfg")).asText
dependencies {
    // A changed access transformer is a new version, so Gradle and the IDEs notice it.
    implementation("net.minecraft:client:" + libraryVersion(providers.gradleProperty("minecraftVersion").get(), transformer.get()))
}
