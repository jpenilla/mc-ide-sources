// A library that uses unreadable names from another one, like mods before 26.1. A transform renames them, in the classes and the sources.
// The ideal way: a custom attribute triggers it. The IDEs get the sources with the old names.
plugins { java; eclipse }

patchLibraries(RemapJar::class)

dependencies { implementation(installFakeMods().first()) }
