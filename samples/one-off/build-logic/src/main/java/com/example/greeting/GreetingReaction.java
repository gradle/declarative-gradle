package com.example.greeting;

import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class GreetingReaction implements Reaction<GreetingApp, Project> {
    @Override
    public void on(GreetingApp data, Project context, ReactionScope scope) {
        Provider<String> message = data.greeting().zip(data.recipient(),
                (greeting, recipient) -> greeting + ", " + recipient + "!");
        context.getTasks().register("greet", task -> task.doLast(t -> System.out.println(message.get())));
    }
}
