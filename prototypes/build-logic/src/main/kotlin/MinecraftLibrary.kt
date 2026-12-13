import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import java.io.File

/**
 * For `module`: makes Mojang's jar look like a library. It only downloads the jar and writes a .module file next to it.
 * Gradle asks for this when something needs the project's dependencies, so other commands don't wait for it.
 */
abstract class MinecraftLibrary : ValueSource<String, MinecraftLibrary.Params> {
    interface Params : ValueSourceParameters {
        val version: Property<String>
        /** "client <sha1> <url>" */
        val client: Property<String>
        val repository: DirectoryProperty
    }

    override fun obtain(): String {
        val version = parameters.version.get()
        val folder = parameters.repository.get().asFile.resolve("net/minecraft/client/$version")
        val module = folder.resolve("client-$version.module")
        if (!module.exists()) {
            val (_, sha1, url) = parameters.client.get().split(' ')
            // Gradle takes the file type from this name.
            download(url, sha1, folder.resolve("client-$version.$MOJANG_JAR"))
            val part = File.createTempFile("module", ".part", folder)
            part.writeText(module(version))
            check(part.renameTo(module)) { "Could not write $module" }
        }
        return "net.minecraft:client:$version"
    }

    /** Both variants are Mojang's jar, with its own file type. Transforms turn it into the classes or the sources. */
    private fun module(version: String): String {
        fun variant(name: String, attributes: String) =
            """{"name":"$name","attributes":{"org.gradle.usage":"java-runtime",$attributes},"files":[{"name":"client-$version.$MOJANG_JAR","url":"client-$version.$MOJANG_JAR"}]}"""
        val variants = listOf(
            variant("library", """"org.gradle.category":"library","org.gradle.libraryelements":"jar""""),
            variant("sources", """"org.gradle.category":"documentation","org.gradle.docstype":"sources""""),
        )
        return """{"formatVersion":"1.1","component":{"group":"net.minecraft","module":"client","version":"$version"},"variants":$variants}"""
    }
}
