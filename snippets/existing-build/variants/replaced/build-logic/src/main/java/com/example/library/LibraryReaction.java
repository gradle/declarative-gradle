package com.example.library;

import java.util.List;
import java.util.Map;
import org.gradle.api.Project;
import org.gradle.api.tasks.bundling.Jar;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

public class LibraryReaction implements Reaction<Library, Project> {
    @Override
    public void on(Library data, Project context, ReactionScope scope) {
        context.getPluginManager().apply("java-library");
        context.setGroup(data.group().get());
        context.getTasks().withType(JavaCompile.class).configureEach(compile -> {
            compile.getOptions().getRelease().set(data.javaRelease());
            compile.getOptions().getCompilerArgs().addAll(data.compilerArgs().getOrElse(List.of()));
        });
        String title = context.getName();
        context.getTasks().named("jar", Jar.class,
                jar -> jar.getManifest().attributes(Map.of("Implementation-Title", title)));
    }
}
