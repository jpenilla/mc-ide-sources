// The same as file-merged-synced, but JetBrains' gradle-idea-ext plugin runs the task after the sync, in a second build.
// That plugin has to be set up in the root project.
plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }

eclipse.synchronizationTasks("fakeMergedJar")
