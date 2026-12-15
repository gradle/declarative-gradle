package local.snippets;

import local.common.LocalPaths;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.ProjectLayout;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;
import org.gradle.process.ExecOperations;

import javax.inject.Inject;
import java.io.File;
import java.util.List;
import java.util.Properties;
import org.gradle.work.DisableCachingByDefault;

/** The task that resolves the Acme Store commit of the snippets into the file that other tasks read. */
@DisableCachingByDefault(because = "It reads Acme Store from the network or from a local clone, which are not task inputs.")
abstract class ResolveAcmeSources extends DefaultTask {

    @Input
    abstract Property<Boolean> getUpdating();

    @Internal
    abstract Property<Boolean> getOffline();

    @Input
    abstract Property<String> getRepository();

    @Input
    abstract Property<String> getRef();

    @Input
    @Optional
    abstract Property<String> getRefOverride();

    @Internal
    abstract RegularFileProperty getLockFile();

    @Internal
    abstract DirectoryProperty getCacheDirectory();

    @OutputFile
    abstract RegularFileProperty getSourcesFile();

    @Inject
    protected abstract ProjectLayout getLayout();

    @Inject
    protected abstract ExecOperations getExecOperations();

    public ResolveAcmeSources() {
        doNotTrackState("It reads Acme Store, the lock file and local clones, which are not task inputs.");
    }

    @TaskAction
    void resolve() {
        Processes processes = new Processes(getExecOperations());
        boolean offline = getOffline().get();
        File local = getRefOverride().isPresent() ? LocalPaths.resolve(getLayout(), getRefOverride().get()) : null;
        boolean localClone = local != null && local.isDirectory();
        File repository;
        String commit;
        String tag;
        if (getUpdating().get()) {
            String ref = getRefOverride().getOrElse(getRef().get());
            if (localClone) {
                repository = local;
                commit = processes.text(repository, List.of("git", "rev-parse", "HEAD")).trim();
                ref = getRef().get();
            } else {
                repository = mirror(processes, offline, true);
                commit = processes.text(repository, List.of("git", "rev-parse", ref + "^{commit}")).trim();
            }
            tag = tagAt(processes, repository, ref, commit);
        } else {
            if (getRefOverride().isPresent() && !localClone) {
                throw new GradleException("The check takes the Acme Store commit from snippets/sources.properties. "
                        + "-PacmeRef with a ref applies to updateSnippets only.");
            }
            Properties lock = Lock.read(getLockFile().get().getAsFile());
            commit = lock.getProperty("acmeCommit");
            tag = lock.getProperty("acmeTag", "");
            repository = localClone ? local : mirror(processes, offline, false);
            if (!processes.succeeds(repository, List.of("git", "cat-file", "-e", commit + "^{commit}"))) {
                if (offline || localClone) {
                    throw new GradleException("The Acme Store commit " + commit + " is not in " + repository + ".");
                }
                processes.text(repository, List.of("git", "fetch", "--quiet", "--prune"));
            }
        }
        new AcmeSources(repository, commit, tag).write(getSourcesFile().get().getAsFile());
    }

    /** The tag {@code ref}, when the repository has it at {@code commit}, and else an empty string. */
    private static String tagAt(Processes processes, File repository, String ref, String commit) {
        String tagRef = "refs/tags/" + ref;
        if (!processes.succeeds(repository, List.of("git", "rev-parse", "--quiet", "--verify", tagRef))) {
            return "";
        }
        String tagged = processes.text(repository, List.of("git", "rev-parse", tagRef + "^{commit}")).trim();
        return tagged.equals(commit) ? ref : "";
    }

    private File mirror(Processes processes, boolean offline, boolean update) {
        File repository = new File(getCacheDirectory().get().getAsFile(), "acme.git");
        if (!new File(repository, "HEAD").isFile()) {
            if (offline) {
                throw new GradleException("Acme Store is not in " + repository + ", and the build runs offline. "
                        + "Pass a local clone with -PacmeRef.");
            }
            processes.text(null, List.of("git", "clone", "--quiet", "--mirror", getRepository().get(), repository.getAbsolutePath()));
        } else if (update && !offline) {
            processes.text(repository, List.of("git", "fetch", "--quiet", "--prune"));
        }
        return repository;
    }
}
