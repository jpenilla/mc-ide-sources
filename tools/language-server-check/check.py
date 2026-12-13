"""check.py <eclipse|vscode> <server folder> <build> <results.tsv> <method> <marker>

Imports a build with Eclipse's Java language server, then follows one call in each project, like "Go to Definition".
`vscode` also starts the build server from VS Code's Gradle extension, and connects the two like the extension does.
"""
import glob, json, os, pathlib, queue, shutil, socket, subprocess, sys, tempfile, threading

mode, home, root, out, call, marker = sys.argv[1:]
root = os.path.realpath(root)
java = os.environ["JAVA_HOME"] + "/bin/java"
temp = tempfile.mkdtemp()  # Short, because socket paths can't be long.
log = open(out.removesuffix(".tsv") + ".log", "w")
running = []
settings = {"java": {
    "import": {"gradle": {
        "enabled": True, "wrapper": {"enabled": True},
        "user": {"home": os.environ["GRADLE_USER_HOME"]}, "java": {"home": os.environ["JAVA_HOME"]},
    }},
    "gradle": {"buildServer": {"enabled": "on" if mode == "vscode" else "off"}},
    "autobuild": {"enabled": False},
}}


def start(command, **pipes):
    process = subprocess.Popen([java, *command], stderr=log, env={**os.environ, "XDG_RUNTIME_DIR": temp}, **pipes)
    running.append(process)
    return process


def connect_build_server(importer_path):
    """The importer and the build server each get a pipe, and everything is passed between them."""
    server_path = temp + "/server.sock"
    ends = []
    for path in (server_path, importer_path):
        end = socket.socket(socket.AF_UNIX)
        end.bind(path)
        end.listen(1)
        ends.append(end)
    extension = home + "/vscode-gradle/extension"
    start(["-DdisableServerTelemetry=true", f"-Dplugin.dir={extension}/server/plugins", "-cp",
           os.pathsep.join(glob.glob(extension + "/lib/*.jar")), "com.microsoft.java.bs.core.Launcher", "--pipe=" + server_path], stdout=log)
    server, importer = (end.accept()[0] for end in ends)

    def copy(source, target):
        while data := source.recv(65536):
            target.sendall(data)

    for pair in ((server, importer), (importer, server)):
        threading.Thread(target=copy, args=pair, daemon=True).start()


class LanguageServer:
    def __init__(self):
        shutil.copytree(home + "/jdtls/config_linux", temp + "/config")
        self.process = start([
            "-Declipse.application=org.eclipse.jdt.ls.core.id1", "-Dosgi.bundles.defaultStartLevel=4",
            "-Declipse.product=org.eclipse.jdt.ls.core.product", "-Xmx4g", "--add-modules=ALL-SYSTEM",
            "--add-opens", "java.base/java.util=ALL-UNNAMED", "--add-opens", "java.base/java.lang=ALL-UNNAMED",
            "-jar", glob.glob(home + "/jdtls/plugins/org.eclipse.equinox.launcher_*.jar")[0],
            "-configuration", temp + "/config", "-data", temp + "/workspace",
        ], stdin=subprocess.PIPE, stdout=subprocess.PIPE)
        self.lock, self.answers, self.ready = threading.Lock(), {}, threading.Event()
        threading.Thread(target=self.read, daemon=True).start()

    def send(self, message):
        body = json.dumps({"jsonrpc": "2.0", **message}).encode()
        with self.lock:
            self.process.stdin.write(b"Content-Length: %d\r\n\r\n" % len(body) + body)
            self.process.stdin.flush()

    def ask(self, method, params):
        number = len(self.answers) + 1
        self.answers[number] = queue.Queue()
        self.send({"id": number, "method": method, "params": params})
        answer = self.answers[number].get(timeout=600)
        if "error" in answer:
            raise RuntimeError(f"{method}: {answer['error']}")
        return answer.get("result")

    def read(self):
        stream = self.process.stdout
        while line := stream.readline():
            length = 0
            while line.strip():
                if line.lower().startswith(b"content-length"):
                    length = int(line.split(b":")[1])
                line = stream.readline()
            message = json.loads(stream.read(length))
            if "method" in message:
                self.handle(message, message.get("params"))
            else:
                self.answers[message["id"]].put(message)

    def handle(self, message, params):
        method = message["method"]
        if method == "window/logMessage":
            print(params["message"], file=log, flush=True)
        elif method == "language/status" and params["type"] == "ServiceReady":
            self.ready.set()
        elif method == "workspace/notify" and params["command"] == "_gradle.onWillImporterConnect":
            threading.Thread(target=connect_build_server, args=params["arguments"], daemon=True).start()
        if "id" in message:
            result = [settings] * len(params["items"]) if method == "workspace/configuration" else None
            self.send({"id": message["id"], "result": result})


def look(server, main):
    text, uri = main.read_text(), main.as_uri()
    at = text.rindex(call + "(")
    position = {"line": text.count("\n", 0, at), "character": at - text.rfind("\n", 0, at) + 1}
    server.send({"method": "textDocument/didOpen", "params": {"textDocument": {"uri": uri, "languageId": "java", "version": 1, "text": text}}})
    found = server.ask("textDocument/definition", {"textDocument": {"uri": uri}, "position": position})
    if not found:
        return "red"
    shown = server.ask("java/classFileContents", {"uri": found[0]["uri"]})
    # Its decompiled code can look like the real sources, but says so at the top.
    if marker not in shown or shown.startswith("// Source code is decompiled"):
        return "no sources"
    return "sources (transformed)" if "// TRANSFORMED" in shown else "sources"


try:
    server = LanguageServer()
    folder = pathlib.Path(root).as_uri()
    server.ask("initialize", {
        "processId": os.getpid(), "rootUri": folder,
        "capabilities": {"workspace": {"configuration": True}, "textDocument": {"definition": {}}},
        "initializationOptions": {
            "bundles": glob.glob(home + "/vscode-gradle/extension/server/*.jar") if mode == "vscode" else [],
            "workspaceFolders": [folder], "settings": settings,
            "extendedClientCapabilities": {"classFileContentsSupport": True},
        },
    })
    server.send({"method": "initialized", "params": {}})
    if not server.ready.wait(600):
        raise RuntimeError("The import didn't finish")
    server.ask("java/buildWorkspace", False)
    mains = sorted(pathlib.Path(root).glob("*/src/main/java/mod/Main.java"))
    lines = [f"{main.relative_to(root).parts[0]}\t{look(server, main)}\n" for main in mains]
    pathlib.Path(out).write_text("".join(lines))
finally:
    for process in reversed(running):
        process.terminate()
        process.wait(30)
    shutil.rmtree(temp, ignore_errors=True)
