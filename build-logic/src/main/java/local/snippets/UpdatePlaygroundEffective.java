package local.snippets;

import com.github.gradle.node.task.NodeTask;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputFiles;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.work.DisableCachingByDefault;

/** The task that writes the effective definition of each pair that has an {@code effective} file, with the bundle. */
@DisableCachingByDefault(because = "It writes into the source tree.")
public abstract class UpdatePlaygroundEffective extends NodeTask {

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getBundle();

    /** The schema and the configuration of each pair, in the order of the pairs. */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getPairFiles();

    @OutputFiles
    public abstract ConfigurableFileCollection getEffectiveFiles();
}
