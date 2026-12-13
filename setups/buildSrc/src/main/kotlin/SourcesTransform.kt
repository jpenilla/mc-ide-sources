import org.gradle.api.Project
import org.gradle.api.artifacts.ArtifactCollection
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.ComponentMetadataContext
import org.gradle.api.artifacts.ComponentMetadataRule
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.transform.*
import org.gradle.api.artifacts.type.ArtifactTypeDefinition
import org.gradle.api.attributes.*
import org.gradle.api.file.FileSystemLocation
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.*
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.EclipseModel
import org.gradle.plugins.ide.eclipse.model.Library
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import kotlin.reflect.KClass

/**
 * Gives a module a sources variant that a transform makes from [fromFile]. What triggers the transform is either:
 *  - a custom attribute, with [customTrigger]. This is the ideal way, but the IDEs don't ask for it yet.
 *  - the bundling attribute, with [bundlingTrigger]. This is a trick: IntelliJ always asks for bundling=external.
 *
 * If the project also uses [patchLibraries], set [marksPatched] so one transform covers both attributes.
 * Otherwise the sources would be patched twice once the IDEs ask for the custom attribute too.
 */
fun Project.transformSources(module: String, fromFile: String, transform: KClass<out TransformAction<TransformParameters.None>>, trigger: Trigger<*>, marksPatched: Boolean = false) {
    dependencies.components.withModule(module.substringBeforeLast(":"), UntransformedSources::class.java) { params(fromFile) }
    register(transform, trigger, marksPatched)
}

class Trigger<T : Any>(val attribute: Attribute<T>, val before: T, val after: T)

fun Project.bundlingTrigger() =
    Trigger(Bundling.BUNDLING_ATTRIBUTE, objects.named<Bundling>("untransformed"), objects.named<Bundling>(Bundling.EXTERNAL))

fun Project.customTrigger(): Trigger<*> {
    val generated = Attribute.of("lab.generated", Boolean::class.javaObjectType)
    configurations.named { it.endsWith("Classpath") }.configureEach { attributes.attribute(generated, true) }
    return Trigger(generated, false, true)
}

private fun <T : Any> Project.register(transform: KClass<out TransformAction<TransformParameters.None>>, trigger: Trigger<T>, marksPatched: Boolean) = dependencies {
    attributesSchema.attribute(trigger.attribute)
    // Jars that don't say are untransformed.
    artifactTypes.maybeCreate("jar").attributes.attribute(trigger.attribute, trigger.before)
    registerTransform(transform) {
        val docs = objects.named<Category>(Category.DOCUMENTATION)
        from.attribute(trigger.attribute, trigger.before).attribute(Category.CATEGORY_ATTRIBUTE, docs)
        to.attribute(trigger.attribute, trigger.after).attribute(Category.CATEGORY_ATTRIBUTE, docs)
        if (marksPatched) {
            from.attribute(patched, false)
            to.attribute(patched, true)
        }
    }
    // That also affects normal jars, so this passes them through unchanged.
    registerTransform(PassThrough::class) {
        val library = objects.named<Category>(Category.LIBRARY)
        from.attribute(trigger.attribute, trigger.before).attribute(Category.CATEGORY_ATTRIBUTE, library)
        to.attribute(trigger.attribute, trigger.after).attribute(Category.CATEGORY_ATTRIBUTE, library)
    }
}

@CacheableRule
abstract class UntransformedSources @Inject constructor(private val fromFile: String, private val objects: ObjectFactory) : ComponentMetadataRule {
    override fun execute(context: ComponentMetadataContext) {
        // Hide the original sources, or they would be picked instead.
        context.details.withVariant("sources") {
            attributes { attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named("original-sources")) }
        }
        context.details.addVariant("untransformedSources") {
            attributes {
                attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
                attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.DOCUMENTATION))
                attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named(DocsType.SOURCES))
            }
            withFiles { removeAllFiles(); addFile(fromFile) }
        }
    }
}

abstract class PassThrough : TransformAction<TransformParameters.None> {
    @get:InputArtifact
    abstract val input: Provider<FileSystemLocation>
    override fun transform(outputs: TransformOutputs) { outputs.file(input) }
}

/** Stands in for a decompiler: takes the classes jar and writes a sources jar. */
@CacheableTransform
abstract class GenerateSources : TransformAction<TransformParameters.None> {
    @get:InputArtifact
    @get:org.gradle.api.tasks.PathSensitive(org.gradle.api.tasks.PathSensitivity.NAME_ONLY)
    abstract val input: Provider<FileSystemLocation>

    override fun transform(outputs: TransformOutputs) {
        val jar = input.get().asFile
        val pkg = jar.name.removePrefix("fake-").substringBefore("-")
        ZipOutputStream(outputs.file(jar.nameWithoutExtension + "-generated-sources.jar").outputStream()).use {
            it.putNextEntry(ZipEntry("fake/$pkg/Minecraft.java"))
            it.write(fakeSource(pkg).toByteArray())
        }
    }
}

/** Asks for sources the way the IDEs should: the configuration's own attributes, with the usual sources ones on top. */
fun Project.requestSources(): ArtifactCollection {
    val classpath = configurations["compileClasspath"]
    return classpath.incoming.artifactView {
        withVariantReselection()
        lenient(true)
        attributes {
            @Suppress("UNCHECKED_CAST")
            for (key in classpath.attributes.keySet()) attribute(key as Attribute<Any>, classpath.attributes.getAttribute(key)!!)
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.DOCUMENTATION))
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
            attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named(DocsType.SOURCES))
            attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
        }
    }.artifacts
}

/** Attaches the sources in Eclipse, whose own lookup never runs transforms. */
fun Project.attachSourcesInEclipse() = extensions.getByType<EclipseModel>().classpath.file.whenMerged {
    this as Classpath
    for (sources in requestSources()) {
        val id = sources.id.componentIdentifier as ModuleComponentIdentifier
        entries.filterIsInstance<Library>()
            .filter { it.moduleVersion?.group == id.group && it.moduleVersion?.name == id.module }
            .forEach { it.sourcePath = fileReference(sources.file) }
    }
}
