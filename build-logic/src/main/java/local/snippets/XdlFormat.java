package local.snippets;

import org.gradle.api.GradleException;
import org.gradle.process.ExecOperations;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class XdlFormat {

    private XdlFormat() {
    }

    /** Fails when a file is not in the canonical format, or does not parse, with the output of {@code xdl-fmt --check}. */
    static void check(ExecOperations exec, File tools, List<File> files) {
        if (files.isEmpty()) {
            return;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int exit = run(exec, tools, files, out);
        if (exit != 0) {
            String problem = exit == 1 ? "some of these files are not in the canonical format" : "some of these files do not parse, or xdl-fmt cannot read them";
            List<String> names = files.stream().map(File::getPath).toList();
            throw new GradleException("xdl-fmt --check failed, because " + problem + ":\n  " + String.join("\n  ", names)
                    + "\n" + out.toString(StandardCharsets.UTF_8));
        }
    }

    private static int run(ExecOperations exec, File tools, List<File> files, ByteArrayOutputStream out) {
        List<String> command = new ArrayList<>();
        command.add(new File(tools, "bin/xdl-fmt").getAbsolutePath());
        command.add("--check");
        files.forEach(file -> command.add(file.getAbsolutePath()));
        return exec.exec(spec -> {
            spec.commandLine(command);
            spec.setStandardInput(new ByteArrayInputStream(new byte[0]));
            spec.setStandardOutput(out);
            spec.setErrorOutput(out);
            spec.setIgnoreExitValue(true);
        }).getExitValue();
    }
}
