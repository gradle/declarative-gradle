package local.snippets;

import com.github.gradle.node.task.NodeTask;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.work.DisableCachingByDefault;

/** The task that runs the check of the pairs of the playground in Node.js, with the committed playground bundle. */
@DisableCachingByDefault(because = "It runs in a few seconds.")
public abstract class CheckPlaygroundSamples extends NodeTask {

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getBundle();

    /** The schema and the configuration of each pair, in the order of the pairs. */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getPairFiles();

    /** The committed effective definitions of the pairs that have one, which the check compares. */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getEffectiveFiles();

    @OutputFile
    public abstract RegularFileProperty getResultFile();
}
