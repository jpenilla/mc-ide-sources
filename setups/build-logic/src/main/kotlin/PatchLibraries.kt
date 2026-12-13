import org.gradle.api.Project
import org.gradle.api.artifacts.transform.TransformAction
import org.gradle.api.artifacts.transform.TransformParameters
import org.gradle.api.artifacts.type.ArtifactTypeDefinition
import org.gradle.api.attributes.Attribute
import org.gradle.kotlin.dsl.*
import kotlin.reflect.KClass

val patched: Attribute<Boolean> = Attribute.of("lab.patched", Boolean::class.javaObjectType)

/** Runs [PatchJar], or another transform, on every jar the project resolves, triggered by a custom attribute. Stands in for access wideners and such. */
fun Project.patchLibraries(transform: KClass<out TransformAction<TransformParameters.None>> = PatchJar::class) {
    registerPatch(transform)
    configurations.named { it.endsWith("Classpath") }.configureEach { attributes.attribute(patched, true) }
}

/** Only makes the transform available. Something still has to ask for [patched]. */
fun Project.registerPatch(transform: KClass<out TransformAction<TransformParameters.None>> = PatchJar::class) {
    val type = ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE
    dependencies {
        attributesSchema { attribute(patched) }
        artifactTypes.maybeCreate("jar").attributes.attribute(patched, false)
        registerTransform(transform) {
            from.attribute(patched, false).attribute(type, "jar")
            to.attribute(patched, true).attribute(type, "jar")
        }
    }
}
