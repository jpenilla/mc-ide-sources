// The project depends on its own "library" variant. A "sources" variant sits beside it.
plugins { id("fake-variants") }

dependencies {
    implementation(project(path)) { capabilities { requireCapability("lab:fake-minecraft") } }
}
