# mc-ide-sources

How Minecraft Gradle plugins get sources attached in IntelliJ and Eclipse, with small setups that test it.

**[Read the findings](https://jpenilla.github.io/mc-ide-sources/)** (also in `docs/index.html`)

## Running the tests

```sh
tools/check.sh
```

This imports every project in `setups` into both IDEs, with no windows, and prints what each one finds. `red` means the class is missing, `no sources` means you'd see decompiled code, and `one click` means IntelliJ offers to attach them.

It needs Linux x86_64, a JDK, an internet connection and IntelliJ. The results on the page are from IntelliJ 2026.3.0.1. Set `IDEA_HOME` if IntelliJ isn't the Toolbox one. Eclipse is downloaded the first time, and everything it needs stays in `.cache/` here, which you can delete any time.

`tools/check-language-server.sh` runs the same checks in Eclipse's Java language server, which Zed and Neovim use, and again with the build server that VS Code's Gradle extension adds. It downloads both the first time, and needs Python. For the prototypes, run `BUILD=prototypes tools/check-language-server.sh`.

`tools/check-vscode.sh` opens the setups in your installed VS Code, with a separate profile and its Java and Gradle extensions, closes it and opens them again. The first open can differ from run to run. It needs `xvfb-run`.

To look around by hand, open `setups` in IntelliJ, or run `tools/eclipse.sh` and import `setups` as a Gradle project. `tools/reset.sh` makes everything fresh again.

## Prototypes

`prototypes` has five builds that use real Minecraft, downloaded from Mojang when you build:

- `variants`: a task makes the jars, and the project offers them to itself as library and sources variants.
- `file`: a task makes the jars, and the mod depends on the files.
- `filled`: the plugin writes a module with empty jars, and a task fills them in.
- `ready`: both jars are prepared while Gradle looks up the module.
- `module`: Mojang's jar is the module, and artifact transforms do the rest.

`prototypes/mods` has small mods with their own access changes, which the prototypes depend on. Open the folder in IntelliJ or Eclipse to look around, with Gradle running on Java 25. The first sync decompiles Minecraft. The version is in `prototypes/gradle.properties`.

With `intellijKeepsProjectSources=true` as a Gradle property, `variants` doesn't swap in a merged jar for IntelliJ, which is right for an IntelliJ with IDEA-379056 fixed.

When the `CI` environment variable is `true`, Minecraft isn't decompiled, and you get its classes without sources. Set `decompileMinecraft` to `true` or `false` in `prototypes/gradle.properties` to choose yourself.

`tools/check-prototypes.sh` checks them in both IDEs, and needs `JAVA_HOME` set to a JDK 25 too.

`tools/check-details.sh` checks what doesn't need an IDE: which changes move lines, two projects that change Minecraft differently, mods that use other mods, breakpoints, what happens when one task rewrites another's jar, and speed. It needs Python too.

`tools/check-resync.sh` changes an access transformer in an open project, syncs again, and checks that both IDEs show the change. IntelliJ gets a window on a hidden screen for this, so it needs `xvfb-run`.

`tools/check-click.sh` presses IntelliJ's Attach Sources button, and checks that the sources stay after another sync and a Minecraft update. It needs `xvfb-run` too.

`tools/check-included.sh` puts the setups in another build, as an included build, and lists which tasks each IDE runs.

`tools/check-errors.sh` makes small builds where preparing the library fails, in a task, in plugin code and in an artifact transform, and says what each IDE does with the error.

## A fixed IntelliJ

`tools/intellij-patch` has patches for IntelliJ's Gradle plugin:

- `IDEA-379056` keeps the sources that a project offers as a variant ([IDEA-379056](https://youtrack.jetbrains.com/issue/IDEA-379056)).
- `IDEA-254862` asks for sources with the classpath's own attributes, so a transform changes them too ([IDEA-254862](https://youtrack.jetbrains.com/issue/IDEA-254862)). If that finds nothing for a library, it asks the way IntelliJ does now.
- `IDEA-254862-ivy` does that in projects with an Ivy repository too. It's only an experiment, and is wrong with Gradle 7.5.

```sh
tools/check-patched-intellij.sh                    # the setups, with the first two
tools/check-patched-intellij.sh IDEA-254862        # with only the ones you name
BUILD=prototypes tools/check-patched-intellij.sh   # the prototypes, which then use no merged jar
```

This copies your IntelliJ to `.cache/intellij-patched`, downloads the source files it needs for its build from GitHub, applies the patches, compiles them into the copy, and runs the checks in it. Your IntelliJ isn't changed. The patches are for 2026.3.0.1 (build 263.7307.353) and may not apply to other versions.

## A fixed Gradle

`tools/gradle-patch` has rough patches for Gradle 9.9.4, to see what Eclipse shows once these are fixed:

- `gradle-40282.patch` lists a project's generated jar as a library, with its sources ([gradle#40282](https://github.com/gradle/gradle/issues/40282)).
- `gradle-40285.patch` runs the sync tasks before the classpath is resolved ([gradle#40285](https://github.com/gradle/gradle/issues/40285)), unless a project of the build is closed in Eclipse.
- `included-builds.patch` runs the sync tasks of included builds too ([buildship#1038](https://github.com/eclipse-buildship/buildship/issues/1038)).

```sh
tools/check-patched-gradle.sh                    # the setups
BUILD=prototypes tools/check-patched-gradle.sh   # the prototypes, where variants then uses no classpath hook
```

This makes a patched copy of Gradle in `.cache/gradle-patched`, and runs the checks in Eclipse with it.

## Real plugins

`plugins` has a small project for each real plugin, set up as its docs say. They're separate builds, and the script gives each its own Gradle home, so they can't affect each other.

```sh
tools/check-plugins.sh             # all of them
tools/check-plugins.sh loom neogradle
```

This also needs a JDK 25. Every plugin downloads and prepares Minecraft from scratch for each IDE, so all of them take a while.

`loom-pr` tests [Loom PR #1690](https://github.com/FabricMC/fabric-loom/pull/1690), which isn't published. The script downloads it as a Git submodule, at the commit that was tested, and builds it. Nothing else needs the submodule. To open `plugins/loom-pr` by hand, run `tools/check-plugins.sh loom-pr` first.

## Changing the page

`tools/format.sh` formats `docs/index.html`. To have Git check that before each commit, run `git config core.hooksPath .githooks` once. Both need [nub](https://github.com/nubjs/nub).

## License

[CC0](LICENSE): do whatever you want with it.
