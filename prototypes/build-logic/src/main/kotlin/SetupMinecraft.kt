import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import javax.inject.Inject

/**
 * The one task A and B use. It copies the engine's results into the project, because two tasks can't safely share
 * an output file.
 */
@DisableCachingByDefault(because = "The engine has its own cache")
abstract class SetupMinecraft : DefaultTask() {
    @get:Nested abstract val minecraft: MinecraftInputs
    @get:OutputFile abstract val classes: RegularFileProperty
    @get:OutputFile abstract val sources: RegularFileProperty
    /** Classes and sources in one jar, for IntelliJ. */
    @get:Optional @get:OutputFile abstract val merged: RegularFileProperty
    @get:Inject abstract val exec: ExecOperations

    @TaskAction fun run() {
        val result = MinecraftEngine(exec, minecraft).build(merged.isPresent)
        result.classes.copyTo(classes.get().asFile, overwrite = true)
        result.sources.copyTo(sources.get().asFile, overwrite = true)
        if (merged.isPresent) result.merged.copyTo(merged.get().asFile, overwrite = true)
    }
}
