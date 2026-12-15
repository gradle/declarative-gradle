package com.example.docs;

import org.gradle.api.Project;
import org.gradle.api.provider.Provider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class DocsSiteReaction implements Reaction<DocsSite, Project> {
    @Override
    public void on(DocsSite data, Project context, ReactionScope scope) {
        Provider<String> site = data.title().map(title -> "Site: " + title);
        context.getTasks().register("site", task -> task.doLast(t -> System.out.println(site.get())));
    }
}
