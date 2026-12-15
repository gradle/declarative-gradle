package local.performance;

import local.common.Io;

import org.gradle.api.GradleException;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** The commit of the repository of the reports that holds the report of the site, and the path of the report there. */
record ReportSource(String commit, String report) {

    static ReportSource read(File file) {
        if (!file.isFile()) {
            throw new GradleException(file + " is missing. Run ./gradlew updateSnippets first.");
        }
        Properties properties = Io.readProperties(file);
        String commit = properties.getProperty("commit");
        String report = properties.getProperty("report");
        if (commit == null || report == null) {
            throw new GradleException(file + " does not give both the commit and the path of the report.");
        }
        return new ReportSource(commit, report);
    }

    void write(File file) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("commit", commit);
        values.put("report", report);
        Io.writeProperties(file, values);
    }
}
