package local.snippets;

import local.common.Io;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.gradle.api.GradleException;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class Distributions {

    static final String VERSIONS_URL = "https://services.gradle.org/versions/all";
    static final List<String> STREAMS = List.of("release", "release-candidate", "milestone", "release-nightly", "nightly");

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);
    private static final Pattern SNAPSHOT = Pattern.compile(".*-\\d{14}[+-]\\d{4}$");
    private static final Pattern BASE = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?");

    private Distributions() {
    }

    static boolean isSnapshot(String version) {
        return SNAPSHOT.matcher(version).matches();
    }

    static String url(String version) {
        String folder = isSnapshot(version) ? "distributions-snapshots" : "distributions";
        return "https://services.gradle.org/" + folder + "/gradle-" + version + "-bin.zip";
    }

    static String releaseNotes(String version) {
        String folder = isSnapshot(version) ? "nightly" : version;
        return "https://docs.gradle.org/" + folder + "/release-notes.html";
    }

    record Candidate(String version, String downloadUrl) {
    }

    static Candidate newest(String versionsJson, String stream, String floor, String ceiling) {
        int maximum = STREAMS.indexOf(stream);
        if (maximum < 0) {
            throw new GradleException("Unknown stream '" + stream + "'. The streams are " + String.join(", ", STREAMS) + ".");
        }
        int[] floorBase = base(floor)
                .orElseThrow(() -> new GradleException("The floor '" + floor + "' is not a Gradle version."));
        int[] ceilingBase = base(ceiling)
                .orElseThrow(() -> new GradleException("The ceiling '" + ceiling + "' is not a Gradle version."));
        if (compare(ceilingBase, floorBase) <= 0) {
            throw new GradleException("The ceiling '" + ceiling + "' is not above the floor '" + floor + "'.");
        }
        JsonElement parsed = JsonParser.parseString(versionsJson);
        if (!parsed.isJsonArray()) {
            throw new GradleException(VERSIONS_URL + " did not return a list.");
        }
        Optional<JsonObject> best = parsed.getAsJsonArray().asList().stream()
                .filter(JsonElement::isJsonObject)
                .map(JsonElement::getAsJsonObject)
                .filter(entry -> !flag(entry, "broken"))
                .filter(entry -> {
                    int rank = rank(entry);
                    return rank >= 0 && rank <= maximum;
                })
                .filter(entry -> base(text(entry, "version"))
                        .map(b -> compare(b, floorBase) >= 0 && compare(b, ceilingBase) < 0)
                        .orElse(false))
                .max(Comparator
                        .<JsonObject, int[]>comparing(entry -> base(text(entry, "version")).orElseThrow(), Distributions::compare)
                        .thenComparing(entry -> text(entry, "buildTime")));
        JsonObject entry = best.orElseThrow(() -> new GradleException("No Gradle version in the " + stream
                + " stream at or above " + floor + " and below " + ceiling + " in " + VERSIONS_URL + "."));
        String version = text(entry, "version");
        String downloadUrl = text(entry, "downloadUrl");
        return new Candidate(version, downloadUrl.isEmpty() ? url(version) : downloadUrl);
    }

    private static int rank(JsonObject entry) {
        if (flag(entry, "nightly")) {
            return 4;
        }
        if (flag(entry, "releaseNightly")) {
            return 3;
        }
        if (!text(entry, "milestoneFor").isEmpty()) {
            return 2;
        }
        if (!text(entry, "rcFor").isEmpty()) {
            return 1;
        }
        if (flag(entry, "snapshot")) {
            return -1;
        }
        return 0;
    }

    private static boolean flag(JsonObject entry, String name) {
        JsonElement value = entry.get(name);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean() && value.getAsBoolean();
    }

    private static String text(JsonObject entry, String name) {
        JsonElement value = entry.get(name);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    private static Optional<int[]> base(String version) {
        if (version == null) {
            return Optional.empty();
        }
        Matcher matcher = BASE.matcher(version);
        if (!matcher.find()) {
            return Optional.empty();
        }
        return Optional.of(new int[] {
                Integer.parseInt(matcher.group(1)),
                Integer.parseInt(matcher.group(2)),
                matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3))
        });
    }

    private static int compare(int[] a, int[] b) {
        for (int i = 0; i < 3; i++) {
            if (a[i] != b[i]) {
                return Integer.compare(a[i], b[i]);
            }
        }
        return 0;
    }

    static String get(String url) {
        try {
            HttpResponse<String> response = client().send(HttpRequest.newBuilder(URI.create(url)).timeout(REQUEST_TIMEOUT).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new GradleException("GET " + url + " returned " + response.statusCode() + ".");
            }
            return response.body();
        } catch (IOException e) {
            throw new GradleException("Cannot read " + url, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GradleException("Interrupted while reading " + url, e);
        }
    }

    static File install(String version, String url, File cacheDir, boolean offline) {
        File target = new File(cacheDir, "distributions/gradle-" + version);
        if (new File(target, "bin/gradle").isFile()) {
            return target;
        }
        if (offline) {
            throw new GradleException("Gradle " + version + " is not in " + target.getParentFile() + ", and the build runs offline.");
        }
        try {
            Files.createDirectories(target.getParentFile().toPath());
            Path zip = target.toPath().resolveSibling("gradle-" + version + "-bin.zip");
            download(url, zip);
            String expected = get(url + ".sha256").trim();
            String actual = sha256(zip);
            if (!expected.equalsIgnoreCase(actual)) {
                Files.delete(zip);
                throw new GradleException("The SHA-256 of " + url + " is " + actual + ", not " + expected + ".");
            }
            Path unpacked = Files.createTempDirectory(target.getParentFile().toPath(), "unpack");
            unzip(zip, unpacked);
            try (Stream<Path> children = Files.list(unpacked)) {
                Path top = children.findFirst().orElseThrow(() -> new GradleException(url + " is empty."));
                Files.move(top, target.toPath(), StandardCopyOption.ATOMIC_MOVE);
            }
            Io.delete(unpacked.toFile());
            Files.delete(zip);
            try (Stream<Path> files = Files.walk(target.toPath())) {
                files.filter(Files::isRegularFile)
                        .filter(file -> file.getParent().getFileName().toString().equals("bin"))
                        .forEach(file -> file.toFile().setExecutable(true));
            }
            return target;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String installedVersion(File installation) {
        File[] jars = new File(installation, "lib").listFiles((dir, name) -> name.matches("gradle-base-services-\\d.*\\.jar"));
        if (jars == null || jars.length == 0) {
            throw new GradleException(installation + " is not a Gradle installation: it has no lib/gradle-base-services-*.jar.");
        }
        try (ZipFile jar = new ZipFile(jars[0])) {
            ZipEntry receipt = jar.getEntry("org/gradle/build-receipt.properties");
            if (receipt == null) {
                throw new GradleException(jars[0] + " has no build receipt.");
            }
            Properties properties = new Properties();
            try (InputStream in = jar.getInputStream(receipt)) {
                properties.load(in);
            }
            return properties.getProperty("versionNumber");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void download(String url, Path target) {
        try {
            HttpResponse<Path> response = client().send(HttpRequest.newBuilder(URI.create(url)).timeout(REQUEST_TIMEOUT).GET().build(),
                    HttpResponse.BodyHandlers.ofFile(target));
            if (response.statusCode() != 200) {
                Files.deleteIfExists(target);
                throw new GradleException("GET " + url + " returned " + response.statusCode() + ".");
            }
        } catch (IOException e) {
            throw new GradleException("Cannot download " + url, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GradleException("Interrupted while downloading " + url, e);
        }
    }

    private static String sha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(file)) {
                byte[] buffer = new byte[65536];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void unzip(Path zip, Path target) throws IOException {
        try (ZipFile file = new ZipFile(zip.toFile())) {
            for (ZipEntry entry : file.stream().toList()) {
                Path path = target.resolve(entry.getName()).normalize();
                if (!path.startsWith(target)) {
                    throw new GradleException(zip + " has an entry outside its folder: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(path);
                } else {
                    Files.createDirectories(path.getParent());
                    try (InputStream in = file.getInputStream(entry)) {
                        Files.copy(in, path, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        }
    }

    private static HttpClient client() {
        return HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(CONNECT_TIMEOUT).build();
    }
}
