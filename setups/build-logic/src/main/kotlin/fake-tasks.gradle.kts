// Builds the fake Minecraft with tasks: fakeJar, fakeSourcesJar and fakeMergedJar.
plugins { java; eclipse }

val pkg = fakePackage(name)
val libs = layout.buildDirectory.dir("fake/libs")

val genFake = tasks.register("genFake") {
    val out = layout.buildDirectory.dir("fake/src")
    val path = "fake/$pkg/Minecraft.java"
    val text = fakeSource(pkg)
    inputs.property("text", text)
    outputs.dir(out)
    doLast { out.get().file(path).asFile.apply { parentFile.mkdirs() }.writeText(text) }
}
val compileFake = tasks.register<JavaCompile>("compileFake") {
    source(genFake)
    classpath = files()
    destinationDirectory = layout.buildDirectory.dir("fake/classes")
    options.release = 17
}
tasks.register<Jar>("fakeJar") {
    from(compileFake.flatMap { it.destinationDirectory })
    destinationDirectory = libs
    archiveFileName = "fake-$pkg.jar"
}
tasks.register<Jar>("fakeSourcesJar") {
    from(genFake)
    destinationDirectory = libs
    archiveFileName = "fake-$pkg-sources.jar"
}
tasks.register<Jar>("fakeMergedJar") {
    from(compileFake.flatMap { it.destinationDirectory })
    from(genFake)
    destinationDirectory = libs
    archiveFileName = "fake-$pkg-merged.jar"
}
// Run this, then sync again, to test attaching on its own.
tasks.register("buildFakes") { dependsOn("fakeJar", "fakeSourcesJar", "fakeMergedJar") }
