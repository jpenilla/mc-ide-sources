import org.gradle.tooling.*;
import org.gradle.tooling.model.eclipse.*;
import java.io.File;
/** Prints the jar list Gradle gives Eclipse. Same model Buildship asks for. Does not run sync tasks unless --sync. */
public class EclipseView {
    public static void main(String[] a) throws Exception {
        boolean sync = a.length > 1 && a[1].equals("--sync");
        try (ProjectConnection c = GradleConnector.newConnector().forProjectDirectory(new File(a[0])).connect()) {
            if (sync) {
                c.action().projectsLoaded(new TellGradleToRunSyncTasks(), r -> {}).build().forTasks().run();
            }
            show(c.getModel(EclipseProject.class));
        }
    }
    static void show(EclipseProject p) {
        System.out.println("\n" + p.getName());
        for (var d : p.getProjectDependencies()) System.out.println("  project link -> " + d.getPath());
        for (var d : p.getClasspath()) System.out.println("  jar " + d.getFile().getName() + "  exists=" + d.getFile().exists()
            + "  sources=" + (d.getSource() == null ? "NONE" : d.getSource().getName() + " exists=" + d.getSource().exists()));
        for (var ch : p.getChildren()) show(ch);
    }
    public static class TellGradleToRunSyncTasks implements BuildAction<Void> {
        public Void execute(BuildController c) { c.getModel(RunEclipseSynchronizationTasks.class); return null; }
    }
}
