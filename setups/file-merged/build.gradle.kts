// One plain file holding classes and sources, with no sync hook.
// A fresh import shows whether the IDE builds the jar by itself.
plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }
