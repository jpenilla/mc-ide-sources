package check;

import com.intellij.openapi.application.*;
import com.intellij.openapi.externalSystem.importing.ImportSpecBuilder;
import com.intellij.openapi.externalSystem.model.ProjectSystemId;
import com.intellij.openapi.externalSystem.util.ExternalSystemUtil;
import com.intellij.openapi.project.*;
import com.intellij.openapi.vfs.*;
import com.intellij.psi.*;
import com.intellij.psi.util.PsiTreeUtil;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Makes a private field public in every prototype, syncs again, and times how long IntelliJ takes to show it. */
class Resync {
    static final String FIELD = "MULTIPLY_DE_BRUIJN_BIT_POSITION";
    static final String BOTH_NEW = "public, public";
    static final int LIMIT = 60;

    static List<String> run(Project project, Path root) throws Exception {
        var mains = new TreeMap<String, Path>();
        try (var dirs = Files.list(root)) {
            for (Path dir : dirs.toList()) {
                Path main = dir.resolve("src/main/java/mod/Main.java");
                if (Files.exists(main)) mains.put(dir.getFileName().toString(), main);
            }
        }
        var before = new TreeMap<String, String>();
        for (var main : mains.entrySet()) before.put(main.getKey(), look(project, main.getValue()));

        for (String name : mains.keySet()) {
            Files.writeString(root.resolve(name).resolve("src/main/resources/META-INF/accesstransformer.cfg"),
                "\npublic net.minecraft.util.Mth " + FIELD + "\n", StandardOpenOption.APPEND);
        }
        ApplicationManager.getApplication().invokeAndWait(() -> VirtualFileManager.getInstance().syncRefresh());
        var synced = new CompletableFuture<Boolean>();
        ExternalSystemUtil.refreshProject(root.toString(), new ImportSpecBuilder(project, new ProjectSystemId("GRADLE"))
            .withCallback((java.util.function.Consumer<Boolean>) synced::complete));
        if (!synced.get(300, TimeUnit.SECONDS)) throw new IllegalStateException("The second sync failed");
        Check.await(project);

        long start = System.nanoTime();
        var after = new TreeMap<String, String>();
        while (true) {
            DumbService.getInstance(project).waitForSmartMode();
            long seconds = (System.nanoTime() - start) / 1_000_000_000;
            boolean done = true;
            for (var main : mains.entrySet()) {
                if (after.getOrDefault(main.getKey(), "").startsWith(BOTH_NEW)) continue;
                String now;
                try { now = look(project, main.getValue()); } catch (IndexNotReadyException e) { now = "indexing"; }
                after.put(main.getKey(), now + " after " + seconds + "s");
                done &= now.equals(BOTH_NEW);
            }
            if (done || seconds >= LIMIT) break;
            Thread.sleep(500);
        }
        return mains.keySet().stream().map(name -> name + "\t" + before.get(name) + "\t" + after.get(name)).toList();
    }

    static String look(Project project, Path main) throws Exception {
        return ReadAction.computeBlocking(() -> {
            PsiFile file = PsiManager.getInstance(project).findFile(LocalFileSystem.getInstance().refreshAndFindFileByNioFile(main));
            for (var call : PsiTreeUtil.findChildrenOfType(file, PsiMethodCallExpression.class)) {
                if (!System.getProperty("check.call").equals(call.getMethodExpression().getReferenceName())) continue;
                PsiMethod method = call.resolveMethod();
                if (method == null) return "red";
                PsiFile shown = method.getNavigationElement().getContainingFile();
                String source = shown.getText();
                if (shown instanceof PsiCompiledElement) {
                    // With one merged jar, reads what one click would attach.
                    VirtualFile beside = method.getContainingFile().getVirtualFile().getParent().findChild("Mth.java");
                    source = beside == null ? "" : VfsUtilCore.loadText(beside);
                }
                PsiField field = method.getContainingClass().findFieldByName(FIELD, false);
                return (field.hasModifierProperty(PsiModifier.PUBLIC) ? "public" : "private") + ", "
                    + source.lines().filter(l -> l.contains(" " + FIELD + " =")).map(l -> l.trim().split(" ")[0]).findFirst().orElse("no sources");
            }
            return "call not found";
        });
    }
}
