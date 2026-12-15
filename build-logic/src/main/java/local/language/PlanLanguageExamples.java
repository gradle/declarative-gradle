package local.language;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

/** The task that reads the examples and their descriptors, and writes the {@link Plan} of their runs. */
@DisableCachingByDefault(because = "It runs in a few seconds.")
public abstract class PlanLanguageExamples extends DefaultTask {

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getSourcesDirectory();

    /** The folder of the examples, from the root of the repository, for the messages. */
    @Input
    public abstract Property<String> getSourcesPath();

    @OutputFile
    public abstract RegularFileProperty getPlanFile();

    @TaskAction
    void plan() {
        Plan.of(getSourcesDirectory().get().getAsFile(), getSourcesPath().get()).write(getPlanFile().get().getAsFile());
    }
}
