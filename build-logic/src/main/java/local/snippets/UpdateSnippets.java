package local.snippets;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.FileSystemOperations;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputDirectories;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import javax.inject.Inject;
import org.gradle.work.DisableCachingByDefault;

/**
 * The task that copies the snippets of {@code build/snippets/} into {@code snippets/}, writes the lock file,
 * {@code snippets/sources.properties}, and copies the minified bundle of the playground into the site.
 */
@DisableCachingByDefault(because = "It writes into the source tree.")
public abstract class UpdateSnippets extends DefaultTask {

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract DirectoryProperty getGeneratedGradle();

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract DirectoryProperty getGeneratedAcme();

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract DirectoryProperty getGeneratedInit();

    /** The snippets of the samples, in one folder for each sample. */
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract DirectoryProperty getGeneratedSamples();

    @Input
    abstract ListProperty<String> getSampleNames();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getGradleSourcesFile();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getAcmeSourcesFile();

    @OutputDirectory
    abstract DirectoryProperty getGradleDirectory();

    @OutputDirectory
    abstract DirectoryProperty getAcmeDirectory();

    @OutputDirectory
    abstract DirectoryProperty getInitDirectory();

    /** The folder that holds the folder of each sample. */
    @Internal
    abstract DirectoryProperty getSnippetsDirectory();

    @OutputDirectories
    abstract ConfigurableFileCollection getSampleDirectories();

    @OutputFile
    abstract RegularFileProperty getLockFile();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getGeneratedPlaygroundBundle();

    @OutputFile
    abstract RegularFileProperty getPlaygroundBundleFile();

    @Inject
    protected abstract FileSystemOperations getFileSystemOperations();

    @TaskAction
    void update() {
        sync(getGeneratedGradle(), getGradleDirectory());
        sync(getGeneratedAcme(), getAcmeDirectory());
        sync(getGeneratedInit(), getInitDirectory());
        for (String name : getSampleNames().get()) {
            getFileSystemOperations().sync(spec -> {
                spec.from(getGeneratedSamples().dir(name));
                spec.into(getSnippetsDirectory().dir(name));
            });
        }
        Io.write(getPlaygroundBundleFile().get().getAsFile(), Io.readBytes(getGeneratedPlaygroundBundle().get().getAsFile()));
        Io.write(getLockFile().get().getAsFile(), Lock.text(
                GradleSources.read(getGradleSourcesFile().get().getAsFile()),
                AcmeSources.read(getAcmeSourcesFile().get().getAsFile())));
    }

    private void sync(DirectoryProperty from, DirectoryProperty into) {
        getFileSystemOperations().sync(spec -> {
            spec.from(from);
            spec.into(into);
        });
    }
}
