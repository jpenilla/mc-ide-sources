// Transformed module: Mojang's jar is a normal library, and artifact transforms do the rest. No tasks and no sync hook.
import org.gradle.api.artifacts.type.ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { id("minecraft-transforms"); eclipse }

// WORKAROUND for gradle#35065: Eclipse's own lookup for sources never runs transforms, so this asks for them and attaches them.
eclipse.classpath.file.whenMerged {
    this as Classpath
    val sources = configurations.compileClasspath.get().incoming.artifactView {
        withVariantReselection()
        componentFilter { it is ModuleComponentIdentifier && it.group == "net.minecraft" }
        attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.DOCUMENTATION))
            attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named(DocsType.SOURCES))
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
            attribute(ARTIFACT_TYPE_ATTRIBUTE, "jar")
        }
    }.files.singleFile
    entries.filterIsInstance<Library>()
        .filter { it.moduleVersion?.group == "net.minecraft" }
        .forEach { it.sourcePath = fileReference(sources) }
}

// For checking from the command line: prints what the IDEs should get.
tasks.register("showMinecraft") {
    val classes: FileCollection = configurations.compileClasspath.get().filter { it.name.startsWith("minecraft") }
    doLast { classes.forEach { println(it) } }
}

dependencies {
    "mods"("demo:lib:1.0")
    "mods"(project(":sibling"))
    "mods"(project(":tweaked"))
    // Not ":converted": a task makes its access transformer, which is too late here.
}
