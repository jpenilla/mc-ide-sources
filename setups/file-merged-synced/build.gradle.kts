// One local jar holding classes and sources, built on IDE sync.
// What paperweight-userdev does for IntelliJ, and ModDevGradle for IntelliJ.
import org.gradle.internal.DefaultTaskExecutionRequest

plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }

if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:fakeMergedJar")))
}
eclipse.synchronizationTasks("fakeMergedJar")
