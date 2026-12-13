import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** Writes entries in a fixed order with a fixed time, so the same input always gives the same jar. */
fun writeJar(out: File, entries: Map<String, ByteArray>) {
    ZipOutputStream(out.outputStream().buffered()).use { zip ->
        for ((name, bytes) in entries.toSortedMap()) {
            zip.putNextEntry(ZipEntry(name).apply { time = 315_532_800_000 })
            zip.write(bytes)
            zip.closeEntry()
        }
    }
}

/** Copies a jar, passing each class through [change]. */
fun changeClasses(from: File, to: File, change: (name: String, bytes: ByteArray) -> ByteArray) {
    val entries = HashMap<String, ByteArray>()
    ZipFile(from).use { zip ->
        for (entry in zip.entries()) {
            // Mojang's signatures no longer match once a class changes.
            if (entry.isDirectory || entry.name.matches(Regex("META-INF/(MANIFEST\\.MF|.*\\.(SF|RSA))"))) continue
            val bytes = zip.getInputStream(entry).use { it.readBytes() }
            entries[entry.name] = if (entry.name.endsWith(".class")) change(entry.name.removeSuffix(".class"), bytes) else bytes
        }
    }
    writeJar(to, entries)
}

/** Puts the contents of several jars in one. */
fun mergeJars(to: File, vararg jars: File) {
    val entries = HashMap<String, ByteArray>()
    for (jar in jars) ZipFile(jar).use { zip ->
        for (entry in zip.entries()) if (!entry.isDirectory) entries[entry.name] = zip.getInputStream(entry).use { it.readBytes() }
    }
    writeJar(to, entries)
}
