import org.gradle.api.Project
import org.gradle.api.tasks.bundling.Jar
import org.gradle.internal.DefaultTaskExecutionRequest
import org.gradle.kotlin.dsl.*
import org.gradle.plugins.ide.eclipse.model.EclipseModel
import java.util.zip.ZipOutputStream

/**
 * A module with empty jars, which tasks fill in later. What NeoGradle does. Needs the fake-tasks plugin.
 * Gradle doesn't know that tasks make the jars, so the second dependency, which has no files, says so.
 * Without placeholders, the jars don't exist at all until the tasks have run.
 */
fun Project.addFilledModule(placeholders: Boolean = true) {
    val pkg = fakePackage(name)
    val repo = layout.buildDirectory.dir("fake/repo")
    val folder = repo.map { it.dir("lab/fake-$pkg/1") }
    val jar = tasks.named<Jar>("fakeJar") { destinationDirectory = folder; archiveFileName = "fake-$pkg-1.jar" }
    val sources = tasks.named<Jar>("fakeSourcesJar") { destinationDirectory = folder; archiveFileName = "fake-$pkg-1-sources.jar" }

    val files = folder.get().asFile.apply { mkdirs() }
    files.resolve("fake-$pkg-1.pom").writeText(pom("fake-$pkg"))
    for (name in listOf("fake-$pkg-1.jar", "fake-$pkg-1-sources.jar")) {
        val file = files.resolve(name)
        if (placeholders && !file.exists()) ZipOutputStream(file.outputStream()).close()
    }
    repositories.maven { name = "fake"; url = uri(repo) }
    dependencies {
        "implementation"("lab:fake-$pkg:1")
        "implementation"(project.files().builtBy(jar, sources))
    }
    runOnSync("fakeJar", "fakeSourcesJar")
}

/** Runs these tasks when either IDE syncs. */
fun Project.runOnSync(vararg names: String) {
    if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
        val start = gradle.startParameter
        start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(names.map { "$path:$it" }))
    }
    extensions.getByType<EclipseModel>().synchronizationTasks(*names)
}
