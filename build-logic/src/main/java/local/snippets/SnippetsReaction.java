package local.snippets;

import local.common.SiteBuild;

import org.gradle.api.NamedDomainObjectProvider;
import org.gradle.api.Project;
import org.gradle.api.artifacts.ConfigurationContainer;
import org.gradle.api.artifacts.DependencyScopeConfiguration;
import org.gradle.api.artifacts.ResolvableConfiguration;
import org.gradle.api.attributes.Category;
import org.gradle.api.attributes.Usage;
import org.gradle.api.file.Directory;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFile;
import org.gradle.api.model.ObjectFactory;
import org.gradle.api.provider.Provider;
import org.gradle.api.provider.ProviderFactory;
import org.gradle.api.tasks.TaskContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.xdl.Reaction;
import org.gradle.api.xdl.ReactionScope;

import java.util.List;

/** The reaction to the {@code snippets} block, which registers the tasks that write and check the snippets. */
public class SnippetsReaction implements Reaction<Snippets, Project> {

    private record Chain(
            TaskProvider<ResolveGradleSources> resolveGradle,
            TaskProvider<ResolveAcmeSources> resolveAcme,
            Provider<RegularFile> gradleSources,
            Provider<RegularFile> acmeSources,
            TaskProvider<GenerateGradleSnippets> gradle,
            TaskProvider<GenerateAcmeSnippets> acme,
            TaskProvider<GenerateInitSnippets> init,
            TaskProvider<GenerateSampleSnippets> samples,
            TaskProvider<GeneratePlaygroundBundle> playground) {
    }

    @Override
    public void on(Snippets data, Project project, ReactionScope scope) {
        project.getPluginManager().apply("base");
        project.getGradle().getSharedServices().registerIfAbsent("toolingApi", ToolingApi.class, spec -> {
        });
        TaskContainer tasks = project.getTasks();
        Directory root = project.getLayout().getSettingsDirectory();
        // Each task gets its own chain. The update chain resolves the newest sources, and the check chain takes the
        // Gradle version and the Acme Store commit from the lock file, so a new nightly does not make the check fail.
        ConfigurationContainer configurations = project.getConfigurations();
        NamedDomainObjectProvider<DependencyScopeConfiguration> closure = configurations.dependencyScope("closure");
        project.getDependencies().add(closure.getName(), data.playground().closure().get());
        NamedDomainObjectProvider<ResolvableConfiguration> closureClasspath = configurations.resolvable("closureClasspath",
                configuration -> {
                    configuration.extendsFrom(closure.get());
                    configuration.attributes(attributes -> attributes.attribute(Usage.USAGE_ATTRIBUTE,
                            project.getObjects().named(Usage.class, Usage.JAVA_RUNTIME)));
                });
        Chain update = chain(data, project, "ForUpdate", true, closureClasspath);
        Chain check = chain(data, project, "ForCheck", false, closureClasspath);
        RegularFile playgroundBundle = root.file(data.playground().output().get());
        List<String> sampleNames = data.samples().get().stream().map(sample -> sample.name().get()).toList();

        TaskProvider<UpdateSnippets> updateSnippets = tasks.register("updateSnippets", UpdateSnippets.class, task -> {
            task.setGroup("documentation");
            task.setDescription("Writes the snippets of the site that come from Gradle, Acme Store and the samples.");
            task.getGeneratedGradle().set(update.gradle().flatMap(GenerateGradleSnippets::getOutputDirectory));
            task.getGeneratedAcme().set(update.acme().flatMap(GenerateAcmeSnippets::getOutputDirectory));
            task.getGeneratedInit().set(update.init().flatMap(GenerateInitSnippets::getOutputDirectory));
            task.getGeneratedSamples().set(update.samples().flatMap(GenerateSampleSnippets::getOutputDirectory));
            task.getSampleNames().set(sampleNames);
            task.getGradleSourcesFile().set(update.gradleSources());
            task.getAcmeSourcesFile().set(update.acmeSources());
            task.getGradleDirectory().set(root.dir("snippets/gradle"));
            task.getAcmeDirectory().set(root.dir("snippets/acme"));
            task.getInitDirectory().set(root.dir("snippets/init"));
            task.getSnippetsDirectory().set(root.dir("snippets"));
            task.getSampleDirectories().from(sampleNames.stream().map(name -> root.dir("snippets/" + name)).toList());
            task.getLockFile().set(root.file("snippets/sources.properties"));
            task.getGeneratedPlaygroundBundle().set(update.playground().flatMap(GeneratePlaygroundBundle::getOutputFile));
            task.getPlaygroundBundleFile().set(playgroundBundle);
        });
        check.resolveGradle().configure(task -> task.mustRunAfter(SiteBuild.UPDATE_TASKS.toArray()));
        check.resolveAcme().configure(task -> task.mustRunAfter(SiteBuild.UPDATE_TASKS.toArray()));
        TaskProvider<CheckSnippets> checkSnippets = tasks.register("checkSnippets", CheckSnippets.class, task -> {
            task.setGroup("verification");
            task.setDescription("Checks that the committed snippets match what updateSnippets writes.");
            task.getGeneratedGradle().set(check.gradle().flatMap(GenerateGradleSnippets::getOutputDirectory));
            task.getGeneratedAcme().set(check.acme().flatMap(GenerateAcmeSnippets::getOutputDirectory));
            task.getGeneratedInit().set(check.init().flatMap(GenerateInitSnippets::getOutputDirectory));
            task.getGeneratedSamples().set(check.samples().flatMap(GenerateSampleSnippets::getOutputDirectory));
            task.getSampleNames().set(sampleNames);
            task.getGradleSourcesFile().set(check.gradleSources());
            task.getAcmeSourcesFile().set(check.acmeSources());
            task.getGradleDirectory().set(root.dir("snippets/gradle"));
            task.getAcmeDirectory().set(root.dir("snippets/acme"));
            task.getInitDirectory().set(root.dir("snippets/init"));
            task.getSnippetsDirectory().set(root.dir("snippets"));
            task.getLockFile().set(root.file("snippets/sources.properties"));
            task.getGeneratedPlaygroundBundle().set(check.playground().flatMap(GeneratePlaygroundBundle::getOutputFile));
            task.getPlaygroundBundleFile().set(playgroundBundle);
            task.getPlaygroundBundlePath().set(data.playground().output());
            task.getResultFile().set(project.getLayout().getBuildDirectory().file("site-snippets/check/check-snippets.txt"));
        });
        tasks.named("check").configure(task -> task.dependsOn(checkSnippets));

        // As :automation:language takes the XDL libraries, the variant takes the update chain with -PgradleInstallation or
        // -PgradleVersion, and the check chain, which reads the lock file, without them.
        ProviderFactory providers = project.getProviders();
        boolean overridden = providers.gradleProperty("gradleInstallation").isPresent()
                || providers.gradleProperty("gradleVersion").isPresent();
        Chain shared = overridden ? update : check;
        project.getConfigurations().consumable("playgroundBundleElements", configuration -> {
            configuration.attributes(attributes -> attributes.attribute(Usage.USAGE_ATTRIBUTE,
                    project.getObjects().named(Usage.class, SiteBuild.PLAYGROUND_BUNDLE_USAGE)));
            configuration.getOutgoing().artifact(shared.playground().flatMap(GeneratePlaygroundBundle::getOutputFile));
        });
    }

    private static Chain chain(Snippets data, Project project, String suffix, boolean updating,
                               NamedDomainObjectProvider<ResolvableConfiguration> closureClasspath) {
        TaskContainer tasks = project.getTasks();
        ProviderFactory providers = project.getProviders();
        Directory root = project.getLayout().getSettingsDirectory();
        DirectoryProperty buildDir = project.getLayout().getBuildDirectory();
        String mode = updating ? "update" : "check";
        boolean offline = project.getGradle().getStartParameter().isOffline();
        GradleSource gradle = data.gradle();
        AcmeSource acme = data.acme();
        InitSource init = data.init();
        Provider<String> javaVersion = providers.systemProperty("java.vendor")
                .zip(providers.systemProperty("java.version"), (vendor, version) -> vendor + " " + version);

        Provider<String> documentedGradle = providers.of(DocumentedGradle.class, spec -> {
            DocumentedGradle.Parameters parameters = spec.getParameters();
            parameters.getUpdating().set(updating);
            parameters.getOffline().set(offline);
            parameters.getStream().set(gradle.stream());
            parameters.getFloor().set(gradle.floor());
            parameters.getCeiling().set(gradle.ceiling());
            parameters.getGradleVersionOverride().set(providers.gradleProperty("gradleVersion"));
            parameters.getGradleInstallationOverride().set(providers.gradleProperty("gradleInstallation"));
            parameters.getLockFile().set(root.file("snippets/sources.properties"));
            parameters.getCacheDirectory().set(buildDir.dir("site-snippets/cache"));
            parameters.getSettingsDirectory().set(root);
        });
        TaskProvider<ResolveGradleSources> resolveGradle = tasks.register("resolveGradleSources" + suffix,
                ResolveGradleSources.class, task -> {
                    task.getDocumentedGradle().set(documentedGradle);
                    task.getToolsOverride().set(providers.gradleProperty("tools"));
                    task.getSourcesFile().set(buildDir.file("site-snippets/" + mode + "/gradle-sources.properties"));
                });
        TaskProvider<ResolveAcmeSources> resolveAcme = tasks.register("resolveAcmeSources" + suffix,
                ResolveAcmeSources.class, task -> {
                    task.getUpdating().set(updating);
                    task.getOffline().set(offline);
                    task.getRepository().set(acme.repository());
                    task.getRef().set(acme.ref());
                    task.getRefOverride().set(providers.gradleProperty("acmeRef"));
                    task.getLockFile().set(root.file("snippets/sources.properties"));
                    task.getCacheDirectory().set(buildDir.dir("site-snippets/cache"));
                    task.getSourcesFile().set(buildDir.file("site-snippets/" + mode + "/acme-sources.properties"));
                });
        Provider<RegularFile> gradleSources = resolveGradle.flatMap(ResolveGradleSources::getSourcesFile);
        Provider<RegularFile> acmeSources = resolveAcme.flatMap(ResolveAcmeSources::getSourcesFile);
        TaskProvider<CheckAcme> checkAcme = tasks.register("checkAcme" + suffix, CheckAcme.class, task -> {
            task.getGradleSourcesFile().set(gradleSources);
            task.getAcmeSourcesFile().set(acmeSources);
            task.getOffline().set(offline);
            task.getJavaVersion().set(javaVersion);
            task.getResultFile().set(buildDir.file("site-snippets/" + mode + "/check-acme.txt"));
        });

        TaskProvider<GenerateGradleSnippets> gradleSnippets = tasks.register("generateGradleSnippets" + suffix,
                GenerateGradleSnippets.class, task -> {
                    task.getGradleSourcesFile().set(gradleSources);
                    task.getOffline().set(offline);
                    task.getJavaVersion().set(javaVersion);
                    task.getVersion().set(gradleSources.map(file -> GradleSources.read(file.getAsFile()).version()));
                    task.getDistributionUrl().set(gradleSources.map(file -> GradleSources.read(file.getAsFile()).distributionUrl()));
                    task.getOutputDirectory().set(buildDir.dir("snippets/" + mode + "/gradle"));
                });
        TaskProvider<GenerateAcmeSnippets> acmeSnippets = tasks.register("generateAcmeSnippets" + suffix,
                GenerateAcmeSnippets.class, task -> {
                    task.getAcmeSourcesFile().set(acmeSources);
                    task.getGradleSourcesFile().set(gradleSources);
                    task.getAcmeCheckFile().set(checkAcme.flatMap(CheckAcme::getResultFile));
                    task.getRepository().set(acme.repository());
                    task.getCommitLink().set(acme.commitLink());
                    task.getArchiveLink().set(acme.archiveLink());
                    task.getFiles().set(SnippetConfig.entries(acme.files().get()));
                    task.getLinks().set(SnippetConfig.links(acme.links().getOrElse(List.of())));
                    task.getTree().set(acme.tree().map(SnippetConfig::tree));
                    task.getOutputDirectory().set(buildDir.dir("snippets/" + mode + "/acme"));
                });
        TaskProvider<GenerateInitSnippets> initSnippets = tasks.register("generateInitSnippets" + suffix,
                GenerateInitSnippets.class, task -> {
                    task.getGradleSourcesFile().set(gradleSources);
                    task.getOffline().set(offline);
                    task.getJavaVersion().set(javaVersion);
                    task.getFiles().set(SnippetConfig.entries(init.files().get()));
                    task.getTreeNotes().set(SnippetConfig.notes(init.treeNotes().getOrElse(List.of())));
                    task.getTreeCollapsed().set(init.treeCollapsed().getOrElse(List.of()));
                    task.getBuildDuration().set(init.buildDuration());
                    task.getKotlinPluginFiles().set(SnippetConfig.entries(init.kotlinPluginFiles().getOrElse(List.of())));
                    if (init.change().isPresent()) {
                        StarterChange change = init.change().get();
                        task.getChangeFile().set(change.file());
                        task.getChangeAfter().set(change.after());
                        task.getChangeLine().set(change.line());
                    }
                    task.getOutputDirectory().set(buildDir.dir("snippets/" + mode + "/init"));
                });
        TaskProvider<GenerateSampleSnippets> sampleSnippets = tasks.register("generateSampleSnippets" + suffix,
                GenerateSampleSnippets.class, task -> {
                    task.getGradleSourcesFile().set(gradleSources);
                    task.getSamplesDirectory().set(root.dir("samples"));
                    task.getSamples().set(SnippetConfig.samples(data.samples().get()));
                    task.getOffline().set(offline);
                    task.getJavaVersion().set(javaVersion);
                    task.getOutputDirectory().set(buildDir.dir("snippets/" + mode + "/samples"));
                });
        ConfigurationContainer configurations = project.getConfigurations();
        ObjectFactory objects = project.getObjects();
        NamedDomainObjectProvider<DependencyScopeConfiguration> bundleScope =
                configurations.dependencyScope("playgroundAppBundle" + suffix);
        project.getDependencies().addProvider(bundleScope.getName(), documentedGradle.map(text ->
                GeneratePlaygroundBundle.MODULE + ":" + DocumentedGradle.Resolved.parse(text).xdlVersion()));
        NamedDomainObjectProvider<ResolvableConfiguration> bundle = configurations.resolvable(
                "playgroundAppBundleArchive" + suffix, configuration -> {
                    configuration.extendsFrom(bundleScope.get());
                    configuration.attributes(attributes -> {
                        attributes.attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.class, Category.LIBRARY));
                        attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.class, GeneratePlaygroundBundle.USAGE));
                    });
                });
        TaskProvider<GeneratePlaygroundBundle> playground = tasks.register("generatePlaygroundBundle" + suffix,
                GeneratePlaygroundBundle.class, task -> {
                    task.getBundleArchive().from(bundle);
                    task.getClosureClasspath().from(closureClasspath);
                    task.getOutputFile().set(buildDir.file("snippets/" + mode + "/playground/" + GeneratePlaygroundBundle.BUNDLE));
                });
        return new Chain(resolveGradle, resolveAcme, gradleSources, acmeSources, gradleSnippets, acmeSnippets,
                initSnippets, sampleSnippets, playground);
    }
}
