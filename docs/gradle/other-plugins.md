---
description: "How declarative plugins work together through their schemas and the Gradle API, and how a declarative plugin wraps plugins that are not declarative."
---

# Work with other plugins

XDL has no API for the [build logic](../glossary.md#build-logic) of plugins to work together.
Plugins work together through their [schemas](plugins.md#the-schema), and through the Gradle API.
The two sections of this page have different samples.
[Work with declarative plugins](#declarative) is about [declarative plugins](../glossary.md#declarative-plugin) that work with each other.
[Wrap existing plugins](#wrap) is about a declarative plugin that applies and configures plugins that are not declarative.

## Work with declarative plugins { #declarative }

[Download sample](../samples/other-plugins.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="other-plugins.zip" }

The examples of this section are from one build.
Its `build-logic` contains two plugins, `com.example.greeting` and `com.example.docs`, and a library that both plugins share.
Its greeting plugin is a smaller version of the plugin of [Write declarative plugins](plugins.md).

``` { .text .xdl-file-tree title="File tree" }

--8<-- "other-plugins/build-logic-tree.txt"

```

In the settings file, you declare both plugins:

``` { .xdl .xdl-settings title="settings.gradle.xdl" }

--8<-- "other-plugins/settings.gradle.xdl"

```

In `app/build.gradle.xdl`, you configure the [root](../language/basics.md#roots) `greetingApp` of the greeting plugin.
In `docs/build.gradle.xdl`, you configure the root `docsSite` of `com.example.docs`:

<div class="grid pair" markdown>

``` { .xdl .xdl-project title="app/build.gradle.xdl" }

--8<-- "other-plugins/app/build.gradle.xdl"

```

``` { .xdl .xdl-project title="docs/build.gradle.xdl" }

--8<-- "other-plugins/docs/build.gradle.xdl"

```

</div>

Each task that the plugins register prints one line:

```bash title="Terminal"
./gradlew -q :app:greet :app:mention :app:docs :docs:docs :docs:site
```

``` { .text .xdl-output title="Output" }

--8<-- "other-plugins/output/tasks.txt"

```

### Depend on another plugin { #depend }

When your plugin depends on another plugin, declare the other plugin in the `plugins [ … ]` list of your [descriptor](plugins.md#the-descriptor).
The descriptor of `com.example.docs` has `com.example.greeting` in its `plugins` list:

``` { .xdl .xdl-descriptor title="build-logic/docs/src/main/xdl/com.example.docs.xdl" }

--8<-- "other-plugins/build-logic/docs/src/main/xdl/com.example.docs.xdl"

```

For the effects of this declaration, see [Plugin descriptor](plugins.md#the-descriptor).
When Gradle applies your plugin, it applies the other plugin too.
In each project, the [reactions](plugins.md#reactions) of the other plugin run before yours, unless the two plugins are in a cycle of dependencies.

Your plugin project also requires the other plugin on its classpath.
Declare it in the `dependencies { }` block of the `declarativePlugins` root, as `{ project ":greeting" }` for a plugin project of the same build:

``` { .xdl .xdl-project title="build-logic/docs/build.gradle.xdl" }

--8<-- "other-plugins/build-logic/docs/build.gradle.xdl"

```

Use `api` when your [schema types](../glossary.md#schema-type) carry the [traits](../language/extensions.md#traits) of the other plugin, because your [generated facades](plugins.md#generated-facades) then extend its facades.
Otherwise, `implementation` is enough.
The root `DocsSite` carries the trait `Documented` of the library `greeting-common`, so the library is an `api` dependency.
No schema type of `com.example.docs` carries a trait of the greeting plugin, so the greeting plugin is an `implementation` dependency.
Without the dependency on the other plugin, the code generator rejects the descriptor.
For example, take a version of `com.example.docs` that has no dependency on the greeting plugin, and whose schema imports nothing from it.
With this version, `./gradlew :docs:site` fails:

``` { .text .xdl-output title="Output" }

--8<-- "other-plugins/variants/no-dependency-no-mention/output.txt"

```

When your schema imports a [package](../language/packages.md#packages) of the other plugin, the code generator rejects the schema first, as in [Extend the model of another plugin](#extend).

Without the `plugins [ … ]` list, Gradle does not apply the other plugin for you.
When you declare both plugins, they have no dependency, and Gradle runs their reactions in no defined order.

### Share a schema and its reactions { #shared-schema }

Plugins can share schema types and traits, and the reactions for them.
Put the shared schema and its reactions in a library project that has no descriptor.
In its project file, use the `declarativePlugins` root too.
The library `greeting-common` contains the trait `Documented`, and a reaction that registers a `docs` task:

``` { .xdl .xdl-project title="build-logic/greeting-common/build.gradle.xdl" }

--8<-- "other-plugins/build-logic/greeting-common/build.gradle.xdl"

```

```xdls title="build-logic/greeting-common/src/main/xdl/common.xdls"

--8<-- "other-plugins/build-logic/greeting-common/src/main/xdl/common.xdls"

```

``` { .java .xdl-reaction title="build-logic/greeting-common/src/main/java/com/example/greeting/common/DocumentedReaction.java (excerpt)" }

--8<-- "other-plugins/build-logic/greeting-common/src/main/java/com/example/greeting/common/DocumentedReaction.java"

```

For each plugin that uses the library:

- declare the library in the `dependencies { }` block of the plugin project;
- import the package of the library in the schema, and put the shared traits on the roots;
- list the shared reactions in the `reactions [ … ]` list of the descriptor.

Here are the three steps for the greeting plugin:

``` { .xdl .xdl-project title="build-logic/greeting/build.gradle.xdl" }

--8<-- "other-plugins/build-logic/greeting/build.gradle.xdl"

```

<div class="grid pair" markdown>

```xdls title="build-logic/greeting/src/main/xdl/greeting.xdls"

--8<-- "other-plugins/build-logic/greeting/src/main/xdl/greeting.xdls"

```

``` { .xdl .xdl-descriptor title="build-logic/greeting/src/main/xdl/com.example.greeting.xdl" }

--8<-- "other-plugins/build-logic/greeting/src/main/xdl/com.example.greeting.xdl"

```

</div>

The steps are the same for `com.example.docs`.
Its project file and its descriptor are in [Depend on another plugin](#depend).
In its schema, the root `DocsSite` carries `Documented`:

```xdls title="build-logic/docs/src/main/xdl/docs.xdls (excerpt)"

--8<-- "other-plugins/excerpts/docs-site.xdls"

```

A shared reaction runs once for each [definition](../language/basics.md#roots) of a root that carries its trait, also when the descriptors of several applied plugins list it.
Here, both descriptors list `DocumentedReaction`, but it registers only one `docs` task in `app`, and one in `docs`.

### Extend the model of another plugin { #extend }

A schema can declare an [extension](../language/extensions.md#extensions) for a root, a record, an extension or a trait of another plugin.
The schema of `com.example.docs` imports the package of the greeting plugin, and declares the extension `Mention` for the root `GreetingApp`:

```xdls title="build-logic/docs/src/main/xdl/docs.xdls (excerpt)"

--8<-- "other-plugins/excerpts/mention.xdls"

```

Each definition of `GreetingApp` then accepts the block of the extension, as `mention { … }` in `app/build.gradle.xdl`.
The reaction of the extension can read the definition of `GreetingApp` that contains the `mention` block, with `scope.ancestor(GreetingApp.class)`:

``` { .java .xdl-reaction title="build-logic/docs/src/main/java/com/example/docs/MentionReaction.java (excerpt)" }

--8<-- "other-plugins/build-logic/docs/src/main/java/com/example/docs/MentionReaction.java"

```

For the import to resolve, the plugin project of `com.example.docs` depends on the greeting plugin, as in [Depend on another plugin](#depend).
Without this dependency, the code generator rejects the schema, and `./gradlew :app:mention` fails:

``` { .text .xdl-output title="Output" }

--8<-- "other-plugins/variants/no-dependency/output.txt"

```

Also declare the greeting plugin in your `plugins [ … ]` list, so that its reactions run before yours.

### Collaborate through an API for plugins { #collaboration }

The schema of a plugin is its API for [build authors](../glossary.md#build-author).
To let other plugins use its build logic, a plugin can expose a second API, for plugins only.
Its reactions create this API on each project where they run, with the Gradle API.
[Reactions are stateless](plugins.md#stateless), so the project contains the objects that plugins share.

A plugin can expose this API in two ways:

- **As a project extension.**
  The reaction of the plugin creates the project extension with `context.getExtensions().create(…)`.
  The reactions of other plugins find it with `context.getExtensions().getByType(…)`.
  A project extension is also part of the DSL of Kotlin and Groovy build scripts, so you can use it in these build scripts.
- **As a plugin type.**
  A [declarative plugin](plugins.md#what-a-plugin-is) is a `Plugin<Settings>`, so it is not a project plugin.
  Instead, its reaction applies a project plugin that the declarative plugin contains.
  This project plugin is a class that implements `Plugin<Project>` and has methods for other plugins.
  The reactions of other plugins find it with `context.getPlugins().withType(…)`.
  Gradle runs the action of `withType` when a reaction applies the plugin, or at once when the plugin is already applied.

The greeting plugin exposes a project extension, `Greetings`, which contains the message that the `greet` task prints.
`Greetings` is a [managed type](https://docs.gradle.org/current/userguide/properties_providers.html#managed_types), an interface with a `Property` for each value.
Gradle instantiates it when the reaction creates the project extension.
The reaction sets the property from the providers of the facade, so the message stays [lazy](https://docs.gradle.org/current/userguide/lazy_configuration.html):

```java title="build-logic/greeting/src/main/java/com/example/greeting/Greetings.java (excerpt)"

--8<-- "other-plugins/build-logic/greeting/src/main/java/com/example/greeting/Greetings.java"

```

``` { .java .xdl-reaction title="build-logic/greeting/src/main/java/com/example/greeting/GreetingReaction.java (excerpt)" }

--8<-- "other-plugins/build-logic/greeting/src/main/java/com/example/greeting/GreetingReaction.java"

```

`MentionReaction`, in [Extend the model of another plugin](#extend), finds this project extension with `getByType(Greetings.class)`.
The `mention` task reads the message only when it runs.

In both ways, the descriptors of the other plugins list your plugin in `plugins [ … ]`, so that your reactions run first and the API is ready.
Without the list, the two plugins have no dependency, and Gradle runs their reactions in no defined order.
In the sample, Gradle runs the reactions of `com.example.docs` first, so without its list, `./gradlew :app:mention` fails:

``` { .text .xdl-output title="Output" }

--8<-- "other-plugins/variants/no-plugins-list/output.txt"

```

A change to the types of the API for plugins is a breaking change, as is a change to the names of the schema.

## Wrap existing plugins { #wrap }

[Download sample](../samples/wrap-plugins.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="wrap-plugins.zip" }

There are no published declarative plugins for Java, Kotlin or Android projects yet ([Roadmap](../resources/roadmap.md#2027)).
A declarative plugin of your build can wrap the plugins that exist.
Its reactions apply them, and configure them from the values of the build files.
For the wrappers of the Java, Kotlin and Android plugins in a complete build, see [Explore a sample build](../get-started/sample-build.md).

In the wrap-plugins sample, the greeting plugin wraps the `application` plugin of Gradle, which builds and runs a Java program:

<div class="grid pair xdl-playground" markdown>

```xdls title="build-logic/src/main/xdl/greeting.xdls"

--8<-- "wrap-plugins/build-logic/src/main/xdl/greeting.xdls"

```

``` { .xdl .xdl-project title="app/build.gradle.xdl" }

--8<-- "wrap-plugins/app/build.gradle.xdl"

```

</div>

### Apply a plugin from a reaction { #wrap-apply }

A declarative plugin is a `Plugin<Settings>`, not a project plugin.
Its reactions apply the existing plugin to each project that uses its root, with `context.getPluginManager().apply(…)`.
The reaction of the `GreetingApp` root applies the `application` plugin:

``` { .java .xdl-reaction title="build-logic/src/main/java/com/example/greeting/GreetingReaction.java (excerpt)" hl_lines="4" }
--8<-- "wrap-plugins/build-logic/src/main/java/com/example/greeting/GreetingReaction.java"
```

### Map values onto a plugin { #wrap-map }

Get the project extension of the plugin with `context.getExtensions().getByType(…)`, and set its properties from the facade.
The reaction sets the main class of the `application` plugin, and passes the greeting and the recipient to the `run` task:

``` { .java .xdl-reaction title="build-logic/src/main/java/com/example/greeting/GreetingReaction.java (excerpt)" hl_lines="5-10" }
--8<-- "wrap-plugins/build-logic/src/main/java/com/example/greeting/GreetingReaction.java"
```

When a property of the project extension is lazy, give it the `Provider` of the facade, as in `getMainClass().set(data.mainClass())`.
Gradle then reads the value only when it uses it.

The program of `app` prints its two arguments:

``` { .java title="app/src/main/java/com/example/app/Main.java (excerpt)" }
--8<-- "wrap-plugins/app/src/main/java/com/example/app/Main.java"
```

Run the program:

```bash title="Terminal"
./gradlew -q :app:run
```

Gradle builds and runs the program, which prints the greeting:

``` { .text .xdl-output title="Output" }
--8<-- "wrap-plugins/output/run.txt"
```

### Put a plugin on the classpath { #wrap-classpath }

The plugins of Gradle, such as `java-library` and `application`, are in the distribution.
A published plugin is a dependency of your plugin project.
Declare it in the `dependencies { }` block of the `declarativePlugins` root, in the project file of your plugin project.
See [Build of the plugin project](plugins.md#build-setup).

### Use the plugin in a reaction for a trait { #wrap-trait }

For one value, Gradle runs the reactions of a plugin for the traits before its reactions for the schema type, such as a root.
When a reaction for a trait runs, the reaction of the root has not applied the plugin yet.
Two ways work:

- Apply the plugin in the reaction for the trait too.
  When a plugin is already applied, `apply` does nothing.
- Register an action with `context.getPluginManager().withPlugin("java", …)`.
  Gradle runs the action when a reaction applies the plugin, or at once when the plugin is already applied.
  This also works when another plugin applies it.
