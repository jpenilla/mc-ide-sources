import org.gradle.api.Project
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.ComponentMetadataContext
import org.gradle.api.artifacts.ComponentMetadataRule
import org.gradle.api.artifacts.transform.*
import org.gradle.api.attributes.*
import org.gradle.api.file.FileSystemLocation
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.*
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import kotlin.reflect.KClass

/**
 * Makes IntelliJ's own sources request run a transform. IntelliJ always asks for bundling=external, so:
 *  1. a rule gives the module a sources variant, made from [fromFile], that doesn't say what its bundling is
 *  2. jars that don't say get bundling=untransformed
 *  3. the transform turns untransformed sources into external ones
 */
fun Project.transformSources(module: String, fromFile: String, transform: KClass<out TransformAction<TransformParameters.None>>) {
    val bundling = Bundling.BUNDLING_ATTRIBUTE
    val untransformed = objects.named<Bundling>("untransformed")
    val external = objects.named<Bundling>(Bundling.EXTERNAL)
    dependencies {
        components.withModule(module.substringBeforeLast(":"), UntransformedSources::class.java) { params(fromFile) }
        artifactTypes.maybeCreate("jar").attributes.attribute(bundling, untransformed)
        registerTransform(transform) {
            val docs = objects.named<Category>(Category.DOCUMENTATION)
            from.attribute(bundling, untransformed).attribute(Category.CATEGORY_ATTRIBUTE, docs)
            to.attribute(bundling, external).attribute(Category.CATEGORY_ATTRIBUTE, docs)
        }
        // Step 2 also affects the normal jars of POM-only modules. This passes them through unchanged.
        registerTransform(PassThrough::class) {
            val library = objects.named<Category>(Category.LIBRARY)
            from.attribute(bundling, untransformed).attribute(Category.CATEGORY_ATTRIBUTE, library)
            to.attribute(bundling, external).attribute(Category.CATEGORY_ATTRIBUTE, library)
        }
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

/** The same request IntelliJ makes for sources. */
fun Project.requestSources() = configurations["compileClasspath"].incoming.artifactView {
    withVariantReselection()
    lenient(true)
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.DOCUMENTATION))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named(DocsType.SOURCES))
        attribute(org.gradle.api.artifacts.type.ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
    }
}.artifacts
