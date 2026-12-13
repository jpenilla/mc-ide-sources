plugins {
    java
    idea
    eclipse
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
}

java.toolchain.languageVersion = JavaLanguageVersion.of(25)

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
    mavenCentral()
}

dependencies {
    paperweight.paperDevBundle("26.1.2.build.74-stable")
}
