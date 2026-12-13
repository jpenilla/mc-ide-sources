// Shares this mod's access changes as a variant, and collects the ones from the mods it depends on.
plugins { `java-library` }

val changes = extensions.create<ModChanges>("changes")
changes.file.convention(accessTransformer())

val kind = objects.named<Category>("accesstransformer")
val elements = configurations.consumable("accessTransformerElements") {
    attributes { attribute(Category.CATEGORY_ATTRIBUTE, kind) }
    outgoing.artifact(changes.file) { classifier = "accesstransformer" }
}
(components["java"] as AdhocComponentWithVariants).addVariantsFromConfiguration(elements.get()) {}

// Every mod goes here. It's kept apart from Minecraft, because Minecraft depends on the result.
val mods = configurations.create("mods") {
    isCanBeConsumed = false
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_API))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
    }
}
configurations.api { extendsFrom(mods) }
changes.fromMods.from(mods.incoming.artifactView {
    withVariantReselection()
    attributes { attribute(Category.CATEGORY_ATTRIBUTE, kind) }
}.files)

repositories.exclusiveContent {
    forRepository { repositories.maven(isolated.rootProject.projectDirectory.dir("mods/repo")) }
    filter { includeGroup("demo") }
}
