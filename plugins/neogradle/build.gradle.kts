plugins {
    java
    idea
    eclipse
    id("net.neoforged.gradle.userdev") version "7.1.39"
}

java.toolchain.languageVersion = JavaLanguageVersion.of(25)

dependencies {
    implementation("net.neoforged:neoforge:26.1.2.130")
}
