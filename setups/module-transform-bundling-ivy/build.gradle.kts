// The same as module-transform-bundling, in a project that also has an Ivy repository, even one it doesn't use.
// IntelliJ then finds sources with its older lookup, which never runs the transform.
plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE)
patchLibraries()
transformSources(module, "fake-${fakePackage(name)}-1-sources.jar", PatchJar::class, bundlingTrigger(), marksPatched = true)

repositories.ivy { url = uri(layout.buildDirectory.dir("empty")) }
dependencies { implementation(module) }
