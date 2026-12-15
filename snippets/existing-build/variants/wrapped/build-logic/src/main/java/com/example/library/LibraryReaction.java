package com.example.library;

import org.gradle.api.Project;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class LibraryReaction implements Reaction<Library, Project> {
    @Override
    public void on(Library data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("strict-java-conventions");
    }
}
