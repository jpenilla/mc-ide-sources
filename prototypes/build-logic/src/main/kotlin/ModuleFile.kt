/** Describes Minecraft's classes and sources to Gradle. */
fun moduleFile(version: String): String {
    fun variant(name: String, attributes: String, file: String) =
        """{"name":"$name","attributes":{"org.gradle.usage":"java-runtime","org.gradle.dependency.bundling":"external",$attributes},"files":[{"name":"$file","url":"$file"}]}"""
    val variants = listOf(
        variant("library", """"org.gradle.category":"library","org.gradle.libraryelements":"jar"""", "client-$version.jar"),
        variant("sources", """"org.gradle.category":"documentation","org.gradle.docstype":"sources"""", "client-$version-sources.jar"),
    )
    return """{"formatVersion":"1.1","component":{"group":"net.minecraft","module":"client","version":"$version"},"variants":$variants}"""
}
