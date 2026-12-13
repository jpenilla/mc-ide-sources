plugins {
    java
    idea
    eclipse
    id("org.spongepowered.gradle.vanilla") version "0.3.2"
}

repositories {
    mavenCentral()
}

minecraft {
    version("26.1")
}
