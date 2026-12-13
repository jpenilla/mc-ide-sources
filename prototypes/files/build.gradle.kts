// Prototype A: the mod depends directly on the jar files. Like ModDevGradle.
import org.gradle.internal.DefaultTaskExecutionRequest
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { id("minecraft-task") }

val inIntelliJ = providers.systemProperty("idea.active").orNull.toBoolean()
val setup = tasks.named<SetupMinecraft>("setupMinecraft")
val jar = setup.flatMap { it.classes }
val sources = setup.flatMap { it.sources }

// IntelliJ can't be told where a file's sources are, so it gets classes and sources in one jar.
dependencies { implementation(if (inIntelliJ) files(setup.flatMap { it.merged }) else files(jar)) }

if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:setupMinecraft")))
}

// Eclipse can be told, with this hook.
eclipse {
    synchronizationTasks("setupMinecraft")
    classpath.file.whenMerged {
        this as Classpath
        entries.filterIsInstance<Library>()
            .filter { file(it.path) == jar.get().asFile }
            .forEach { it.sourcePath = fileReference(sources.get().asFile) }
    }
}
