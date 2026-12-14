// Runs inside VS Code. Waits for the Java extension to import the open folder and build it, then follows one call in each
// project, like "Go to Definition", and says whether the code that opens is from the sources.
const vscode = require("vscode"), fs = require("fs"), path = require("path");

async function look(main) {
  const document = await vscode.workspace.openTextDocument(main);
  const at = document.positionAt(document.getText().lastIndexOf("hello(") + 1);
  const found = await vscode.commands.executeCommand("vscode.executeDefinitionProvider", document.uri, at);
  if (!found.length) return "red";
  const shown = (await vscode.workspace.openTextDocument(found[0].uri ?? found[0].targetUri)).getText();
  // Its decompiled code can look like the real sources, but says so at the top.
  if (!shown.includes("SOURCES_ATTACHED") || shown.startsWith("// Source code is decompiled")) return "no sources";
  return shown.includes("// TRANSFORMED") ? "sources (transformed)" : "sources";
}

exports.activate = () => {};

exports.run = async () => {
  const root = vscode.workspace.workspaceFolders[0].uri.fsPath;
  const java = await vscode.extensions.getExtension("redhat.java").activate();
  await java.serverReady();
  await vscode.commands.executeCommand("java.workspace.compile", false).then(undefined, () => {});
  await new Promise(done => setTimeout(done, 60000)); // It keeps working for a while after that.
  const lines = [];
  for (const name of fs.readdirSync(root).sort()) {
    const main = path.join(root, name, "src/main/java/mod/Main.java");
    if (fs.existsSync(main)) lines.push(`${name}\t${await look(main)}\n`);
  }
  fs.writeFileSync(process.env.CHECK_OUT, lines.join(""));
};
