"""Run by check-details.sh. Arguments: a copy of prototypes, then which checks to run."""
import json, os, pathlib, random, re, shutil, statistics, subprocess, sys, tempfile, time, zipfile

root = pathlib.Path(sys.argv[1])
tools = pathlib.Path(__file__).parent
checks = " ".join(sys.argv[2:]).split()
names = ["variants", "file", "filled", "ready", "module"]
java = pathlib.Path(os.environ["JAVA_HOME"]) / "bin"
cache = pathlib.Path(os.environ["GRADLE_USER_HOME"]) / "caches/minecraft-prototypes"
MTH = "net/minecraft/util/Mth"
failures = []


def run(*command, **options):
    result = subprocess.run([str(c) for c in command], stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, **options)
    if result.returncode: sys.exit(f"Failed: {' '.join(map(str, command))[:300]}\n{result.stdout[-3000:]}")
    return result.stdout


def gradle(*arguments): return run(root / "gradlew", "-p", root, *arguments)


def details(project):
    out = gradle("-q", "--no-configuration-cache", "-Dorg.gradle.unsafe.isolated-projects=false", "-I", tools / "details.init.gradle.kts", f":{project}:details")
    found = dict(line.split("=", 1) for line in out.splitlines() if re.match(r"\w+=", line))
    jars = found["classpath"].split(os.pathsep)
    found["classes"] = next(j for j in jars if has(j, MTH + ".class"))
    return found


def has(jar, entry):
    if not jar.endswith(".jar") or not os.path.exists(jar): return False
    with zipfile.ZipFile(jar) as z: return entry in z.namelist()


def read(jar, entry):
    with zipfile.ZipFile(jar) as z: return z.read(entry).decode()


def report(name, ok, text):
    print(f"  {'ok  ' if ok else 'FAIL'} {name}: {text}", flush=True)
    if not ok: failures.append(name)


def line_counts(a, b):
    """The files that differ, with their number of lines in each jar."""
    with zipfile.ZipFile(a) as x, zipfile.ZipFile(b) as y:
        both = [n for n in x.namelist() if n.endswith(".java")]
        pairs = [(n, x.read(n), y.read(n)) for n in both]
    return {n: (p.count(b"\n"), q.count(b"\n")) for n, p, q in pairs if p != q}


def lines():
    print("\nLines: which changes move them?")
    for name in names:
        found = details(name)
        if name == names[0]:
            # Decompiled before any changes. details has just made it.
            original = max(cache.glob("decompiled/*/sources.jar"), key=lambda f: (f.stat().st_size > 100, f.stat().st_mtime))
        changed = line_counts(original, found["sources"])
        moved = [n for n, (a, b) in changed.items() if a != b]
        report(name, bool(changed) and not moved, f"{len(changed)} files changed, {len(moved)} with a different number of lines")
    # The other order: change the classes, then decompile those.
    found = details("file")
    with tempfile.TemporaryDirectory() as folder:
        folder = pathlib.Path(folder)
        (folder / "changes.cfg").write_text("public net.minecraft.data.DataProvider *()\n")
        run(java / "java", "-cp", found["accessTransformers"], "net.neoforged.accesstransformer.cli.TransformerProcessor",
            "--inJar", original.parent / "client.jar", "--atFile", folder / "changes.cfg", "--outJar", folder / "changed.jar")
        logic = next((root / "build-logic/build/libs").glob("*.jar"))
        run(java / "java", "-Xmx6g", "-cp", os.pathsep.join([found["decompiler"], str(logic)]), "DecompileMain",
            folder / "changed.jar", folder / "sources.jar", folder / "lines.txt", *found["minecraftLibraries"].split(os.pathsep))
        moved = {n: c for n, c in line_counts(original, folder / "sources.jar").items() if c[0] != c[1]}
        report("changed before decompiling", bool(moved), ", ".join(f"{n} went from {a} to {b} lines" for n, (a, b) in moved.items()) or "no lines moved")
        # A change that's only for the sources.
        method = {"name": "smallestEncompassingPowerOfTwo", "descriptor": "(I)I", "javadoc": ["Rounds up."], "parameters": []}
        (folder / "javadoc.json").write_text(json.dumps({"version": "1.1.0", "packages": [], "classes": [
            {"name": MTH, "javadoc": ["Math helpers.", "Second line."], "fields": [], "methods": [method]}]}))
        run(java / "java", "-cp", found["jst"], "net.neoforged.jst.cli.Main", "--enable-parchment", f"--parchment-mappings={folder / 'javadoc.json'}",
            original, folder / "javadoc.jar")
        moved = {n: c for n, c in line_counts(original, folder / "javadoc.jar").items() if c[0] != c[1]}
        report("Javadoc added to the sources", bool(moved), ", ".join(f"{n} went from {a} to {b} lines" for n, (a, b) in moved.items()) or "no lines moved")


def projects():
    print("\nProjects: do two that change Minecraft differently each get their own jars?")
    field = "MULTIPLY_DE_BRUIJN_BIT_POSITION"
    settings = root / "settings.gradle.kts"
    before = settings.read_text()
    for name in names:
        other = root / f"{name}-b"
        shutil.copytree(root / name, other, ignore=shutil.ignore_patterns("build", "bin"))
        with open(other / "src/main/resources/META-INF/accesstransformer.cfg", "a") as f: f.write(f"public net.minecraft.util.Mth {field}\n")
    settings.write_text(before + "\ninclude(" + ", ".join(f'"{n}-b"' for n in names) + ")\n")

    def access(project):
        found = details(project)
        shown = run(java / "javap", "-p", "-cp", found["classes"], "net.minecraft.util.Mth")
        classes = next(l.split()[0] for l in shown.splitlines() if l.endswith(f" {field};"))
        sources = next(l.split()[0] for l in read(found["sources"], MTH + ".java").splitlines() if f" {field} =" in l)
        return classes, sources

    for name in names:
        a, b = access(name), access(f"{name}-b")
        report(name, a == ("private", "private") and b == ("public", "public"), f"classes and sources are {'/'.join(a)} in one and {'/'.join(b)} in the other")
    settings.write_text(before)
    for name in names: shutil.rmtree(root / f"{name}-b")


def sharing():
    print("\nSharing: can other mods use a mod, without getting its Minecraft too?")
    settings = root / "settings.gradle.kts"
    before = settings.read_text()
    builds = {n: (root / n / "build.gradle.kts").read_text() for n in names}
    show = """
tasks.register("minecraftJars") {
    val jars: FileCollection = configurations.runtimeClasspath.get()
    doLast { jars.filter { it.name.startsWith("minecraft") || it.name.startsWith("client-") }.forEach { println("jar=$it") } }
}
"""
    publish = """
apply(plugin = "maven-publish")
group = "shared"
version = "1"
configure<PublishingExtension> {
    publications { create<MavenPublication>("mod") { from(components["java"]) } }
    repositories { maven(isolated.rootProject.projectDirectory.dir("shared")) }
}
"""
    for name in names:
        # One mod that uses it from the same build, and one that uses it published. Both have their own Minecraft.
        for kind, dependency in (("project", f'project(":{name}")'), ("published", f'"shared:{name}:1"')):
            other = root / f"{name}-{kind}"
            shutil.copytree(root / name, other, ignore=shutil.ignore_patterns("build", "bin"))
            repository = 'repositories { maven(isolated.rootProject.projectDirectory.dir("shared")) { content { includeGroup("shared") } } }\n'
            (other / "build.gradle.kts").write_text(builds[name] + f"\n{repository}dependencies {{ implementation({dependency}) }}\n{show}")
        (root / name / "build.gradle.kts").write_text(builds[name] + publish)
    settings.write_text(before + "\ninclude(" + ", ".join(f'"{n}-{k}"' for n in names for k in ("project", "published")) + ")\n")
    for name in names:
        gradle("-q", f":{name}:publish")
        listed = {d["module"] for v in json.loads((root / f"shared/shared/{name}/1/{name}-1.module").read_text())["variants"] for d in v.get("dependencies", [])}
        report(f"{name} published", not listed & {"client", name}, "lists " + ", ".join(sorted(listed)))
        for kind in ("project", "published"):
            out = gradle("-q", f":{name}-{kind}:compileJava", f":{name}-{kind}:minecraftJars")
            jars = [l for l in out.splitlines() if l.startswith("jar=")]
            report(f"{name} used by another mod, {kind}", len(jars) == 1, f"{len(jars)} Minecraft jar on its runtime classpath")
    settings.write_text(before)
    for name in names:
        (root / name / "build.gradle.kts").write_text(builds[name])
        for kind in ("project", "published"): shutil.rmtree(root / f"{name}-{kind}")


def breakpoints():
    print("\nBreakpoints: does a debugger stop on the line the source shows?")
    for name in names:
        found = details(name)
        text = read(found["sources"], MTH + ".java").splitlines()
        start = next(i for i, l in enumerate(text) if "smallestEncompassingPowerOfTwo(final" in l)
        line = start + 3  # its second statement, counting from 1
        with tempfile.TemporaryDirectory() as folder:
            (pathlib.Path(folder) / "Run.java").write_text(
                "public class Run { public static void main(String[] a) { System.out.println(net.minecraft.util.Mth.smallestEncompassingPowerOfTwo(100)); } }")
            run(java / "javac", "-cp", found["classpath"], "-d", folder, pathlib.Path(folder) / "Run.java")
            jdb = subprocess.Popen([str(java / "jdb"), "-classpath", folder + os.pathsep + found["classpath"], "Run"],
                stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
            jdb.stdin.write(f"stop at net.minecraft.util.Mth:{line}\nrun\n"); jdb.stdin.flush()
            killer = __import__("threading").Timer(60, jdb.kill); killer.start()
            out = ""
            while "Breakpoint hit" not in out and "exited" not in out:
                c = jdb.stdout.read(1)
                if not c: break
                out += c
            out += jdb.stdout.readline()
            jdb.kill(); killer.cancel()
        hit = re.search(r"Breakpoint hit.*?Mth\.(\w+)\(\), line=([\d,]+)", out, re.S)
        ok = bool(hit) and hit[1] == "smallestEncompassingPowerOfTwo" and int(hit[2].replace(",", "")) == line
        report(name, ok, f"stopped on line {line}: {text[line - 1].strip()}" if ok else out[-400:])


def rewrite():
    print("\nRewrite: can a later task renumber the classes jar in place?")
    folder = pathlib.Path(tempfile.mkdtemp())
    (folder / "settings.gradle.kts").write_text("")
    (folder / "build.gradle.kts").write_text("""
        val jar = layout.buildDirectory.file("classes.jar").get().asFile
        val classes = tasks.register("classes") {
            val jar = jar
            outputs.file(jar)
            doLast { jar.writeText("first") }
        }
        tasks.register("decompile") {
            val jar = jar
            val sources = jar.resolveSibling("sources.jar")
            dependsOn(classes)
            inputs.file(jar)
            outputs.file(sources)
            doLast { sources.writeText("sources"); jar.writeText("renumbered") }
        }
    """)
    def build(task):
        out = run(root / "gradlew", "-p", folder, "--console=plain", task)
        return (folder / "build/classes.jar").read_text(), f"> Task :{task} UP-TO-DATE" in out
    build("classes")
    report("after decompiling", build("decompile")[0] == "renumbered", "the jar is renumbered")
    report("the next build", build("classes")[0] == "first", "Gradle makes the old jar again")
    report("decompiling again", build("decompile") == ("first", True), "Gradle counts it as done, so the jar stays old")
    shutil.rmtree(folder)


def speed():
    print(f"\nSpeed: median of 8 builds, in seconds (load now {os.getloadavg()[0]:.1f})")
    source = {n: read(details("file")["sources"], n + ".java") for n in (MTH, "net/minecraft/world/entity/Entity")}
    private = [f"public {n.replace('/', '.')} {field}" for n, text in source.items()
        for field in re.findall(r"^   private (?:static )?(?:final )?[\w<>\[\]]+ (\w+)(?: =|;)", text, re.M) if field != "SIN"]
    random.seed(1); random.shuffle(private)
    # Each in a build of its own, so it doesn't also pay for the others. plain doesn't use Minecraft.
    builds = {}
    for name in ["plain"] + names:
        build = builds[name] = root.parent / "speed" / name
        shutil.rmtree(build, ignore_errors=True)
        shutil.copytree(root, build, ignore=shutil.ignore_patterns("build", ".gradle", "bin"))
        settings = build / "settings.gradle.kts"
        settings.write_text(re.sub(r'include\("module".*\)', f'include("{name}")', settings.read_text()))
        if name == "plain":
            (build / "plain/src/main/java/mod").mkdir(parents=True)
            (build / "plain/build.gradle.kts").write_text("plugins { java }\njava.toolchain.languageVersion = JavaLanguageVersion.of(25)\n")
            (build / "plain/src/main/java/mod/Main.java").write_text("package mod;\npublic class Main {}\n")

    def build(name, **environment):
        start = time.perf_counter()
        run(builds[name] / "gradlew", "-p", builds[name], f":{name}:compileJava", env={**os.environ, **environment})
        return time.perf_counter() - start

    for name in builds: build(name)
    timed = {"access transformer changed": {}, "nothing changed": {}}
    for i in range(9):
        for name in random.sample(list(builds), len(builds)):
            if name != "plain":
                # A different change each time, so none can reuse another's result.
                with open(builds[name] / name / "src/main/resources/META-INF/accesstransformer.cfg", "a") as f: f.write(private.pop() + "\n")
                took = build(name)
                if i: timed["access transformer changed"].setdefault(name, []).append(took)
            build(name)  # the configuration cache can need one more build to settle
            took = build(name)
            if i: timed["nothing changed"].setdefault(name, []).append(took)
    for kind, results in timed.items():
        print(f"  {kind}: " + ", ".join(f"{n} {statistics.median(t):.2f}" for n, t in sorted(results.items())))
    for ci in ("true", "false"):
        for folder in ("changed", "decompiled"): shutil.rmtree(cache / folder, ignore_errors=True)
        shutil.rmtree(builds["file"] / "file/build")
        print(f"  first build of file with CI={ci}, including the download: {build('file', CI=ci):.0f}", flush=True)


gradle("-q", ":base:tasks")
for check in checks: {"lines": lines, "projects": projects, "sharing": sharing, "breakpoints": breakpoints, "rewrite": rewrite, "speed": speed}[check]()
gradle("--stop")
sys.exit("\nSome checks failed: " + ", ".join(failures) if failures else 0)
