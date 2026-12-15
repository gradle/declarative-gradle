package local.language;

import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.workers.WorkAction;
import org.gradle.workers.WorkParameters;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

/**
 * The run of one example in the host on the XDL libraries. The build compiles the host against the XDL libraries of
 * the documented Gradle, so this action names no XDL type, and calls the host by reflection, with JDK types.
 */
public abstract class JvmExampleAction implements WorkAction<JvmExampleAction.Parameters> {

    static final String HOST = "local.language.host.JvmHost";

    public interface Parameters extends WorkParameters {

        /** The schemas, each as its document name and its path, on two lines. */
        ListProperty<String> getSchemas();

        /** The layer files, each as its layer, its document name and its path. */
        ListProperty<String> getLayerFiles();

        /** The other configurations, each as its file name, its document name and its path. */
        ListProperty<String> getConfigs();

        DirectoryProperty getOutputDirectory();
    }

    @Override
    public void execute() {
        Parameters parameters = getParameters();
        try {
            Class.forName(HOST, true, getClass().getClassLoader())
                    .getMethod("run", List.class, List.class, List.class, String.class)
                    .invoke(null, parameters.getSchemas().get(), parameters.getLayerFiles().get(), parameters.getConfigs().get(),
                            parameters.getOutputDirectory().get().getAsFile().getAbsolutePath());
        } catch (InvocationTargetException e) {
            throw new GradleException("The host on the XDL libraries failed.", e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new GradleException("The worker cannot call " + HOST + ".", e);
        }
    }
}
