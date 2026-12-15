package local.snippets;

import local.common.Io;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.FileSystemOperations;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.services.ServiceReference;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Internal;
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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The task that writes the snippets of each sample of {@code samples/}, from the sample and from its runs, into a
 * folder of the sample's name.
 */
@CacheableTask
public abstract class GenerateSampleSnippets extends DefaultTask {

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getGradleSourcesFile();

    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    abstract DirectoryProperty getSamplesDirectory();

    @Input
    abstract ListProperty<SnippetConfig.Sample> getSamples();

    @Internal
    abstract Property<Boolean> getOffline();

    /** The vendor and the version of the Java that runs this build, which also runs the Gradle builds of this task. */
    @Input
    abstract Property<String> getJavaVersion();

    @ServiceReference("toolingApi")
    abstract Property<ToolingApi> getToolingApi();

    @OutputDirectory
    abstract DirectoryProperty getOutputDirectory();

    @Inject
    protected abstract ExecOperations getExecOperations();

    @Inject
    protected abstract FileSystemOperations getFileSystemOperations();

    @TaskAction
    void generate() {
        GradleSources gradle = GradleSources.read(getGradleSourcesFile().get().getAsFile());
        File outputs = getOutputDirectory().get().getAsFile();
        Io.clean(outputs);
        File work = new File(getTemporaryDir(), "work");
        Io.clean(work);
        List<File> xdlFiles = new ArrayList<>();
        try {
            for (SnippetConfig.Sample sample : getSamples().get()) {
                xdlFiles.addAll(generate(sample, gradle, new File(work, sample.name()), new File(outputs, sample.name())));
            }
            XdlFormat.check(getExecOperations(), gradle.tools(), xdlFiles);
        } finally {
            Io.delete(work);
        }
    }

    private List<File> generate(SnippetConfig.Sample sample, GradleSources gradle, File work, File out) {
        List<File> xdlFiles = new ArrayList<>();
        File build = copySample(sample, new File(work, sample.buildFolder()));
        for (SnippetConfig.Entry entry : sample.files()) {
            xdlFiles.addAll(copy(sample, new File(build, entry.path()), entry, new File(out, entry.target())));
        }
        String output = getToolingApi().get().run(gradle.installation(), build, getOffline().get(), sample.command());
        if (sample.output() != null) {
            Io.write(new File(out, sample.output().path()), sampleOutput(output, sample));
        }
        for (SnippetConfig.Entry entry : orEmpty(sample.generated())) {
            File source = new File(build, entry.path());
            if (!source.isFile()) {
                throw new GradleException("The run of the sample " + sample.name() + " generated no " + entry.path() + ".");
            }
            xdlFiles.addAll(copy(sample, source, entry, new File(out, entry.target())));
        }
        for (SnippetConfig.Tree tree : orEmpty(sample.trees())) {
            File root = tree.root() == null ? build : new File(build, tree.root());
            Io.write(new File(out, tree.output()), FileTree.render(root, tree));
        }
        if (!orEmpty(sample.effective()).isEmpty() || !orEmpty(sample.synced()).isEmpty()) {
            sync(gradle, build);
        }
        if (!orEmpty(sample.effective()).isEmpty()) {
            writeEffective(sample.effective(), gradle, build, out);
        }
        for (SnippetConfig.Entry entry : orEmpty(sample.synced())) {
            File source = new File(build, entry.path());
            if (!source.isFile()) {
                throw new GradleException("The sync of the sample " + sample.name() + " wrote no " + entry.path() + ".");
            }
            xdlFiles.addAll(copy(sample, source, entry, new File(out, entry.target())));
        }
        for (SnippetConfig.Variant variant : orEmpty(sample.variants())) {
            File variantBuild = new File(work, "variant-" + variant.name() + "/" + sample.buildFolder());
            xdlFiles.addAll(writeVariant(sample, variant, gradle, variantBuild, out));
        }
        if (!orEmpty(sample.toolRuns()).isEmpty()) {
            File copy = copySample(sample, new File(work, "tool-runs/" + sample.buildFolder()));
            Path runtime = runtimeFolder();
            try {
                for (SnippetConfig.Run run : sample.toolRuns()) {
                    writeToolRun(sample, run, gradle, copy, toolEnvironment(gradle, runtime), out);
                }
            } finally {
                stopServers(runtime);
            }
        }
        List<String> zips = orEmpty(sample.variants()).stream().filter(SnippetConfig.Variant::zip)
                .map(SnippetConfig.Variant::name).toList();
        if (!zips.isEmpty()) {
            Io.write(new File(out, "variant-zips.txt"), String.join("\n", zips) + "\n");
        }
        return xdlFiles;
    }

    private File copySample(SnippetConfig.Sample sample, File target) {
        File source = new File(getSamplesDirectory().get().getAsFile(), sample.name());
        if (!source.isDirectory()) {
            throw new GradleException("The sample " + sample.name() + " has no folder " + source + ".");
        }
        getFileSystemOperations().copy(spec -> {
            spec.from(source);
            spec.into(target);
            spec.exclude("**/build/**", "**/.gradle/**");
        });
        return target;
    }

    private static List<File> copy(SnippetConfig.Sample sample, File source, SnippetConfig.Entry entry, File target) {
        if (!source.isFile()) {
            throw new GradleException("The sample " + sample.name() + " has no " + entry.path() + ".");
        }
        String text = Io.read(source);
        Io.write(target, entry.whole() ? text : Excerpts.cut(text, entry.lines(), entry.path()).text());
        return entry.xdl() ? List.of(target) : List.of();
    }

    private void writeToolRun(SnippetConfig.Sample sample, SnippetConfig.Run run, GradleSources gradle, File build,
                              Map<String, String> environment, File out) {
        List<String> command = new ArrayList<>(run.command().stream()
                .map(argument -> argument.replace("$PWD", build.getAbsolutePath())).toList());
        command.set(0, new File(gradle.tools(), "bin/" + command.getFirst()).getAbsolutePath());
        boolean ownTools = gradle.tools().equals(new File(gradle.installation(), "tools"));
        if (!ownTools && run.command().size() > 1 && run.command().getFirst().equals("xdl-gradle-sync")
                && run.command().get(1).equals("sync")) {
            command.addAll(List.of("--gradle-installation", gradle.installation().getAbsolutePath()));
        }
        Processes.Streams result = new Processes(getExecOperations()).streams(build, command, environment, run.stdin());
        String shown = String.join(" ", run.command());
        if (result.exitValue() != run.exit()) {
            throw new GradleException("In the sample " + sample.name() + ", " + shown + " exits with " + result.exitValue()
                    + ", but the snippet shows that it exits with " + run.exit() + ":\n" + result.out() + result.err());
        }
        if (run.output() != null) {
            String text = switch (run.stream()) {
                case "stdout" -> result.out();
                case "stderr" -> result.err();
                default -> throw new GradleException("The run " + shown + " of the sample " + sample.name()
                        + " has the stream " + run.stream() + ", which is neither stdout nor stderr.");
            };
            if (!run.segments().isEmpty()) {
                text = segments(text, run.segments(), "the run " + shown + " of the sample " + sample.name());
            }
            Io.write(new File(out, run.output()),
                    text.replace(gradle.version(), "<version>").replace(gradle.moduleVersion(), "<version>"));
        }
    }

    private void sync(GradleSources gradle, File build) {
        new Processes(getExecOperations()).text(build, List.of(new File(gradle.tools(), "bin/xdl-gradle-sync").getAbsolutePath(),
                "sync", ".", "--gradle-installation", gradle.installation().getAbsolutePath()));
    }

    private void writeEffective(List<SnippetConfig.Effective> outputs, GradleSources gradle, File build, File out) {
        Processes processes = new Processes(getExecOperations());
        Path runtime = runtimeFolder();
        Map<String, String> environment = toolEnvironment(gradle, runtime);
        Gson pretty = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        try {
            for (SnippetConfig.Effective effective : outputs) {
                Processes.Result result = processes.run(build, List.of(
                        new File(gradle.tools(), "bin/xdl-lsp-client").getAbsolutePath(), "effective",
                        "--root", build.getAbsolutePath(), new File(build, effective.file()).getAbsolutePath()), environment);
                if (result.exitValue() != 0) {
                    throw new GradleException("xdl-lsp-client effective failed on " + effective.file() + ":\n" + result.output());
                }
                JsonObject property = find(JsonParser.parseString(result.output()), effective.property());
                if (property == null) {
                    throw new GradleException("xdl-lsp-client effective printed no property '" + effective.property()
                            + "' for " + effective.file() + ".");
                }
                Io.write(new File(out, effective.output()), withBuildDir(pretty.toJson(property), build) + "\n");
            }
        } finally {
            stopServers(runtime);
        }
    }

    private static JsonObject find(JsonElement element, String name) {
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            JsonElement value = object.get("name");
            if (value != null && value.isJsonPrimitive() && value.getAsString().equals(name)) {
                return object;
            }
            for (Map.Entry<String, JsonElement> member : object.entrySet()) {
                JsonObject found = find(member.getValue(), name);
                if (found != null) {
                    return found;
                }
            }
        } else if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                JsonObject found = find(item, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static Path runtimeFolder() {
        // Deliberate: the runtime folder is under `/tmp`, and not under `build/`. `xdl-lsp-client` opens a Unix socket
        // in it. A socket path has at most 104 bytes on macOS and 108 on Linux, which a path under `build/` can exceed.
        try {
            return Files.createTempDirectory(Path.of("/tmp"), "xdl-snip");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, String> toolEnvironment(GradleSources gradle, Path runtime) {
        Map<String, String> environment = new LinkedHashMap<>();
        environment.put("XDG_RUNTIME_DIR", runtime.toString());
        environment.put("PATH", new File(gradle.tools(), "bin").getAbsolutePath() + File.pathSeparator + System.getenv("PATH"));
        return environment;
    }

    private static void stopServers(Path runtime) {
        try (Stream<Path> files = Files.list(runtime)) {
            for (Path pidFile : files.filter(file -> file.toString().endsWith(".pid")).toList()) {
                long pid = Long.parseLong(Files.readString(pidFile).trim());
                ProcessHandle.of(pid).ifPresent(process -> {
                    process.destroy();
                    try {
                        process.onExit().get(10, TimeUnit.SECONDS);
                    } catch (Exception e) {
                        process.destroyForcibly();
                    }
                });
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            Io.delete(runtime.toFile());
        }
    }

    private List<File> writeVariant(SnippetConfig.Sample sample, SnippetConfig.Variant variant, GradleSources gradle,
                                    File build, File out) {
        copySample(sample, build);
        List<String> steps = new ArrayList<>();
        File variantDir = null;
        for (SnippetConfig.Variant step : chain(sample, variant)) {
            variantDir = new File(getSamplesDirectory().get().getAsFile(), sample.name() + "-variants/" + step.name());
            if (!variantDir.isDirectory()) {
                throw new GradleException("The variant " + step.name() + " has no folder " + variantDir + ".");
            }
            for (String path : step.removes()) {
                File removed = new File(build, path);
                if (!removed.exists()) {
                    throw new GradleException("The variant " + step.name() + " removes " + path + ", which the build "
                            + "that it starts from does not have.");
                }
                Io.delete(removed);
                steps.add("remove " + path);
            }
            File from = variantDir;
            getFileSystemOperations().copy(spec -> {
                spec.from(from);
                spec.into(build);
            });
            steps.add("add " + step.name());
        }
        if (variant.zip()) {
            Io.write(new File(out, "variants/" + variant.name() + "/zip.txt"), String.join("\n", steps) + "\n");
        }
        List<String> command = new ArrayList<>();
        command.add(new File(gradle.installation(), "bin/gradle").getAbsolutePath());
        command.add("--no-daemon");
        if (getOffline().get()) {
            command.add("--offline");
        }
        command.addAll(variant.command());
        Map<String, String> environment = Map.of("JAVA_HOME", System.getProperty("java.home"));
        Processes.Result result = new Processes(getExecOperations()).run(build, command, environment);
        boolean failed = result.exitValue() != 0;
        if (failed != variant.fails()) {
            throw new GradleException("The variant " + variant.name() + " " + (failed ? "fails" : "succeeds")
                    + ", but the snippet shows that it " + (variant.fails() ? "fails" : "succeeds") + ":\n" + result.output());
        }
        String output = withBuildDir(segments(result.output(), variant.output(), "the variant " + variant.name()), build);
        Io.write(new File(out, "variants/" + variant.name() + "/output.txt"), output);
        List<File> xdlFiles = new ArrayList<>();
        for (SnippetConfig.Entry entry : variant.files()) {
            xdlFiles.addAll(copy(sample, new File(variantDir, entry.path()), entry,
                    new File(out, "variants/" + variant.name() + "/" + entry.target())));
        }
        return xdlFiles;
    }

    private static List<SnippetConfig.Variant> chain(SnippetConfig.Sample sample, SnippetConfig.Variant variant) {
        Map<String, SnippetConfig.Variant> variants = sample.variants().stream()
                .collect(Collectors.toMap(SnippetConfig.Variant::name, v -> v));
        List<SnippetConfig.Variant> chain = new ArrayList<>();
        for (SnippetConfig.Variant step = variant; step != null; ) {
            if (chain.contains(step)) {
                throw new GradleException("The variant " + variant.name() + " builds on itself, through " + step.name() + ".");
            }
            chain.addFirst(step);
            if (step.base() != null && !variants.containsKey(step.base())) {
                throw new GradleException("The variant " + step.name() + " builds on " + step.base()
                        + ", which the sample " + sample.name() + " does not have.");
            }
            step = step.base() == null ? null : variants.get(step.base());
        }
        return chain;
    }

    private static String sampleOutput(String output, SnippetConfig.Sample sample) {
        SnippetConfig.Output config = sample.output();
        String text = config.segments().isEmpty()
                ? output.strip() + "\n"
                : segments(output, config.segments(), "the sample " + sample.name());
        if (config.buildDuration() == null) {
            return text;
        }
        return text.lines()
                .map(line -> line.startsWith("BUILD SUCCESSFUL") ? line.replaceFirst(" in .*$", " in " + config.buildDuration()) : line)
                .collect(Collectors.joining("\n", "", "\n"));
    }

    private static String segments(String output, List<SnippetConfig.Segment> segments, String source) {
        List<String> lines = output.lines().toList();
        List<String> parts = new ArrayList<>();
        for (SnippetConfig.Segment segment : segments) {
            int start = -1;
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).strip().startsWith(segment.from())) {
                    start = i;
                    break;
                }
            }
            if (start < 0) {
                throw new GradleException("The output of " + source + " has no line that starts with '"
                        + segment.from() + "' after its indentation:\n" + output);
            }
            int end = start + 1;
            if (segment.until() != null) {
                while (end < lines.size() && !lines.get(end).strip().startsWith(segment.until())) {
                    end++;
                }
            }
            List<String> kept = new ArrayList<>(lines.subList(start, end));
            while (!kept.isEmpty() && kept.getLast().isBlank()) {
                kept.removeLast();
            }
            parts.add(String.join("\n", kept).stripIndent());
        }
        return String.join("\n\n", parts) + "\n";
    }

    private static String withBuildDir(String text, File build) {
        String result = text;
        try {
            result = result.replace(build.toPath().toRealPath().toString(), "<build-dir>");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return result.replace(build.getAbsolutePath(), "<build-dir>");
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
