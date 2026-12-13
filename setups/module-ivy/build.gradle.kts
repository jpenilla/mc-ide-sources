// Module, Ivy file, prepared when Gradle looks up the dependency. VanillaGradle's metadata, but with the sources too.
plugins { java; eclipse }

dependencies { implementation(installFakeIvyModuleOnLookup()) }
