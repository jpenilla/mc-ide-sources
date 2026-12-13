// Module with no sources. A transform makes them from the classes jar, like a decompiler would.
plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE, sourcesJar = false)
transformSources(module, "fake-${fakePackage(name)}-1.jar", GenerateSources::class)

dependencies { implementation(module) }
