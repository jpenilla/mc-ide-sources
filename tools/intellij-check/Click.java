package check;

import com.intellij.openapi.application.*;
import com.intellij.openapi.externalSystem.importing.ImportSpecBuilder;
import com.intellij.openapi.externalSystem.model.ProjectSystemId;
import com.intellij.openapi.externalSystem.util.ExternalSystemUtil;
import com.intellij.openapi.project.*;
import com.intellij.openapi.roots.*;
import com.intellij.openapi.vfs.*;
import com.intellij.psi.*;
import com.intellij.psi.util.PsiTreeUtil;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Presses IntelliJ's own Attach Sources button, and checks if the sources stay after another sync and after a Minecraft update. */
class Click {
    static final List<String> NAMES = List.of("file", "variants");

    static List<String> run(Project project, Path root) throws Exception {
        var found = new LinkedHashMap<String, String>();
        look(project, root, found);
        for (String name : NAMES) press(project, main(root, name));
        look(project, root, found);
        sync(project, root);
        look(project, root, found);
        Path properties = root.resolve("gradle.properties");
        Files.writeString(properties, Files.readString(properties).replaceFirst("(?m)^minecraftVersion=.*", "minecraftVersion=" + System.getProperty("check.click")));
        sync(project, root);
        look(project, root, found);
        return found.entrySet().stream().map(e -> e.getKey() + e.getValue()).toList();
    }

    static Path main(Path root, String name) { return root.resolve(name).resolve("src/main/java/mod/Main.java"); }

    static void look(Project project, Path root, Map<String, String> found) throws Exception {
        for (String name : NAMES) found.merge(name, "\t" + ReadAction.computeBlocking(() -> Check.look(project, main(root, name))), String::concat);
    }

    static void sync(Project project, Path root) throws Exception {
        var synced = new CompletableFuture<Boolean>();
        ExternalSystemUtil.refreshProject(root.toString(), new ImportSpecBuilder(project, new ProjectSystemId("GRADLE"))
            .withCallback((java.util.function.Consumer<Boolean>) synced::complete));
        if (!synced.get(600, TimeUnit.SECONDS)) throw new IllegalStateException("A sync failed");
        Check.await(project);
        ApplicationManager.getApplication().invokeAndWait(() -> VirtualFileManager.getInstance().syncRefresh());
        // IntelliJ can take a moment to notice a changed jar.
        for (int i = 0; i < 3; i++) { Thread.sleep(6000); DumbService.getInstance(project).waitForSmartMode(); }
    }

    static void press(Project project, Path main) throws Exception {
        VirtualFile classFile = ReadAction.computeBlocking(() -> {
            PsiFile file = PsiManager.getInstance(project).findFile(LocalFileSystem.getInstance().refreshAndFindFileByNioFile(main));
            for (var call : PsiTreeUtil.findChildrenOfType(file, PsiMethodCallExpression.class)) {
                if (System.getProperty("check.call").equals(call.getMethodExpression().getReferenceName())) return call.resolveMethod().getContainingFile().getVirtualFile();
            }
            throw new IllegalStateException("Call not found");
        });
        var libraries = ReadAction.computeBlocking(() -> ProjectFileIndex.getInstance(project).getOrderEntriesForFile(classFile).stream()
            .filter(e -> e instanceof LibraryOrderEntry).map(e -> (LibraryOrderEntry) e).toList());
        var button = Class.forName("com.intellij.codeInsight.daemon.impl.AttachSourcesNotificationProvider$AttachJarAsSourcesAction");
        var create = button.getDeclaredConstructors()[0];
        create.setAccessible(true);
        Object action = create.newInstance(classFile);
        var perform = Arrays.stream(button.getDeclaredMethods())
            .filter(m -> m.getName().equals("perform") && m.getParameterCount() == 1 && !m.isBridge()).findFirst().orElseThrow();
        perform.setAccessible(true);
        ApplicationManager.getApplication().invokeAndWait(() -> {
            try { perform.invoke(action, libraries); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        });
        Thread.sleep(2000);
        DumbService.getInstance(project).waitForSmartMode();
    }
}
