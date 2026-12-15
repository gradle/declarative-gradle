package com.example.docs;

import com.example.greeting.GreetingApp;
import com.example.greeting.Greetings;
import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class MentionReaction implements Reaction<Mention, Project> {
    @Override
    public void on(Mention data, Project context, ReactionScope scope) {
        Provider<String> recipient = scope.ancestor(GreetingApp.class).orElseThrow().recipient();
        Provider<String> message = context.getExtensions().getByType(Greetings.class).getMessage();
        Provider<String> mention = data.page()
                .zip(recipient, (page, name) -> "On " + page + ", for " + name + ": ")
                .zip(message, String::concat);
        context.getTasks().register("mention", task -> task.doLast(t -> System.out.println(mention.get())));
    }
}
