import java.io.File;
import java.nio.file.Files;
import java.util.*;
import org.eclipse.buildship.core.*;
import org.eclipse.core.resources.*;
import org.eclipse.core.runtime.*;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.equinox.app.*;
import org.eclipse.jdt.core.*;

/** Runs inside Eclipse with no window: imports the repo with Buildship, then asks Eclipse's Java tooling what it sees. */
public class Check implements IApplication {
    public Object start(IApplicationContext context) throws Exception {
        String[] args = (String[]) context.getArguments().get(IApplicationContext.APPLICATION_ARGS);
        File root = new File(System.getProperty("check.root"));
        java.nio.file.Path out = java.nio.file.Path.of(System.getProperty("check.out"));
        String gradle = System.getenv("GRADLE_INSTALLATION"); // set by check-patched-gradle.sh
        var config = BuildConfiguration.forRootProjectDirectory(root).overrideWorkspaceConfiguration(true)
            .gradleDistribution(gradle == null ? GradleDistribution.fromBuild() : GradleDistribution.forLocalInstallation(new File(gradle)))
            .gradleUserHome(new File(System.getenv("GRADLE_USER_HOME"))).build();
        long start = System.nanoTime();
        var build = GradleCore.getWorkspace().createBuild(config);
        var result = build.synchronize(new NullProgressMonitor());
        System.out.println("Import took " + (System.nanoTime() - start) / 1_000_000_000 + "s");
        if (!result.getStatus().isOK()) {
            System.err.println("Import failed: " + result.getStatus());
            if (result.getStatus().getException() != null) result.getStatus().getException().printStackTrace();
            return 1;
        }
        Job.getJobManager().join(ResourcesPlugin.FAMILY_AUTO_BUILD, null);
        if (Boolean.getBoolean("check.resync")) {
            Files.write(out, Resync.run(root, build));
            return 0;
        }
        var lines = new ArrayList<String>();
        var dirs = new ArrayList<File>(List.of(Objects.requireNonNull(root.listFiles())));
        dirs.add(root);
        for (File dir : dirs) {
            if (new File(dir, "src/main/java/mod").exists()) lines.add(dir.getName() + "\t" + look(dir.getName()));
        }
        Collections.sort(lines);
        Files.write(out, lines);
        ResourcesPlugin.getWorkspace().save(true, null);
        return 0;
    }

    static String look(String name) throws Exception {
        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(name);
        if (!project.exists()) return "project not imported";
        IJavaProject java = JavaCore.create(project);
        ICompilationUnit main = java.findType("mod.Main").getCompilationUnit();
        String call = System.getProperty("check.call", "hello");
        // The same lookup as pressing F3 on hello.
        IJavaElement[] found = main.codeSelect(main.getSource().lastIndexOf(call + "("), call.length());
        if (found.length == 0) return "red";
        IClassFile file = (IClassFile) found[0].getAncestor(IJavaElement.CLASS_FILE);
        // Not in a jar: Minecraft is a source folder of the project.
        ICompilationUnit unit = (ICompilationUnit) found[0].getAncestor(IJavaElement.COMPILATION_UNIT);
        if (unit != null && unit.getSource().contains(System.getProperty("check.marker", "SOURCES_ATTACHED"))) return "project code";
        String source = file == null ? null : file.getSource();
        if (source == null || !source.contains(System.getProperty("check.marker", "SOURCES_ATTACHED"))) return "no sources";
        return source.contains("// TRANSFORMED") ? "sources (transformed)" : "sources";
    }

    public void stop() {}
}
