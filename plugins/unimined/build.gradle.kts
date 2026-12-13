plugins {
    java
    id("xyz.wagyourtail.unimined") version "2.1.1"
}

group = "demo"
version = "1.0"

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
    maven("https://maven.wagyourtail.xyz/releases")
    maven("https://libraries.minecraft.net")
}

unimined {
    minecraft {
        version.set("26.1")
        fabric("0.18.4")
    }
    mod {
        id.set("demo")
        name = "demo"
        loader("fabric") {}
    }
}
