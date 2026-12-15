package local.snippets;

import local.common.LocalPaths;

import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.ValueSource;
import org.gradle.api.provider.ValueSourceParameters;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Gradle installation of the snippets of one chain. Gradle obtains it while it plans the tasks, so that the chain
 * knows the XDL version of this installation before a task runs, and resolves the playground bundle of that version.
 */
public abstract class DocumentedGradle implements ValueSource<String, DocumentedGradle.Parameters> {

    private static final Pattern XDL_JAR = Pattern.compile("xdl-.+?-(\\d[^/]*)\\.jar");

    public interface Parameters extends ValueSourceParameters {

        Property<Boolean> getUpdating();

        Property<Boolean> getOffline();

        Property<String> getStream();

        Property<String> getFloor();

        Property<String> getCeiling();

        Property<String> getGradleVersionOverride();

        Property<String> getGradleInstallationOverride();

        RegularFileProperty getLockFile();

        DirectoryProperty getCacheDirectory();

        DirectoryProperty getSettingsDirectory();
    }

    /** The resolved installation, as the text that the value source returns. */
    public record Resolved(String version, String distributionUrl, File installation) {

        public static Resolved parse(String text) {
            String[] lines = text.split("\n", -1);
            return new Resolved(lines[0], lines[1], new File(lines[2]));
        }

        String text() {
            return version + "\n" + distributionUrl + "\n" + installation.getAbsolutePath();
        }

        /** The version of the {@code xdl-*.jar} in {@code lib/}, which is one version for all. */
        public String xdlVersion() {
            File[] jars = Objects.requireNonNullElse(new File(installation, "lib").listFiles(), new File[0]);
            List<String> versions = Arrays.stream(jars)
                    .map(jar -> XDL_JAR.matcher(jar.getName()))
                    .filter(Matcher::matches)
                    .map(matcher -> matcher.group(1))
                    .distinct()
                    .sorted()
                    .toList();
            File lib = new File(installation, "lib");
            if (versions.isEmpty()) {
                throw new GradleException("Gradle " + version + " has no xdl-*.jar in " + lib + ".");
            }
            if (versions.size() > 1) {
                throw new GradleException("The xdl-*.jar in " + lib + " have the versions " + versions
                        + ", and the playground bundle takes one version.");
            }
            return versions.getFirst();
        }
    }

    @Override
    public String obtain() {
        Parameters parameters = getParameters();
        File settings = parameters.getSettingsDirectory().get().getAsFile();
        File cache = parameters.getCacheDirectory().get().getAsFile();
        boolean offline = parameters.getOffline().get();
        String installationOverride = parameters.getGradleInstallationOverride().getOrNull();
        String versionOverride = parameters.getGradleVersionOverride().getOrNull();
        if (parameters.getUpdating().get()) {
            if (installationOverride != null) {
                File installation = LocalPaths.existingDirectory(settings, installationOverride, "gradleInstallation");
                return new Resolved(Distributions.installedVersion(installation), "", installation).text();
            }
            if (versionOverride != null) {
                String url = Distributions.url(versionOverride);
                return new Resolved(versionOverride, url, Distributions.install(versionOverride, url, cache, offline)).text();
            }
            if (offline) {
                throw new GradleException("Finding the newest Gradle version needs " + Distributions.VERSIONS_URL
                        + ". Run without --offline, or pass -PgradleVersion or -PgradleInstallation.");
            }
            Distributions.Candidate candidate = Distributions.newest(
                    Distributions.get(Distributions.VERSIONS_URL), parameters.getStream().get(), parameters.getFloor().get(),
                    parameters.getCeiling().get());
            File installation = Distributions.install(candidate.version(), candidate.downloadUrl(), cache, offline);
            return new Resolved(candidate.version(), candidate.downloadUrl(), installation).text();
        }
        if (versionOverride != null) {
            throw new GradleException("The check takes the Gradle version from snippets/sources.properties. "
                    + "-PgradleVersion applies to updateSnippets only.");
        }
        Properties lock = Lock.read(parameters.getLockFile().get().getAsFile());
        String version = lock.getProperty("gradleVersion");
        String url = lock.getProperty("gradleDistributionUrl", "");
        if (installationOverride != null) {
            File installation = LocalPaths.existingDirectory(settings, installationOverride, "gradleInstallation");
            String installed = Distributions.installedVersion(installation);
            if (!installed.equals(version)) {
                throw new GradleException("The snippets come from Gradle " + version + ", but " + installation
                        + " is Gradle " + installed + ".");
            }
            return new Resolved(version, url, installation).text();
        }
        if (url.isEmpty()) {
            // This failure keeps snippets from a development snapshot of Gradle from passing the check in CI.
            throw new GradleException("The snippets come from a local installation of Gradle " + version
                    + ". Pass the same installation with -PgradleInstallation to check them.");
        }
        return new Resolved(version, url, Distributions.install(version, url, cache, offline)).text();
    }
}
