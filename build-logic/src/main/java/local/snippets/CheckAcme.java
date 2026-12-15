package local.snippets;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.services.ServiceReference;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.process.ExecOperations;

import javax.inject.Inject;
import java.io.File;
import java.util.List;

/** The task that checks that Acme Store, at the commit of the snippets, configures with their Gradle installation. */
@CacheableTask
public abstract class CheckAcme extends DefaultTask {

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getGradleSourcesFile();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getAcmeSourcesFile();

    @Internal
    abstract Property<Boolean> getOffline();

    /** The vendor and the version of the Java that runs this build, which also runs the Gradle builds of this task. */
    @Input
    abstract Property<String> getJavaVersion();

    @ServiceReference("toolingApi")
    abstract Property<ToolingApi> getToolingApi();

    @OutputFile
    abstract RegularFileProperty getResultFile();

    @Inject
    protected abstract ExecOperations getExecOperations();

    @TaskAction
    void check() {
        GradleSources gradle = GradleSources.read(getGradleSourcesFile().get().getAsFile());
        AcmeSources acme = AcmeSources.read(getAcmeSourcesFile().get().getAsFile());
        Processes processes = new Processes(getExecOperations());
        File checkout = new File(getTemporaryDir(), "acme");
        Io.delete(checkout);
        processes.text(null, List.of("git", "clone", "--quiet", "--shared", "--no-checkout",
                acme.repository().getAbsolutePath(), checkout.getAbsolutePath()));
        processes.text(checkout, List.of("git", "checkout", "--quiet", "--detach", acme.commit()));
        getToolingApi().get().run(gradle.installation(), checkout, getOffline().get(), List.of("projects", "-q"));
        Io.write(getResultFile().get().getAsFile(),
                "Acme Store " + acme.commit() + " configures with Gradle " + gradle.version() + "\n");
    }
}
