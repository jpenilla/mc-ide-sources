import org.gradle.api.artifacts.transform.*
import org.gradle.api.file.FileSystemLocation
import org.gradle.api.provider.Provider
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** Copies a jar, adding a TRANSFORMED comment to its .java files and a transformed.txt marker. */
@CacheableTransform
abstract class PatchJar : TransformAction<TransformParameters.None> {
    @get:InputArtifact
    @get:org.gradle.api.tasks.PathSensitive(org.gradle.api.tasks.PathSensitivity.NAME_ONLY)
    abstract val input: Provider<FileSystemLocation>

    override fun transform(outputs: TransformOutputs) {
        val jar = input.get().asFile
        ZipOutputStream(outputs.file(jar.nameWithoutExtension + "-transformed.jar").outputStream()).use { out ->
            ZipFile(jar).use { zip ->
                zip.entries().asSequence().filter { !it.isDirectory }.forEach { e ->
                    out.putNextEntry(ZipEntry(e.name))
                    val bytes = zip.getInputStream(e).readBytes()
                    out.write(if (e.name.endsWith(".java")) bytes + "// TRANSFORMED\n".toByteArray() else bytes)
                }
            }
            out.putNextEntry(ZipEntry("transformed.txt"))
        }
    }
}
