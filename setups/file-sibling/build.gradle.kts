// A file dependency with a -sources.jar beside it and nothing connecting them. What Loom PR #1690 does.
// No sync hook here, so a fresh import also shows whether the IDE builds the jar by itself.
plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeJar"))) }

// Puts the sources jar beside it, as genSources does.
tasks.named("fakeJar") { finalizedBy("fakeSourcesJar") }
