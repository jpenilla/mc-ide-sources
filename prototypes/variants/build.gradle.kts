// Prototype B: the project offers the jars as "library" and "sources" variants, and depends on itself.
// Parts marked WORKAROUND can go once the IDEs support this. No plugin does this yet.
import org.gradle.internal.DefaultTaskExecutionRequest
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { id("minecraft") }

val inIntelliJ = providers.systemProperty("idea.active").orNull.toBoolean()
val jar = tasks.named<FixLineNumbers>("minecraftJar").flatMap { it.output }
val sources = tasks.named<Decompile>("minecraftSourcesJar").flatMap { it.sources }

fun variant(name: String, category: String, extra: AttributeContainer.() -> Unit) = configurations.consumable(name) {
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(category))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        extra()
    }
    // Keeps these apart from the mod's own jar.
    outgoing.capability("net.minecraft:client:${providers.gradleProperty("minecraftVersion").get()}")
}
val library = variant("minecraftElements", Category.LIBRARY) {
    attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
}
val documentation = variant("minecraftSourcesElements", Category.DOCUMENTATION) {
    attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named(DocsType.SOURCES))
}
documentation { outgoing.artifact(sources) }

dependencies { implementation(project(path)) { capabilities { requireCapability("net.minecraft:client") } } }

// WORKAROUND for IDEA-379056: IntelliJ drops a project's sources, so it gets classes and sources in one jar.
library { if (inIntelliJ) outgoing.artifact(tasks.named("minecraftMergedJar")) else outgoing.artifact(jar) }

// WORKAROUND for IDEA-167533: IntelliJ doesn't run the tasks that build a dependency when it syncs.
// Eclipse doesn't either, but has a setting for it.
if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    val start = gradle.startParameter
    start.setTaskRequests(start.taskRequests + DefaultTaskExecutionRequest(listOf("$path:minecraftMergedJar")))
}
eclipse.synchronizationTasks("minecraftJar", "minecraftSourcesJar")

// WORKAROUND for gradle#40282: Gradle leaves a project's own jars out of Eclipse's list, so add them.
eclipse.classpath.file.whenMerged {
    this as Classpath
    entries.add(Library(fileReference(jar.get().asFile)).apply { sourcePath = fileReference(sources.get().asFile) })
}
