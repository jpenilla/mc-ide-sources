import org.gradle.api.Project
import org.gradle.api.artifacts.type.ArtifactTypeDefinition
import org.gradle.api.attributes.Attribute
import org.gradle.kotlin.dsl.*

val patched: Attribute<Boolean> = Attribute.of("lab.patched", Boolean::class.javaObjectType)

/** Runs [PatchJar] on every jar the project resolves, triggered by a custom attribute. Stands in for access wideners and such. */
fun Project.patchLibraries() {
    val type = ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE
    dependencies {
        attributesSchema { attribute(patched) }
        artifactTypes.maybeCreate("jar").attributes.attribute(patched, false)
        registerTransform(PatchJar::class) {
            from.attribute(patched, false).attribute(type, "jar")
            to.attribute(patched, true).attribute(type, "jar")
        }
    }
    configurations.named { it.endsWith("Classpath") }.configureEach { attributes.attribute(patched, true) }
}
