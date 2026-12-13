// A mod that keeps a class tweaker, and converts it to an access transformer with a task.
plugins { id("mod-changes") }

val convert = tasks.register<ConvertTweaker>("convertTweaker") {
    tweaker = layout.projectDirectory.file("src/main/resources/converted.classtweaker")
    transformer = layout.buildDirectory.file("accesstransformer.cfg")
}
changes.file = convert.flatMap { it.transformer }
