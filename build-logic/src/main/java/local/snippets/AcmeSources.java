package local.snippets;

import local.common.Io;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

record AcmeSources(File repository, String commit, String tag) {

    static AcmeSources read(File file) {
        Properties properties = Io.readProperties(file);
        return new AcmeSources(new File(properties.getProperty("repository")), properties.getProperty("commit"),
                properties.getProperty("tag", ""));
    }

    void write(File file) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("repository", repository.getAbsolutePath());
        values.put("commit", commit);
        values.put("tag", tag);
        Io.writeProperties(file, values);
    }
}
