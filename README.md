# mc-ide-sources

How Minecraft Gradle plugins get sources attached in IntelliJ and Eclipse, with small setups that test it.

**[Read the findings](https://jpenilla.github.io/mc-ide-sources/)** (also in `docs/index.html`)

## Running the tests

```sh
tools/check.sh
```

This imports every project in `setups` into both IDEs, with no windows, and prints what each one finds. `red` means the class is missing, and `no sources` means you'd see decompiled code.

It needs Linux x86_64, a JDK and IntelliJ. Set `IDEA_HOME` if IntelliJ isn't the Toolbox one. Eclipse is downloaded the first time, to `~/.cache/mc-ide-sources`.

To look around by hand, open this folder in IntelliJ, or run `tools/eclipse.sh` and import it as a Gradle project. `tools/reset.sh` makes everything fresh again.
