// For the mods in mods/repo. To update it: ./gradlew :base:publish :lib:publish
plugins { id("mod-changes"); `maven-publish` }

group = "demo"
version = "1.0"
publishing {
    repositories { maven(isolated.rootProject.projectDirectory.dir("mods/repo")) }
    publications { create<MavenPublication>("mod") { from(components["java"]) } }
}
