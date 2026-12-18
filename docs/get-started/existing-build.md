---
description: "How to migrate a build from Kotlin or Groovy scripts to XDL: the wrapper, the settings file, then each project and its convention plugins."
---

# Migrate an existing build

A Gradle version that includes XDL evaluates `settings.gradle.xdl` and `build.gradle.xdl` files.
Its distribution also includes the [tools for editors and coding agents](../tools/distribution.md).
You install the editor package for your editor separately, from the page of [IntelliJ IDEA](../tools/editors/intellij.md), [VS Code](../tools/editors/vscode.md), [Neovim](../tools/editors/neovim.md) or [Emacs](../tools/editors/emacs.md).

To migrate an existing build to XDL:

1. [Update the Gradle wrapper](#wrapper).
2. [Migrate the settings file to XDL](#settings), and move any code of the settings script to a [settings plugin](#settings-plugin).
3. Write a [declarative plugin](../glossary.md#declarative-plugin) in your build, which wraps the existing plugins of your projects.
4. [Migrate the projects to XDL](#projects), one at a time, and [keep the other projects](#mixed) in Kotlin or Groovy.
5. For each [convention plugin](../glossary.md#convention-plugin), [wrap it](#wrap-convention-plugins) while you migrate its projects, then [replace it](#replace-convention-plugins) when all of them are in XDL.

For a new build, see [Create new builds](new-builds.md).

!!! note "What stays the same"
    Gradle still runs the build scripts of the [projects that you keep](#mixed) in Kotlin or Groovy, with their plugins.
    A [declarative plugin](../glossary.md#declarative-plugin) of your build can [wrap](../gradle/other-plugins.md#wrap) the plugins of Gradle, published plugins and local plugins.
    Gradle runs the tasks of your projects as in any Gradle build, with [incremental builds](https://docs.gradle.org/current/userguide/incremental_build.html) and the [build cache](https://docs.gradle.org/current/userguide/build_cache.html).
    A build with XDL works with the [Configuration Cache and Isolated Projects](../gradle/integration.md#configuration-cache).

[Download sample](../samples/existing-build.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="existing-build.zip" }

On this page, you migrate the existing-build sample, a build with Kotlin DSL scripts.
In this sample, Gradle applies the `application` plugin to `app`, which depends on `lib`.
To `lib`, it applies a [convention plugin](../glossary.md#convention-plugin) of `build-logic`.
The sample already has the Gradle wrapper of the first step.
Each of the other steps has a download of the sample as it is after the step.

## Update the Gradle wrapper { #wrapper }

Create a new branch of your build first, because in the steps of this page, you change its wrapper and its build files.
A build can use XDL when its Gradle wrapper names a Gradle version that includes XDL.
The newest such version is in this command.
Run it from the root of the build:

```bash title="Terminal"
--8<-- "gradle/wrapper.sh"
```

The `wrapper` task writes the version in `gradle/wrapper/gradle-wrapper.properties`:

```properties title="gradle/wrapper/gradle-wrapper.properties"
--8<-- "gradle/wrapper.properties"
```

Run the `wrapper` task a second time, so that the new Gradle version also writes the wrapper jar and the `gradlew` scripts:

```bash title="Terminal"
./gradlew wrapper
```

Commit the wrapper files.
On each machine, the wrapper downloads this distribution at the first `./gradlew` command.
For the other changes of this version, see its [release notes][gradle-release-notes].

!!! tip "With a coding agent"

    With the `gradle-wrapper-upgrade` skill of [gradle/gradle-skills](https://github.com/gradle/gradle-skills#gradle-wrapper-upgrade-), your coding agent upgrades the wrapper to a version that you name, and checks that the build still configures.

!!! note "A new build that has only XDL files"

    The `wrapper` task runs with the Gradle that the build uses now.
    A Gradle version that does not include XDL does not find a build in a folder that has only `settings.gradle.xdl`.
    Add an empty `settings.gradle` file next to it, run the task, then delete the empty file.
    A Gradle version that includes XDL uses `settings.gradle.xdl` when both files are present, and reports a warning in its problems report.

## Migrate the settings file to XDL { #settings }

[Download the result](../samples/existing-build-settings.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="existing-build-settings.zip" }

A `build.gradle.xdl` file requires a `settings.gradle.xdl` file, so migrate the settings file first.
Translate the settings script of the build into a `settings.gradle.xdl`.
For example, here is the settings script of the sample:

``` { .kotlin title="settings.gradle.kts" }
--8<-- "existing-build/settings.gradle.kts"
```

In XDL, the same settings, except the build cache, are:

``` { .xdl .xdl-settings title="settings.gradle.xdl" }
--8<-- "existing-build/variants/settings/excerpts/settings-moved.gradle.xdl"
```

You translate a Groovy `settings.gradle` the same way.
A repository is `:gradlePluginPortal`, `:mavenCentral`, or the URL of a Maven repository, as a string.
For each block, see [Structure of `settings.gradle.xdl`](../gradle/builds.md#settings-structure).

Then delete the settings script.
If both files are present, Gradle uses `settings.gradle.xdl`, and reports a warning in its problems report.

### When the settings script contains more { #settings-plugin }

A `settings.gradle.xdl` file contains:

- the name of the root project, and the included projects;
- the plugin management, and the settings plugins;
- the repositories;
- defaults and [presets](../glossary.md#preset).

It contains no code.
When your settings script contains other code, such as the configuration of the build cache, move this code to a settings plugin of your build.
It is a regular `Plugin<Settings>`, in an included build:

``` { .java title="settings-plugin/src/main/java/com/example/settings/SettingsPlugin.java (excerpt)" }
--8<-- "existing-build/variants/settings/settings-plugin/src/main/java/com/example/settings/SettingsPlugin.java"
```

``` { .kotlin title="settings-plugin/build.gradle.kts" }
--8<-- "existing-build/variants/settings/settings-plugin/build.gradle.kts"
```

Its build also has a settings script, with `rootProject.name = "settings-plugin"`.
Then include this build, and declare the plugin, in `settings.gradle.xdl`:

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }
--8<-- "existing-build/variants/settings/excerpts/settings-plugin.gradle.xdl"
```

Gradle runs this plugin as it runs the code of a settings script.
Gradle does not validate the values that the plugin sets.
The [tools for provenance](../gradle/builds.md#provenance) do not show them either.

Run the application of the sample:

```bash title="Terminal"
./gradlew -q :app:run
```

Gradle builds `lib`, and runs the application of `app`, which prints the greeting:

``` { .text .xdl-output title="Output" }
--8<-- "existing-build/variants/settings/output.txt"
```

## Keep your build scripts { #mixed }

With a `settings.gradle.xdl`, Gradle still runs the build scripts of the projects, `build.gradle.kts` and `build.gradle`.
Gradle applies their plugins as before, also the convention plugins of an included build that you list in `includedBuilds` of `settings.gradle.xdl`.
You can migrate the projects to XDL one at a time, and keep the other projects in Kotlin or Groovy.
You configure [declarative plugins](../glossary.md#declarative-plugin) only in XDL files, not in Kotlin or Groovy build scripts.
A project with a build script still has its convention plugins until you migrate it to XDL.
In the sample, `lib` still has its Kotlin build script, with the convention plugin `strict-java-conventions` of `build-logic`:

``` { .kotlin title="lib/build.gradle.kts" }
--8<-- "existing-build/lib/build.gradle.kts"
```

## Where you put the code of your scripts { #script-code }

For each kind of code of a Kotlin or Groovy script, here is its place in a build with XDL:

| In a Kotlin or Groovy script | In a build with XDL |
| --- | --- |
| A `plugins { }` block in a project | The `plugins` list of `settings.gradle.xdl`. The project file starts with the block of a [root](../glossary.md#root) of the plugin. |
| Values that several projects share | [Defaults](../gradle/builds.md#defaults-and-their-layers) of the settings file, or a [preset](../gradle/builds.md#presets) that the projects invoke. See [When projects use convention plugins](#convention-plugins). |
| An `if`, or other logic for a project | A [reaction](../gradle/plugins.md#reactions) of a declarative plugin of your build. |
| A value from the environment | A reaction, which reads the environment with the Gradle API. See [Values from the environment](../gradle/patterns.md#environment). |
| A one-off task | An [extension](../glossary.md#extension) of the schema of your plugin, with its reaction. You activate it in the project files that need it. See [One-off build logic](../gradle/patterns.md#one-off). |
| Code of the settings script | A [settings plugin](#settings-plugin) of your build. |

## Migrate projects to XDL { #projects }

[Download the result](../samples/existing-build-app.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="existing-build-app.zip" }

A build script often contains both the [build definition](../glossary.md#build-definition) of the project and [build logic](../glossary.md#build-logic).
In XDL, the project file contains the build definition, and the [reactions](../glossary.md#reaction) of a declarative plugin contain the build logic.

A project file contains one [top-level body](../language/basics.md#one-body), the block of a [root](../glossary.md#root) that a [declarative plugin](../glossary.md#declarative-plugin) declares.
There are no published declarative plugins for Java, Kotlin or Android projects.
For such a project, write a declarative plugin in your build that wraps the existing plugins of the project:

1. Follow the steps of [Create a plugin project](new-builds.md#plugin-project).
   When your build already has an included build of plugins, such as `build-logic`, apply `xdl-gradle-plugin` in its build script instead.
2. Write its schema and its reactions.
   See [Write declarative plugins](../gradle/plugins.md).
   The reactions apply the existing plugins.
   See [Wrap existing plugins](../gradle/other-plugins.md#wrap).
3. Include its build, and declare the plugin, in `settings.gradle.xdl`.
4. Replace the build script of the project with a `build.gradle.xdl`, which contains the block of the root of the plugin.

In the sample, `app` has this build script:

``` { .kotlin title="app/build.gradle.kts" }
--8<-- "existing-build/app/build.gradle.kts"
```

In the build script of `build-logic`, you apply `xdl-gradle-plugin`, beside `kotlin-dsl`, which builds the convention plugins:

``` { .kotlin title="build-logic/build.gradle.kts" }
--8<-- "existing-build/variants/app/build-logic/build.gradle.kts"
```

In `build-logic`, a greeting plugin wraps the `application` plugin.
Its schema declares a property for the main class, the recipient of the greeting and the dependencies of the app.
The project file of `app` contains the block of its root:

<div class="grid pair" markdown>

```xdls title="build-logic/src/main/xdl/greeting.xdls"

--8<-- "existing-build/variants/app/build-logic/src/main/xdl/greeting.xdls"

```

``` { .xdl .xdl-project title="app/build.gradle.xdl" }

--8<-- "existing-build/variants/app/app/build.gradle.xdl"

```

</div>

The reaction of the root applies `application`, sets its main class, and passes the recipient to the `run` task.
It also adds a project dependency for each entry of `implementation`.
You declare the plugin in the settings file:

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }
--8<-- "existing-build/variants/app/excerpts/greeting-plugin.gradle.xdl"
```

Then delete the build script of the project.
If both files are present, Gradle uses `build.gradle.xdl`, and reports a warning in its problems report.

Run [xdl-gradle-sync](../tools/xdl-gradle-sync.md#when-to-re-sync), so that the [language server](../glossary.md#language-server) of your editor has the schema of the new plugin.

Run the application again:

```bash title="Terminal"
./gradlew -q :app:run
```

The greeting plugin configures `app`, and the output stays the same:

``` { .text .xdl-output title="Output" }
--8<-- "existing-build/variants/app/output.txt"
```

### When projects use convention plugins { #convention-plugins }

A convention plugin applies plugins, sets values that several projects share, and can contain [build logic](../glossary.md#build-logic).
In the sample, `java-conventions` applies `java-library`, sets the group and the Java release, and writes the name of the project in the jar manifest.
`strict-java-conventions` applies it, and adds options of the Java compiler:

<div class="grid pair" markdown>

``` { .kotlin title="build-logic/src/main/kotlin/java-conventions.gradle.kts" }

--8<-- "existing-build/build-logic/src/main/kotlin/java-conventions.gradle.kts"

```

``` { .kotlin title="build-logic/src/main/kotlin/strict-java-conventions.gradle.kts" }

--8<-- "existing-build/build-logic/src/main/kotlin/strict-java-conventions.gradle.kts"

```

</div>

In a build with XDL, you write the values that projects share in the [defaults rules](../glossary.md#defaults-rule) and presets of `settings.gradle.xdl`.
The reactions of a declarative plugin apply the plugins, and contain the build logic.
Migrate in two steps:

1. While you migrate the projects of a convention plugin, wrap it.
2. When all these projects are in XDL, replace it.

With this order, a value is never in two places.

#### Wrap a convention plugin { #wrap-convention-plugins }

[Download the result](../samples/existing-build-wrapped.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="existing-build-wrapped.zip" }

The reaction of the declarative plugin of the project applies the convention plugin by its id, as it applies any plugin.
In the sample, a second plugin of `build-logic`, `com.example.library`, contributes the root `Library`, with the [block name](../glossary.md#block-name) `library`.
Its reaction applies `strict-java-conventions`:

``` { .java title="build-logic/src/main/java/com/example/library/LibraryReaction.java" }
--8<-- "existing-build/variants/wrapped/build-logic/src/main/java/com/example/library/LibraryReaction.java"
```

You list `com.example.library` in the settings file, like `com.example.greeting`.
The root has no properties yet, so the project file of `lib` contains an empty block:

``` { .xdl .xdl-project title="lib/build.gradle.xdl" }
--8<-- "existing-build/variants/wrapped/lib/build.gradle.xdl"
```

Until you replace the convention plugin, Gradle does not validate its values, and the tools for provenance do not show them.
Run the application again:

```bash title="Terminal"
./gradlew -q :app:run
```

The output stays the same:

``` { .text .xdl-output title="Output" }
--8<-- "existing-build/variants/wrapped/output.txt"
```

When your convention plugins are in `buildSrc`, write the declarative plugin in an included build, because you declare it in the settings file.
Its reaction can apply a convention plugin of `buildSrc` by its id too.
A reaction cannot use the classes of `buildSrc`, at compile time or at run time.
To reuse code of `buildSrc` in a reaction, move this code to `build-logic` first.

#### Replace a convention plugin { #replace-convention-plugins }

[Download the result](../samples/existing-build-replaced.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="existing-build-replaced.zip" }

When all the projects of the convention plugin are in XDL, replace it:

1. Declare a property for each of its values in the schema of the declarative plugin.
2. Write the values that all the projects share in a defaults rule of the settings file.
3. Write the values for only some projects in a preset of the settings file.
4. Move the plugins that it applies, and its build logic, to the reaction.
5. Delete the convention plugin.

In the sample, `library.xdls` declares a property of the root `Library` for each of these values.
In the settings file, the defaults rule sets the group and the Java release of every `library`, and the preset `strict` sets the compiler options:

<div class="grid pair" markdown>

```xdls title="build-logic/src/main/xdl/library.xdls"

--8<-- "existing-build/variants/replaced/build-logic/src/main/xdl/library.xdls"

```

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }

--8<-- "existing-build/variants/replaced/excerpts/settings-defaults.gradle.xdl"

```

</div>

The reaction applies `java-library`, configures the project and its tasks with these values, and contains the build logic of the convention plugins:

``` { .java title="build-logic/src/main/java/com/example/library/LibraryReaction.java" }
--8<-- "existing-build/variants/replaced/build-logic/src/main/java/com/example/library/LibraryReaction.java"
```

In the project file of `lib`, you invoke the preset in place of the block of the root:

``` { .xdl .xdl-project title="lib/build.gradle.xdl" }
--8<-- "existing-build/variants/replaced/lib/build.gradle.xdl"
```

`build-logic` then contains only declarative plugins, so you write its build files in XDL, with the `declarativePlugins` root of a [plugin project](../gradle/plugins.md#build-setup).
Run the application again:

```bash title="Terminal"
./gradlew -q :app:run
```

The output stays the same:

``` { .text .xdl-output title="Output" }
--8<-- "existing-build/variants/replaced/output.txt"
```

For the provenance of each value of `lib`, see [Getting provenance](../gradle/builds.md#provenance).

## Where to go next { #where-next }

- [Tools in the distribution](../tools/distribution.md): find the language server and the other tools of your build.
- [IntelliJ IDEA](../tools/editors/intellij.md), [VS Code](../tools/editors/vscode.md), [Neovim](../tools/editors/neovim.md) or [Emacs](../tools/editors/emacs.md): set up your editor.
- [Configure a Gradle build](../gradle/builds.md): the settings file, the project files, and the layers of defaults.
- [Wrap existing plugins](../gradle/other-plugins.md#wrap): the reactions that apply the existing plugins of your projects.
- [Explore a sample build](sample-build.md): a larger build that is configured fully in XDL.

--8<-- "gradle/links.md"
