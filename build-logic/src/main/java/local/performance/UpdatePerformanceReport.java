package local.performance;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/** The task that copies the performance report, and the lock file with its commit and its path, into the repository. */
@DisableCachingByDefault(because = "It writes into the source tree.")
public abstract class UpdatePerformanceReport extends DefaultTask {

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getResolvedReport();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getResolvedSource();

    @OutputFile
    abstract RegularFileProperty getReportFile();

    @OutputFile
    abstract RegularFileProperty getLockFile();

    @TaskAction
    void update() {
        Io.write(getReportFile().get().getAsFile(), Io.readBytes(getResolvedReport().get().getAsFile()));
        Io.write(getLockFile().get().getAsFile(), Io.readBytes(getResolvedSource().get().getAsFile()));
    }
}
