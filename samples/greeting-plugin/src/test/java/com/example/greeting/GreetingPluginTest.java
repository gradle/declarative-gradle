package com.example.greeting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.junit.jupiter.api.Test;

class GreetingPluginTest {
    @Test
    void printsTheMessage() {
        BuildResult result = GradleRunner.create()
            .withProjectDir(new File("build/test-builds/greeting"))
            .withArguments(":app:greet", "-q")
            .build();
        assertEquals("Hello, world!", result.getOutput().strip());
    }
}
