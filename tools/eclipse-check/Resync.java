import java.io.File;
import java.nio.file.*;
import java.util.*;
import org.eclipse.buildship.core.*;
import org.eclipse.core.resources.*;
import org.eclipse.core.runtime.*;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jdt.core.*;

/** Makes a private field public in every prototype, syncs again, and checks whether Eclipse shows it. */
class Resync {
    static final String FIELD = "MULTIPLY_DE_BRUIJN_BIT_POSITION";

    static List<String> run(File root, GradleBuild build) throws Exception {
        var lines = new TreeMap<String, String>();
        for (File dir : root.listFiles()) {
            if (new File(dir, "src/main/java/mod/Main.java").exists()) lines.put(dir.getName(), dir.getName() + "\t" + look(dir.getName()));
        }
        for (String name : lines.keySet()) {
            Files.writeString(root.toPath().resolve(name).resolve("src/main/resources/META-INF/accesstransformer.cfg"),
                "\npublic net.minecraft.util.Mth " + FIELD + "\n", StandardOpenOption.APPEND);
        }
        var result = build.synchronize(new NullProgressMonitor());
        if (!result.getStatus().isOK()) throw new IllegalStateException("The second sync failed: " + result.getStatus());
        Job.getJobManager().join(ResourcesPlugin.FAMILY_AUTO_BUILD, null);
        for (String name : lines.keySet()) lines.merge(name, "\t" + look(name), String::concat);
        return List.copyOf(lines.values());
    }

    static String look(String name) throws Exception {
        IType type = JavaCore.create(ResourcesPlugin.getWorkspace().getRoot().getProject(name)).findType("net.minecraft.util.Mth");
        if (type == null) return "red";
        String source = type.getClassFile().getSource();
        return (Flags.isPublic(type.getField(FIELD).getFlags()) ? "public" : "private") + ", "
            + (source == null ? "no sources" : source.lines().filter(l -> l.contains(" " + FIELD + " =")).map(l -> l.trim().split(" ")[0]).findFirst().orElse("?"));
    }
}
