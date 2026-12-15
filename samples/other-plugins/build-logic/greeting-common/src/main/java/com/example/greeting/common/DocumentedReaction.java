package com.example.greeting.common;

import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class DocumentedReaction implements Reaction<Documented, Project> {
    @Override
    public void on(Documented data, Project context, ReactionScope scope) {
        String path = context.getPath();
        Provider<String> docs = data.publishDocs().orElse(false)
                .map(publish -> "Docs of " + path + (publish ? ", published" : ""));
        context.getTasks().register("docs", task -> task.doLast(t -> System.out.println(docs.get())));
    }
}
