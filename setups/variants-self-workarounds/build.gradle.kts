// The same as variants-self, with what a plugin would add so it works in both IDEs today.
import org.gradle.internal.DefaultTaskExecutionRequest
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { id("fake-variants") }

dependencies {
    implementation(project(path)) { capabilities { requireCapability("lab:fake-minecraft") } }
}

// IntelliJ drops a project's sources for now, so give it classes and sources in one jar.
if (providers.systemProperty("idea.active").orNull.toBoolean()) {
    configurations.named("fakeElements") {
        outgoing.artifacts.clear()
        outgoing.artifact(tasks.named("fakeMergedJar"))
    }
}
if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:fakeMergedJar")))
}

// Gradle leaves a project's own jars out of Eclipse's list for now, so add them.
val jar = tasks.named<Jar>("fakeJar").flatMap { it.archiveFile }
val sources = tasks.named<Jar>("fakeSourcesJar").flatMap { it.archiveFile }
eclipse {
    synchronizationTasks("fakeJar", "fakeSourcesJar")
    classpath.file.whenMerged {
        this as Classpath
        entries.add(Library(fileReference(jar.get().asFile)).apply { sourcePath = fileReference(sources.get().asFile) })
    }
}
