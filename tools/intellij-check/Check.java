package check;

import com.intellij.ide.impl.OpenProjectTask;
import com.intellij.ide.impl.ProjectUtil;
import com.intellij.openapi.application.*;
import com.intellij.openapi.externalSystem.service.project.manage.ProjectDataImportListener;
import com.intellij.openapi.project.*;
import com.intellij.openapi.vfs.*;
import com.intellij.platform.backend.observation.Observation;
import com.intellij.psi.*;
import com.intellij.psi.util.PsiTreeUtil;
import java.nio.file.*;
import java.util.*;

/** Runs inside IntelliJ with no window: imports the repo as a Gradle project, then asks IntelliJ what it sees. */
public class Check implements ApplicationStarter {
    @Override public int getRequiredModality() { return NOT_IN_EDT; }
    @Override public boolean isHeadless() { return Boolean.getBoolean("java.awt.headless"); }

    @Override public void main(List<String> args) {
        int code = 1;
        try {
            run(Path.of(System.getProperty("check.root")), Path.of(System.getProperty("check.out")));
            code = 0;
        } catch (Throwable t) {
            t.printStackTrace();
        }
        System.exit(code);
    }

    static void run(Path root, Path out) throws Exception {
        String[] failed = {null};
        long start = System.nanoTime();
        // Prints what Gradle reported if the sync fails. check-errors.sh looks for it.
        com.intellij.openapi.externalSystem.service.notification.ExternalSystemProgressNotificationManager.getInstance().addNotificationListener(
            new com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskNotificationListener() {
                @Override public void onFailure(String path, com.intellij.openapi.externalSystem.model.task.ExternalSystemTaskId id, Exception e) {
                    System.out.println("Sync failed: " + String.valueOf(e).replace('\n', ' '));
                }
            });
        Project project = ProjectUtil.openOrImport(root, OpenProjectTask.build());
        if (project == null) throw new IllegalStateException("Project did not open");
        project.getMessageBus().connect().subscribe(ProjectDataImportListener.TOPIC, new ProjectDataImportListener() {
            @Override public void onImportFailed(String path, Throwable t) { failed[0] = String.valueOf(t); }
        });
        await(project);
        System.out.println("Import took " + (System.nanoTime() - start) / 1_000_000_000 + "s");
        if (failed[0] != null) throw new IllegalStateException("Import failed: " + failed[0]);
        int modules = com.intellij.openapi.module.ModuleManager.getInstance(project).getModules().length;
        if (modules < Integer.getInteger("check.modules", 10)) throw new IllegalStateException("Import looks incomplete: " + modules + " modules");
        ApplicationManager.getApplication().invokeAndWait(() -> VirtualFileManager.getInstance().syncRefresh());
        DumbService.getInstance(project).waitForSmartMode();

        if (Boolean.getBoolean("check.resync")) {
            Files.write(out, Resync.run(project, root));
            return;
        }
        if (System.getProperty("check.click") != null) {
            Files.write(out, Click.run(project, root));
            return;
        }
        var lines = new ArrayList<String>();
        try (var dirs = Files.list(root)) {
            for (Path dir : java.util.stream.Stream.concat(java.util.stream.Stream.of(root), dirs.sorted()).toList()) {
                Path main = dir.resolve("src/main/java/mod/Main.java");
                if (Files.exists(main)) lines.add(dir.getFileName() + "\t" + ReadAction.computeBlocking(() -> look(project, main)));
            }
        }
        Files.write(out, lines);
    }

    /** Waits for the import to finish. */
    static void await(Project project) throws Exception {
        kotlinx.coroutines.BuildersKt.runBlocking(kotlin.coroutines.EmptyCoroutineContext.INSTANCE,
            (scope, next) -> Observation.INSTANCE.awaitConfiguration(project, m -> { System.out.println(m); return kotlin.Unit.INSTANCE; }, next));
    }

    static String look(Project project, Path main) throws Exception {
        VirtualFile file = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(main);
        PsiFile psi = PsiManager.getInstance(project).findFile(file);
        // The same lookup as Ctrl+clicking hello.
        for (var call : PsiTreeUtil.findChildrenOfType(psi, PsiMethodCallExpression.class)) {
            if (!System.getProperty("check.call", "hello").equals(call.getMethodExpression().getReferenceName())) continue;
            PsiMethod method = call.resolveMethod();
            if (method == null) return "red";
            PsiFile shown = method.getNavigationElement().getContainingFile();
            String text = shown.getText();
            // Not in a jar: Minecraft is a source folder of the project.
            if (com.intellij.openapi.roots.ProjectFileIndex.getInstance(project).isInSourceContent(shown.getVirtualFile())) return "project code";
            if (!(shown instanceof PsiCompiledElement) && text.contains(System.getProperty("check.marker", "SOURCES_ATTACHED"))) return text.contains("// TRANSFORMED") ? "sources (transformed)" : "sources";
            // IntelliJ's own test for showing the one-click "Attach Sources" banner.
            var sameJar = Class.forName("com.intellij.codeInsight.daemon.impl.AttachSourcesNotificationProvider")
                .getDeclaredMethod("sourceFileIsInSameJar", VirtualFile.class);
            sameJar.setAccessible(true);
            VirtualFile classFile = method.getContainingFile().getVirtualFile();
            String result = (boolean) sameJar.invoke(null, classFile) ? "one click" : "no sources";
            return classFile.getPath().contains("-transformed.jar!") ? result + " (transformed)" : result;
        }
        return "call not found";
    }
}
