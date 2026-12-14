// Builds the jars for variants-other-workarounds. Not a setup on its own.
plugins { id("fake-variants") }

// IntelliJ drops a project's sources for now, so while it syncs, give it classes and sources in one jar.
if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    configurations.named("fakeElements") {
        outgoing.artifacts.clear()
        outgoing.artifact(tasks.named("fakeMergedJar"))
    }
}
runOnIntelliJSync("fakeMergedJar")
eclipse.synchronizationTasks("fakeJar", "fakeSourcesJar")
