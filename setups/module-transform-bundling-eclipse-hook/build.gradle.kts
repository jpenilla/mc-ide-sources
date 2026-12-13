// The same as module-transform-bundling, plus an Eclipse classpath hook (whenMerged) that attaches the sources.
// Works in both IDEs today.
plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE)
patchLibraries()
transformSources(module, "fake-${fakePackage(name)}-1-sources.jar", PatchJar::class, bundlingTrigger(), marksPatched = true)
attachSourcesInEclipse()

dependencies { implementation(module) }
