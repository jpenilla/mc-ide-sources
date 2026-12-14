// For `module`: Mojang's jar is a library, and artifact transforms turn it into the classes and the sources.
import org.gradle.api.artifacts.type.ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE

plugins { java; id("mod-changes") }

java.toolchain.languageVersion = JavaLanguageVersion.of(25)
val needed = minecraftLibraries()
val access = modChanges()
val tools = MinecraftTools(project)
val repository = minecraftCache().resolve("library")
minecraftConfiguration().configure {
    extendsFrom(needed)
    dependencies.addLater(providers.of(MinecraftLibrary::class) {
        parameters.version = providers.gradleProperty("minecraftVersion")
        parameters.client = mojangData().map { it.first() }
        parameters.repository = repository
    }.map { project.dependencies.create(it) })
}
repositories.exclusiveContent {
    forRepository { repositories.maven(repository) { metadataSources { gradleMetadata() } } }
    filter { includeModule("net.minecraft", "client") }
}

// WORKAROUND for IDEA-254862: IntelliJ only asks for its own attributes, so a custom one wouldn't trigger the transforms.
// It and Java's classpaths always ask for bundling=external. Saying Mojang's jar isn't that makes Gradle transform it.
val bundling = Bundling.BUNDLING_ATTRIBUTE
val raw = objects.named<Bundling>("untransformed")
val external = objects.named<Bundling>(Bundling.EXTERNAL)
fun AttributeContainer.file(type: String, state: Bundling, category: String? = null) {
    attribute(ARTIFACT_TYPE_ATTRIBUTE, type)
    attribute(bundling, state)
    if (category != null) attribute(Category.CATEGORY_ATTRIBUTE, objects.named(category))
}

dependencies {
    artifactTypes.register(MOJANG_JAR) { attributes.attribute(bundling, raw) }
    registerTransform(DecompileMinecraft::class) {
        from.file(MOJANG_JAR, raw)
        to.file(DECOMPILED, raw)
        parameters.decompile = decompileMinecraft()
        parameters.libraries.from(needed)
        parameters.decompiler.from(tools.decompiler, tools.decompileMain)
    }
    registerTransform(MinecraftClasses::class) {
        from.file(DECOMPILED, raw, Category.LIBRARY)
        to.file("jar", external, Category.LIBRARY)
        parameters.accessTransformer = access.file
        parameters.mods.from(access.fromMods)
        parameters.tool.from(tools.accessTransformers)
    }
    registerTransform(MinecraftSources::class) {
        from.file(DECOMPILED, raw, Category.DOCUMENTATION)
        to.file("jar", external, Category.DOCUMENTATION)
        parameters.accessTransformer = access.file
        parameters.mods.from(access.fromMods)
        parameters.libraries.from(needed)
        parameters.tool.from(tools.jst)
    }
}
