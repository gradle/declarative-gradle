package local.links;

import local.common.Io;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@CacheableTask
public abstract class CheckExternalLinks extends DefaultTask {

    private enum Kind {
        ALLOWED("allowed"), UNCHECKED("unchecked"), UNTIL_LAUNCH("untilLaunch");

        private final String list;

        Kind(String list) {
            this.list = list;
        }
    }

    private record Base(String url, Kind kind, String waitsOn) {
    }

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    abstract RegularFileProperty getUrlsFile();

    // Deliberate: this property is `@Internal`, and not an `@InputFile`. The task reads the file only for the locations
    // in its messages. After an edit that only moves a link in a page, the task stays up to date.
    @Internal
    abstract RegularFileProperty getLinksFile();

    @Input
    abstract ListProperty<String> getAllowed();

    @Input
    abstract ListProperty<String> getUnchecked();

    @Input
    abstract MapProperty<String, String> getUntilLaunch();

    @Input
    abstract Property<Boolean> getOffline();

    /**
     * The day of the check, which the task action does not read. With the day as an input, Gradle runs the task again
     * on another day, also when the URLs are the same.
     */
    @Input
    abstract Property<String> getDay();

    @OutputFile
    abstract RegularFileProperty getReportFile();

    @TaskAction
    void check() {
        List<Base> bases = bases();
        Map<String, List<String>> locations = locations();
        Map<String, String> report = new TreeMap<>();
        List<String> failures = new ArrayList<>();
        Map<String, Base> requested = new LinkedHashMap<>();
        Set<Base> used = new HashSet<>();

        for (String url : Io.read(getUrlsFile().get().getAsFile()).lines().toList()) {
            Base base = match(url, bases);
            if (base != null) {
                used.add(base);
            }
            if (base == null) {
                report.put(url, "denied");
                failures.add(failure(url, "is under no allowed base URL", locations));
            } else if (base.kind() == Kind.UNCHECKED) {
                report.put(url, "unchecked");
            } else {
                requested.put(url, base);
            }
        }

        if (getOffline().get()) {
            getLogger().lifecycle("Gradle runs offline, so the task requests none of the {} URLs to check.",
                    requested.size());
            requested.keySet().forEach(url -> report.put(url, "not requested, offline"));
        } else {
            try (LinkProbe probe = new LinkProbe()) {
                Map<String, LinkProbe.Result> results = probe.probeAll(requested.keySet());
                requested.forEach((url, base) -> {
                    LinkProbe.Result result = results.get(url);
                    report.put(url, result.detail());
                    if (base.kind() == Kind.UNTIL_LAUNCH) {
                        if (result.works()) {
                            failures.add(failure(url, "works: remove " + base.url() + " from untilLaunch",
                                    locations));
                        } else {
                            for (String location : locations.getOrDefault(url, List.of())) {
                                getLogger().warn("{}: {} fails ({}), allowed until launch: {}", location, url,
                                        result.detail(), base.waitsOn());
                            }
                        }
                    } else if (!result.works()) {
                        failures.add(failure(url, "fails: " + result.detail(), locations));
                    }
                });
            }
        }

        StringBuilder text = new StringBuilder();
        report.forEach((url, outcome) -> text.append(url).append('\t').append(outcome).append('\n'));
        Io.write(getReportFile().get().getAsFile(), text.toString());
        // A base URL that decides no URL of the site can go: without it, no URL changes its outcome.
        List<String> unused = bases.stream()
                .filter(base -> !used.contains(base))
                .map(base -> "- " + base.url() + " in " + base.kind().list + " matches no URL of the site: remove it")
                .toList();
        List<String> messages = new ArrayList<>();
        if (!unused.isEmpty()) {
            String summary = unused.size() == 1 ? "1 base URL of the links block matches no URL of the site:\n"
                    : unused.size() + " base URLs of the links block match no URL of the site:\n";
            messages.add(summary + String.join("\n", unused));
        }
        if (!failures.isEmpty()) {
            String summary = failures.size() == 1 ? "1 external URL of the site fails the check:\n"
                    : failures.size() + " external URLs of the site fail the check:\n";
            messages.add(summary + String.join("\n", failures));
        }
        if (!messages.isEmpty()) {
            throw new GradleException(String.join("\n", messages));
        }
    }

    private List<Base> bases() {
        List<Base> bases = new ArrayList<>();
        getAllowed().get().forEach(url -> bases.add(new Base(url, Kind.ALLOWED, null)));
        getUnchecked().get().forEach(url -> bases.add(new Base(url, Kind.UNCHECKED, null)));
        getUntilLaunch().get().forEach((url, waitsOn) -> bases.add(new Base(url, Kind.UNTIL_LAUNCH, waitsOn)));
        return bases;
    }

    private static Base match(String url, List<Base> bases) {
        Base longest = null;
        for (Base base : bases) {
            if (Urls.under(url, base.url()) && (longest == null || base.url().length() > longest.url().length())) {
                longest = base;
            }
        }
        return longest;
    }

    private Map<String, List<String>> locations() {
        Map<String, List<String>> locations = new LinkedHashMap<>();
        for (String line : Io.read(getLinksFile().get().getAsFile()).lines().toList()) {
            int tab = line.indexOf('\t');
            String url = Urls.withoutFragment(line.substring(tab + 1));
            locations.computeIfAbsent(url, key -> new ArrayList<>()).add(line.substring(0, tab));
        }
        return locations;
    }

    private static String failure(String url, String reason, Map<String, List<String>> locations) {
        StringBuilder text = new StringBuilder("- ").append(url).append(' ').append(reason);
        for (String location : locations.getOrDefault(url, List.of())) {
            text.append("\n    ").append(location);
        }
        return text.toString();
    }
}
