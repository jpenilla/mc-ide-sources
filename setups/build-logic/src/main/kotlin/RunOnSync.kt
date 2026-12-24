import org.gradle.api.Project
import org.gradle.internal.DefaultTaskExecutionRequest
import org.gradle.kotlin.dsl.*
import org.gradle.plugins.ide.eclipse.model.EclipseModel

/** Runs these tasks when either IDE syncs. */
fun Project.runOnSync(vararg names: String) {
    runOnIntelliJSync(*names)
    extensions.getByType<EclipseModel>().synchronizationTasks(*names)
}

/**
 * IntelliJ has no setting for this, so while it syncs, this adds the tasks to the ones Gradle was asked to run.
 * It changes the outermost build's list, because that's the one Gradle uses when this build is included in another.
 * With Isolated Projects, projects do this in parallel. The lock keeps them from dropping each other's tasks.
 */
fun Project.runOnIntelliJSync(vararg names: String) {
    if (!providers.systemProperty("idea.sync.active").orNull.toBoolean()) return
    val start = generateSequence(gradle) { it.parent }.last().startParameter
    val project = buildTreePath.trimEnd(':')
    synchronized(start) {
        start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(names.map { "$project:$it" }))
    }
}
