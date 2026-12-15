package local.snippets;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.services.ServiceReference;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.process.ExecOperations;

import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * The task that writes the snippets of {@code snippets/init/}, from the builds that {@code gradle init} writes with the
 * Gradle installation of the snippets.
 */
@CacheableTask
public abstract class GenerateInitSnippets extends DefaultTask {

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
    abstract ListProperty<SnippetConfig.Entry> getFiles();

    @Input
    abstract ListProperty<SnippetConfig.Note> getTreeNotes();

    @Input
    abstract ListProperty<String> getTreeCollapsed();

    @Input
    abstract Property<String> getBuildDuration();

    @Input
    abstract ListProperty<SnippetConfig.Entry> getKotlinPluginFiles();

    /** The file of the starter build that the task changes, before it runs {@code :app:greet} again. */
    @Input
    @Optional
    abstract Property<String> getChangeFile();

    /** The start of the line of that file after which the task adds a line, without its indentation. */
    @Input
    @Optional
    abstract Property<String> getChangeAfter();

    /** The line that the task adds, without its indentation. */
    @Input
    @Optional
    abstract Property<String> getChangeLine();

    @OutputDirectory
    abstract DirectoryProperty getOutputDirectory();

    @Inject
    protected abstract ExecOperations getExecOperations();

    @TaskAction
    void generate() {
        GradleSources sources = GradleSources.read(getGradleSourcesFile().get().getAsFile());
        File out = getOutputDirectory().get().getAsFile();
        Io.clean(out);
        File work;
        // Deliberate: the builds are in a temporary folder outside this repository, and not under `build/`. Under
        // this repository, Gradle would treat the runs as a part of this build.
        try {
            work = Files.createTempDirectory("site-snippets-init").toFile();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        try {
            // `gradle init` names a build after its folder, and the pages show the names `greeting-demo` and
            // `greeting-plugin`.
            File starter = init(sources, new File(work, "basic/greeting-demo"), "basic");
            SnippetConfig.Tree tree = new SnippetConfig.Tree("starter-tree.txt", null, getTreeNotes().get(),
                    getTreeCollapsed().get(), List.of());
            Io.write(new File(out, tree.output()), FileTree.render(starter, tree));
            List<File> xdlFiles = new ArrayList<>();
            for (SnippetConfig.Entry entry : getFiles().get()) {
                File source = new File(starter, entry.path());
                if (!source.isFile()) {
                    throw new GradleException("gradle init wrote no " + entry.path() + ".");
                }
                String text = Io.read(source);
                File target = new File(out, "starter/" + entry.target());
                Io.write(target, entry.whole() ? text : Excerpts.cut(text, entry.lines(), entry.path()).text());
                if (entry.xdl()) {
                    xdlFiles.add(target);
                }
            }
            // The format check runs on the XDL files that the task writes, which the pages show.
            XdlFormat.check(getExecOperations(), sources.tools(), xdlFiles);
            String greeting = getToolingApi().get().run(sources.installation(), starter, getOffline().get(),
                    List.of(":app:greet", "-q"));
            Io.write(new File(out, "output/greet.txt"), greeting.strip() + "\n");
            String sync = new Processes(getExecOperations()).text(starter, List.of(
                    new File(sources.tools(), "bin/xdl-gradle-sync").getAbsolutePath(), "sync", ".",
                    "--gradle-installation", sources.installation().getAbsolutePath()));
            List<String> syncLines = sync.strip().lines().toList();
            if (syncLines.isEmpty()) {
                throw new GradleException("xdl-gradle-sync printed nothing.");
            }
            Io.write(new File(out, "output/sync.txt"), syncLines.getLast().strip() + "\n");
            if (getChangeFile().isPresent()) {
                change(sources, starter, out);
            }
            String buildLine = null;
            for (String type : List.of("java-gradle-plugin", "kotlin-gradle-plugin")) {
                File plugin = init(sources, new File(work, type + "/greeting-plugin"), type);
                if (type.equals("kotlin-gradle-plugin")) {
                    List<File> kotlinXdlFiles = new ArrayList<>();
                    for (SnippetConfig.Entry entry : getKotlinPluginFiles().get()) {
                        File source = new File(plugin, entry.path());
                        if (!source.isFile()) {
                            throw new GradleException("gradle init wrote no " + entry.path() + " in the Kotlin plugin project.");
                        }
                        String text = Io.read(source);
                        File target = new File(out, "kotlin-plugin/" + entry.target());
                        Io.write(target, entry.whole() ? text : Excerpts.cut(text, entry.lines(), entry.path()).text());
                        if (entry.xdl()) {
                            kotlinXdlFiles.add(target);
                        }
                    }
                    XdlFormat.check(getExecOperations(), sources.tools(), kotlinXdlFiles);
                }
                String output = getToolingApi().get().run(sources.installation(), plugin, getOffline().get(),
                        List.of("build"));
                if (!new File(plugin, "build/libs/greeting-plugin.jar").isFile()) {
                    throw new GradleException("The " + type + " build wrote no build/libs/greeting-plugin.jar.");
                }
                if (buildLine == null) {
                    buildLine = output.lines().filter(line -> line.startsWith("BUILD SUCCESSFUL")).findFirst()
                            .orElseThrow(() -> new GradleException("The " + type + " build printed no BUILD SUCCESSFUL line."));
                }
            }
            // The snippet shows a fixed duration, so that it does not change at each run.
            Io.write(new File(out, "output/plugin-build.txt"),
                    buildLine.replaceFirst(" in .*$", " in " + getBuildDuration().get()) + "\n");
        } finally {
            Io.delete(work);
        }
    }

    /** Adds the line of the change to its file, writes the changed excerpt, and runs {@code :app:greet} again. */
    private void change(GradleSources sources, File starter, File out) {
        String path = getChangeFile().get();
        SnippetConfig.Entry entry = getFiles().get().stream().filter(e -> e.path().equals(path)).findFirst()
                .orElseThrow(() -> new GradleException("The change of the starter build names " + path
                        + ", which is not in the files of the starter build."));
        File file = new File(starter, path);
        List<String> lines = new ArrayList<>(Io.read(file).lines().toList());
        int index = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).strip().startsWith(getChangeAfter().get())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new GradleException(path + " of the starter build has no line that starts with "
                    + getChangeAfter().get() + ".");
        }
        String before = lines.get(index);
        String indentation = before.substring(0, before.length() - before.stripLeading().length());
        lines.add(index + 1, indentation + getChangeLine().get());
        String text = String.join("\n", lines) + "\n";
        Io.write(file, text);
        File target = new File(out, "starter-changed/" + entry.target());
        Io.write(target, entry.whole() ? text : Excerpts.cut(text, entry.lines(), entry.path()).text());
        if (entry.xdl()) {
            XdlFormat.check(getExecOperations(), sources.tools(), List.of(target));
        }
        String greeting = getToolingApi().get().run(sources.installation(), starter, getOffline().get(),
                List.of(":app:greet", "-q"));
        Io.write(new File(out, "output/greet-changed.txt"), greeting.strip() + "\n");
    }

    private File init(GradleSources sources, File dir, String type) {
        if (!dir.mkdirs()) {
            throw new UncheckedIOException(new IOException("Cannot create " + dir));
        }
        getToolingApi().get().run(sources.installation(), dir, getOffline().get(),
                List.of("init", "--type", type, "--dsl", "xdl", "--use-defaults"));
        return dir;
    }
}
