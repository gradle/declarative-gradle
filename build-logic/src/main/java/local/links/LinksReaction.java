package local.links;

import local.common.SiteBuild;

import org.gradle.api.Project;
import org.gradle.api.file.Directory;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LinksReaction implements Reaction<Links, Project> {

    @Override
    public void on(Links data, Project project, ReactionScope scope) {
        project.getPluginManager().apply("base");
        TaskContainer tasks = project.getTasks();
        Directory root = project.getLayout().getSettingsDirectory();
        Provider<Directory> out = project.getLayout().getBuildDirectory().dir("links");

        TaskProvider<ExtractLinks> extractLinks = tasks.register("extractLinks", ExtractLinks.class, task -> {
            task.setGroup("verification");
            task.setDescription("Writes each URL of the site, with its locations.");
            task.getSources().from(project.fileTree(root.dir("docs"), files -> files.include("**/*.md")));
            task.getSources().from(project.fileTree(root.dir("snippets"), files -> files.exclude("gradle/wrapper/**", "performance/report.json")));
            task.getSources().from(project.fileTree(root.dir("overrides")));
            task.getSources().from(root.file("mkdocs.yml"));
            task.getRootDirectory().set(root);
            task.getLinksFile().set(out.map(dir -> dir.file("links.txt")));
            task.getUrlsFile().set(out.map(dir -> dir.file("urls.txt")));
            task.mustRunAfter(SiteBuild.UPDATE_TASKS.toArray());
        });

        Map<String, String> untilLaunch = new LinkedHashMap<>();
        for (PendingBase pending : data.untilLaunch().getOrElse(List.of())) {
            untilLaunch.put(pending.base().get(), pending.waitsOn().get());
        }
        TaskProvider<CheckExternalLinks> checkExternalLinks = tasks.register("checkExternalLinks",
                CheckExternalLinks.class, task -> {
                    task.setGroup("verification");
                    task.setDescription("Checks that each external URL of the site is allowed, and works.");
                    task.getUrlsFile().set(extractLinks.flatMap(ExtractLinks::getUrlsFile));
                    task.getLinksFile().set(extractLinks.flatMap(ExtractLinks::getLinksFile));
                    task.getAllowed().set(data.allowed());
                    task.getUnchecked().set(data.unchecked().orElse(List.of()));
                    task.getUntilLaunch().set(untilLaunch);
                    task.getOffline().set(project.getGradle().getStartParameter().isOffline());
                    task.getDay().set(project.getProviders().of(LinkCheckDay.class, spec -> {
                    }));
                    task.getReportFile().set(out.map(dir -> dir.file("report.txt")));
                });
        tasks.named("check").configure(task -> task.dependsOn(checkExternalLinks));
    }
}
