plugins {
    java
    idea
    eclipse
    id("net.fabricmc.fabric-loom") version "1.20.2"
}

java.toolchain.languageVersion = JavaLanguageVersion.of(25)

dependencies {
    minecraft("com.mojang:minecraft:26.1")
    implementation("net.fabricmc:fabric-loader:0.18.4")
}
