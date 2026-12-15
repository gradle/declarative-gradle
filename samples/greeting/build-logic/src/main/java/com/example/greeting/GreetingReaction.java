package com.example.greeting;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class GreetingReaction implements Reaction<GreetingApp, Project> {
    @Override
    public void on(GreetingApp data, Project context, ReactionScope scope) {
        String greeting = data.greeting().get();
        String recipient = data.recipient().get();
        String occasion = data.for_().get();
        boolean shout = data.letterCase().map(c -> c.upper().get()).getOrElse(false);
        String word = shout ? greeting.toUpperCase(Locale.ROOT) : greeting;
        List<String> tags = data.tags().getOrElse(List.of());
        String hashtags = tags.stream().map(tag -> " #" + tag).collect(Collectors.joining());
        context.getTasks().register("greet", task ->
            task.doLast(t -> System.out.println(word + ", " + recipient + "! (for " + occasion + ")" + hashtags)));
    }
}
