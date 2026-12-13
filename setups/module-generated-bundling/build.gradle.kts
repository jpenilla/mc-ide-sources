// The same as module-generated, but bundling triggers the transform, because IntelliJ already asks for that.
plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE, sourcesJar = false)
transformSources(module, "fake-${fakePackage(name)}-1.jar", GenerateSources::class, bundlingTrigger())

dependencies { implementation(module) }
