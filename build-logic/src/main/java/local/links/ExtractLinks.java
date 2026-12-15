package local.links;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.InputFiles;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

@CacheableTask
public abstract class ExtractLinks extends DefaultTask {

    private record Occurrence(String path, int line, int column, String url) {
    }

    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract ConfigurableFileCollection getSources();

    @Internal
    abstract DirectoryProperty getRootDirectory();

    @OutputFile
    abstract RegularFileProperty getLinksFile();

    @OutputFile
    abstract RegularFileProperty getUrlsFile();

    @TaskAction
    void extract() {
        Path root = getRootDirectory().get().getAsFile().toPath();
        List<Occurrence> occurrences = new ArrayList<>();
        for (File file : getSources().getFiles()) {
            String path = root.relativize(file.toPath()).toString().replace(File.separatorChar, '/');
            String[] lines = Io.read(file).split("\n", -1);
            for (int index = 0; index < lines.length; index++) {
                for (Urls.Found found : Urls.find(lines[index])) {
                    occurrences.add(new Occurrence(path, index + 1, found.column(), found.url()));
                }
            }
        }
        occurrences.sort(Comparator.comparing(Occurrence::path)
                .thenComparingInt(Occurrence::line)
                .thenComparingInt(Occurrence::column));

        StringBuilder links = new StringBuilder();
        TreeSet<String> urls = new TreeSet<>();
        for (Occurrence occurrence : occurrences) {
            links.append(occurrence.path()).append(':').append(occurrence.line()).append(':')
                    .append(occurrence.column()).append('\t').append(occurrence.url()).append('\n');
            urls.add(Urls.withoutFragment(occurrence.url()));
        }
        StringBuilder unique = new StringBuilder();
        urls.forEach(url -> unique.append(url).append('\n'));
        Io.write(getLinksFile().get().getAsFile(), links.toString());
        Io.write(getUrlsFile().get().getAsFile(), unique.toString());
    }
}
