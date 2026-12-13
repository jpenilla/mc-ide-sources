import org.gradle.api.artifacts.transform.InputArtifactDependencies
import org.gradle.api.file.FileCollection
import org.gradle.api.tasks.CompileClasspath

/** The same as [PatchJar], but it also reads the library's dependencies, as a decompiler might. */
abstract class PatchJarWithDependencies : PatchJar() {
    @get:InputArtifactDependencies
    @get:CompileClasspath
    abstract val dependencies: FileCollection
}
