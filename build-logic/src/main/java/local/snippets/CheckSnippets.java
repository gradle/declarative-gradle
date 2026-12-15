package local.snippets;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.Directory;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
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
import java.util.TreeSet;
import org.gradle.work.DisableCachingByDefault;

/**
 * The task that compares the snippets of {@code build/snippets/} and the lock file with the committed files, and fails
 * with the list of the differences.
 */
@DisableCachingByDefault(because = "It compares files, which is faster than loading its outputs from the cache.")
abstract class CheckSnippets extends DefaultTask {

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

    @Internal
    abstract DirectoryProperty getGradleDirectory();

    @Internal
    abstract DirectoryProperty getAcmeDirectory();

    @Internal
    abstract DirectoryProperty getInitDirectory();

    /** The folder that holds the folder of each sample. */
    @Internal
    abstract DirectoryProperty getSnippetsDirectory();

    @Internal
    abstract RegularFileProperty getLockFile();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getGeneratedPlaygroundBundle();

    @Internal
    abstract RegularFileProperty getPlaygroundBundleFile();

    /** The path of the minified bundle, from the root of the repository, for the list of the differences. */
    @Internal
    abstract Property<String> getPlaygroundBundlePath();

    @OutputFile
    abstract RegularFileProperty getResultFile();

    public CheckSnippets() {
        doNotTrackState("It compares the build outputs with the committed snippets, which are not task inputs.");
    }

    @TaskAction
    void check() {
        List<String> differences = new ArrayList<>();
        compare(getGeneratedGradle(), getGradleDirectory(), "snippets/gradle", differences);
        compare(getGeneratedAcme(), getAcmeDirectory(), "snippets/acme", differences);
        compare(getGeneratedInit(), getInitDirectory(), "snippets/init", differences);
        for (String name : getSampleNames().get()) {
            compare(getGeneratedSamples().dir(name), getSnippetsDirectory().dir(name), "snippets/" + name, differences);
        }
        File lock = getLockFile().get().getAsFile();
        String expectedLock = Lock.text(
                GradleSources.read(getGradleSourcesFile().get().getAsFile()),
                AcmeSources.read(getAcmeSourcesFile().get().getAsFile()));
        if (!lock.isFile() || !Io.read(lock).equals(expectedLock)) {
            differences.add("differs: snippets/sources.properties");
        }
        File bundle = getPlaygroundBundleFile().get().getAsFile();
        if (!bundle.isFile()) {
            differences.add("missing: " + getPlaygroundBundlePath().get());
        } else if (!Arrays.equals(Io.readBytes(getGeneratedPlaygroundBundle().get().getAsFile()), Io.readBytes(bundle))) {
            differences.add("differs: " + getPlaygroundBundlePath().get());
        }
        if (!differences.isEmpty()) {
            throw new GradleException("The committed snippets differ from what updateSnippets writes:\n  "
                    + String.join("\n  ", differences) + "\nRun ./gradlew updateSnippets, and commit the result.");
        }
        Io.write(getResultFile().get().getAsFile(), "The committed snippets match.\n");
    }

    private static void compare(Provider<Directory> generated, Provider<Directory> committed, String name,
                                List<String> differences) {
        File generatedDir = generated.get().getAsFile();
        File committedDir = committed.get().getAsFile();
        TreeSet<String> paths = new TreeSet<>(Io.relativeFiles(generatedDir));
        paths.addAll(Io.relativeFiles(committedDir));
        for (String path : paths) {
            File expected = new File(generatedDir, path);
            File actual = new File(committedDir, path);
            if (!actual.isFile()) {
                differences.add("missing: " + name + "/" + path);
            } else if (!expected.isFile()) {
                differences.add("not written by updateSnippets: " + name + "/" + path);
            } else if (!Arrays.equals(Io.readBytes(expected), Io.readBytes(actual))) {
                differences.add("differs: " + name + "/" + path);
            }
        }
    }
}
