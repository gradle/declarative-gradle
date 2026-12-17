---
description: "How to create a starter build or a declarative plugin project with gradle init, run it, sync it and open it in your editor."
---

# Create new builds

With one command, `gradle init --type basic --dsl xdl`, you create a working Gradle build with XDL files.
`init` can create two kinds of builds:

- a starter build, with a [declarative plugin](../glossary.md#declarative-plugin) in `build-logic/` and an `app` project that uses it;
- a declarative plugin project, with its [reaction](../glossary.md#reaction) in Java or in Kotlin.

For other build types, such as `application` or `groovy-gradle-plugin`, `init` refuses `--dsl xdl`.
There are no published declarative plugins for Java, Kotlin or Android projects.
See [Project status](../resources/status.md#works).
You cannot write a reaction in Groovy.

The generated files are a small part of the greeting sample, the example of [Configure a Gradle build](../gradle/builds.md) and [Write declarative plugins](../gradle/plugins.md).
They have the same names, so the examples on these pages fit the generated build.

## What you need { #what-you-need }

You need Java 17 or later to run Gradle, and the `curl` and `unzip` commands.
You need no Gradle installation.
`init` must run with a Gradle version that includes XDL, so you download such a version on this page.

### Get a Gradle version that includes XDL { #get-gradle }

!!! tip "Already have a Gradle version that includes XDL?"
    If Gradle prints a version that includes XDL when you run `gradle --version`, skip this section.

Download the newest Gradle version that includes XDL, and unzip it in a folder of your choice:

```bash title="Terminal"
--8<-- "gradle/download.sh"
```

With the last command, you put the `bin` folder of this Gradle installation first on your `PATH`, for this terminal only.
Run the commands of this page in the same terminal.

Without `curl` and `unzip`, download the distribution with this button, and unzip it in a folder of your choice:

[Download Gradle {{ gradle_version }}][gradle-distribution]{ .md-button .xdl-download }

Then add its `bin` folder to your `PATH`.

## Create a starter build { #starter-build }

1. Create an empty folder, and run `init` in it:

    ```bash title="Terminal"
    mkdir greeting-demo
    cd greeting-demo
    gradle init --type basic --dsl xdl
    ```

    `init` asks some questions, such as the project name.
    To keep the default answers, press Enter.
    Then `init` writes the build, and prints the warning `XDL is an experimental feature.`
    The wrapper of the new build names the Gradle version that ran `init`, so `./gradlew` runs this version from now on.

2. Run the `greet` task of the `app` project:

    ```bash title="Terminal"
    ./gradlew -q :app:greet
    ```

    The first run takes longer than the next runs, because Gradle compiles the plugin in `build-logic/`.
    The task prints a greeting:

    ``` { .text .xdl-output title="Output" }
    --8<-- "init/output/greet.txt"
    ```

    The word `Hello` is the [schema default](../glossary.md#schema-default) of the `greeting` property, in the schema of the plugin.
    To change it, add `greeting "Hi"` in the `greetingApp` block of `app/build.gradle.xdl`:

    ``` { .xdl .xdl-project title="app/build.gradle.xdl (excerpt)" hl_lines="3" }
    --8<-- "init/starter-changed/app/build.gradle.xdl"
    ```

    Run the task again:

    ```bash title="Terminal"
    ./gradlew -q :app:greet
    ```

    The task prints the new greeting:

    ``` { .text .xdl-output title="Output" }
    --8<-- "init/output/greet-changed.txt"
    ```

3. Write the schema universes of the build for your editor:

    ```bash title="Terminal"
    --8<-- "tools-on-path.sh"
    xdl-gradle-sync sync .
    ```

    [xdl-gradle-sync](../tools/xdl-gradle-sync.md) provides the [schema universes](../glossary.md#schema-universe) of the build to your editor.
    For the details, see [In your editor](../gradle/integration.md#editor).
    On its last line, `xdl-gradle-sync` names the file that it wrote:

    ``` { .text .xdl-output title="Output" }
    --8<-- "init/output/sync.txt"
    ```

    Without this step, your editor reports errors in the build files, because the [language server](../glossary.md#language-server) does not have the schema universes of the build.
    Run the [sync](../glossary.md#sync) again when you change the plugins of the build.
    For all the cases, see [When to re-sync](../tools/xdl-gradle-sync.md#when-to-re-sync).

4. Open the build in your editor:

    1. Install the editor package for [IntelliJ IDEA](../tools/editors/intellij.md), [VS Code](../tools/editors/vscode.md), [Neovim](../tools/editors/neovim.md) or [Emacs](../tools/editors/emacs.md).
    2. Open the `greeting-demo` folder.
       In IntelliJ IDEA, add an empty `settings.gradle` file to the folder, as in [Import a build](../tools/editors/intellij.md#import), then use File | Open.
       In VS Code, run `code .` from the folder.
       In Neovim or Emacs, open a file of the build.
    3. Open `app/build.gradle.xdl`.
       The editor shows no diagnostics.
       Hover `recipient`, and the editor shows its kind and its qualified name in a tooltip.

    When the editor was open during the sync, the server loads the new schemas within 5 seconds, with no restart.

You can also run `init` with no options.
Then select the type "Basic (build structure only)" and the build script DSL "XDL".

### What is in the starter build { #starter-layout }

``` { .text .xdl-file-tree title="File tree" }
--8<-- "init/starter-tree.txt"
```

!!! tip "A run, step by step"

    For what Gradle does with these files when you run `greet`, see [A run of the starter build](../gradle/integration.md#starter-run).

### Add to the starter build { #add-to-starter }

The starter build has the names of the greeting sample, so the snippets of the reference pages fit it.
Add to it in this order, because the later snippets contain the properties that you add in the first step:

1. Add properties, such as `tags` or `letterCase`, to the schema of the plugin, and read them in the reaction.
   See [Schema](../gradle/plugins.md#the-schema) and [Reactions](../gradle/plugins.md#reactions).
2. Give a value to all the projects, in the `defaults` of the settings file.
   See [Defaults and their layers](../gradle/builds.md#defaults-and-their-layers).
3. Ship defaults and a [preset](../glossary.md#preset), such as `friendlyGreeting`, in the [plugin descriptor](../glossary.md#plugin-descriptor).
   See [Shipping defaults and presets](../gradle/plugins.md#defaults-and-presets).
   Then use the preset in a project file.
   See [Presets](../gradle/builds.md#presets).

## Create a plugin project { #plugin-project }

In a plugin project, Gradle builds a declarative plugin, as in `build-logic/` of the starter build above.
`init` creates the same plugin, `com.example.greeting`, as a build of its own, which other builds can use.

1. Create an empty folder, and run `init` in it with the language of the reaction:

    === "Java"

        ```bash title="Terminal"
        mkdir greeting-plugin
        cd greeting-plugin
        gradle init --type java-gradle-plugin --dsl xdl
        ```

    === "Kotlin"

        ```bash title="Terminal"
        mkdir greeting-plugin
        cd greeting-plugin
        gradle init --type kotlin-gradle-plugin --dsl xdl
        ```

2. Build the plugin:

    ```bash title="Terminal"
    ./gradlew build
    ```

    Gradle builds the jar of the plugin, `build/libs/greeting-plugin.jar`.
    Gradle prints the result of the build:

    ``` { .text .xdl-output title="Output" }
    --8<-- "init/output/plugin-build.txt"
    ```

The project file has only a project [root](../glossary.md#root), `declarativePlugins {}` for Java or `declarativePluginsKotlin {}` for Kotlin.
The schema, the plugin descriptor and the reaction are in `src/main/`, as in the `build-logic/` folder of the starter build.
For Kotlin, the settings file also has the declarations of the Kotlin toolchain for the build classpath, and of Maven Central for the Kotlin artifacts.

These project roots have no test setup, so `init` creates no tests.
For these project roots, see [Build of the plugin project](../gradle/plugins.md#build-setup).

## Where to go next { #where-next }

- [Where values come from](../tools/editors/features.md#where-values-come-from): the provenance of each value of a build file, in your editor.
- [Configure a Gradle build](../gradle/builds.md): the settings file, the project files, and the layers of defaults.
- [Write declarative plugins](../gradle/plugins.md): change the schema and the reaction of the plugin.
- [Explore a sample build](sample-build.md): a larger build that is configured fully in XDL.

--8<-- "gradle/links.md"
