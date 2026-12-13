// The same as variants-other-transform, but it uses the same producer as variants-other, which doesn't transform it.
// Gradle gives this project the transformed jar, but IntelliJ uses the untransformed one for both, because it reads variants-other first.
plugins { java; eclipse }

patchLibraries()

dependencies {
    implementation(project(":variants-producer")) { capabilities { requireCapability("lab:fake-minecraft") } }
}
