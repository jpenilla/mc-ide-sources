#!/bin/bash
# Makes small builds where preparing the library fails: in a task, in plugin code when Gradle looks up the dependency,
# in an artifact transform, and in a transform whose result an Eclipse classpath hook asks for. Imports each fresh into both IDEs, and says whether the IDE counts the sync
# as failed and whether the error is in what it shows.
set -e
export CHECK_ONCE=1 CHECK_OPTS="-Dcheck.modules=1"
root="$(cd "$(dirname "$0")/.." && pwd)"
make() { # name, build script
  d="$root/.cache/errors-$1"; rm -rf "$d"; mkdir -p "$d/src/main/java/mod" "$d/repo/lab/lib/1" "$d/lib/lab"
  cp -r "$root"/setups/{gradle,gradlew} "$d/"
  echo "rootProject.name = \"errors-$1\"" > "$d/settings.gradle.kts"
  echo 'package mod; public class Main { String s = lab.Lib.hello("x"); }' > "$d/src/main/java/mod/Main.java"
  echo 'package lab; public class Lib { public static String hello(String s) { return s; } }' > "$d/lib/lab/Lib.java"
  (cd "$d/lib"; javac --release 17 lab/Lib.java; jar cf ../repo/lab/lib/1/lib-1.jar lab/Lib.class; jar cf ../repo/lab/lib/1/lib-1-sources.jar lab/Lib.java)
  echo '<project><modelVersion>4.0.0</modelVersion><groupId>lab</groupId><artifactId>lib</artifactId><version>1</version></project>' > "$d/repo/lab/lib/1/lib-1.pom"
  cat > "$d/build.gradle.kts"
}
make task <<'KTS'
import org.gradle.internal.DefaultTaskExecutionRequest
plugins { java; eclipse }
val prepare = tasks.register("prepare") {
    outputs.file(layout.buildDirectory.file("lib.jar"))
    doLast { throw GradleException("PREPARING FAILED") }
}
dependencies { implementation(files(prepare)) }
if (providers.systemProperty("idea.sync.active").orNull.toBoolean()) {
    gradle.startParameter.setTaskRequests(gradle.startParameter.taskRequests + DefaultTaskExecutionRequest(listOf(":prepare")))
}
eclipse.synchronizationTasks(prepare)
KTS
make lookup <<'KTS'
plugins { java; eclipse }
repositories { maven(file("repo")) }
configurations.implementation { dependencies.addLater(provider<Dependency> { throw GradleException("PREPARING FAILED") }) }
KTS
make transform <<'KTS'
import org.gradle.api.artifacts.transform.*
import org.gradle.api.artifacts.type.ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE
plugins { java; eclipse }
abstract class Failing : TransformAction<TransformParameters.None> {
    override fun transform(outputs: TransformOutputs) { throw GradleException("PREPARING FAILED") }
}
val prepared = Attribute.of("lab.prepared", Boolean::class.javaObjectType)
repositories { maven(file("repo")) }
dependencies {
    attributesSchema { attribute(prepared) }
    artifactTypes.maybeCreate("jar").attributes.attribute(prepared, false)
    registerTransform(Failing::class) {
        from.attribute(prepared, false).attribute(ARTIFACT_TYPE_ATTRIBUTE, "jar")
        to.attribute(prepared, true).attribute(ARTIFACT_TYPE_ATTRIBUTE, "jar")
    }
    implementation("lab:lib:1")
}
configurations.named { it.endsWith("Classpath") }.configureEach { attributes.attribute(prepared, true) }
KTS
make hook <<'KTS'
import org.gradle.api.artifacts.transform.*
import org.gradle.api.artifacts.type.ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE
plugins { java; eclipse }
abstract class Failing : TransformAction<TransformParameters.None> {
    override fun transform(outputs: TransformOutputs) { throw GradleException("PREPARING FAILED") }
}
val prepared = Attribute.of("lab.prepared", Boolean::class.javaObjectType)
repositories { maven(file("repo")) }
dependencies {
    attributesSchema { attribute(prepared) }
    artifactTypes.maybeCreate("jar").attributes.attribute(prepared, false)
    registerTransform(Failing::class) {
        from.attribute(prepared, false).attribute(ARTIFACT_TYPE_ATTRIBUTE, "jar")
        to.attribute(prepared, true).attribute(ARTIFACT_TYPE_ATTRIBUTE, "jar")
    }
    implementation("lab:lib:1")
}
// Like a hook that asks Gradle for the transformed jars, to set their sources.
eclipse.classpath.file.whenMerged { configurations.runtimeClasspath.get().files }
configurations.named { it.endsWith("Classpath") }.configureEach { attributes.attribute(prepared, true) }
KTS
for ide in intellij eclipse; do
  for case in task lookup transform hook; do
    export BUILD=".cache/errors-$case"
    log="$root/.cache/results-errors-$case/$ide-fresh.log"
    "$root/tools/check-$ide.sh" > /dev/null 2>&1 || true
    if grep -q "^Sync failed: \|^Import failed: " "$log"; then result="the sync fails"; else result="the sync succeeds"; fi
    # gradle-import.log is what IntelliJ shows as the output of the sync.
    [ $ide = intellij ] && cat "$root/.cache/intellij-check/log/gradle-import.log" >> "$log" 2> /dev/null
    if grep -q "PREPARING FAILED" "$log"; then result="$result, and its output has the error"; else result="$result, and its output doesn't have the error"; fi
    echo "$ide, failing $case: $result. Minecraft: $(cut -f2 "$root/.cache/results-errors-$case/$ide-fresh.tsv" 2> /dev/null | grep . || echo "not imported")"
  done
done
[ -n "$KEEP" ] || rm -rf "$root"/.cache/errors-*
