// Local file: the mod depends directly on the jar files. Like ModDevGradle.
import org.gradle.internal.DefaultTaskExecutionRequest
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { id("minecraft-task") }

// Only while IntelliJ syncs. Its builds then use the same jar as any other, and don't have to make the sources.
val intelliJSync = providers.systemProperty("idea.sync.active").orNull.toBoolean()
val jar = tasks.named<MinecraftJar>("minecraftClasses").flatMap { it.jar }
val sources = tasks.named<MinecraftJar>("minecraftSources").flatMap { it.jar }
val merged = tasks.named<MinecraftJar>("minecraftMerged").flatMap { it.jar }

// IntelliJ can't be told where a file's sources are, so it gets classes and sources in one jar.
dependencies { "minecraft"(if (intelliJSync) files(merged) else files(jar)) }

if (intelliJSync) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:minecraftMerged")))
}

// Eclipse can be told, with this hook.
eclipse {
    synchronizationTasks("minecraftClasses", "minecraftSources")
    classpath.file.whenMerged {
        this as Classpath
        entries.filterIsInstance<Library>()
            .filter { file(it.path) == jar.get().asFile }
            .forEach { it.sourcePath = fileReference(sources.get().asFile) }
    }
}

dependencies {
    "mods"("demo:lib:1.0")
    "mods"(project(":sibling"))
    "mods"(project(":tweaked"))
    "mods"(project(":converted"))
}
