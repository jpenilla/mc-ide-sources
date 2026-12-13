// module-filled without the empty jars, to show why they're needed. From the setups folder, this fails when fresh:
// ./gradlew :module-by-task:compileJava --configuration-cache
plugins { id("fake-tasks") }

addFilledModule(placeholders = false)
