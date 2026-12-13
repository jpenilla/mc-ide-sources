# mc-ide-sources

How Minecraft Gradle plugins get sources attached in IntelliJ and Eclipse, with small setups that test it.

**[Read the findings](https://jpenilla.github.io/mc-ide-sources/)** (also in `docs/index.html`)

## Running the tests

```sh
tools/check.sh
```

This imports every project in `setups` into both IDEs, with no windows, and prints what each one finds. `red` means the class is missing, `no sources` means you'd see decompiled code, and `one click` means IntelliJ offers to attach them.

It needs Linux x86_64, a JDK and IntelliJ. Set `IDEA_HOME` if IntelliJ isn't the Toolbox one. Eclipse is downloaded the first time, and everything it needs stays in `.cache/` here, which you can delete any time.

To look around by hand, open `setups` in IntelliJ, or run `tools/eclipse.sh` and import `setups` as a Gradle project. `tools/reset.sh` makes everything fresh again.

## Prototypes

`prototypes` has three builds that use real Minecraft, downloaded from Mojang when you build. `module` downloads Mojang's jar as a normal library and lets artifact transforms do the rest, `variants` offers the jars as outputs of the mod's own project, and `file` depends on them directly. Open the folder in IntelliJ or Eclipse to look around, with Gradle running on Java 25. The first sync decompiles Minecraft. The version is in `prototypes/gradle.properties`.

`tools/check-prototypes.sh` checks them in both IDEs, and needs `JAVA_HOME` set to a JDK 25 too.

## License

[CC0](LICENSE): do whatever you want with it.
