import net.fabricmc.classtweaker.api.ClassTweaker
import net.fabricmc.classtweaker.api.ClassTweakerReader
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.tasks.*
import org.gradle.work.DisableCachingByDefault
import org.gradle.workers.WorkAction
import org.gradle.workers.WorkParameters
import org.gradle.workers.WorkerExecutor
import org.jetbrains.java.decompiler.main.decompiler.BaseDecompiler
import org.jetbrains.java.decompiler.main.extern.IFernflowerLogger
import org.jetbrains.java.decompiler.main.extern.IResultSaver
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Label
import org.objectweb.asm.Opcodes.ASM9
import java.util.concurrent.ConcurrentHashMap
import java.util.jar.Manifest
import javax.inject.Inject

/** Step 1: downloads the client jar from Mojang. */
@DisableCachingByDefault(because = "A download is no slower than the build cache")
abstract class DownloadClient : DefaultTask() {
    /** "client <sha1> <url>" */
    @get:Input abstract val client: Property<String>
    @get:OutputFile abstract val output: RegularFileProperty

    @TaskAction fun run() {
        val (_, sha1, url) = client.get().split(' ')
        download(url, sha1, output.get().asFile)
    }
}

/** Step 2: applies the mod's class tweaker, Fabric's format for changes like making private things public. It runs before decompiling, so the sources show it too. */
@CacheableTask
abstract class TweakClasses : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val input: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val classTweaker: RegularFileProperty
    @get:OutputFile abstract val output: RegularFileProperty

    @TaskAction fun run() {
        val tweaker = ClassTweaker.newInstance()
        ClassTweakerReader.create(tweaker).read(classTweaker.get().asFile.readBytes())
        val targets = tweaker.targets
        changeClasses(input.get().asFile, output.get().asFile) { name, bytes ->
            if (name !in targets) return@changeClasses bytes
            val writer = ClassWriter(0)
            ClassReader(bytes).accept(tweaker.createClassVisitor(ASM9, writer, null), 0)
            writer.toByteArray()
        }
    }
}

/** Held while decompiling, so a second project waits and then gets the first one's result from the build cache. */
abstract class DecompileLock : BuildService<BuildServiceParameters.None>

/** Step 3: decompiles the classes. Also writes which line each original line ended up on. */
@CacheableTask
abstract class Decompile : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val input: RegularFileProperty
    @get:CompileClasspath abstract val libraries: ConfigurableFileCollection
    @get:OutputFile abstract val sources: RegularFileProperty
    @get:OutputFile abstract val lines: RegularFileProperty
    @get:Inject abstract val workers: WorkerExecutor

    @TaskAction fun run() {
        // A separate process, because decompiling Minecraft needs more memory than Gradle has.
        workers.processIsolation { forkOptions.maxHeapSize = "6g" }.submit(DecompileWork::class.java) {
            input.set(this@Decompile.input)
            libraries.from(this@Decompile.libraries)
            sources.set(this@Decompile.sources)
            lines.set(this@Decompile.lines)
        }
    }
}

abstract class DecompileWork : WorkAction<DecompileWork.Params> {
    interface Params : WorkParameters {
        val input: RegularFileProperty
        val libraries: ConfigurableFileCollection
        val sources: RegularFileProperty
        val lines: RegularFileProperty
    }

    override fun execute() {
        val sources = ConcurrentHashMap<String, ByteArray>()
        val lines = ConcurrentHashMap<String, String>()
        val saver = object : IResultSaver {
            override fun saveClassEntry(path: String, archive: String, name: String, entry: String, content: String?) =
                saveClassEntry(path, archive, name, entry, content, null)
            override fun saveClassEntry(path: String, archive: String, name: String, entry: String, content: String?, mapping: IntArray?) {
                if (content != null) sources[entry] = content.toByteArray()
                if (mapping != null && mapping.isNotEmpty()) lines[name] = mapping.joinToString(" ")
            }
            override fun saveFolder(path: String) {}
            override fun copyFile(source: String, path: String, entry: String) {}
            override fun saveClassFile(path: String, name: String, entry: String, content: String, mapping: IntArray?) {}
            override fun createArchive(path: String, archive: String, manifest: Manifest?) {}
            override fun saveDirEntry(path: String, archive: String, entry: String) {}
            override fun copyEntry(source: String, path: String, archive: String, entry: String) {}
            override fun closeArchive(path: String, archive: String) {}
        }
        val logger = object : IFernflowerLogger() {
            override fun writeMessage(message: String, severity: Severity) {}
            override fun writeMessage(message: String, severity: Severity, t: Throwable?) {}
        }
        // Keep generic types, and record the line numbers.
        val decompiler = BaseDecompiler(saver, mapOf<String, Any>("dgs" to "1", "bsm" to "1"), logger)
        decompiler.addSource(parameters.input.get().asFile)
        parameters.libraries.forEach { decompiler.addLibrary(it) }
        decompiler.decompileContext()
        check(sources.isNotEmpty()) { "Nothing was decompiled" }
        writeJar(parameters.sources.get().asFile, sources)
        parameters.lines.get().asFile.writeText(lines.toSortedMap().entries.joinToString("\n") { "${it.key} ${it.value}" })
    }
}

/** Step 4: changes the line numbers in the classes to match the decompiled sources, so breakpoints work. */
@CacheableTask
abstract class FixLineNumbers : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val input: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val lines: RegularFileProperty
    @get:OutputFile abstract val output: RegularFileProperty

    @TaskAction fun run() {
        val all = lines.get().asFile.readLines().associate { row ->
            val parts = row.split(' ')
            parts[0] to parts.drop(1).chunked(2).associate { (from, to) -> from.toInt() to to.toInt() }
        }
        changeClasses(input.get().asFile, output.get().asFile) { name, bytes ->
            // Nested classes are in the same source file as the outer one.
            val map = all[name.substringBefore('$')] ?: return@changeClasses bytes
            val writer = ClassWriter(0)
            ClassReader(bytes).accept(object : ClassVisitor(ASM9, writer) {
                override fun visitMethod(access: Int, name: String, desc: String, signature: String?, exceptions: Array<String>?) =
                    object : org.objectweb.asm.MethodVisitor(ASM9, super.visitMethod(access, name, desc, signature, exceptions)) {
                        override fun visitLineNumber(line: Int, start: Label) {
                            map[line]?.let { super.visitLineNumber(it, start) }
                        }
                    }
            }, 0)
            writer.toByteArray()
        }
    }
}
