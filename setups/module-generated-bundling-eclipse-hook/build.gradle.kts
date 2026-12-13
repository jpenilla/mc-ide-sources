// The same as module-generated-bundling, plus an Eclipse classpath hook (whenMerged) that attaches the sources.
// Works in both IDEs today.
plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE, sourcesJar = false)
transformSources(module, "fake-${fakePackage(name)}-1.jar", GenerateSources::class, bundlingTrigger())
attachSourcesInEclipse()

dependencies { implementation(module) }
