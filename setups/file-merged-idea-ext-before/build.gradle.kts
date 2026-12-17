// The same as file-merged-idea-ext, but the gradle-idea-ext plugin runs the task before the sync.
plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }

eclipse.synchronizationTasks("fakeMergedJar")
