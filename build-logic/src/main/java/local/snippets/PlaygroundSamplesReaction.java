package local.snippets;

import local.common.CopyResource;
import local.common.SiteBuild;

import com.github.gradle.node.NodeExtension;
import org.gradle.api.Project;
import org.gradle.api.file.Directory;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

import java.util.ArrayList;
import java.util.List;

/**
 * The reaction to the {@code playgroundSamples} block, which checks its pairs with the playground bundle in Node.js:
 * the playground samples, and the pairs of the pages that are not examples of the language pages. Its
 * {@code updateSnippets} task writes the effective definition of each pair that has an {@code effective} file, and
 * the check compares it. The script of both tasks is the resource {@code check-playground-samples.cjs}.
 */
public class PlaygroundSamplesReaction implements Reaction<PlaygroundSamples, Project> {

    @Override
    public void on(PlaygroundSamples data, Project project, ReactionScope scope) {
        project.getPluginManager().apply("base");
        project.getPluginManager().apply("com.github.node-gradle.node");
        NodeExtension node = project.getExtensions().getByType(NodeExtension.class);
        node.getDownload().set(true);
        node.getVersion().set(data.node());

        Directory root = project.getLayout().getSettingsDirectory();
        DirectoryProperty buildDir = project.getLayout().getBuildDirectory();
        TaskProvider<CopyResource> copyScript = project.getTasks().register("copyPlaygroundCheckScript",
                CopyResource.class, task -> {
                    task.getResource().set("/local/snippets/check-playground-samples.cjs");
                    task.getOutputFile().set(buildDir.file("playground/check-playground-samples.cjs"));
                });
        // For each pair, the script takes its schema, its configuration and its effective file, or "-" for none.
        List<String> pairArgs = new ArrayList<>();
        for (PlaygroundPair pair : data.pairs().get()) {
            pairArgs.add(pair.schema().get());
            pairArgs.add(pair.config().get());
            pairArgs.add(pair.effective().getOrElse("-"));
        }
        TaskProvider<UpdatePlaygroundEffective> updateSnippets = project.getTasks().register("updateSnippets",
                UpdatePlaygroundEffective.class, task -> {
                    task.setDescription("Writes the effective definition of each pair that has an effective file, with the playground bundle.");
                    task.getScript().set(copyScript.flatMap(CopyResource::getOutputFile));
                    task.getWorkingDir().set(root);
                    task.getBundle().set(root.file(data.bundle().get()));
                    for (PlaygroundPair pair : data.pairs().get()) {
                        task.getPairFiles().from(root.file(pair.schema().get()), root.file(pair.config().get()));
                        if (pair.effective().isPresent()) {
                            task.getEffectiveFiles().from(root.file(pair.effective().get()));
                        }
                    }
                    List<String> args = new ArrayList<>(List.of("update", data.bundle().get(), "-"));
                    args.addAll(pairArgs);
                    task.getArgs().set(args);
                    task.mustRunAfter(":automation:snippets:updateSnippets");
                });
        TaskProvider<CheckPlaygroundSamples> checkPlaygroundSamples = project.getTasks().register("checkPlaygroundSamples",
                CheckPlaygroundSamples.class, task -> {
                    task.setGroup("verification");
                    task.setDescription("Checks the playground samples, and the other pairs that the playground opens, with the playground bundle.");
                    task.getScript().set(copyScript.flatMap(CopyResource::getOutputFile));
                    task.getWorkingDir().set(root);
                    task.getBundle().set(root.file(data.bundle().get()));
                    for (PlaygroundPair pair : data.pairs().get()) {
                        task.getPairFiles().from(root.file(pair.schema().get()), root.file(pair.config().get()));
                        if (pair.effective().isPresent()) {
                            task.getEffectiveFiles().from(root.file(pair.effective().get()));
                        }
                    }
                    List<String> args = new ArrayList<>(List.of("check", data.bundle().get(),
                            buildDir.file("playground/check-playground-samples.txt").get().getAsFile().getAbsolutePath()));
                    args.addAll(pairArgs);
                    task.getResultFile().set(buildDir.file("playground/check-playground-samples.txt"));
                    task.getArgs().set(args);
                    task.mustRunAfter(SiteBuild.UPDATE_TASKS.toArray());
                });
        project.getTasks().named("check").configure(task -> task.dependsOn(checkPlaygroundSamples));
    }
}
