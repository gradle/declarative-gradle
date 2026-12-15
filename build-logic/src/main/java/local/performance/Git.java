package local.performance;

import org.gradle.api.GradleException;
import org.gradle.process.ExecOperations;
import org.gradle.process.ExecResult;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Runs `git` in a repository, or with no repository for a clone. */
final class Git {

    private final ExecOperations exec;

    Git(ExecOperations exec) {
        this.exec = exec;
    }

    byte[] bytes(File repository, String... arguments) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        List<String> command = command(arguments);
        if (run(repository, command, out, err) != 0) {
            throw new GradleException(String.join(" ", command) + " failed"
                    + (repository == null ? "" : " in " + repository) + ":\n"
                    + out.toString(StandardCharsets.UTF_8) + err.toString(StandardCharsets.UTF_8));
        }
        return out.toByteArray();
    }

    String text(File repository, String... arguments) {
        return new String(bytes(repository, arguments), StandardCharsets.UTF_8);
    }

    boolean succeeds(File repository, String... arguments) {
        return run(repository, command(arguments), new ByteArrayOutputStream(), new ByteArrayOutputStream()) == 0;
    }

    private static List<String> command(String... arguments) {
        List<String> command = new ArrayList<>();
        command.add("git");
        command.addAll(List.of(arguments));
        return command;
    }

    private int run(File repository, List<String> command, ByteArrayOutputStream out, ByteArrayOutputStream err) {
        ExecResult result = exec.exec(spec -> {
            if (repository != null) {
                spec.setWorkingDir(repository);
            }
            spec.commandLine(command);
            spec.setStandardInput(new ByteArrayInputStream(new byte[0]));
            spec.setStandardOutput(out);
            spec.setErrorOutput(err);
            spec.setIgnoreExitValue(true);
        });
        return result.getExitValue();
    }
}
