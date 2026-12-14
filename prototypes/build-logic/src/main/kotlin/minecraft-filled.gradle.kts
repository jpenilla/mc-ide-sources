// For `filled`: a local repository whose jars are filled by a task. Like NeoGradle.
import org.gradle.internal.DefaultTaskExecutionRequest

plugins { id("minecraft-task") }

val version = providers.gradleProperty("minecraftVersion").get()
val repository = layout.buildDirectory.dir("minecraft-repository")
val folder = repository.map { it.dir("net/minecraft/client/$version") }
val classes = tasks.named<MinecraftJar>("minecraftClasses") { jar = folder.map { it.file("client-$version.jar") } }
tasks.named<MinecraftJar>("minecraftSources") { jar = folder.map { it.file("client-$version-sources.jar") } }
val module = providers.of(MinecraftFilled::class) {
    parameters.version = version
    parameters.repository = repository
}
configurations.named("minecraft") {
    dependencies.addLater(module.map { project.dependencies.create(it) })
    // Gradle doesn't know a task makes this library, so this empty entry says so.
    dependencies.add(project.dependencies.create(files().builtBy(classes)))
}
repositories.exclusiveContent {
    forRepository { repositories.maven(repository) { metadataSources { gradleMetadata() } } }
    filter { includeModule("net.minecraft", "client") }
}

// Neither IDE runs the tasks by itself.
if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:minecraftClasses", "$path:minecraftSources")))
}
eclipse.synchronizationTasks("minecraftClasses", "minecraftSources")
