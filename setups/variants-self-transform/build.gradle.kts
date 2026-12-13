// The same as variants-self, but a transform also changes the jars.
plugins { id("fake-variants") }

patchLibraries()

dependencies {
    implementation(project(path)) { capabilities { requireCapability("lab:fake-minecraft") } }
}
