package local.performance;

import local.common.SiteBuild;

import org.gradle.api.Project;
import org.gradle.api.file.Directory;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.tasks.TaskContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

/**
 * The reaction to the {@code performanceReport} block, which registers the tasks that write and check the copy of the
 * performance report.
 */
public class PerformanceReaction implements Reaction<PerformanceReport, Project> {

    static final String LOCK = "source.properties";

    @Override
    public void on(PerformanceReport data, Project project, ReactionScope scope) {
        project.getPluginManager().apply("base");
        TaskContainer tasks = project.getTasks();
        Directory output = project.getLayout().getSettingsDirectory().dir(data.output().get());

        // Each task gets its own chain, as in local.snippets. The update chain takes the last report at the ref, and
        // the check chain takes the report of the lock file, so a new report does not make the check fail.
        TaskProvider<ResolvePerformanceReport> update = resolve(data, project, "ForUpdate", true);
        TaskProvider<ResolvePerformanceReport> check = resolve(data, project, "ForCheck", false);
        check.configure(task -> task.mustRunAfter(SiteBuild.UPDATE_TASKS.toArray()));

        tasks.register("updateSnippets", UpdatePerformanceReport.class, task -> {
            task.setGroup("documentation");
            task.setDescription("Writes the copy of the performance report, from which the site takes its performance numbers.");
            task.getResolvedReport().set(update.flatMap(ResolvePerformanceReport::getReportFile));
            task.getResolvedSource().set(update.flatMap(ResolvePerformanceReport::getSourceFile));
            task.getReportFile().set(output.file(ResolvePerformanceReport.REPORT));
            task.getLockFile().set(output.file(LOCK));
        });
        TaskProvider<CheckPerformanceReport> checkReport = tasks.register("checkPerformanceReport",
                CheckPerformanceReport.class, task -> {
                    task.setGroup("verification");
                    task.setDescription("Checks that the committed performance report matches the report at its commit.");
                    task.getResolvedReport().set(check.flatMap(ResolvePerformanceReport::getReportFile));
                    task.getResolvedSource().set(check.flatMap(ResolvePerformanceReport::getSourceFile));
                    task.getReportFile().set(output.file(ResolvePerformanceReport.REPORT));
                    task.getLockFile().set(output.file(LOCK));
                    task.getOutputPath().set(data.output());
                    task.getResultFile().set(project.getLayout().getBuildDirectory().file("performance/check/check-report.txt"));
                });
        tasks.named("check").configure(task -> task.dependsOn(checkReport));
    }

    private static TaskProvider<ResolvePerformanceReport> resolve(PerformanceReport data, Project project, String suffix,
                                                                  boolean updating) {
        ProviderFactory providers = project.getProviders();
        DirectoryProperty buildDir = project.getLayout().getBuildDirectory();
        String mode = updating ? "update" : "check";
        Directory output = project.getLayout().getSettingsDirectory().dir(data.output().get());
        return project.getTasks().register("resolvePerformanceReport" + suffix, ResolvePerformanceReport.class, task -> {
            task.getUpdating().set(updating);
            task.getOffline().set(project.getGradle().getStartParameter().isOffline());
            task.getRepository().set(data.repository());
            task.getRef().set(data.ref());
            task.getRefOverride().set(providers.gradleProperty("performanceRef"));
            task.getResults().set(data.results());
            task.getLockFile().set(output.file(LOCK));
            task.getCacheDirectory().set(buildDir.dir("performance/cache"));
            task.getReportFile().set(buildDir.file("performance/" + mode + "/" + ResolvePerformanceReport.REPORT));
            task.getSourceFile().set(buildDir.file("performance/" + mode + "/" + LOCK));
        });
    }
}
