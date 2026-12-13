// The same as module-remap, with the bundling trick for IntelliJ and a classpath hook for Eclipse.
plugins { java; eclipse }

val (mod, names) = installFakeMods()
val pkg = fakePackage(name)
patchLibraries(RemapJar::class)
transformSources(mod, "fake-$pkg-1-sources.jar", RemapJar::class, bundlingTrigger(), marksPatched = true)
dependencies.components.withModule(names.substringBeforeLast(":"), UntransformedSources::class.java) { params("fake-$pkg-names-1-sources.jar") }
attachSourcesInEclipse()

dependencies { implementation(mod) }
