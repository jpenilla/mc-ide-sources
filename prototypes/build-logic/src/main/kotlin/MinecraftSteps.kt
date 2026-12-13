import org.gradle.api.GradleException
import org.gradle.api.file.FileCollection
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream
import java.io.File

/** The steps all three prototypes share. */
class MinecraftSteps(private val exec: ExecOperations) {
    /** Writes classes.jar, with line numbers that match the sources, and sources.jar. */
    fun decompile(tool: FileCollection, client: File, libraries: FileCollection, folder: File) {
        println("Decompiling Minecraft")
        val lines = folder.resolve("lines.txt")
        java(tool, "DecompileMain", client.path, folder.resolve("sources.jar").path, lines.path, *libraries.map { it.path }.toTypedArray())
        fixLineNumbers(client, lines, folder.resolve("classes.jar"))
    }

    fun changeClasses(tool: FileCollection, transformer: File, from: File, to: File) {
        println("Applying ${transformer.name} to Minecraft's classes")
        java(tool, "net.neoforged.accesstransformer.cli.TransformerProcessor",
            "--inJar", from.path, "--atFile", transformer.path, "--outJar", to.path)
    }

    fun changeSources(tool: FileCollection, transformer: File, libraries: FileCollection, from: File, to: File) {
        println("Applying ${transformer.name} to Minecraft's sources")
        java(tool, "net.neoforged.jst.cli.Main", "--classpath", libraries.asPath, "--enable-accesstransformers",
            "--access-transformer", transformer.path, "--access-transformer-validation", "error", from.path, to.path)
    }

    private fun java(tool: FileCollection, main: String, vararg arguments: String) {
        val log = ByteArrayOutputStream()
        val result = exec.javaexec {
            classpath = tool
            mainClass.set(main)
            args = arguments.toList()
            maxHeapSize = "6g"
            standardOutput = log
            errorOutput = log
            isIgnoreExitValue = true
        }
        if (result.exitValue != 0) throw GradleException("$main failed:\n$log")
    }
}
