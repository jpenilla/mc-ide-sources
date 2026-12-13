plugins {
    java
    id("earth.terrarium.cloche") version "0.19.16"
}

group = "demo"
version = "1.0"

repositories {
    cloche.librariesMinecraft()
    mavenCentral()
    cloche {
        main()
        mavenFabric()
    }
}

cloche {
    minecraftVersion = "26.1"
    metadata {
        modId = "demo"
        name = "Demo"
        license = "MIT"
    }
    singleTarget {
        fabric {
            loaderVersion = "0.18.4"
            includedClient()
        }
    }
}
