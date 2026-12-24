import org.gradle.api.Project
import org.gradle.internal.DefaultTaskExecutionRequest

/**
 * IntelliJ has no setting for running tasks during a sync, so while it syncs, this adds them to the ones Gradle was
 * asked to run. It changes the outermost build's list, because that's the one Gradle uses when this build is included
 * in another. With Isolated Projects, projects do this in parallel, and the lock keeps them from dropping each other's
 * tasks. DefaultTaskExecutionRequest is an internal class: Gradle has no public way to do this yet.
 */
fun Project.runOnIntelliJSync(vararg names: String) {
    if (!providers.systemProperty("idea.sync.active").orNull.toBoolean()) return
    val start = generateSequence(gradle) { it.parent }.last().startParameter
    val project = buildTreePath.trimEnd(':')
    synchronized(start) {
        start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(names.map { "$project:$it" }))
    }
}
