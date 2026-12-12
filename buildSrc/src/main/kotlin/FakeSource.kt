/** The fake Minecraft class. SOURCES_ATTACHED is a comment, so decompiled code never shows it. */
fun fakeSource(pkg: String) = """
package fake.$pkg;

public class Minecraft {
    // SOURCES_ATTACHED
    public static String hello(String playerName) {
        return "hello " + playerName;
    }
}
""".trimStart()

/** module-pom -> modulepom */
fun fakePackage(projectName: String) = projectName.replace("-", "")
