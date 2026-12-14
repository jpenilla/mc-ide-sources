// The same as variants-other, with what a plugin would add so it works in both IDEs today.
// The other half is in variants-producer-workarounds.
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.Library

plugins { java; eclipse }

dependencies {
    implementation(project(":variants-producer-workarounds")) { capabilities { requireCapability("lab:fake-minecraft") } }
}

// Gradle gives Eclipse a link to the other project instead of its jar, so this asks Gradle for the jar
// and its sources variant, and adds them.
eclipse.classpath.file.whenMerged {
    this as Classpath
    val fromProjects = configurations.compileClasspath.get().incoming.artifactView {
        componentFilter { it is ProjectComponentIdentifier }
    }
    val sources = configurations.compileClasspath.get().incoming.artifactView {
        withVariantReselection()
        componentFilter { it is ProjectComponentIdentifier }
        attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.DOCUMENTATION))
            attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named(DocsType.SOURCES))
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        }
    }
    val sourcesOf = sources.artifacts.associate { it.id.componentIdentifier to it.file }
    for (jar in fromProjects.artifacts) {
        entries.add(Library(fileReference(jar.file)).apply {
            sourcesOf[jar.id.componentIdentifier]?.let { sourcePath = fileReference(it) }
        })
    }
}
