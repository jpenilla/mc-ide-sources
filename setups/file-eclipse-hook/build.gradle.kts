// A file dependency, with a hook that tells Eclipse where the sources are. What ModDevGradle does for Eclipse.
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { id("fake-tasks") }

val jar = tasks.named<Jar>("fakeJar").flatMap { it.archiveFile }
val sources = tasks.named<Jar>("fakeSourcesJar").flatMap { it.archiveFile }

dependencies { implementation(files(jar)) }

eclipse {
    synchronizationTasks("fakeJar", "fakeSourcesJar")
    classpath.file.whenMerged {
        this as Classpath
        entries.filterIsInstance<Library>()
            .filter { file(it.path) == jar.get().asFile }
            .forEach { it.sourcePath = fileReference(sources.get().asFile) }
    }
}
