package local.snippets;

import local.common.Io;

import org.gradle.api.GradleException;

import java.io.File;
import java.util.Properties;

final class Lock {

    private Lock() {
    }

    static String text(GradleSources gradle, AcmeSources acme) {
        StringBuilder builder = new StringBuilder();
        builder.append("gradleVersion=").append(gradle.version()).append('\n');
        if (!gradle.distributionUrl().isEmpty()) {
            builder.append("gradleDistributionUrl=").append(gradle.distributionUrl()).append('\n');
        }
        builder.append("acmeCommit=").append(acme.commit()).append('\n');
        if (!acme.tag().isEmpty()) {
            builder.append("acmeTag=").append(acme.tag()).append('\n');
        }
        return builder.toString();
    }

    static Properties read(File file) {
        if (!file.isFile()) {
            throw new GradleException(file + " is missing. Run ./gradlew updateSnippets first.");
        }
        return Io.readProperties(file);
    }
}
