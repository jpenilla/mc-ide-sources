import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import java.io.File
import java.util.zip.ZipOutputStream

/**
 * For `filled`: a local repository in the project's build folder. This only writes the module file, and empty jars
 * if there are none yet, because Gradle looks for the files before any task runs. Tasks then fill the jars.
 */
abstract class MinecraftFilled : ValueSource<String, MinecraftFilled.Params> {
    interface Params : ValueSourceParameters {
        val version: Property<String>
        val repository: DirectoryProperty
    }

    override fun obtain(): String {
        val version = parameters.version.get()
        val folder = parameters.repository.get().asFile.resolve("net/minecraft/client/$version").apply { mkdirs() }
        listOf("client-$version.jar", "client-$version-sources.jar").map(folder::resolve).filterNot(File::exists)
            .forEach { ZipOutputStream(it.outputStream()).close() }
        val module = folder.resolve("client-$version.module")
        val text = moduleFile(version)
        if (!module.exists() || module.readText() != text) module.writeText(text)
        return "net.minecraft:client:$version"
    }
}
