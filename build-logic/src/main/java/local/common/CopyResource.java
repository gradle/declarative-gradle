package local.common;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import org.gradle.work.DisableCachingByDefault;

/** The task that copies a resource of build-logic into a file, such as a script that another task runs. */
@DisableCachingByDefault(because = "It copies one file.")
public abstract class CopyResource extends DefaultTask {

    /** The absolute path of the resource, such as {@code /local/snippets/check-playground-samples.cjs}. */
    @Input
    public abstract Property<String> getResource();

    @OutputFile
    public abstract RegularFileProperty getOutputFile();

    @TaskAction
    void copy() {
        try (InputStream in = CopyResource.class.getResourceAsStream(getResource().get())) {
            if (in == null) {
                throw new GradleException("The plugin has no resource " + getResource().get() + ".");
            }
            Io.write(getOutputFile().get().getAsFile(), in.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
