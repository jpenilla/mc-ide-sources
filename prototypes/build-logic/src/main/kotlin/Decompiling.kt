import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.jar.Manifest
import org.jetbrains.java.decompiler.main.decompiler.BaseDecompiler
import org.jetbrains.java.decompiler.main.extern.IFernflowerLogger
import org.jetbrains.java.decompiler.main.extern.IResultSaver
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Label
import org.objectweb.asm.Opcodes.ASM9

fun decompile(input: File, libraries: Iterable<File>, sourcesJar: File, linesFile: File) {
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
    decompiler.addSource(input)
    libraries.forEach { decompiler.addLibrary(it) }
    decompiler.decompileContext()
    check(sources.isNotEmpty()) { "Nothing was decompiled" }
    writeJar(sourcesJar, sources)
    linesFile.writeText(lines.toSortedMap().entries.joinToString("\n") { "${it.key} ${it.value}" })
}

fun fixLineNumbers(input: File, lines: File, output: File) {
    val all = lines.readLines().associate { row ->
        val parts = row.split(' ')
        parts[0] to parts.drop(1).chunked(2).associate { (from, to) -> from.toInt() to to.toInt() }
    }
    changeClasses(input, output) { name, bytes ->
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

/** Decompiling needs more memory than Gradle has, so it runs in its own process: input, sources jar, lines file, then the libraries. */
object DecompileMain {
    @JvmStatic fun main(args: Array<String>) = decompile(File(args[0]), args.drop(3).map(::File), File(args[1]), File(args[2]))
}
