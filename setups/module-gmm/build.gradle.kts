// Module with a .module file that lists its sources, like withSourcesJar() publishes.
plugins { java; eclipse }

dependencies { implementation(installFakeModule(ModuleFile.LISTS_SOURCES)) }
