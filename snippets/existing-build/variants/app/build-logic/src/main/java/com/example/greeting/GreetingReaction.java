package com.example.greeting;

import java.util.List;
import java.util.Map;
import org.gradle.api.Project;
import org.gradle.api.plugins.JavaApplication;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.JavaExec;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class GreetingReaction implements Reaction<GreetingApp, Project> {
    @Override
    public void on(GreetingApp data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("application");
        context.getExtensions().getByType(JavaApplication.class).getMainClass().set(data.mainClass());
        Provider<String> recipient = data.recipient();
        context.getTasks().named("run", JavaExec.class,
                run -> run.getArgumentProviders().add(() -> List.of(recipient.get())));
        if (data.dependencies().isPresent()) {
            for (ProjectDependency dependency : data.dependencies().get().implementation().getOrElse(List.of())) {
                context.getDependencies().add("implementation",
                        context.getDependencies().project(Map.of("path", dependency.project().get())));
            }
        }
    }
}
