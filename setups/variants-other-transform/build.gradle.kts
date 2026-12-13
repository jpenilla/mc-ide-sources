// The same as variants-other, but a transform also changes the jars.
plugins { java; eclipse }

patchLibraries()

dependencies {
    implementation(project(":variants-producer-transform")) { capabilities { requireCapability("lab:fake-minecraft") } }
}
