#!/bin/bash
# With Isolated Projects, Gradle configures projects in parallel. Each of 8 projects adds its own task to the start
# parameter, as plugins do for IntelliJ, with a pause between reading the list and replacing it so that they overlap.
# Says how many of the tasks run if nobody locks, if everyone locks on the start parameter, and if only half do.
set -e
. "$(dirname "$0")/env.sh"
mkdir -p "$cache/race"
echo "org.gradle.unsafe.isolated-projects=true" > "$cache/race/gradle.properties"
cat > "$cache/race/settings.gradle.kts" <<'KTS'
import org.gradle.internal.DefaultTaskExecutionRequest

rootProject.name = "race"
for (i in 1..8) {
    file("p$i").mkdirs()
    include("p$i")
}
providers.gradleProperty("run").get() // a new value each time, so Gradle doesn't reuse its configuration cache

gradle.lifecycle.beforeProject {
    if (path == ":") return@beforeProject
    val name = path
    tasks.register("prepare") { doLast { println("Prepared $name") } }
    val start = gradle.startParameter
    fun add() {
        val requests = start.taskRequests.toList()
        Thread.sleep(300)
        start.setTaskRequests(requests + DefaultTaskExecutionRequest(listOf("$name:prepare")))
    }
    val locks = when (providers.gradleProperty("lock").get()) {
        "all" -> true
        "half" -> name.last().digitToInt() % 2 == 0
        else -> false
    }
    if (locks) synchronized(start) { add() } else add()
}
KTS
for lock in none half all; do
  "$gradlew" -p "$cache/race" help -Plock=$lock -Prun="$(date +%s%N)" > "$results/race-$lock.log" 2>&1 || { cat "$results/race-$lock.log"; exit 1; }
  echo "Projects that lock: $lock. Tasks that ran: $(grep -c '^Prepared' "$results/race-$lock.log" || true) of 8"
done
