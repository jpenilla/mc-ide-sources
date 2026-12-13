// Prototype A: the mod depends directly on the jar files. Like ModDevGradle.
import org.gradle.internal.DefaultTaskExecutionRequest
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { id("minecraft") }

val inIntelliJ = providers.systemProperty("idea.active").orNull.toBoolean()
val jar = tasks.named<FixLineNumbers>("minecraftJar").flatMap { it.output }
val sources = tasks.named<Decompile>("minecraftSourcesJar").flatMap { it.sources }

// IntelliJ can't be told where a file's sources are, so it gets classes and sources in one jar.
dependencies { implementation(if (inIntelliJ) files(tasks.named("minecraftMergedJar")) else files(jar)) }

if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:minecraftMergedJar")))
}

// Eclipse can be told, with this hook.
eclipse {
    synchronizationTasks("minecraftJar", "minecraftSourcesJar")
    classpath.file.whenMerged {
        this as Classpath
        entries.filterIsInstance<Library>()
            .filter { file(it.path) == jar.get().asFile }
            .forEach { it.sourcePath = fileReference(sources.get().asFile) }
    }
}
