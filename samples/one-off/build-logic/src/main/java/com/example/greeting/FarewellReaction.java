package com.example.greeting;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class FarewellReaction implements Reaction<Farewell, Project> {
    @Override
    public void on(Farewell data, Project context, ReactionScope scope) {
        context.getTasks().register("farewell",
                task -> task.doLast(t -> System.out.println("Goodbye!")));
    }
}
