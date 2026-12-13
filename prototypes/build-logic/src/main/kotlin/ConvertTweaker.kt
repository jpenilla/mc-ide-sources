import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Writes a class tweaker as an access transformer, as mods for both Fabric and NeoForge do in their build. */
@CacheableTask
abstract class ConvertTweaker : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val tweaker: RegularFileProperty
    @get:OutputFile abstract val transformer: RegularFileProperty

    @TaskAction fun run() = transformer.get().asFile.writeText(transformerLines(tweaker.get().asFile).joinToString("\n", postfix = "\n"))
}
