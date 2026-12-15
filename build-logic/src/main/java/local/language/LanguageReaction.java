package local.language;

import com.github.gradle.node.NodeExtension;
import local.common.CopyResource;
import local.common.SiteBuild;
import local.snippets.DocumentedGradle;

import org.gradle.api.NamedDomainObjectProvider;
import org.gradle.api.Project;
import org.gradle.api.artifacts.ConfigurationContainer;
import org.gradle.api.artifacts.DependencyScopeConfiguration;
import org.gradle.api.artifacts.ResolvableConfiguration;
import org.gradle.api.attributes.Category;
import org.gradle.api.attributes.LibraryElements;
import org.gradle.api.attributes.Usage;
import org.gradle.api.attributes.java.TargetJvmEnvironment;
import org.gradle.api.file.Directory;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFile;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.tasks.Sync;
import org.gradle.api.tasks.TaskContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

import java.util.List;
import java.util.Map;

/**
 * The reaction to the {@code languageExamples} block, which registers the tasks that write and check the examples of
 * the language pages. The playground bundle runs in Node.js, and the XDL libraries of the documented Gradle in a worker.
 */
public class LanguageReaction implements Reaction<LanguageExamples, Project> {

    private static final List<String> XDL_MODULES = List.of("xdl-data", "xdl-defaults", "xdl-eval", "xdl-schema");

    @Override
    public void on(LanguageExamples data, Project project, ReactionScope scope) {
        project.getPluginManager().apply("base");
        project.getPluginManager().apply("com.github.node-gradle.node");
        NodeExtension node = project.getExtensions().getByType(NodeExtension.class);
        node.getDownload().set(true);
        node.getVersion().set(data.node());
        for (String url : data.repositories().get()) {
            project.getRepositories().maven(repository -> repository.setUrl(url));
        }
        TaskContainer tasks = project.getTasks();
        ProviderFactory providers = project.getProviders();
        Directory root = project.getLayout().getSettingsDirectory();
        DirectoryProperty buildDir = project.getLayout().getBuildDirectory();
        Directory sources = root.dir(data.sources().get());
        String output = data.output().get();

        TaskProvider<PlanLanguageExamples> plan = tasks.register("planLanguageExamples", PlanLanguageExamples.class, task -> {
            task.getSourcesDirectory().set(sources);
            task.getSourcesPath().set(data.sources());
            task.getPlanFile().set(buildDir.file("language/plan.json"));
        });
        Provider<RegularFile> planFile = plan.flatMap(PlanLanguageExamples::getPlanFile);

        TaskProvider<CopyResource> copyScript = tasks.register("copyLanguageScript", CopyResource.class, task -> {
            task.getResource().set("/local/language/run-language-examples.cjs");
            task.getOutputFile().set(buildDir.file("language/run-language-examples.cjs"));
        });
        TaskProvider<Sync> syncBundle = tasks.register("syncPlaygroundBundle", Sync.class, task -> {
            task.from(playgroundBundle(project, data.bundleProject().get()));
            task.into(buildDir.dir("language/bundle"));
        });
        Provider<RegularFile> bundle = buildDir.file("language/bundle/" + SiteBuild.PLAYGROUND_BUNDLE);
        TaskProvider<RunBundleExamples> runBundle = tasks.register("runBundleExamples", RunBundleExamples.class, task -> {
            task.setDescription("Runs the examples of the language pages in the playground bundle, and checks their format.");
            task.getScript().set(copyScript.flatMap(CopyResource::getOutputFile));
            task.getWorkingDir().set(root);
            task.getBundle().from(syncBundle);
            task.getPlanFile().set(planFile);
            task.getSourcesDirectory().set(sources);
            task.getResultFile().set(buildDir.file("language/bundle-results.json"));
            // The arguments name the files by their locations: from the properties of the task, they would depend on it.
            task.getArgs().set(List.of(absolute(bundle), absolute(buildDir.file("language/plan.json")),
                    absolute(buildDir.file("language/bundle-results.json"))));
        });

        NamedDomainObjectProvider<ResolvableConfiguration> xdlClasspath = xdlClasspath(project, root, buildDir, providers);
        TaskProvider<CopyResource> copyHost = tasks.register("copyLanguageHost", CopyResource.class, task -> {
            task.getResource().set("/local/language/host/JvmHost.java");
            task.getOutputFile().set(buildDir.file("language/host/src/local/language/host/JvmHost.java"));
        });
        TaskProvider<JavaCompile> compileHost = tasks.register("compileLanguageHost", JavaCompile.class, task -> {
            task.setDescription("Compiles the host of the examples against the XDL libraries of the documented Gradle.");
            task.setSource(copyHost.flatMap(CopyResource::getOutputFile));
            task.setClasspath(xdlClasspath.get());
            task.setSourceCompatibility("17");
            task.setTargetCompatibility("17");
            task.getOptions().getRelease().set(17);
            task.getDestinationDirectory().set(buildDir.dir("language/host/classes"));
        });

        TaskProvider<RunJvmExamples> runJvm = tasks.register("runJvmExamples", RunJvmExamples.class, task -> {
            task.setDescription("Runs the examples of the language pages that need several schema files or layers, on the XDL libraries.");
            task.getXdlClasspath().from(xdlClasspath, compileHost.flatMap(JavaCompile::getDestinationDirectory));
            task.getPlanFile().set(planFile);
            task.getSourcesDirectory().set(sources);
            task.getOutputDirectory().set(buildDir.dir("language/jvm"));
        });

        TaskProvider<WriteLanguageSnippets> write = tasks.register("writeLanguageSnippets", WriteLanguageSnippets.class, task -> {
            task.getPlanFile().set(planFile);
            task.getBundleResults().set(runBundle.flatMap(RunBundleExamples::getResultFile));
            task.getJvmResults().set(runJvm.flatMap(RunJvmExamples::getOutputDirectory));
            task.getSourcesDirectory().set(sources);
            task.getPagesDirectory().set(root.dir(data.pages().get()));
            task.getPagesPath().set(data.pages());
            task.getIncludePrefix().set(output.substring(output.indexOf('/') + 1) + "/");
            task.getOutputDirectory().set(buildDir.dir("language/snippets"));
        });

        TaskProvider<Sync> update = tasks.register("updateSnippets", Sync.class, task -> {
            task.setGroup("documentation");
            task.setDescription("Writes the snippets of the language pages from their examples.");
            task.from(write.flatMap(WriteLanguageSnippets::getOutputDirectory));
            task.into(root.dir(output));
        });
        TaskProvider<CheckLanguageSnippets> check = tasks.register("checkLanguageSnippets", CheckLanguageSnippets.class, task -> {
            task.setGroup("verification");
            task.setDescription("Checks that the committed snippets of the language pages match what updateSnippets writes.");
            task.getGeneratedDirectory().set(write.flatMap(WriteLanguageSnippets::getOutputDirectory));
            task.getCommittedDirectory().set(root.dir(output));
            task.getCommittedPath().set(output);
            task.getResultFile().set(buildDir.file("language/check.txt"));
            task.mustRunAfter(SiteBuild.UPDATE_TASKS.toArray());
        });
        tasks.named("check").configure(task -> task.dependsOn(check));
    }

    private static String absolute(Provider<RegularFile> file) {
        return file.get().getAsFile().getAbsolutePath();
    }

    /** The playground bundle that {@code project} builds, through its variant with {@link SiteBuild#PLAYGROUND_BUNDLE_USAGE}. */
    private static NamedDomainObjectProvider<ResolvableConfiguration> playgroundBundle(Project project, String bundleProject) {
        ConfigurationContainer configurations = project.getConfigurations();
        NamedDomainObjectProvider<DependencyScopeConfiguration> scope = configurations.dependencyScope("playgroundBundle");
        project.getDependencies().add(scope.getName(), project.getDependencies().project(Map.of("path", bundleProject)));
        return configurations.resolvable("playgroundBundleFile", configuration -> {
            configuration.extendsFrom(scope.get());
            configuration.attributes(attributes -> attributes.attribute(Usage.USAGE_ATTRIBUTE,
                    project.getObjects().named(Usage.class, SiteBuild.PLAYGROUND_BUNDLE_USAGE)));
        });
    }

    /**
     * The XDL libraries at the XDL version of the documented Gradle. With {@code -PgradleInstallation} or
     * {@code -PgradleVersion}, it is that Gradle, and else the Gradle of {@code snippets/sources.properties}.
     */
    private static NamedDomainObjectProvider<ResolvableConfiguration> xdlClasspath(Project project, Directory root,
                                                                                  DirectoryProperty buildDir,
                                                                                  ProviderFactory providers) {
        boolean overridden = providers.gradleProperty("gradleInstallation").isPresent()
                || providers.gradleProperty("gradleVersion").isPresent();
        Provider<String> xdlVersion = providers.of(DocumentedGradle.class, spec -> {
            DocumentedGradle.Parameters parameters = spec.getParameters();
            parameters.getUpdating().set(overridden);
            parameters.getOffline().set(project.getGradle().getStartParameter().isOffline());
            parameters.getGradleVersionOverride().set(providers.gradleProperty("gradleVersion"));
            parameters.getGradleInstallationOverride().set(providers.gradleProperty("gradleInstallation"));
            parameters.getLockFile().set(root.file("snippets/sources.properties"));
            parameters.getCacheDirectory().set(buildDir.dir("language/cache"));
            parameters.getSettingsDirectory().set(root);
        }).map(text -> DocumentedGradle.Resolved.parse(text).xdlVersion());
        ConfigurationContainer configurations = project.getConfigurations();
        NamedDomainObjectProvider<DependencyScopeConfiguration> libraries = configurations.dependencyScope("xdlLibraries");
        for (String module : XDL_MODULES) {
            project.getDependencies().addProvider(libraries.getName(), xdlVersion.map(version -> "org.gradle.xdl:" + module + ":" + version));
        }
        ObjectFactory objects = project.getObjects();
        return configurations.resolvable("xdlClasspath", configuration -> {
            configuration.extendsFrom(libraries.get());
            configuration.attributes(attributes -> {
                attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.class, Usage.JAVA_RUNTIME));
                attributes.attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.class, Category.LIBRARY));
                attributes.attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.class, LibraryElements.JAR));
                attributes.attribute(TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE,
                        objects.named(TargetJvmEnvironment.class, TargetJvmEnvironment.STANDARD_JVM));
            });
        });
    }
}
