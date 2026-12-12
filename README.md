# mc-ide-sources

Small test setups for how Minecraft Gradle plugins get sources attached in IntelliJ and Eclipse.

**[Read the findings (PDF)](docs/mc-ide-sources.pdf)**, or [the web version](https://jpenilla.github.io/mc-ide-sources/). The page itself is `docs/index.html`. After changing it, run `tools/export-pdf.sh`.

Nothing here uses Minecraft or the real plugins. Each setup makes a tiny fake Minecraft jar and adds it the way a plugin would, so importing takes seconds.

| Setup | Imitates |
|---|---|
| `module-pom` | Loom today |
| `module-gmm` | A library published with `withSourcesJar()` |
| `module-gmm-no-sources` | A library whose `.module` file leaves out its sources |
| `module-transform` | No plugin yet. A module changed by an artifact transform |
| `variants-self` | No plugin yet. A project that depends on its own variants |
| `variants-other` | The setup in IDEA-379056. `variants-producer` builds its jars |
| `file-sibling` | Loom PR #1690, without its sync hook |
| `file-whenmerged` | ModDevGradle in Eclipse |
| `file-merged` | A merged jar with no sync hook |
| `file-merged-synced` | paperweight-userdev and ModDevGradle in IntelliJ |

## Testing

```sh
tools/check.sh
```

This imports the repo into Eclipse and IntelliJ with no windows, twice each: once fresh, and once with the jars already built. It then asks the IDE what it finds for `hello()` in each setup. Use `tools/check-eclipse.sh` or `tools/check-intellij.sh` to run just one.

| Result | Meaning |
|---|---|
| `sources` | Attached automatically |
| `sources (transformed)` | Attached automatically, and changed by the transform like the classes |
| `one click` | IntelliJ would show its "Attach Sources" banner |
| `no sources` | The classes are found, but you'd see decompiled code |
| `red` | The class isn't found |

Eclipse is downloaded the first time (Linux x86_64). IntelliJ uses your installed copy with separate settings. Set `IDEA_HOME` if it isn't the Toolbox one. Everything they write goes in `~/.cache/mc-ide-sources`.

### By hand

1. Close the IDE and run `tools/reset.sh`.
2. Open this folder in IntelliJ, or run `tools/eclipse.sh` and import it as an existing Gradle project.
3. Go to `hello()` from each `Main.java`. If you see `SOURCES_ATTACHED`, the sources are attached.
4. Run `./gradlew buildFakes`, sync, and look again.

`tools/eclipse-view.sh` prints the raw jar list Gradle gives Eclipse. Add `--sync` to run the sync tasks first.
