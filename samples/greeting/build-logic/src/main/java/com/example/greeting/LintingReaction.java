package com.example.greeting;

import java.util.List;
import java.util.Locale;
import org.gradle.api.GradleException;
import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class LintingReaction implements Reaction<Linting, Project> {
    @Override
    public void on(Linting data, Project context, ReactionScope scope) {
        boolean strict = data.strict().get();
        List<String> tags = scope.ancestor(GreetingApp.class)
                .map(app -> app.tags().getOrElse(List.of()))
                .orElse(List.of());
        List<String> invalid = tags.stream()
                .filter(tag -> !tag.equals(tag.toLowerCase(Locale.ROOT)))
                .toList();
        context.getTasks().register("lint", task -> task.doLast(t -> {
            if (invalid.isEmpty()) {
                return;
            }
            String message = "Tags must be lowercase: " + String.join(", ", invalid);
            if (strict) {
                throw new GradleException(message);
            }
            t.getLogger().warn(message);
        }));
    }
}
