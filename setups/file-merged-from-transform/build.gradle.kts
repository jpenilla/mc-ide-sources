// The other way around: a transform changes a library's classes and sources, and a task puts both in one local jar.
plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE)
registerPatch()
val original = configurations.create("original") { isTransitive = false; attributes.attribute(patched, true) }
val merge = tasks.register<Jar>("mergeTransformed") {
    from(original.elements.map { jars -> jars.map { zipTree(it) } })
    destinationDirectory = layout.buildDirectory.dir("fake/libs")
    archiveFileName = "fake-merged.jar"
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}
runOnSync("mergeTransformed")

dependencies {
    original(module)
    original("$module:sources")
    implementation(files(merge))
}
tasks.register("buildFakes") { dependsOn(merge) }
