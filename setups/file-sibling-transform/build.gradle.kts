// The same as file-sibling, but a transform also changes the jar. The sources jar isn't a dependency, so it stays as it was.
plugins { id("fake-tasks") }

patchLibraries()

dependencies { implementation(files(tasks.named("fakeJar"))) }

// Puts the sources jar beside it, as genSources does.
tasks.named("fakeJar") { finalizedBy("fakeSourcesJar") }
