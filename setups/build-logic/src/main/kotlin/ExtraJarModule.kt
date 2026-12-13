import org.gradle.api.Project
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A library whose fake Minecraft is in an extra jar, with its own sources jar. The library's main jar and main sources don't have it. */
fun Project.installExtraJarModule(): String {
    val notation = installFakeModule(ModuleFile.LISTS_SOURCES)
    val base = "fake-${fakePackage(name)}-1"
    val folder = layout.buildDirectory.dir("fake/repo/lab/fake-${fakePackage(name)}/1").get().asFile
    val module = folder.resolve("$base.module")
    if (!folder.resolve("$base-extra.jar").exists()) {
        for (end in listOf("", "-sources")) {
            folder.resolve("$base$end.jar").renameTo(folder.resolve("$base-extra$end.jar"))
            other(folder.resolve("$base$end.jar"))
        }
        val extra = """{"name":"extra","attributes":{"org.gradle.dependency.bundling":"external","org.gradle.category":"%s",%s"org.gradle.usage":"java-runtime"},""" +
            """"capabilities":[{"group":"lab","name":"fake-extra","version":"1"}],"files":[{"name":"%s","url":"%s"}]}"""
        fun variant(name: String, category: String, attribute: String, file: String) =
            extra.format(category, attribute, file, file).replace("\"name\":\"extra\"", "\"name\":\"$name\"")
        val added = variant("extraElements", "library", "\"org.gradle.libraryelements\":\"jar\",", "$base-extra.jar") + "," +
            variant("extraSourcesElements", "documentation", "\"org.gradle.docstype\":\"sources\",", "$base-extra-sources.jar")
        module.writeText(module.readText().removeSuffix("]}") + ",$added]}")
    }
    return notation
}

private fun other(out: File) = ZipOutputStream(out.outputStream()).use {
    it.putNextEntry(ZipEntry("other.txt"))
    it.write("The main jar doesn't have the fake Minecraft.".toByteArray())
}
