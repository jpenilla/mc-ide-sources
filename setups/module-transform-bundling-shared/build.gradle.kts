// The same as module-transform-bundling, but it uses module-pom's library, which module-pom doesn't transform.
// Shows whether an IDE keeps two versions of one library apart, like two mods with different access wideners.
plugins { java; eclipse }

evaluationDependsOn(":module-pom")
repositories.maven { url = uri(project(":module-pom").layout.buildDirectory.dir("fake/repo")) }

val module = "lab:fake-modulepom:1"
patchLibraries()
transformSources(module, "fake-modulepom-1-sources.jar", PatchJar::class, bundlingTrigger(), marksPatched = true)

dependencies { implementation(module) }
