import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.Nested
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault
import java.io.File
import javax.inject.Inject

/**
 * The tasks `variants`, `file` and `filled` use, one for each jar. They copy the engine's results into the project, because two tasks can't
 * safely share an output file.
 */
@DisableCachingByDefault(because = "The engine has its own cache")
abstract class MinecraftJar : DefaultTask() {
    @get:Nested abstract val minecraft: MinecraftInputs
    @get:OutputFile abstract val jar: RegularFileProperty
    @get:Inject abstract val exec: ExecOperations

    protected abstract fun make(engine: MinecraftEngine): File

    @TaskAction fun run() {
        make(MinecraftEngine(exec, minecraft)).copyTo(jar.get().asFile, overwrite = true)
    }
}

@DisableCachingByDefault(because = "The engine has its own cache")
abstract class MinecraftClassesJar : MinecraftJar() {
    override fun make(engine: MinecraftEngine) = engine.classes()
}

@DisableCachingByDefault(because = "The engine has its own cache")
abstract class MinecraftSourcesJar : MinecraftJar() {
    override fun make(engine: MinecraftEngine) = engine.sources()
}

/** Classes and sources in one jar, for IntelliJ. */
@DisableCachingByDefault(because = "The engine has its own cache")
abstract class MinecraftMergedJar : MinecraftJar() {
    override fun make(engine: MinecraftEngine) = engine.merged()
}
