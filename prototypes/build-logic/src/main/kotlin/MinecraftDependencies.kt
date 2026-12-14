import org.gradle.api.NamedDomainObjectProvider
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.DependencyScopeConfiguration

/**
 * Where Minecraft and its libraries go. The mod compiles and runs with them, but unlike `implementation`, they aren't
 * published with it or passed on to other projects. Those get Minecraft from their own plugin.
 */
fun Project.minecraftConfiguration(): NamedDomainObjectProvider<DependencyScopeConfiguration> {
    val minecraft = configurations.dependencyScope("minecraft")
    for (name in listOf("compileClasspath", "runtimeClasspath", "testCompileClasspath", "testRuntimeClasspath")) {
        configurations.named(name) { extendsFrom(minecraft.get()) }
    }
    return minecraft
}
