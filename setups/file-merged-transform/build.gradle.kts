// The same as file-merged-synced, but a transform also changes the merged jar.
plugins { id("fake-tasks") }

patchLibraries()

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }

runOnIntelliJSync("fakeMergedJar")
eclipse.synchronizationTasks("fakeMergedJar")
