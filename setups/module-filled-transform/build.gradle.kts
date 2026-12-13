// module-filled, with a transform on both jars, the bundling trick and an Eclipse classpath hook.
plugins { id("fake-tasks") }

addFilledModule()
patchLibraries()
val pkg = fakePackage(name)
transformSources("lab:fake-$pkg:1", "fake-$pkg-1-sources.jar", PatchJar::class, bundlingTrigger(), marksPatched = true)
attachSourcesInEclipse()
