package com.example.greeting;

import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class GreetingReaction implements Reaction<Greeting, Project> {
    @Override
    public void on(Greeting data, Project context, ReactionScope scope) {
        Provider<String> message = data.message();
        context.getTasks().register("greet", task -> task.doLast(t -> System.out.println(message.get())));
    }
}
