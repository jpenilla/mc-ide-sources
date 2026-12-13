// The same as module-generated, plus an Eclipse classpath hook (whenMerged) that attaches the sources.
// For when IntelliJ is fixed but Gradle's Eclipse support isn't.
plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE, sourcesJar = false)
transformSources(module, "fake-${fakePackage(name)}-1.jar", GenerateSources::class, customTrigger())
attachSourcesInEclipse()

dependencies { implementation(module) }
