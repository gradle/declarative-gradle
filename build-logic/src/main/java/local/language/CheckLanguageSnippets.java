package local.language;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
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

/** The task that compares the snippets of the language pages with the committed ones, and fails with the differences. */
@DisableCachingByDefault(because = "It compares files, which is faster than loading its outputs from the cache.")
public abstract class CheckLanguageSnippets extends DefaultTask {

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getGeneratedDirectory();

    @Internal
    public abstract DirectoryProperty getCommittedDirectory();

    /** The folder of the committed snippets, from the root of the repository, for the messages. */
    @Input
    public abstract Property<String> getCommittedPath();

    @OutputFile
    public abstract RegularFileProperty getResultFile();

    public CheckLanguageSnippets() {
        doNotTrackState("It compares the build outputs with the committed snippets, which are not task inputs.");
    }

    @TaskAction
    void check() {
        File generated = getGeneratedDirectory().get().getAsFile();
        File committed = getCommittedDirectory().get().getAsFile();
        TreeSet<String> paths = new TreeSet<>(Io.relativeFiles(generated));
        paths.addAll(Io.relativeFiles(committed));
        List<String> differences = new ArrayList<>();
        for (String path : paths) {
            File expected = new File(generated, path);
            File actual = new File(committed, path);
            String name = getCommittedPath().get() + "/" + path;
            if (!actual.isFile()) {
                differences.add("missing: " + name);
            } else if (!expected.isFile()) {
                differences.add("not written by updateSnippets: " + name);
            } else if (!Arrays.equals(Io.readBytes(expected), Io.readBytes(actual))) {
                differences.add("differs: " + name);
            }
        }
        if (!differences.isEmpty()) {
            throw new GradleException("The committed snippets of the language pages differ from what updateSnippets writes:\n  "
                    + String.join("\n  ", differences) + "\nRun ./gradlew updateSnippets, and commit the result.");
        }
        Io.write(getResultFile().get().getAsFile(), "The committed snippets of the language pages match.\n");
    }
}
