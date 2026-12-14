// The same as sourceset, with the task that generates the sources added to the sync in both IDEs.
plugins { id("fake-tasks") }

val minecraft = sourceSets.create("minecraft") { java.srcDir(tasks.named("genFake")) }

dependencies { implementation(minecraft.output) }

runOnSync("genFake")
