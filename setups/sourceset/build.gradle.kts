// Minecraft as a source set of the mod, not a jar: Gradle compiles the generated sources itself.
// The IDEs then treat Minecraft as code of the project, so there is nothing to attach.
plugins { id("fake-tasks") }

val minecraft = sourceSets.create("minecraft") { java.srcDir(tasks.named("genFake")) }

dependencies { implementation(minecraft.output) }
