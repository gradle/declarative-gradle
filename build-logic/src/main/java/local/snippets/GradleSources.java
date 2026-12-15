package local.snippets;

import local.common.Io;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

record GradleSources(String version, String distributionUrl, File installation, String installationFingerprint,
                     File tools, String toolsFingerprint) {

    static GradleSources read(File file) {
        Properties properties = Io.readProperties(file);
        return new GradleSources(
                properties.getProperty("version"),
                properties.getProperty("distributionUrl", ""),
                new File(properties.getProperty("installation")),
                properties.getProperty("installationFingerprint"),
                new File(properties.getProperty("tools")),
                properties.getProperty("toolsFingerprint"));
    }

    /**
     * The version of the Gradle modules in the {@code repo/} folder of the installation.
     * A branch snapshot, such as {@code 9.10.0-branch-my-feature-20261201120000+0000}, names its modules without the
     * branch, as {@code 9.10.0-20261201120000+0000}.
     * Without that folder, it is the Gradle version.
     */
    String moduleVersion() {
        File[] versions = new File(installation, "repo/org/gradle/gradle-xdl-common-ecosystem").listFiles(File::isDirectory);
        return versions != null && versions.length == 1 ? versions[0].getName() : version;
    }

    void write(File file) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("version", version);
        values.put("distributionUrl", distributionUrl);
        values.put("installation", installation.getAbsolutePath());
        values.put("installationFingerprint", installationFingerprint);
        values.put("tools", tools.getAbsolutePath());
        values.put("toolsFingerprint", toolsFingerprint);
        Io.writeProperties(file, values);
    }
}
