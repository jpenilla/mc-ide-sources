// The other way around: a transform changes a library's classes and sources, and a task puts both in one jar for a file dependency.
import org.gradle.kotlin.dsl.support.serviceOf

plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE)
registerPatch()
val original = configurations.create("original") { isTransitive = false; attributes.attribute(patched, true) }
val merge = tasks.register<Jar>("mergeTransformed") {
    val archives = serviceOf<ArchiveOperations>() // for the configuration cache, which can't store a call to the script's own zipTree
    from(original.elements.map { jars -> jars.map { archives.zipTree(it) } })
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
