package local.snippets;

import local.common.Io;
import local.common.LocalPaths;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ProjectLayout;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;

import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.gradle.work.DisableCachingByDefault;

/**
 * The task that writes the Gradle installation of the snippets, which {@link DocumentedGradle} resolves, and the XDL
 * tools, into the file that other tasks read.
 */
@DisableCachingByDefault(because = "It reads a Gradle installation and local folders, which are not task inputs.")
abstract class ResolveGradleSources extends DefaultTask {

    private static final List<String> TOOLS = List.of("xdl-fmt", "xdl-gradle-sync", "xdl-lsp", "xdl-lsp-client");

    /** The text of a {@link DocumentedGradle.Resolved}. */
    @Input
    abstract Property<String> getDocumentedGradle();

    @Input
    @Optional
    abstract Property<String> getToolsOverride();

    @OutputFile
    abstract RegularFileProperty getSourcesFile();

    @Inject
    protected abstract ProjectLayout getLayout();

    public ResolveGradleSources() {
        doNotTrackState("It reads local folders, which are not task inputs.");
    }

    @TaskAction
    void resolve() {
        DocumentedGradle.Resolved gradle = DocumentedGradle.Resolved.parse(getDocumentedGradle().get());
        File installation = gradle.installation();
        File tools = getToolsOverride().isPresent()
                ? LocalPaths.existingDirectory(getLayout(), getToolsOverride().get(), "tools")
                : new File(installation, "tools");
        List<String> missing = TOOLS.stream()
                .map(tool -> "bin/" + tool)
                .filter(path -> !new File(tools, path).isFile())
                .toList();
        if (!missing.isEmpty()) {
            throw new GradleException("The XDL tools are not all in " + tools + ". Missing: " + String.join(", ", missing)
                    + ". Pass their folder with -Ptools.");
        }
        new GradleSources(gradle.version(), gradle.distributionUrl(),
                installation, Io.fingerprint(List.of(installation.toPath().resolve("lib"))),
                tools, Io.fingerprint(toolRoots(tools)))
                .write(getSourcesFile().get().getAsFile());
    }

    private static List<Path> toolRoots(File tools) {
        List<Path> roots = new ArrayList<>();
        roots.add(tools.toPath());
        Path bin = tools.toPath().resolve("bin");
        if (Files.isDirectory(bin)) {
            try (Stream<Path> files = Files.list(bin)) {
                for (Path file : files.filter(Files::isSymbolicLink).sorted().toList()) {
                    Path image = file.toRealPath().getParent().getParent();
                    if (image != null) {
                        roots.add(image);
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return roots;
    }
}
