package local.snippets;

import local.common.SiteBuild;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Classpath;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.process.ExecOperations;

import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The task that takes the plain bundle of the playground out of the zip of gradle/xdl, and minifies it with Closure
 * into the bundle that the site serves.
 */
@CacheableTask
public abstract class GeneratePlaygroundBundle extends DefaultTask {

    static final String MODULE = "org.gradle.xdl:xdl-playground-app-bundle";
    static final String USAGE = "xdl-playground-app-bundle";
    static final String BUNDLE = SiteBuild.PLAYGROUND_BUNDLE;

    /** The zip of {@code org.gradle.xdl:xdl-playground-app-bundle}. */
    @InputFiles
    @PathSensitive(PathSensitivity.NONE)
    abstract ConfigurableFileCollection getBundleArchive();

    @Classpath
    abstract ConfigurableFileCollection getClosureClasspath();

    @OutputFile
    abstract RegularFileProperty getOutputFile();

    @Inject
    protected abstract ExecOperations getExecOperations();

    @TaskAction
    void generate() {
        File plain = new File(getTemporaryDir(), BUNDLE);
        File archive = getBundleArchive().getSingleFile();
        try (ZipFile zip = new ZipFile(archive)) {
            ZipEntry entry = zip.getEntry(BUNDLE);
            if (entry == null) {
                throw new GradleException(archive + " holds no " + BUNDLE + ".");
            }
            try (InputStream in = zip.getInputStream(entry)) {
                Files.copy(in, plain.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        File output = getOutputFile().get().getAsFile();
        output.getParentFile().mkdirs();
        getExecOperations().javaexec(spec -> {
            spec.classpath(getClosureClasspath());
            spec.getMainClass().set("com.google.javascript.jscomp.CommandLineRunner");
            spec.args(List.of("--compilation_level", "SIMPLE", "--warning_level", "QUIET",
                    "--js", plain.getAbsolutePath(), "--js_output_file", output.getAbsolutePath()));
        });
    }
}
