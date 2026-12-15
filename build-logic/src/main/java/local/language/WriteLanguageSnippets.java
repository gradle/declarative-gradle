package local.language;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import local.common.Io;
import local.snippets.Excerpts;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.gradle.work.DisableCachingByDefault;

/**
 * The task that checks the runs of the examples, and writes the snippets of the language pages: the files of each run,
 * its excerpts, its messages and the effective definition of each configuration. It fails when the messages of a run
 * differ from its {@code messages.txt}, when a file is not canonical, and when a pair with the class
 * {@code xdl-playground} includes an example that the playground bundle cannot validate.
 */
@DisableCachingByDefault(because = "It runs in a few seconds.")
public abstract class WriteLanguageSnippets extends DefaultTask {

    private static final Pattern PLAYGROUND_PAIR = Pattern.compile("^\\s*<div class=\"[^\"]*\\bxdl-playground\\b[^\"]*\"");
    private static final Pattern DIV_OPEN = Pattern.compile("<div\\b");
    private static final Pattern DIV_CLOSE = Pattern.compile("</div>");
    private static final Pattern INCLUDE = Pattern.compile("^\\s*-{2}8<-{2}\\s+\"([^\"]+)\"");

    private record BundleResult(List<String> messages, Map<String, String> effective, List<String> notCanonical) {
    }

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getPlanFile();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public abstract RegularFileProperty getBundleResults();

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getJvmResults();

    /** The folder of the examples, whose files the task copies, and whose {@code messages.txt} it compares. */
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getSourcesDirectory();

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getPagesDirectory();

    /** The folder of the language pages, from the root of the repository, for the messages. */
    @Input
    public abstract Property<String> getPagesPath();

    /** The path that the pages include the snippets from, such as {@code language/}. */
    @Input
    public abstract Property<String> getIncludePrefix();

    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    @TaskAction
    void write() {
        Plan plan = Plan.read(getPlanFile().get().getAsFile());
        Map<String, BundleResult> bundle = new Gson().fromJson(Io.read(getBundleResults().get().getAsFile()),
                new TypeToken<Map<String, BundleResult>>() { }.getType());
        File jvm = getJvmResults().get().getAsFile();
        File output = getOutputDirectory().get().getAsFile();
        Io.clean(output);
        List<String> failures = new ArrayList<>();
        for (Plan.Run run : plan.runs()) {
            BundleResult result = bundle.get(run.id());
            File folder = new File(output, run.id());
            List<String> messages;
            Map<String, String> effective;
            if (run.tool().equals(Plan.BUNDLE)) {
                messages = result.messages();
                effective = result.effective();
            } else {
                File runFolder = new File(jvm, run.id());
                messages = Io.read(new File(runFolder, Plan.MESSAGES)).lines().toList();
                effective = run.files().stream()
                        .filter(file -> file.kind().equals("config") && file.layer() == null)
                        .map(file -> new File(runFolder, file.name() + ".effective.txt"))
                        .filter(File::isFile)
                        .collect(Collectors.toMap(file -> file.getName().replace(".effective.txt", ""), Io::read));
            }
            String actual = messages.stream().map(message -> message + "\n").collect(Collectors.joining());
            if (run.messages()) {
                String expected = Io.read(new File(run.expected()));
                if (!expected.equals(actual)) {
                    failures.add(run.source() + "/" + Plan.MESSAGES + " differs from the messages of the run:\n"
                            + indent(actual.isEmpty() ? "(no message)\n" : actual));
                }
                // Without its last newline, a block that includes several of these files shows no empty line between them.
                Io.write(new File(folder, Plan.MESSAGES), expected.stripTrailing());
            } else if (!actual.isEmpty()) {
                failures.add(run.source() + " gives messages, but its descriptor does not declare them:\n" + indent(actual));
            }
            if (!result.notCanonical().isEmpty()) {
                failures.add(run.source() + " has files that are not in the canonical format: "
                        + String.join(", ", result.notCanonical()));
            }
            Map<String, Plan.RunFile> files = run.files().stream().collect(Collectors.toMap(Plan.RunFile::name, Function.identity()));
            for (String name : run.copied()) {
                Io.write(new File(folder, name), Io.readBytes(new File(files.get(name).path())));
            }
            String descriptor = run.source() + "/" + Plan.DESCRIPTOR;
            run.excerpts().forEach((name, lines) -> Io.write(new File(folder, "excerpts/" + name),
                    Excerpts.cutText(Io.read(new File(files.get(name).path())), lines, name, descriptor)));
            effective.forEach((name, text) -> Io.write(new File(folder, name + ".effective.txt"), text));
            run.effectiveExcerpts().forEach((name, lines) -> {
                if (!effective.containsKey(name)) {
                    failures.add(run.source() + " has no effective definition of " + name + ", which its descriptor cuts.");
                } else {
                    Io.write(new File(folder, name + ".effective.excerpt.txt"),
                            Excerpts.cutText(effective.get(name), lines, "the effective definition of " + name, descriptor));
                }
            });
        }
        checkPlaygroundPairs(plan, failures);
        if (!failures.isEmpty()) {
            throw new GradleException("The examples of the language pages fail:\n" + String.join("\n", failures));
        }
    }

    private void checkPlaygroundPairs(Plan plan, List<String> failures) {
        Map<String, Plan.Run> runs = plan.runs().stream().collect(Collectors.toMap(Plan.Run::id, Function.identity()));
        String prefix = getIncludePrefix().get();
        for (String page : Io.relativeFiles(getPagesDirectory().get().getAsFile())) {
            if (!page.endsWith(".md")) {
                continue;
            }
            List<String> lines = Io.read(getPagesDirectory().get().file(page).getAsFile()).lines().toList();
            int depth = 0;
            int pairLine = 0;
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                if (depth == 0 && PLAYGROUND_PAIR.matcher(line).find()) {
                    pairLine = i + 1;
                }
                if (pairLine > 0) {
                    depth += count(DIV_OPEN, line) - count(DIV_CLOSE, line);
                    Matcher include = INCLUDE.matcher(line);
                    if (include.find() && include.group(1).startsWith(prefix)) {
                        String path = include.group(1).substring(prefix.length());
                        String id = path.substring(0, path.lastIndexOf('/')).replaceFirst("/excerpts$", "");
                        Plan.Run run = runs.get(id);
                        if (run != null && !run.tool().equals(Plan.BUNDLE)) {
                            String failure = getPagesPath().get() + "/" + page + ":" + pairLine + " has the class xdl-playground, but "
                                    + run.source() + " has several schema files or a layer, which the playground cannot validate.";
                            if (!failures.contains(failure)) {
                                failures.add(failure);
                            }
                        }
                    }
                    if (depth <= 0) {
                        depth = 0;
                        pairLine = 0;
                    }
                }
            }
        }
    }

    private static int count(Pattern pattern, String line) {
        Matcher matcher = pattern.matcher(line);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }

    private static String indent(String text) {
        return text.lines().map(line -> "    " + line).collect(Collectors.joining("\n"));
    }
}
