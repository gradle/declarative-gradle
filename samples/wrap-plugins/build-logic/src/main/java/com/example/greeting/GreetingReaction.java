package com.example.greeting;

import java.util.List;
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
        JavaApplication application = context.getExtensions().getByType(JavaApplication.class);
        application.getMainClass().set(data.mainClass());
        Provider<String> greeting = data.greeting();
        Provider<String> recipient = data.recipient();
        context.getTasks().named("run", JavaExec.class,
                run -> run.getArgumentProviders().add(() -> List.of(greeting.get(), recipient.get())));
    }
}
