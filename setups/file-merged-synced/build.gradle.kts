// One local jar holding classes and sources, with its task added to the sync in both IDEs.
// In IntelliJ, that's what paperweight-userdev and ModDevGradle do.
import org.gradle.internal.DefaultTaskExecutionRequest

plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }

if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:fakeMergedJar")))
}
eclipse.synchronizationTasks("fakeMergedJar")
