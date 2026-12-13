// Builds Minecraft with tasks. Both prototypes use this, and differ only in how they give the jars to the IDE.
//   minecraftJar         classes
//   minecraftSourcesJar  sources
//   minecraftMergedJar   both in one, for IntelliJ
plugins { java; eclipse }

val minecraftVersion = providers.gradleProperty("minecraftVersion").get()
val mojang = providers.of(MinecraftVersion::class) {
    parameters {
        version = minecraftVersion
        cache = gradle.gradleUserHomeDir.resolve("caches/minecraft-prototypes")
    }
}

java.toolchain.languageVersion = JavaLanguageVersion.of(25)
repositories {
    maven("https://libraries.minecraft.net") { metadataSources { mavenPom(); artifact() } }
    mavenCentral()
}
val minecraftLibraries = configurations.create("minecraftLibraries") {
    isCanBeConsumed = false
    isTransitive = false
    dependencies.addAllLater(mojang.map { v -> v.drop(1).map { project.dependencies.create(it) } })
}
configurations.implementation { extendsFrom(minecraftLibraries) }

// No version in the file names below. Gradle skips its build cache when the output file already exists and the
// task's last run didn't write it, so switching versions and back would decompile again.
// paperweight and ModDevGradle turn the build cache off for this and keep their own caches instead.
val work = layout.buildDirectory.dir("minecraft")
val downloadClient = tasks.register<DownloadClient>("downloadClient") {
    client = mojang.map { it.first() }
    output = work.map { it.file("1-client.jar") }
}
val tweakClasses = tasks.register<TweakClasses>("tweakClasses") {
    input = downloadClient.flatMap { it.output }
    classTweaker = layout.projectDirectory.file("src/main/resources/mod.classtweaker")
    output = work.map { it.file("2-tweaked.jar") }
}
val decompileLock = gradle.sharedServices.registerIfAbsent("decompileLock", DecompileLock::class) { maxParallelUsages = 1 }
val decompile = tasks.register<Decompile>("minecraftSourcesJar") {
    usesService(decompileLock)
    input = tweakClasses.flatMap { it.output }
    libraries.from(minecraftLibraries)
    sources = work.map { it.file("minecraft-sources.jar") }
    lines = work.map { it.file("3-lines.txt") }
}
val classes = tasks.register<FixLineNumbers>("minecraftJar") {
    input = tweakClasses.flatMap { it.output }
    lines = decompile.flatMap { it.lines }
    output = work.map { it.file("minecraft.jar") }
}
tasks.register<Jar>("minecraftMergedJar") {
    from(zipTree(classes.flatMap { it.output }))
    from(zipTree(decompile.flatMap { it.sources }))
    destinationDirectory = work
    archiveFileName = "minecraft-merged.jar"
}
