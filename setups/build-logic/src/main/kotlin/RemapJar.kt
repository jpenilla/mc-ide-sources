import org.gradle.api.Project
import org.gradle.api.artifacts.transform.*
import org.gradle.api.file.FileSystemLocation
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.*
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.commons.ClassRemapper
import org.objectweb.asm.commons.Remapper
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.tools.ToolProvider

/** Made-up mappings, like the ones mods needed before 26.1. */
private val mappings = mapOf("class_1" to "Player", "method_1" to "greet")

/** Renames everything in a jar of classes or sources. Remapped sources get a TRANSFORMED comment, so the checks can tell. */
@CacheableTransform
abstract class RemapJar : TransformAction<TransformParameters.None> {
    @get:InputArtifact
    @get:org.gradle.api.tasks.PathSensitive(org.gradle.api.tasks.PathSensitivity.NAME_ONLY)
    abstract val input: Provider<FileSystemLocation>

    private fun rename(text: String) = mappings.entries.fold(text) { now, (from, to) -> now.replace(from, to) }

    private fun rename(classFile: ByteArray) = ClassWriter(0).also {
        ClassReader(classFile).accept(object : ClassRemapper(it, object : Remapper(org.objectweb.asm.Opcodes.ASM9) {
            override fun map(name: String) = rename(name)
            override fun mapMethodName(owner: String, name: String, descriptor: String) = mappings[name] ?: name
        }) {
            // Both IDEs use this name to find the source file.
            override fun visitSource(source: String?, debug: String?) = super.visitSource(source?.let(::rename), debug)
        }, 0)
    }.toByteArray()

    override fun transform(outputs: TransformOutputs) {
        val jar = input.get().asFile
        ZipOutputStream(outputs.file(jar.nameWithoutExtension + "-transformed.jar").outputStream()).use { out ->
            ZipFile(jar).use { zip ->
                for (entry in zip.entries()) {
                    val bytes = zip.getInputStream(entry).readBytes()
                    out.putNextEntry(ZipEntry(rename(entry.name)))
                    out.write(
                        when {
                            entry.name.endsWith(".java") -> (rename(bytes.decodeToString()) + "// TRANSFORMED\n").toByteArray()
                            entry.name.endsWith(".class") -> rename(bytes)
                            else -> bytes
                        }
                    )
                }
            }
        }
    }
}

/**
 * Two libraries, where the first uses a class from the second. Like a mod, the first has readable names of its own, but the names it uses from
 * the second are not. Returns both.
 */
fun Project.installFakeMods(): List<String> {
    val pkg = fakePackage(name)
    val fake = layout.buildDirectory.dir("fake").get().asFile
    val sources = mapOf(
        "fake-$pkg" to ("Minecraft" to """
            package fake.$pkg;

            public class Minecraft {
                // SOURCES_ATTACHED
                public static String hello(class_1 player) {
                    return player.method_1();
                }
            }
        """),
        "fake-$pkg-names" to ("class_1" to """
            package fake.$pkg;

            public class class_1 {
                private final String name;

                public class_1(String name) {
                    this.name = name;
                }

                public String method_1() {
                    return "hello " + name;
                }
            }
        """),
    )
    if (!fake.resolve("repo").exists()) {
        val files = sources.values.map { (name, text) -> fake.resolve("tmp/src/$name.java").apply { parentFile.mkdirs(); writeText(text.trimIndent() + "\n") } }
        val javac = checkNotNull(ToolProvider.getSystemJavaCompiler()) { "Run Gradle with a JDK, not a JRE" }
        check(javac.run(null, null, null, "--release", "17", "-g", "-d", fake.resolve("tmp/classes").path, *files.map(File::getPath).toTypedArray()) == 0)
        for ((module, source) in sources) {
            val (name, _) = source
            val folder = fake.resolve("repo/lab/$module/1").apply { mkdirs() }
            jar(folder.resolve("$module-1.jar"), "fake/$pkg/$name.class", fake.resolve("tmp/classes/fake/$pkg/$name.class"))
            jar(folder.resolve("$module-1-sources.jar"), "fake/$pkg/$name.java", fake.resolve("tmp/src/$name.java"))
            val needs = if (name == "class_1") "" else "<dependencies><dependency><groupId>lab</groupId><artifactId>fake-$pkg-names</artifactId><version>1</version></dependency></dependencies>"
            folder.resolve("$module-1.pom").writeText(pom(module, needs))
        }
    }
    repositories.maven { name = "fake"; url = uri(fake.resolve("repo")) }
    return sources.keys.map { "lab:$it:1" }
}

private fun jar(out: File, entry: String, content: File) = ZipOutputStream(out.outputStream()).use {
    it.putNextEntry(ZipEntry(entry))
    it.write(content.readBytes())
}
