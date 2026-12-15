package com.example.greeting;

import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class GreetingReaction implements Reaction<GreetingApp, Project> {
    @Override
    public void on(GreetingApp data, Project context, ReactionScope scope) {
        ProviderFactory providers = context.getProviders();
        Provider<String> fromEnvironment = providers.gradleProperty("greeting.word")
                .orElse(providers.systemProperty("greeting.word"))
                .orElse(providers.environmentVariable("GREETING_WORD"));
        Provider<String> word = data.greeting().flatMap(greeting -> switch (greeting) {
            case GreetingWord.StringValue string -> providers.provider(string::value);
            case Source source -> fromEnvironment;
        });
        Provider<String> message = word.zip(data.recipient(),
                (greeting, recipient) -> greeting + ", " + recipient + "!");
        context.getTasks().register("greet", task -> task.doLast(t -> System.out.println(message.get())));
    }
}
