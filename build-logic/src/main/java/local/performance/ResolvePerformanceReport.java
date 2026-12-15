package local.performance;

import local.common.Io;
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
import org.gradle.work.DisableCachingByDefault;

/**
 * The task that takes the performance report out of the repository of the reports. To update, it takes the report of
 * the last date at the ref. To check, it takes the report that the lock file names.
 */
@DisableCachingByDefault(because = "It reads the repository of the reports from the network or from a local clone, which are not task inputs.")
public abstract class ResolvePerformanceReport extends DefaultTask {

    static final String REPORT = "report.json";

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

    @Input
    abstract Property<String> getResults();

    @Internal
    abstract RegularFileProperty getLockFile();

    @Internal
    abstract DirectoryProperty getCacheDirectory();

    @OutputFile
    abstract RegularFileProperty getReportFile();

    @OutputFile
    abstract RegularFileProperty getSourceFile();

    @Inject
    protected abstract ProjectLayout getLayout();

    @Inject
    protected abstract ExecOperations getExecOperations();

    public ResolvePerformanceReport() {
        doNotTrackState("It reads the repository of the reports, the lock file and local clones, which are not task inputs.");
    }

    @TaskAction
    void resolve() {
        Git git = new Git(getExecOperations());
        boolean offline = getOffline().get();
        File local = getRefOverride().isPresent() ? LocalPaths.resolve(getLayout(), getRefOverride().get()) : null;
        boolean localClone = local != null && local.isDirectory();
        File repository;
        ReportSource source;
        if (getUpdating().get()) {
            String commit;
            if (localClone) {
                repository = local;
                commit = git.text(repository, "rev-parse", "HEAD").trim();
            } else {
                repository = mirror(git, offline, true);
                String ref = getRefOverride().getOrElse(getRef().get());
                commit = git.text(repository, "rev-parse", ref + "^{commit}").trim();
            }
            source = new ReportSource(commit, lastReport(git, repository, commit));
        } else {
            if (getRefOverride().isPresent() && !localClone) {
                throw new GradleException("The check takes the commit of the report from "
                        + getLockFile().get().getAsFile() + ". -PperformanceRef with a ref applies to updateSnippets only.");
            }
            source = ReportSource.read(getLockFile().get().getAsFile());
            repository = localClone ? local : mirror(git, offline, false);
            if (!git.succeeds(repository, "cat-file", "-e", source.commit() + "^{commit}")) {
                if (offline || localClone) {
                    throw new GradleException("The commit " + source.commit() + " is not in " + repository + ".");
                }
                git.text(repository, "fetch", "--quiet", "--prune");
            }
            if (!git.succeeds(repository, "cat-file", "-e", source.commit() + ":" + source.report())) {
                throw new GradleException("The commit " + source.commit() + " of " + repository + " has no "
                        + source.report() + ".");
            }
        }
        Io.write(getReportFile().get().getAsFile(), git.bytes(repository, "show", source.commit() + ":" + source.report()));
        source.write(getSourceFile().get().getAsFile());
    }

    /** The path of the report in the folder of the last date, such as {@code 2026-12-07}, among the folders of the reports. */
    private String lastReport(Git git, File repository, String commit) {
        String results = getResults().get();
        String last = null;
        for (String path : git.text(repository, "ls-tree", "-r", "--name-only", commit, "--", results + "/").split("\n")) {
            // A report is one folder below the folder of the reports: <results>/<date>/report.json.
            String[] parts = path.substring(Math.min(path.length(), results.length() + 1)).split("/");
            if (parts.length == 2 && parts[1].equals(REPORT) && (last == null || path.compareTo(last) > 0)) {
                last = path;
            }
        }
        if (last == null) {
            throw new GradleException("The commit " + commit + " of " + repository + " has no " + results
                    + "/<date>/" + REPORT + ". Pass the branch or the local clone that holds the reports with -PperformanceRef.");
        }
        return last;
    }

    private File mirror(Git git, boolean offline, boolean update) {
        File repository = new File(getCacheDirectory().get().getAsFile(), "reports.git");
        if (!new File(repository, "HEAD").isFile()) {
            if (offline) {
                throw new GradleException("The repository of the reports is not in " + repository
                        + ", and the build runs offline. Pass a local clone with -PperformanceRef.");
            }
            git.text(null, "clone", "--quiet", "--mirror", getRepository().get(), repository.getAbsolutePath());
        } else if (update && !offline) {
            git.text(repository, "fetch", "--quiet", "--prune");
        }
        return repository;
    }
}
