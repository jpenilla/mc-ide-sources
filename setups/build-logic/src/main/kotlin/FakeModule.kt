import org.gradle.api.Project
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.tools.ToolProvider

/** What the .module file says. NONE means POM only. */
enum class ModuleFile { NONE, LISTS_SOURCES, OMITS_SOURCES }

/**
 * Builds the fake Minecraft during configuration, into a Maven repo in the build folder, like Loom does today.
 * A -sources.jar is written whatever the metadata says, unless sourcesJar is false.
 * With runtimeLibrary, it also depends on a second library that is only needed at runtime. Only works with ModuleFile.NONE.
 */
fun Project.installFakeModule(moduleFile: ModuleFile, sourcesJar: Boolean = true, runtimeLibrary: Boolean = false): String {
    val pkg = fakePackage(name)
    val repo = layout.buildDirectory.dir("fake/repo").get().asFile
    val dir = repo.resolve("lab/fake-$pkg/1").apply { mkdirs() }
    val base = "fake-$pkg-1"

    if (!dir.resolve("$base.pom").exists()) {
        val src = temporaryDir("src").resolve("Minecraft.java").apply { writeText(fakeSource(pkg)) }
        val classes = temporaryDir("classes")
        val javac = checkNotNull(ToolProvider.getSystemJavaCompiler()) { "Run Gradle with a JDK, not a JRE" }
        check(javac.run(null, null, null, "--release", "17", "-g", "-d", classes.path, src.path) == 0)
        zip(dir.resolve("$base.jar"), "fake/$pkg/Minecraft.class", classes.resolve("fake/$pkg/Minecraft.class"))
        if (sourcesJar) zip(dir.resolve("$base-sources.jar"), "fake/$pkg/Minecraft.java", src)
        if (moduleFile != ModuleFile.NONE) {
            dir.resolve("$base.module").writeText(gradleModule(pkg, base, moduleFile == ModuleFile.LISTS_SOURCES))
        }
        // This comment makes Gradle look for the .module file.
        val marker = if (moduleFile == ModuleFile.NONE) "" else "<!-- do_not_remove: published-with-gradle-metadata -->"
        var dependencies = ""
        if (runtimeLibrary) {
            val runtimeSrc = temporaryDir("src").resolve("RuntimeOnly.java").apply { writeText("package fake.$pkg;\n\npublic class RuntimeOnly {}\n") }
            check(javac.run(null, null, null, "--release", "17", "-d", classes.path, runtimeSrc.path) == 0)
            val runtimeDir = repo.resolve("lab/fake-$pkg-runtime/1").apply { mkdirs() }
            zip(runtimeDir.resolve("fake-$pkg-runtime-1.jar"), "fake/$pkg/RuntimeOnly.class", classes.resolve("fake/$pkg/RuntimeOnly.class"))
            runtimeDir.resolve("fake-$pkg-runtime-1.pom").writeText(pom("fake-$pkg-runtime"))
            dependencies = "<dependencies><dependency><groupId>lab</groupId><artifactId>fake-$pkg-runtime</artifactId>" +
                "<version>1</version><scope>runtime</scope></dependency></dependencies>"
        }
        dir.resolve("$base.pom").writeText(pom("fake-$pkg", marker + dependencies))
    }
    repositories.maven { name = "fake"; url = repo.toURI() }
    return "lab:fake-$pkg:1"
}

private fun pom(artifact: String, extra: String = "") =
    """<project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion>""" +
        "<groupId>lab</groupId><artifactId>$artifact</artifactId><version>1</version>$extra</project>"

private fun Project.temporaryDir(name: String) = layout.buildDirectory.dir("fake/tmp/$name").get().asFile.apply { mkdirs() }

private fun zip(out: File, entry: String, content: File) = ZipOutputStream(out.outputStream()).use {
    it.putNextEntry(ZipEntry(entry))
    it.write(content.readBytes())
}

private fun gradleModule(pkg: String, base: String, listSources: Boolean): String {
    fun variant(name: String, attributes: String, file: String) =
        """{"name":"$name","attributes":{"org.gradle.dependency.bundling":"external",$attributes},"files":[{"name":"$file","url":"$file"}]}"""
    val library = """"org.gradle.category":"library","org.gradle.libraryelements":"jar","org.gradle.usage":"""
    val variants = listOfNotNull(
        variant("apiElements", "$library\"java-api\"", "$base.jar"),
        variant("runtimeElements", "$library\"java-runtime\"", "$base.jar"),
        if (!listSources) null else variant(
            "sourcesElements",
            """"org.gradle.category":"documentation","org.gradle.docstype":"sources","org.gradle.usage":"java-runtime"""",
            "$base-sources.jar"
        ),
    )
    return """{"formatVersion":"1.1","component":{"group":"lab","module":"fake-$pkg","version":"1"},"variants":[${variants.joinToString(",")}]}"""
}
