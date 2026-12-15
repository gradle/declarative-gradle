package com.example.greeting;

import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class GreetingReaction implements Reaction<GreetingApp, Project> {
    @Override
    public void on(GreetingApp data, Project context, ReactionScope scope) {
        data.greetings().get().forEach((name, greeting) -> {
            String task = "greet" + Character.toUpperCase(name.charAt(0)) + name.substring(1);
            Provider<String> message = greeting.word().zip(data.recipient(),
                    (word, recipient) -> word + ", " + recipient + "!");
            context.getTasks().register(task, t -> t.doLast(a -> System.out.println(message.get())));
        });
    }
}
