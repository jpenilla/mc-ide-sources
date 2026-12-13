// The same as module-transform, but bundling triggers the sources transform, because IntelliJ already asks for that.
// Attached sources should also end with a TRANSFORMED comment.
plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE)
patchLibraries()
transformSources(module, "fake-${fakePackage(name)}-1-sources.jar", PatchJar::class, bundlingTrigger(), marksPatched = true)

dependencies { implementation(module) }
