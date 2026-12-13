// For details.py: prints the jars a prototype gives the IDEs, and what the tools need.
import org.gradle.api.artifacts.type.ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE

allprojects {
    tasks.register("details") {
        val classpath = project.configurations.named("compileClasspath").map { it.incoming.files }
        val task = project.tasks.findByName("minecraftSources")
        val sources: FileCollection = if (task != null) project.files(task) else project.configurations["compileClasspath"].incoming.artifactView {
            withVariantReselection()
            componentFilter { it is ModuleComponentIdentifier && it.group == "net.minecraft" }
            attributes {
                attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
                attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.DOCUMENTATION))
                attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named(DocsType.SOURCES))
                attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
                attribute(ARTIFACT_TYPE_ATTRIBUTE, "jar")
            }
        }.files
        val tools = listOf("decompiler", "accessTransformers", "jst", "minecraftLibraries").associateWith { name -> project.configurations.matching { it.name == name } }
        dependsOn(classpath, sources)
        doLast {
            println("classpath=" + classpath.get().joinToString(File.pathSeparator))
            println("sources=" + sources.singleFile)
            for ((name, found) in tools) found.forEach { println("$name=" + it.asPath) }
        }
    }
}
