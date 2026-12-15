package local.snippets;

import org.gradle.api.GradleException;
import org.gradle.api.services.BuildService;
import org.gradle.api.services.BuildServiceParameters;
import org.gradle.tooling.CancellationTokenSource;
import org.gradle.tooling.GradleConnectionException;
import org.gradle.tooling.GradleConnector;
import org.gradle.tooling.ProjectConnection;
import org.gradle.tooling.ResultHandler;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

/** The build service that runs the documented Gradle distribution through the Tooling API. */
public abstract class ToolingApi implements BuildService<BuildServiceParameters.None>, AutoCloseable {

    private final List<GradleConnector> connectors = new ArrayList<>();

    String run(File installation, File projectDir, boolean offline, List<String> commandLine) {
        List<String> arguments = new ArrayList<>(commandLine);
        if (offline) {
            arguments.add("--offline");
        }
        GradleConnector connector = GradleConnector.newConnector().useInstallation(installation).forProjectDirectory(projectDir);
        synchronized (connectors) {
            connectors.add(connector);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        CancellationTokenSource cancellation = GradleConnector.newCancellationTokenSource();
        CompletableFuture<Void> result = new CompletableFuture<>();
        ProjectConnection connection = connector.connect();
        connection.newBuild()
                .withArguments(arguments)
                .setJavaHome(new File(System.getProperty("java.home")))
                .setStandardOutput(out)
                .setStandardError(err)
                .withCancellationToken(cancellation.token())
                .run(new ResultHandler<Void>() {
                    @Override
                    public void onComplete(Void unused) {
                        result.complete(null);
                    }

                    @Override
                    public void onFailure(GradleConnectionException failure) {
                        result.completeExceptionally(failure);
                    }
                });
        try {
            result.get();
        } catch (InterruptedException e) {
            cancellation.cancel();
            result.handle((unused, failure) -> null).join();
            Thread.currentThread().interrupt();
            throw new GradleException("Cancelled Gradle while it ran " + String.join(" ", commandLine) + " in " + projectDir + ".", e);
        } catch (ExecutionException e) {
            throw new GradleException("Gradle failed to run " + String.join(" ", commandLine) + " in " + projectDir + ":\n"
                    + out.toString(StandardCharsets.UTF_8) + err.toString(StandardCharsets.UTF_8), e.getCause());
        }
        return out.toString(StandardCharsets.UTF_8);
    }

    @Override
    public void close() {
        synchronized (connectors) {
            connectors.forEach(GradleConnector::disconnect);
            connectors.clear();
        }
    }
}
