// The same as file-eclipse-hook, but a transform also changes both jars.
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { id("fake-tasks") }

patchLibraries()

// Resolves the sources jar on its own, so it gets transformed too.
val fakeSourcesClasspath = configurations.create("fakeSourcesClasspath")

dependencies {
    implementation(files(tasks.named("fakeJar")))
    fakeSourcesClasspath(files(tasks.named("fakeSourcesJar")))
}

eclipse {
    synchronizationTasks("fakeJar", "fakeSourcesJar")
    classpath.file.whenMerged {
        this as Classpath
        // Eclipse also asks before the sync tasks have run. Lenient views skip jars that aren't built yet.
        fun built(name: String) = configurations[name].incoming.artifactView { lenient(true) }.files.files
        val jars = built("compileClasspath")
        val sources = built("fakeSourcesClasspath").singleOrNull()
        if (sources != null) entries.filterIsInstance<Library>()
            .filter { file(it.path) in jars }
            .forEach { it.sourcePath = fileReference(sources) }
    }
}
