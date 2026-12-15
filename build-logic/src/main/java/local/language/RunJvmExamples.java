package local.language;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;
import org.gradle.workers.WorkQueue;
import org.gradle.workers.WorkerExecutor;

import javax.inject.Inject;

/**
 * The task that runs the examples that the playground bundle cannot validate, in a worker with the XDL libraries:
 * the examples with several schema files or with a layer. It writes a folder for each run.
 */
@DisableCachingByDefault(because = "It runs in a few seconds.")
public abstract class RunJvmExamples extends DefaultTask {

    @Classpath
    public abstract ConfigurableFileCollection getXdlClasspath();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getPlanFile();

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getSourcesDirectory();

    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    @Inject
    protected abstract WorkerExecutor getWorkerExecutor();

    @TaskAction
    void run() {
        Io.clean(getOutputDirectory().get().getAsFile());
        WorkQueue queue = getWorkerExecutor().classLoaderIsolation(spec -> spec.getClasspath().from(getXdlClasspath()));
        for (Plan.Run run : Plan.read(getPlanFile().get().getAsFile()).runs()) {
            if (!run.tool().equals(Plan.JVM)) {
                continue;
            }
            queue.submit(JvmExampleAction.class, parameters -> {
                for (Plan.RunFile file : run.files()) {
                    String entry = file.document() + "\n" + file.path();
                    if (file.kind().equals("schema")) {
                        parameters.getSchemas().add(entry);
                    } else if (file.layer() != null) {
                        parameters.getLayerFiles().add(file.layer() + "\n" + entry);
                    } else {
                        parameters.getConfigs().add(file.name() + "\n" + entry);
                    }
                }
                parameters.getOutputDirectory().set(getOutputDirectory().dir(run.id()));
            });
        }
    }
}
