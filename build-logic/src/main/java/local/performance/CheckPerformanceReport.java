package local.performance;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.gradle.work.DisableCachingByDefault;

/**
 * The task that compares the committed performance report and its lock file with the report at the commit of the lock
 * file, and fails with the list of the differences.
 */
@DisableCachingByDefault(because = "It compares files, which is faster than loading its outputs from the cache.")
public abstract class CheckPerformanceReport extends DefaultTask {

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getResolvedReport();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getResolvedSource();

    @Internal
    abstract RegularFileProperty getReportFile();

    @Internal
    abstract RegularFileProperty getLockFile();

    /** The folder of the two committed files, from the root of the repository, for the list of the differences. */
    @Internal
    abstract Property<String> getOutputPath();

    @OutputFile
    abstract RegularFileProperty getResultFile();

    public CheckPerformanceReport() {
        doNotTrackState("It compares the build outputs with the committed report, which is not a task input.");
    }

    @TaskAction
    void check() {
        List<String> differences = new ArrayList<>();
        compare(getResolvedReport(), getReportFile(), differences);
        compare(getResolvedSource(), getLockFile(), differences);
        if (!differences.isEmpty()) {
            throw new GradleException("The committed performance report differs from what updateSnippets writes:\n  "
                    + String.join("\n  ", differences) + "\nRun ./gradlew updateSnippets, and commit the result.");
        }
        Io.write(getResultFile().get().getAsFile(), "The committed performance report matches.\n");
    }

    private void compare(RegularFileProperty resolved, RegularFileProperty committed, List<String> differences) {
        File actual = committed.get().getAsFile();
        String name = getOutputPath().get() + "/" + actual.getName();
        if (!actual.isFile()) {
            differences.add("missing: " + name);
        } else if (!Arrays.equals(Io.readBytes(resolved.get().getAsFile()), Io.readBytes(actual))) {
            differences.add("differs: " + name);
        }
    }
}
