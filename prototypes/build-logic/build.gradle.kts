plugins { `kotlin-dsl` }
repositories { gradlePluginPortal(); mavenCentral(); maven("https://maven.fabricmc.net") }
dependencies {
    implementation("org.vineflower:vineflower:1.12.0")
    implementation("net.fabricmc:class-tweaker:0.3.0")
    implementation("org.ow2.asm:asm:9.11.1")
}
