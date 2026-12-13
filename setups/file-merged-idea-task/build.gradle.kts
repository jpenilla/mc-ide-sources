// The same as file-merged-synced, but with no change to the start parameter: IntelliJ runs any task whose name starts like this.
plugins { id("fake-tasks") }

dependencies { implementation(files(tasks.named("fakeMergedJar"))) }

tasks.register("prepareKotlinIdeaImportOfMinecraft") { dependsOn("fakeMergedJar") }
eclipse.synchronizationTasks("fakeMergedJar")
