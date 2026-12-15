package local.snippets;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.services.ServiceReference;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.io.File;
import java.util.List;

/**
 * The task that writes the snippets of {@code snippets/gradle/}, which depend on the Gradle version, and the Gradle wrapper
 * of that version in {@code wrapper/}, which the zips of the samples hold.
 */
@CacheableTask
public abstract class GenerateGradleSnippets extends DefaultTask {

    private static final List<String> WRAPPER_FILES = List.of("gradlew", "gradlew.bat",
            "gradle/wrapper/gradle-wrapper.jar", "gradle/wrapper/gradle-wrapper.properties");

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getGradleSourcesFile();

    @Internal
    abstract Property<Boolean> getOffline();

    /** The vendor and the version of the Java that runs this build, which also runs the Gradle builds of this task. */
    @Input
    abstract Property<String> getJavaVersion();

    @ServiceReference("toolingApi")
    abstract Property<ToolingApi> getToolingApi();

    @Input
    abstract Property<String> getVersion();

    @Input
    abstract Property<String> getDistributionUrl();

    @OutputDirectory
    abstract DirectoryProperty getOutputDirectory();

    @TaskAction
    void generate() {
        String version = getVersion().get();
        String url = getDistributionUrl().get().isEmpty() ? Distributions.url(version) : getDistributionUrl().get();
        File out = getOutputDirectory().get().getAsFile();
        Io.clean(out);
        Io.write(new File(out, "version.txt"), version + "\n");
        Io.write(new File(out, "links.md"),
                "[gradle-release-notes]: " + Distributions.releaseNotes(version) + "\n"
                        + "[gradle-distribution]: " + url + "\n");
        // The zip unpacks to the version of the build receipt, which a branch snapshot gives without its branch.
        String folder = "gradle-" + Distributions.installedVersion(GradleSources.read(getGradleSourcesFile().get().getAsFile()).installation());
        Io.write(new File(out, "download.sh"),
                "curl -fLO " + url + "\n"
                        + "unzip -q gradle-" + version + "-bin.zip\n"
                        + "export PATH=\"$PWD/" + folder + "/bin:$PATH\"\n");
        Io.write(new File(out, "wrapper.properties"), "distributionUrl=" + url.replace(":", "\\:") + "\n");
        Io.write(new File(out, "wrapper.sh"), "./gradlew wrapper --gradle-version " + version + "\n");
        writeWrapper(url, new File(out, "wrapper"));
    }

    private void writeWrapper(String url, File target) {
        GradleSources sources = GradleSources.read(getGradleSourcesFile().get().getAsFile());
        File work = new File(getTemporaryDir(), "wrapper");
        Io.clean(work);
        try {
            Io.write(new File(work, "settings.gradle.xdl"), "settings {\n}\n");
            // A local installation has no distribution of its own, and the nightly of its version can be gone.
            boolean local = sources.distributionUrl().isEmpty();
            List<String> arguments = local
                    ? List.of("wrapper", "--gradle-distribution-url", url, "--no-validate-url")
                    : List.of("wrapper", "--gradle-distribution-url", url);
            getToolingApi().get().run(sources.installation(), work, getOffline().get(), arguments);
            for (String path : WRAPPER_FILES) {
                Io.write(new File(target, path), Io.readBytes(new File(work, path)));
            }
            if (local) {
                // --no-validate-url also writes its value into the properties, and the wrapper of the zips keeps the default.
                File properties = new File(target, "gradle/wrapper/gradle-wrapper.properties");
                Io.write(properties, Io.read(properties).replace("validateDistributionUrl=false", "validateDistributionUrl=true"));
            }
            new File(target, "gradlew").setExecutable(true, false);
        } finally {
            Io.delete(work);
        }
    }
}
