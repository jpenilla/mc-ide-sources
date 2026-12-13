// Module with no sources. A transform makes them from the classes jar, like a decompiler would.
// This is the ideal way. It should work once the IDEs ask for the configuration's own attributes.
plugins { java; eclipse }

val module = installFakeModule(ModuleFile.NONE, sourcesJar = false)
transformSources(module, "fake-${fakePackage(name)}-1.jar", GenerateSources::class, customTrigger())

dependencies { implementation(module) }
