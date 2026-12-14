// One jar holding classes and sources, as a file dependency, with no sync hook.
// A fresh import shows whether the IDE builds the jar by itself.
plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }
