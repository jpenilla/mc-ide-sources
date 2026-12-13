// The same as module-transform, plus an Eclipse classpath hook (whenMerged) that attaches the sources.
// For when IntelliJ is fixed but Gradle's Eclipse support isn't.
plugins { java; eclipse }

patchLibraries()
attachSourcesInEclipse()

dependencies { implementation(installFakeModule(ModuleFile.NONE)) }
