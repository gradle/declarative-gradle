package local.language;

import com.github.gradle.node.task.NodeTask;

import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.work.DisableCachingByDefault;

/** The task that runs the examples of the language pages in the playground bundle, in Node.js, and checks their format. */
@DisableCachingByDefault(because = "It runs in a few seconds.")
public abstract class RunBundleExamples extends NodeTask {

    /** The folder that holds the playground bundle, which {@code :automation:snippets} builds. */
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract ConfigurableFileCollection getBundle();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getPlanFile();

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getSourcesDirectory();

    @OutputFile
    public abstract RegularFileProperty getResultFile();
}
