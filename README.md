# mc-ide-sources

Small test setups for how Minecraft Gradle plugins get sources attached in IntelliJ and Eclipse.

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

1. Close the IDE and run `tools/reset.sh`.
2. Import this folder as a Gradle project. For Eclipse, start it with `tools/eclipse.sh`.
3. **Was the jar built?** Open `Main.java` in a setup. If `Minecraft` is red, it wasn't.
4. Run `./gradlew buildFakes`, then sync again.
5. **Are sources attached?** Go to `hello()`. If you see `SOURCES_ATTACHED`, they are. Otherwise the code is decompiled, or there's nothing to show.

`tools/eclipse-view.sh` prints the jar list Gradle gives Eclipse, without opening it. Add `--sync` to run the sync tasks first.
