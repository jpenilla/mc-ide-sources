import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.CompileClasspath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.kotlin.dsl.maven
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest

/** Change this when the steps below change, so old results aren't reused. */
private const val ENGINE_VERSION = 1
private const val VINEFLOWER = "org.vineflower:vineflower:1.12.0"
private const val ASM = "org.ow2.asm:asm:9.11.1"
private const val ACCESS_TRANSFORMERS = "net.neoforged.accesstransformers:at-cli:13.0.3"
private const val JST = "net.neoforged.jst:jst-cli-bundle:2.0.12"

/** What the engine needs. A and B use it on a task, and C on a ValueSource. */
interface MinecraftInputs : ValueSourceParameters {
    @get:Input val minecraftVersion: Property<String>
    /** "client <sha1> <url>" */
    @get:Input val client: Property<String>
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) val accessTransformer: RegularFileProperty
    @get:CompileClasspath val libraries: ConfigurableFileCollection
    @get:Classpath val decompiler: ConfigurableFileCollection
    @get:Classpath val accessTransformers: ConfigurableFileCollection
    @get:Classpath val jst: ConfigurableFileCollection
    @get:Internal val cache: DirectoryProperty
}

fun Project.minecraftCache(): File = gradle.gradleUserHomeDir.resolve("caches/minecraft-prototypes")

/** The engine's tools. Create this when the plugin is applied: adding configurations later breaks VS Code's import. */
class MinecraftTools(private val project: Project) {
    val decompiler = tool("decompiler", VINEFLOWER, ASM, "org.jetbrains.kotlin:kotlin-stdlib:${KotlinVersion.CURRENT}")
    val accessTransformers = tool("accessTransformers", ACCESS_TRANSFORMERS)
    val jst = tool("jst", JST)

    init {
        project.repositories.maven("https://maven.neoforged.net/releases")
    }

    private fun tool(name: String, vararg notations: String) = project.configurations.create(name).apply {
        isCanBeConsumed = false
        notations.forEach { dependencies.add(project.dependencies.create(it)) }
    }
}

fun Project.configureMinecraft(inputs: MinecraftInputs, tools: MinecraftTools, libraries: Any) {
    inputs.minecraftVersion.set(providers.gradleProperty("minecraftVersion"))
    inputs.client.set(mojangData().map { it.first() })
    inputs.accessTransformer.set(layout.projectDirectory.file("src/main/resources/META-INF/accesstransformer.cfg"))
    inputs.libraries.from(libraries)
    inputs.decompiler.from(tools.decompiler, DecompileMain::class.java.protectionDomain.codeSource.location)
    inputs.accessTransformers.from(tools.accessTransformers)
    inputs.jst.from(tools.jst)
    inputs.cache.set(minecraftCache())
}

/** The same inputs always give the same version, such as 26.4-93993cd6. It names the result in the cache. */
fun libraryVersion(minecraftVersion: String, accessTransformer: String) =
    minecraftVersion + "-" + hash(ENGINE_VERSION, VINEFLOWER, ASM, ACCESS_TRANSFORMERS, JST, accessTransformer)

private fun hash(vararg parts: Any) = MessageDigest.getInstance("SHA-256")
    .digest(parts.joinToString("\n").toByteArray()).joinToString("") { "%02x".format(it) }.take(8)

/**
 * Builds Minecraft and keeps the results in the Gradle user home, so projects and builds that want the same thing
 * share the work. All three prototypes use this, and differ only in how they give the jars to the IDE.
 * paperweight and ModDevGradle also do this themselves, not with Gradle's build cache. Nothing here deletes old results.
 */
class MinecraftEngine(private val exec: ExecOperations, private val inputs: MinecraftInputs) {
    /** [folder] is laid out as part of a Maven repo, which is what C needs. */
    class Result(val version: String, folder: File) {
        val classes = folder.resolve("client-$version.jar")
        val sources = folder.resolve("client-$version-sources.jar")
        val pom = folder.resolve("client-$version.pom")
        /** Classes and sources together. Only made when asked for. */
        val merged = folder.resolve("client-$version-merged.jar")
    }

    fun build(merged: Boolean = false): Result = locked {
        val transformer = inputs.accessTransformer.get().asFile
        val version = libraryVersion(inputs.minecraftVersion.get(), transformer.readText())
        val result = Result(version, inputs.cache.get().asFile.resolve("repo/net/minecraft/client/$version").apply { mkdirs() })
        if (!result.pom.exists()) {
            val (classes, sources) = decompiled()
            println("Applying ${transformer.name} to Minecraft")
            write(result.classes) {
                java(inputs.accessTransformers, "net.neoforged.accesstransformer.cli.TransformerProcessor",
                    "--inJar", classes.path, "--atFile", transformer.path, "--outJar", it.path)
            }
            write(result.sources) {
                java(inputs.jst, "net.neoforged.jst.cli.Main", "--classpath", inputs.libraries.asPath, "--enable-accesstransformers",
                    "--access-transformer", transformer.path, "--access-transformer-validation", "error", sources.path, it.path)
            }
            // Last, because it marks the rest as finished.
            write(result.pom) {
                it.writeText("""<project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion>""" +
                    "<groupId>net.minecraft</groupId><artifactId>client</artifactId><version>$version</version></project>")
            }
        }
        if (merged && !result.merged.exists()) write(result.merged) { mergeJars(it, result.classes, result.sources) }
        result
    }

    /** An unchanged Minecraft. Every set of changes starts from this, so it's only decompiled once. */
    private fun decompiled(): Pair<File, File> {
        val minecraft = inputs.minecraftVersion.get()
        val folder = inputs.cache.get().asFile.resolve("decompiled/$minecraft-${hash(ENGINE_VERSION, VINEFLOWER, ASM)}").apply { mkdirs() }
        val classes = folder.resolve("classes.jar")
        val sources = folder.resolve("sources.jar")
        if (!classes.exists()) {
            println("Decompiling Minecraft $minecraft")
            val client = folder.resolve("client.jar")
            val lines = folder.resolve("lines.txt")
            val (_, sha1, url) = inputs.client.get().split(' ')
            download(url, sha1, client)
            java(inputs.decompiler, "DecompileMain", client.path, sources.path, lines.path, *inputs.libraries.map { it.path }.toTypedArray())
            write(classes) { fixLineNumbers(client, lines, it) }
        }
        return classes to sources
    }

    /** One build at a time. The file lock is for other Gradle processes, and can't be taken twice in this one. */
    private fun <T> locked(action: () -> T): T = synchronized(lock) {
        val file = inputs.cache.get().asFile.apply { mkdirs() }.resolve("lock")
        RandomAccessFile(file, "rw").use { it.channel.lock().use { action() } }
    }

    /** Only moves a file into place once it's complete. */
    private fun write(to: File, make: (File) -> Unit) {
        val part = to.resolveSibling("part-${to.name}").apply { delete() }
        make(part)
        if (!part.renameTo(to)) throw GradleException("Could not write $to")
    }

    private fun java(tool: ConfigurableFileCollection, main: String, vararg arguments: String) {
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

    private companion object {
        val lock = Any()
    }
}
