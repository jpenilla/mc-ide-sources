// Module with a .module file that leaves out its sources. A -sources.jar still exists next to it.
// IntelliJ finding no sources here is correct: the metadata says there are none.
plugins { java; eclipse }

dependencies { implementation(installFakeModule(ModuleFile.OMITS_SOURCES)) }
