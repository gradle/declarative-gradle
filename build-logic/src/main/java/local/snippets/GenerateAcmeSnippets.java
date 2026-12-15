package local.snippets;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.gradle.process.ExecOperations;

import javax.inject.Inject;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The task that writes the snippets of {@code snippets/acme/}, files and excerpts of Acme Store at the commit of the
 * snippets, the links to that commit on GitHub, and the commands that clone Acme Store at that commit.
 */
@CacheableTask
public abstract class GenerateAcmeSnippets extends DefaultTask {

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getAcmeSourcesFile();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getGradleSourcesFile();

    /** The result of {@link CheckAcme}: the snippets come only from a commit of Acme Store that configures with this Gradle. */
    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getAcmeCheckFile();

    @Input
    abstract Property<String> getRepository();

    @Input
    abstract Property<String> getCommitLink();

    @Input
    abstract Property<String> getArchiveLink();

    @Input
    abstract ListProperty<SnippetConfig.Entry> getFiles();

    @Input
    abstract ListProperty<SnippetConfig.Link> getLinks();

    @Input
    @Optional
    abstract Property<SnippetConfig.Tree> getTree();

    @OutputDirectory
    abstract DirectoryProperty getOutputDirectory();

    @Inject
    protected abstract ExecOperations getExecOperations();

    @TaskAction
    void generate() {
        AcmeSources acme = AcmeSources.read(getAcmeSourcesFile().get().getAsFile());
        GradleSources gradle = GradleSources.read(getGradleSourcesFile().get().getAsFile());
        Processes processes = new Processes(getExecOperations());
        File repository = acme.repository();
        String commit = acme.commit();
        String base = getRepository().get();
        File out = getOutputDirectory().get().getAsFile();
        Io.clean(out);
        StringBuilder links = new StringBuilder();
        String tag = acme.tag();
        String tree = tag.isEmpty() ? commit : tag;
        String archive = tag.isEmpty() ? commit : "refs/tags/" + tag;
        links.append('[').append(getCommitLink().get()).append("]: ").append(base).append("/tree/").append(tree).append('\n');
        links.append('[').append(getArchiveLink().get()).append("]: ").append(base).append("/archive/").append(archive).append(".zip\n");
        String folder = base.substring(base.lastIndexOf('/') + 1);
        Io.write(new File(out, "clone.sh"), "git clone " + base + ".git\n"
                + "cd " + folder + "\n"
                + "git checkout " + (tag.isEmpty() ? commit.substring(0, 12) : tag) + "\n");
        if (getTree().isPresent()) {
            writeTree(getTree().get(), processes, repository, commit, folder, out);
        }
        List<File> xdlFiles = new ArrayList<>();
        for (SnippetConfig.Entry entry : getFiles().get()) {
            String path = entry.path();
            String lines = entry.whole() ? "" : entry.lines();
            String link = entry.link() == null ? "" : entry.link();
            byte[] content = processes.bytes(repository, List.of("git", "show", commit + ":" + path));
            File target = new File(out, entry.target());
            String anchor = "";
            if (path.endsWith(".xdl") || path.endsWith(".xdls")) {
                xdlFiles.add(target);
            }
            if (lines.isEmpty()) {
                Io.write(target, content);
            } else {
                Excerpts.Excerpt excerpt = Excerpts.cut(new String(content, StandardCharsets.UTF_8), lines, path);
                Io.write(target, excerpt.text());
                anchor = excerpt.anchor();
            }
            if (!link.isEmpty()) {
                links.append('[').append(link).append("]: ").append(base).append("/blob/").append(commit).append('/')
                        .append(path).append(anchor).append('\n');
            }
        }
        for (SnippetConfig.Link link : getLinks().get()) {
            String type = processes.text(repository, List.of("git", "cat-file", "-t", commit + ":" + link.path())).trim();
            links.append('[').append(link.name()).append("]: ").append(base).append('/')
                    .append(type.equals("tree") ? "tree" : "blob").append('/').append(commit).append('/')
                    .append(link.path()).append('\n');
        }
        Io.write(new File(out, "links.md"), links.toString());
        XdlFormat.check(getExecOperations(), gradle.tools(), xdlFiles);
    }

    private void writeTree(SnippetConfig.Tree tree, Processes processes, File repository, String commit, String folder,
                           File out) {
        File clone = new File(getTemporaryDir(), folder);
        Io.clean(clone);
        try {
            String paths = processes.text(repository, List.of("git", "ls-tree", "-r", "-z", "--name-only", commit));
            for (String path : paths.split("\0")) {
                if (!path.isEmpty()) {
                    Io.write(new File(clone, path), "");
                }
            }
            File root = tree.root() == null ? clone : new File(clone, tree.root());
            Io.write(new File(out, tree.output()), FileTree.render(root, tree));
        } finally {
            Io.delete(clone);
        }
    }
}
