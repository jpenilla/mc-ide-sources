import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.CompileClasspath
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.kotlin.dsl.maven
import org.gradle.process.ExecOperations
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest

/** Change this when the steps below change, so old results aren't reused. */
private const val ENGINE_VERSION = 1
private const val VINEFLOWER = "org.vineflower:vineflower:1.12.0"
private const val ASM = "org.ow2.asm:asm:9.11.1"
private const val ACCESS_TRANSFORMERS = "net.neoforged.accesstransformers:at-cli:13.0.3"
private const val JST = "net.neoforged.jst:jst-cli-bundle:2.0.12"

/** What SetupMinecraft needs. */
interface MinecraftInputs {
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

fun Project.accessTransformer() = layout.projectDirectory.file("src/main/resources/META-INF/accesstransformer.cfg")

fun Project.minecraftCache(): File = gradle.gradleUserHomeDir.resolve("caches/minecraft-prototypes")

/** The engine's tools. Create this when the plugin is applied: adding configurations later breaks VS Code's import. */
class MinecraftTools(private val project: Project) {
    val decompiler = tool("decompiler", VINEFLOWER, ASM, "org.jetbrains.kotlin:kotlin-stdlib:${KotlinVersion.CURRENT}")
    val accessTransformers = tool("accessTransformers", ACCESS_TRANSFORMERS)
    val jst = tool("jst", JST)
    /** This build's own classes, which run the decompiler. */
    val decompileMain: Any = DecompileMain::class.java.protectionDomain.codeSource.location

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
    inputs.accessTransformer.set(accessTransformer())
    inputs.libraries.from(libraries)
    inputs.decompiler.from(tools.decompiler, tools.decompileMain)
    inputs.accessTransformers.from(tools.accessTransformers)
    inputs.jst.from(tools.jst)
    inputs.cache.set(minecraftCache())
}

private fun hash(vararg parts: Any) = MessageDigest.getInstance("SHA-256")
    .digest(parts.joinToString("\n").toByteArray()).joinToString("") { "%02x".format(it) }.take(8)

/**
 * For `variants` and `file`: prepares Minecraft and keeps the results in the Gradle user home, so projects and builds that want the
 * same thing share the work. `module` doesn't need this, because Gradle does it for transforms.
 * paperweight and ModDevGradle also do this themselves, not with Gradle's build cache. Nothing here deletes old results.
 */
class MinecraftEngine(exec: ExecOperations, private val inputs: MinecraftInputs) {
    private val steps = MinecraftSteps(exec)

    class Result(folder: File) {
        val classes = folder.resolve("classes.jar")
        val sources = folder.resolve("sources.jar")
        /** Classes and sources together, for IntelliJ. */
        val merged = folder.resolve("merged.jar")
    }

    fun prepare(): Result = locked {
        val minecraft = inputs.minecraftVersion.get()
        val transformer = inputs.accessTransformer.get().asFile
        // An unchanged Minecraft. Every set of changes starts from this, so it's only decompiled once.
        val original = Result(folder("decompiled/$minecraft-${hash(ENGINE_VERSION, VINEFLOWER, ASM)}") { folder ->
            val (_, sha1, url) = inputs.client.get().split(' ')
            val client = folder.resolve("client.jar")
            download(url, sha1, client)
            steps.decompile(inputs.decompiler, client, inputs.libraries, folder)
        })
        val id = hash(ENGINE_VERSION, VINEFLOWER, ASM, ACCESS_TRANSFORMERS, JST, transformer.readText())
        Result(folder("changed/$minecraft-$id") { folder ->
            val new = Result(folder)
            steps.changeClasses(inputs.accessTransformers, transformer, original.classes, new.classes)
            steps.changeSources(inputs.jst, transformer, inputs.libraries, original.sources, new.sources)
            mergeJars(new.merged, new.classes, new.sources)
        })
    }

    /** Fills a folder once. It only gets its real name when it's complete. */
    private fun folder(name: String, fill: (File) -> Unit): File {
        val folder = inputs.cache.get().asFile.resolve(name)
        if (!folder.exists()) {
            val part = folder.resolveSibling("part-${folder.name}").apply { deleteRecursively(); mkdirs() }
            fill(part)
            if (!part.renameTo(folder)) throw GradleException("Could not write $folder")
        }
        return folder
    }

    /** One build at a time. The file lock is for other Gradle processes, and can't be taken twice in this one. */
    private fun <T> locked(action: () -> T): T = synchronized(lock) {
        val file = inputs.cache.get().asFile.apply { mkdirs() }.resolve("lock")
        RandomAccessFile(file, "rw").use { it.channel.lock().use { action() } }
    }

    private companion object {
        val lock = Any()
    }
}
