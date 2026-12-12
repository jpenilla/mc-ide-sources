// The same as variants-self, but a second project builds the jars. This is the setup in IDEA-379056.
plugins { java; eclipse }

dependencies {
    implementation(project(":variants-producer")) { capabilities { requireCapability("lab:fake-minecraft") } }
}
