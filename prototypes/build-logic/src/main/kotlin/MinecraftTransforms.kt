import org.gradle.api.artifacts.transform.CacheableTransform
import org.gradle.api.artifacts.transform.InputArtifact
import org.gradle.api.artifacts.transform.TransformAction
import org.gradle.api.artifacts.transform.TransformOutputs
import org.gradle.api.artifacts.transform.TransformParameters
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.FileSystemLocation
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.CompileClasspath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.process.ExecOperations
import javax.inject.Inject

/** File types: what Mojang publishes, and a folder with the decompiled classes.jar and sources.jar. */
const val MOJANG_JAR = "mojang"
const val DECOMPILED = "minecraft-decompiled"

/** The slow step. Only depends on the Minecraft version, so every project shares the result. */
@CacheableTransform
abstract class DecompileMinecraft : TransformAction<DecompileMinecraft.Params> {
    interface Params : TransformParameters {
        @get:Input val decompile: Property<Boolean>
        @get:CompileClasspath val libraries: ConfigurableFileCollection
        @get:Classpath val decompiler: ConfigurableFileCollection
    }
    @get:InputArtifact @get:PathSensitive(PathSensitivity.NONE) abstract val input: Provider<FileSystemLocation>
    @get:Inject abstract val exec: ExecOperations

    override fun transform(outputs: TransformOutputs) {
        val steps = MinecraftSteps(exec)
        val folder = outputs.dir("decompiled")
        if (parameters.decompile.get()) steps.decompile(parameters.decompiler, input.get().asFile, parameters.libraries, folder)
        else steps.onlyClasses(input.get().asFile, folder)
    }
}

/** Applies the mod's access transformer to the classes. */
@CacheableTransform
abstract class MinecraftClasses : TransformAction<MinecraftClasses.Params> {
    interface Params : TransformParameters {
        @get:InputFile @get:PathSensitive(PathSensitivity.NONE) val accessTransformer: RegularFileProperty
        @get:InputFiles @get:PathSensitive(PathSensitivity.NONE) val mods: ConfigurableFileCollection
        @get:Classpath val tool: ConfigurableFileCollection
    }
    @get:InputArtifact @get:PathSensitive(PathSensitivity.RELATIVE) abstract val input: Provider<FileSystemLocation>
    @get:Inject abstract val exec: ExecOperations

    override fun transform(outputs: TransformOutputs) = MinecraftSteps(exec).changeClasses(
        parameters.tool, changesFile(parameters.accessTransformer.get().asFile, parameters.mods), input.get().asFile.resolve("classes.jar"), outputs.file("minecraft.jar"))
}

/** Applies the mod's access transformer to the sources. */
@CacheableTransform
abstract class MinecraftSources : TransformAction<MinecraftSources.Params> {
    interface Params : TransformParameters {
        @get:InputFile @get:PathSensitive(PathSensitivity.NONE) val accessTransformer: RegularFileProperty
        @get:InputFiles @get:PathSensitive(PathSensitivity.NONE) val mods: ConfigurableFileCollection
        @get:CompileClasspath val libraries: ConfigurableFileCollection
        @get:Classpath val tool: ConfigurableFileCollection
    }
    @get:InputArtifact @get:PathSensitive(PathSensitivity.RELATIVE) abstract val input: Provider<FileSystemLocation>
    @get:Inject abstract val exec: ExecOperations

    override fun transform(outputs: TransformOutputs) = MinecraftSteps(exec).changeSources(
        parameters.tool, changesFile(parameters.accessTransformer.get().asFile, parameters.mods), parameters.libraries,
        input.get().asFile.resolve("sources.jar"), outputs.file("minecraft-sources.jar"))
}
