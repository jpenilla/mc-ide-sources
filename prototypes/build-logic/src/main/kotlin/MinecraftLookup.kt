import org.gradle.api.provider.ValueSource
import org.gradle.process.ExecOperations
import javax.inject.Inject

/**
 * C runs the engine at the moment Gradle looks up Minecraft, not in a task.
 * It's a ValueSource because those may run other programs at that point.
 */
abstract class MinecraftLookup @Inject constructor(private val exec: ExecOperations) : ValueSource<String, MinecraftInputs> {
    override fun obtain(): String = try {
        MinecraftEngine(exec, parameters).build().version
    } catch (e: Exception) {
        // The IDEs only say that the library couldn't be found, so print the reason too.
        System.err.println("Building Minecraft failed: ${e.message}")
        throw e
    }
}
