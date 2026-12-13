import groovy.json.JsonSlurper
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.kotlin.dsl.maven
import org.gradle.kotlin.dsl.of
import java.io.File
import java.net.URI
import java.security.MessageDigest

/** Downloads a file once and checks its SHA-1. */
fun download(url: String, sha1: String, to: File) {
    fun File.sha1() = MessageDigest.getInstance("SHA-1").digest(readBytes()).joinToString("") { "%02x".format(it) }
    if (to.exists() && to.sha1() == sha1) return
    to.parentFile.mkdirs()
    val part = File.createTempFile(to.name, ".part", to.parentFile)
    try {
        URI(url).toURL().openStream().use { input -> part.outputStream().use { input.copyTo(it) } }
        check(part.sha1() == sha1) { "Wrong SHA-1 for $url" }
        part.copyTo(to, overwrite = true)
    } finally {
        part.delete()
    }
}

/**
 * Mojang's description of one version: "client <sha1> <url>", then the libraries it needs.
 * This and Mojang's version list are all that's read outside a task, because Gradle has to know the dependencies before it runs any.
 */
abstract class MinecraftVersion : ValueSource<List<String>, MinecraftVersion.Params> {
    interface Params : ValueSourceParameters {
        val version: Property<String>
        val cache: DirectoryProperty
    }

    @Suppress("UNCHECKED_CAST")
    private fun find(version: String, versions: File) =
        ((JsonSlurper().parse(versions) as Map<String, Any>)["versions"] as List<Map<String, String>>).find { it["id"] == version }

    @Suppress("UNCHECKED_CAST")
    override fun obtain(): List<String> {
        val version = parameters.version.get()
        val cache = parameters.cache.get().asFile.apply { mkdirs() }
        val versions = cache.resolve("versions.json")
        // Only asks Mojang again for a version that isn't in the list yet.
        val entry = (if (versions.exists()) find(version, versions) else null) ?: run {
            val text = URI("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").toURL().readText()
            versions.writeText(text)
            find(version, versions) ?: error("Mojang has no Minecraft version called $version")
        }
        val file = cache.resolve("$version.json")
        download(entry.getValue("url"), entry.getValue("sha1"), file)
        val json = JsonSlurper().parse(file) as Map<String, Any>
        val client = (json["downloads"] as Map<String, Map<String, Any>>).getValue("client")
        // Libraries with rules are for one operating system, and only needed to run the game.
        val libraries = (json["libraries"] as List<Map<String, Any>>).filter { "rules" !in it }.map { it["name"] as String }
        return listOf("client ${client["sha1"]} ${client["url"]}") + libraries
    }
}

fun Project.mojangData(): Provider<List<String>> = providers.of(MinecraftVersion::class) {
    parameters.version.set(providers.gradleProperty("minecraftVersion"))
    parameters.cache.set(minecraftCache())
}

/** The libraries Minecraft needs, and where to find them. */
fun Project.minecraftLibraries(): Configuration {
    repositories.maven("https://libraries.minecraft.net") { metadataSources { mavenPom(); artifact() } }
    repositories.mavenCentral()
    val libraries = mojangData().map { data -> data.drop(1).map { dependencies.create(it) } }
    return configurations.create("minecraftLibraries") {
        isCanBeConsumed = false
        isTransitive = false
        dependencies.addAllLater(libraries)
    }
}
