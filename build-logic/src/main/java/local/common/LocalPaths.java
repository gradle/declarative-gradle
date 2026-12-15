package local.common;

import org.gradle.api.GradleException;
import org.gradle.api.file.ProjectLayout;

import java.io.File;

public final class LocalPaths {

    private LocalPaths() {
    }

    public static File resolve(ProjectLayout layout, String path) {
        return resolve(layout.getSettingsDirectory().getAsFile(), path);
    }

    public static File resolve(File settingsDirectory, String path) {
        // Neither bash nor zsh expands a `~` after the `=` of `-Pname=~/path`.
        String expanded = path.startsWith("~/") ? System.getProperty("user.home") + path.substring(1) : path;
        File file = new File(expanded);
        return file.isAbsolute() ? file : new File(settingsDirectory, expanded);
    }

    public static File existingDirectory(ProjectLayout layout, String path, String property) {
        return existingDirectory(layout.getSettingsDirectory().getAsFile(), path, property);
    }

    public static File existingDirectory(File settingsDirectory, String path, String property) {
        File dir = resolve(settingsDirectory, path);
        if (!dir.isDirectory()) {
            throw new GradleException("-P" + property + "=" + path + " is not a folder.");
        }
        return dir;
    }
}
