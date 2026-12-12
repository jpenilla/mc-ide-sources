// Module, POM only. What Loom does today.
plugins { java; eclipse }

dependencies { implementation(installFakeModule(ModuleFile.NONE)) }
