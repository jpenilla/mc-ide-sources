// Project dependency: the project offers the jars as "library" and "sources" variants, and depends on itself.
// Parts marked WORKAROUND can go once the IDEs support this. No plugin does this yet.
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { id("minecraft-task") }

// Only while IntelliJ syncs. Its builds then use the same jar as any other, and don't have to make the sources.
val intelliJSync = providers.systemProperty("idea.sync.active").orNull.toBoolean()
val jar = tasks.named<MinecraftJar>("minecraftClasses").flatMap { it.jar }
val sources = tasks.named<MinecraftJar>("minecraftSources").flatMap { it.jar }
val merged = tasks.named<MinecraftJar>("minecraftMerged").flatMap { it.jar }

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

dependencies { "minecraft"(project(path)) { capabilities { requireCapability("net.minecraft:client") } } }

// WORKAROUND for IDEA-379056: IntelliJ drops a project's sources, so it gets classes and sources in one jar.
// tools/check-patched-intellij.sh sets this property to check that a fixed IntelliJ doesn't need it.
val fixedIntelliJ = providers.gradleProperty("intellijKeepsProjectSources").orNull.toBoolean()
library { if (intelliJSync && !fixedIntelliJ) outgoing.artifact(merged) else outgoing.artifact(jar) }

// WORKAROUND for IDEA-167533: IntelliJ doesn't run the tasks that build a dependency when it syncs.
// Eclipse doesn't either, but has a setting for it.
if (fixedIntelliJ) runOnIntelliJSync("minecraftClasses", "minecraftSources") else runOnIntelliJSync("minecraftMerged")
eclipse.synchronizationTasks("minecraftClasses", "minecraftSources")

// WORKAROUND for gradle#40282: Gradle leaves a project's own jars out of Eclipse's list, so add them.
// tools/check-patched-gradle.sh sets this property to check that a fixed Gradle doesn't need it.
if (!providers.gradleProperty("gradleListsProjectJars").orNull.toBoolean()) eclipse.classpath.file.whenMerged {
    this as Classpath
    entries.add(Library(fileReference(jar.get().asFile)).apply { sourcePath = fileReference(sources.get().asFile) })
}

dependencies {
    "mods"("demo:lib:1.0")
    "mods"(project(":sibling"))
    "mods"(project(":tweaked"))
    "mods"(project(":converted"))
}
