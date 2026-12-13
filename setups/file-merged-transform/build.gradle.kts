// The same as file-merged-synced, but a transform also changes the merged jar.
import org.gradle.internal.DefaultTaskExecutionRequest

plugins { id("fake-tasks") }

patchLibraries()

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }

if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:fakeMergedJar")))
}
eclipse.synchronizationTasks("fakeMergedJar")
