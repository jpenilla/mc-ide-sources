plugins {
    java
    idea
    eclipse
    id("net.neoforged.moddev") version "2.0.150"
}

java.toolchain.languageVersion = JavaLanguageVersion.of(25)

neoForge {
    version = "26.1.2.130"
}
