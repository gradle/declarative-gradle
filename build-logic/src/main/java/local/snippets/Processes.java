package local.snippets;

import org.gradle.api.GradleException;
import org.gradle.process.ExecOperations;
import org.gradle.process.ExecResult;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

final class Processes {

    private final ExecOperations exec;

    Processes(ExecOperations exec) {
        this.exec = exec;
    }

    byte[] bytes(File dir, List<String> command) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        ExecResult result = exec.exec(spec -> {
            if (dir != null) {
                spec.setWorkingDir(dir);
            }
            spec.commandLine(command);
            spec.setStandardInput(new ByteArrayInputStream(new byte[0]));
            spec.setStandardOutput(out);
            spec.setErrorOutput(err);
            spec.setIgnoreExitValue(true);
        });
        if (result.getExitValue() != 0) {
            throw new GradleException(String.join(" ", command) + " exited with " + result.getExitValue()
                    + (dir == null ? "" : " in " + dir) + ":\n"
                    + out.toString(StandardCharsets.UTF_8) + err.toString(StandardCharsets.UTF_8));
        }
        return out.toByteArray();
    }

    String text(File dir, List<String> command) {
        return new String(bytes(dir, command), StandardCharsets.UTF_8);
    }

    boolean succeeds(File dir, List<String> command) {
        ExecResult result = exec.exec(spec -> {
            if (dir != null) {
                spec.setWorkingDir(dir);
            }
            spec.commandLine(command);
            spec.setStandardInput(new ByteArrayInputStream(new byte[0]));
            spec.setStandardOutput(new ByteArrayOutputStream());
            spec.setErrorOutput(new ByteArrayOutputStream());
            spec.setIgnoreExitValue(true);
        });
        return result.getExitValue() == 0;
    }

    record Result(int exitValue, String output) {
    }

    record Streams(int exitValue, String out, String err) {
    }

    Streams streams(File dir, List<String> command, Map<String, String> environment, String stdin) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        ExecResult result = exec.exec(spec -> {
            spec.setWorkingDir(dir);
            spec.commandLine(command);
            spec.environment(environment);
            spec.setStandardInput(new ByteArrayInputStream(stdin.getBytes(StandardCharsets.UTF_8)));
            spec.setStandardOutput(out);
            spec.setErrorOutput(err);
            spec.setIgnoreExitValue(true);
        });
        return new Streams(result.getExitValue(), out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    Result run(File dir, List<String> command, Map<String, String> environment) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExecResult result = exec.exec(spec -> {
            if (dir != null) {
                spec.setWorkingDir(dir);
            }
            spec.commandLine(command);
            spec.environment(environment);
            spec.setStandardInput(new ByteArrayInputStream(new byte[0]));
            spec.setStandardOutput(out);
            spec.setErrorOutput(out);
            spec.setIgnoreExitValue(true);
        });
        return new Result(result.getExitValue(), out.toString(StandardCharsets.UTF_8));
    }
}
