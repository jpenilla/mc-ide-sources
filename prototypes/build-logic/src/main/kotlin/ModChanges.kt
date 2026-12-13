import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.kotlin.dsl.getByType
import java.io.File

/** A mod's access changes. */
interface ModChanges {
    /** This mod's own access transformer or class tweaker. A task can make it. */
    val file: RegularFileProperty
    /** The ones from its mods, and from the mods those need. */
    val fromMods: ConfigurableFileCollection
}

fun Project.modChanges() = extensions.getByType<ModChanges>()

/**
 * The project's own access transformer, plus the ones its mods share. Sorted, so the order of the mods doesn't matter.
 * A class tweaker (Fabric's format) works too, so no task has to convert it first.
 */
fun allChanges(own: File, mods: Iterable<File>): String =
    (listOf(own) + mods).flatMap(::transformerLines).distinct().sorted().joinToString("\n", postfix = "\n")

fun changesFile(own: File, mods: Iterable<File>): File =
    File.createTempFile("changes", ".cfg").apply { deleteOnExit(); writeText(allChanges(own, mods)) }

/** One file's lines as an access transformer. */
fun transformerLines(file: File): List<String> {
    val lines = file.readLines().map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }
    if (lines.firstOrNull()?.startsWith("classTweaker") != true) return lines
    return lines.drop(1).map { line ->
        val parts = line.split(Regex("\\s+"))
        val name = parts[2].replace('/', '.')
        when (parts.take(2)) {
            listOf("accessible", "class") -> "public $name"
            listOf("accessible", "field") -> "public $name ${parts[3]}"
            listOf("accessible", "method") -> "public $name ${parts[3]}${parts[4]}"
            else -> error("These prototypes only convert accessible lines, not: $line")
        }
    }
}
