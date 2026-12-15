package local.language;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import local.common.Io;

import org.gradle.api.GradleException;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The runs of the examples of the language pages: one for each example, and one for each of its variants. The folder
 * of an example holds its {@code .xdls} and {@code .xdl} files, an optional {@code example.properties}, an optional
 * {@code messages.txt}, and an optional {@code variants/} folder with a folder for each variant.
 */
record Plan(List<Run> runs) {

    static final String BUNDLE = "bundle";
    static final String JVM = "jvm";
    static final String DESCRIPTOR = "example.properties";
    static final String MESSAGES = "messages.txt";
    static final List<String> LAYERS = List.of("plugin", "settings");

    private static final Pattern KEY = Pattern.compile("(hidden|messages|canonical)(?:\\.([^.]+))?|(excerpt|effective|layer|document)\\.(.+)");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** A file of a run. Its kind is {@code schema} or {@code config}, and its layer is null for a configuration that the host evaluates. */
    record RunFile(String name, String path, String kind, String layer, String document) {
    }

    /**
     * A run of an example or of a variant. Its id is the path of its folder in the snippets, such as
     * {@code basics/roots} or {@code basics/roots/typo}. The files that it owns are the files of its own folder.
     */
    record Run(String id, String source, String tool, List<RunFile> files, List<String> own, List<String> copied,
               Map<String, String> excerpts, Map<String, String> effectiveExcerpts, boolean messages, String expected,
               boolean canonical) {
    }

    static Plan read(File file) {
        try (Reader reader = new FileReader(file, StandardCharsets.UTF_8)) {
            return GSON.fromJson(reader, Plan.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void write(File file) {
        Io.write(file, GSON.toJson(this) + "\n");
    }

    static Plan of(File sources, String sourcesPath) {
        List<Run> runs = new ArrayList<>();
        for (File page : folders(sources)) {
            for (File example : folders(page)) {
                runs.addAll(runsOf(page.getName() + "/" + example.getName(), example, sourcesPath + "/" + page.getName() + "/" + example.getName()));
            }
        }
        if (runs.isEmpty()) {
            throw new GradleException(sourcesPath + " holds no example.");
        }
        return new Plan(runs);
    }

    private static List<Run> runsOf(String id, File folder, String source) {
        Map<String, File> base = xdlFiles(folder, Set.of(DESCRIPTOR, MESSAGES, "variants"), source);
        Map<String, Map<String, File>> variants = new TreeMap<>();
        File variantsFolder = new File(folder, "variants");
        for (File variant : folders(variantsFolder)) {
            variants.put(variant.getName(), xdlFiles(variant, Set.of(MESSAGES), source + "/variants/" + variant.getName()));
        }
        Descriptor descriptor = Descriptor.read(new File(folder, DESCRIPTOR), source + "/" + DESCRIPTOR, base.keySet(), variants);

        List<Run> runs = new ArrayList<>();
        List<String> copied = base.keySet().stream().filter(name -> !descriptor.hidden().contains(name)).toList();
        runs.add(run(id, source, base, new ArrayList<>(base.keySet()), copied, descriptor.scoped("excerpt", null),
                descriptor.scoped("effective", null), descriptor.messages(null), new File(folder, MESSAGES),
                descriptor.canonical(null), descriptor.layers(null), descriptor.documents(null)));
        for (Map.Entry<String, Map<String, File>> variant : variants.entrySet()) {
            Map<String, File> files = new TreeMap<>(base);
            files.putAll(variant.getValue());
            List<String> own = new ArrayList<>(variant.getValue().keySet());
            runs.add(run(id + "/" + variant.getKey(), source + "/variants/" + variant.getKey(), files, own, own,
                    descriptor.scoped("excerpt", variant.getKey()), descriptor.scoped("effective", variant.getKey()),
                    descriptor.messages(variant.getKey()), new File(new File(variantsFolder, variant.getKey()), MESSAGES),
                    descriptor.canonical(variant.getKey()), descriptor.layers(variant.getKey()),
                    descriptor.documents(variant.getKey())));
        }
        return runs;
    }

    private static Run run(String id, String source, Map<String, File> files, List<String> own, List<String> copied,
                           Map<String, String> excerpts, Map<String, String> effectiveExcerpts, boolean messages,
                           File expected, boolean canonical, Map<String, String> layers, Map<String, String> documents) {
        if (messages != expected.isFile()) {
            throw new GradleException(messages
                    ? source + " declares messages, but has no " + MESSAGES + "."
                    : source + " has a " + MESSAGES + ", but its descriptor does not declare messages.");
        }
        List<RunFile> runFiles = files.entrySet().stream().map(entry -> new RunFile(entry.getKey(),
                entry.getValue().getAbsolutePath(), entry.getKey().endsWith(".xdls") ? "schema" : "config",
                layers.get(entry.getKey()), documents.getOrDefault(entry.getKey(), entry.getKey())))
                .toList();
        long schemas = runFiles.stream().filter(file -> file.kind().equals("schema")).count();
        boolean layered = runFiles.stream().anyMatch(file -> file.layer() != null);
        if (schemas == 0) {
            throw new GradleException(source + " has no schema file.");
        }
        String tool = schemas > 1 || layered ? JVM : BUNDLE;
        return new Run(id, source, tool, runFiles, own, copied, excerpts, effectiveExcerpts, messages,
                messages ? expected.getAbsolutePath() : null, canonical);
    }

    private static Map<String, File> xdlFiles(File folder, Set<String> others, String source) {
        Map<String, File> files = new TreeMap<>();
        for (File file : children(folder)) {
            String name = file.getName();
            if (file.isFile() && (name.endsWith(".xdls") || name.endsWith(".xdl"))) {
                files.put(name, file);
            } else if (!others.contains(name)) {
                throw new GradleException(source + "/" + name + " is not an XDL file, and the examples hold no such file.");
            }
        }
        return files;
    }

    private static List<File> folders(File folder) {
        return children(folder).stream().filter(File::isDirectory).toList();
    }

    private static List<File> children(File folder) {
        File[] files = folder.listFiles((dir, name) -> !name.equals(".DS_Store"));
        return files == null ? List.of() : Arrays.stream(files).sorted(Comparator.comparing(File::getName)).toList();
    }

    /**
     * The keys of an {@code example.properties}. A key {@code excerpt}, {@code effective}, {@code layer} or
     * {@code document} names a file, or a variant and a file, as in {@code layer.invoke/workspace.xdl}. The layer and the
     * document of a file hold for the variants too, unless a key of the variant names the file.
     */
    private record Descriptor(List<String> hidden, Map<String, Map<String, Map<String, String>>> targeted,
                              Map<String, Boolean> flags) {

        private static final String BASE = "";

        boolean messages(String variant) {
            return flags.getOrDefault(variant == null ? "messages" : "messages." + variant, false);
        }

        boolean canonical(String variant) {
            boolean example = flags.getOrDefault("canonical", true);
            return variant == null ? example : example && flags.getOrDefault("canonical." + variant, true);
        }

        Map<String, String> scoped(String key, String variant) {
            return targeted.getOrDefault(key, Map.of()).getOrDefault(variant == null ? BASE : variant, Map.of());
        }

        Map<String, String> layers(String variant) {
            return inherited("layer", variant);
        }

        Map<String, String> documents(String variant) {
            return inherited("document", variant);
        }

        private Map<String, String> inherited(String key, String variant) {
            Map<String, String> values = new TreeMap<>(scoped(key, null));
            if (variant != null) {
                values.putAll(scoped(key, variant));
            }
            return values;
        }

        static Descriptor read(File file, String source, Set<String> baseFiles, Map<String, Map<String, File>> variants) {
            Properties properties = new Properties();
            if (file.isFile()) {
                try (Reader reader = new FileReader(file, StandardCharsets.UTF_8)) {
                    properties.load(reader);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
            List<String> hidden = new ArrayList<>();
            Map<String, Map<String, Map<String, String>>> targeted = new TreeMap<>();
            Map<String, Boolean> flags = new TreeMap<>();
            for (String key : new TreeMap<>(properties).keySet().stream().map(Object::toString).toList()) {
                String value = properties.getProperty(key).trim();
                Matcher matcher = KEY.matcher(key);
                if (!matcher.matches()) {
                    throw new GradleException(source + " has the key " + key + ", which the build does not know.");
                }
                String name = matcher.group(1) != null ? matcher.group(1) : matcher.group(3);
                String target = matcher.group(1) != null ? matcher.group(2) : matcher.group(4);
                switch (name) {
                    case "hidden" -> {
                        if (target != null) {
                            throw new GradleException(source + " has the key " + key + ", which the build does not know.");
                        }
                        for (String hiddenFile : value.split(",")) {
                            hidden.add(existing(hiddenFile.trim(), baseFiles, source, key));
                        }
                    }
                    case "messages", "canonical" -> {
                        if (target != null && !variants.containsKey(target)) {
                            throw new GradleException(source + " has the key " + key + ", but the example has no variant " + target + ".");
                        }
                        String expected = name.equals("messages") ? "true" : "false";
                        if (!value.equals(expected)) {
                            throw new GradleException(source + " has " + key + "=" + value + ". Write " + key + "=" + expected
                                    + ", or leave the key out.");
                        }
                        flags.put(key, name.equals("messages"));
                    }
                    default -> {
                        String variant = target.contains("/") ? target.substring(0, target.indexOf('/')) : BASE;
                        String fileName = target.substring(target.indexOf('/') + 1);
                        Set<String> files = new TreeSet<>(baseFiles);
                        if (!variant.equals(BASE)) {
                            if (!variants.containsKey(variant)) {
                                throw new GradleException(source + " has the key " + key + ", but the example has no variant " + variant + ".");
                            }
                            files.addAll(variants.get(variant).keySet());
                        } else if (name.equals("layer") || name.equals("document")) {
                            variants.values().forEach(variantFiles -> files.addAll(variantFiles.keySet()));
                        }
                        existing(fileName, files, source, key);
                        if (name.equals("layer") && !LAYERS.contains(value)) {
                            throw new GradleException(source + " has " + key + "=" + value + ". A layer is one of " + LAYERS + ".");
                        }
                        targeted.computeIfAbsent(name, k -> new TreeMap<>()).computeIfAbsent(variant, k -> new TreeMap<>()).put(fileName, value);
                    }
                }
            }
            return new Descriptor(hidden, targeted, flags);
        }

        private static String existing(String name, Set<String> files, String source, String key) {
            if (!files.contains(name)) {
                throw new GradleException(source + " has the key " + key + ", but the example has no file " + name + ".");
            }
            return name;
        }
    }
}
