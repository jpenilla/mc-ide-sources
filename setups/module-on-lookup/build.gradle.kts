// Module, POM only, built when Gradle looks up the dependency. What VanillaGradle does, but with the sources too.
plugins { java; eclipse }

dependencies { implementation(installFakeModuleOnLookup()) }
