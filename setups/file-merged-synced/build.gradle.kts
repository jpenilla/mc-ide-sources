// One jar holding classes and sources, as a file dependency, with its task added to the sync in both IDEs.
// In IntelliJ, that's what paperweight-userdev and ModDevGradle do.
plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }

runOnIntelliJSync("fakeMergedJar")
eclipse.synchronizationTasks("fakeMergedJar")
