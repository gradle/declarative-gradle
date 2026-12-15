package com.example.settings;

import java.io.File;
import org.gradle.api.Plugin;
import org.gradle.api.initialization.Settings;

public class SettingsPlugin implements Plugin<Settings> {
    @Override
    public void apply(Settings settings) {
        File directory = new File(settings.getSettingsDir(), "build-cache");
        settings.getBuildCache().getLocal().setDirectory(directory);
    }
}
