// The same as variants-self, with its tasks added to the sync in both IDEs, and nothing for the sources.
// That's all Project dependency should need. Today the sources are missing in IntelliJ, and the jar in Eclipse.
plugins { id("fake-variants") }

dependencies {
    implementation(project(path)) { capabilities { requireCapability("lab:fake-minecraft") } }
}

runOnSync("fakeJar", "fakeSourcesJar")
