package local.common;

import java.io.File;
import java.io.Reader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.FileVisitOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.stream.Stream;

public final class Io {

    private Io() {
    }

    public static void write(File file, String text) {
        write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    public static void write(File file, byte[] bytes) {
        try {
            Files.createDirectories(file.toPath().getParent());
            Files.write(file.toPath(), bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String read(File file) {
        try {
            return Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static byte[] readBytes(File file) {
        try {
            return Files.readAllBytes(file.toPath());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void delete(File file) {
        if (!file.exists()) {
            return;
        }
        try (Stream<Path> paths = Files.walk(file.toPath())) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void clean(File dir) {
        delete(dir);
        if (!dir.mkdirs()) {
            throw new UncheckedIOException(new IOException("Cannot create " + dir));
        }
    }

    public static TreeSet<String> relativeFiles(File dir) {
        TreeSet<String> files = new TreeSet<>();
        if (!dir.isDirectory()) {
            return files;
        }
        try (Stream<Path> paths = Files.walk(dir.toPath())) {
            for (Path path : paths.filter(Files::isRegularFile).toList()) {
                files.add(dir.toPath().relativize(path).toString().replace(File.separatorChar, '/'));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return files;
    }

    public static void writeProperties(File file, Map<String, String> values) {
        // Deliberate: this method does not call `Properties.store`, which writes the date in a comment line. With the
        // same values, the file has the same bytes, so that a task that reads it stays up to date.
        StringBuilder builder = new StringBuilder();
        values.forEach((key, value) -> builder.append(key).append('=').append(value.replace("\\", "\\\\")).append('\n'));
        write(file, builder.toString());
    }

    public static Properties readProperties(File file) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties;
    }

    public static String fingerprint(List<Path> roots) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Path root : roots) {
                if (!Files.isDirectory(root)) {
                    continue;
                }
                try (Stream<Path> paths = Files.walk(root, FileVisitOption.FOLLOW_LINKS)) {
                    for (Path path : paths.filter(Files::isRegularFile).sorted().toList()) {
                        String entry = root.relativize(path) + "\t" + Files.size(path) + "\t"
                                + Files.getLastModifiedTime(path).toMillis() + "\n";
                        digest.update(entry.getBytes(StandardCharsets.UTF_8));
                    }
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
