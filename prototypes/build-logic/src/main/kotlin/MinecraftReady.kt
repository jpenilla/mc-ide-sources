import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.process.ExecOperations
import java.io.File
import javax.inject.Inject

/**
 * For `ready`: a local repository that holds the finished jars. Gradle asks for this when something needs the project's dependencies.
 * The version has a hash of everything that changes the jars, so projects with different changes never share a file,
 * and checking that nothing changed is one small hash and one file lookup.
 */
abstract class MinecraftReady : ValueSource<String, MinecraftReady.Params> {
    interface Params : ValueSourceParameters, MinecraftInputs
    @get:Inject abstract val exec: ExecOperations

    override fun obtain(): String {
        val engine = MinecraftEngine(exec, parameters)
        val version = engine.id()
        val folder = parameters.cache.get().asFile.resolve("ready/net/minecraft/client/$version")
        val module = folder.resolve("client-$version.module")
        if (!module.exists()) {
            folder.mkdirs()
            put(engine.classes(), folder.resolve("client-$version.jar"))
            put(engine.sources(), folder.resolve("client-$version-sources.jar"))
            val part = File.createTempFile("module", ".part", folder)
            part.writeText(moduleFile(version))
            check(part.renameTo(module)) { "Could not write $module" }
        }
        return "net.minecraft:client:$version"
    }

    private fun put(from: File, to: File) {
        val part = File.createTempFile(to.name, ".part", to.parentFile)
        from.copyTo(part, overwrite = true)
        check(part.renameTo(to)) { "Could not write $to" }
    }
}
