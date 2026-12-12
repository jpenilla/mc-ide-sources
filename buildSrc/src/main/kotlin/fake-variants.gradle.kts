// Offers the fake jars as "library" and "sources" variants of this project.
plugins { id("fake-tasks") }

fun variant(name: String, category: String, jar: String, extra: AttributeContainer.() -> Unit) =
    configurations.consumable(name) {
        attributes {
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(category))
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
            extra()
        }
        // Keeps these apart from the project's normal outputs.
        outgoing.capability("lab:fake-minecraft:1")
        outgoing.artifact(tasks.named(jar))
    }

variant("fakeElements", Category.LIBRARY, "fakeJar") {
    attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
}
variant("fakeSourcesElements", Category.DOCUMENTATION, "fakeSourcesJar") {
    attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named(DocsType.SOURCES))
}
