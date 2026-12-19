---
description: "How to author a declarative plugin: its schema, plugin descriptor, reactions and generated facades, its defaults and presets, and how to test and publish it."
---

# Write declarative plugins

As a [plugin author](../glossary.md#plugin-author), you write the [build logic](../glossary.md#build-logic) of a build in declarative plugins.
A declarative Gradle plugin contains a schema, a descriptor and stateless reactions.
[Build authors](../glossary.md#build-author) configure its [roots](../glossary.md#root) in XDL.
The plugin reads the [effective definition](../glossary.md#effective-definition) through generated, typed facades.
Its reactions contain the build logic, as ordinary JVM code that uses the ordinary Gradle API.
For patterns of schemas and reactions, such as named elements, see [Patterns for declarative plugins](patterns.md).

## What a declarative plugin is { #what-a-plugin-is }

[Download sample](../samples/greeting-demo.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="greeting-demo.zip" }

The project of a declarative plugin is a normal Gradle plugin project.
It has JVM code for its reactions, and its schemas and plugin descriptors under `src/main/xdl/`.
The example of this page is `com.example.greeting`, the plugin of the greeting sample, which contributes `greetingApp`.
Its project, `build-logic`, has one schema and one descriptor, and its build is a pair of `.gradle.xdl` files:

``` { .text .xdl-file-tree title="File tree" }

--8<-- "greeting/build-logic-tree.txt"

```

Each part has its role:

<div class="xdl-parts" markdown>

| Part | In the sample | What it contains |
| --- | --- | --- |
| [Schema](#the-schema) | `demo-plugin.xdls`, with the root `GreetingApp`, in the [schema language](../language/basics.md#two-languages) | What build authors can configure: the root for project files, and [traits](../glossary.md#trait), [extensions](../glossary.md#extension) and [records](../glossary.md#record) |
| [Plugin descriptor](#the-descriptor) | `com.example.greeting.xdl`, named after the plugin id, in the [configuration language](../language/basics.md#two-languages) | The name and the description of the plugin, its reactions, its defaults and presets, and the plugins that it depends on |
| [Reactions](#reactions) | `GreetingReaction`, in Java. A reaction can also be in Kotlin. | The build logic, with [no state](#stateless) |

</div>

Gradle has no roots of its own for project files, so every root of a project file is in the schema of a plugin.
The code generator reads the descriptor to register the plugin and bind its reactions.
A reaction reads the effective definition, and configures Gradle through its public API, for example with tasks.
XDL is the language of the configuration, not the language of the plugin's code.

To use the plugin in a build, you declare it once, in the `settings.gradle.xdl` file of the build.
See [Structure of settings.gradle.xdl](builds.md#settings-structure).
Then the schemas of the plugin are available to the files of that build.

!!! tip "A run, step by step"

    For what Gradle does with a plugin, from its schema to a task, see [A run of the starter build](integration.md#starter-run).

## Schema: `demo-plugin.xdls` { #the-schema }

The schema of the sample plugin contains five declarations:

- a trait, `Documented`;
- an extension for this trait, `Linting`;
- a record, `case`, whose name is a Java keyword on purpose.
  A schema can use such a name, and the [generated facade](#generated-facades) of the record is `case_`;
- the root for project files, `GreetingApp`;
- an extension for the settings, `SiteInfo`.

Beside it is a project file that contains values for the root.
Up to [Defaults and presets of a plugin](#defaults-and-presets), the files on this page are files of the greeting sample, a complete build.
The exceptions are the two files of the Kotlin plugin project from `gradle init`, and the excerpt of `Reaction.java`.

<div class="grid pair" markdown>

```xdls title="build-logic/src/main/xdl/demo-plugin.xdls" hl_lines="31"

--8<-- "greeting/build-logic/src/main/xdl/demo-plugin.xdls"

```

``` { .xdl .xdl-project title="app/build.gradle.xdl" hl_lines="4" }

--8<-- "greeting/app/build.gradle.xdl"

```

</div>

Some points to note:

- **The [block name](../glossary.md#block-name) is the API for build authors.**
  `root GreetingApp { greetingApp { … } }` means that a project file starts with `greetingApp`.
- **The schema imports the [bootstrap schema](../glossary.md#bootstrap-schema).**
  With `import xdl.gradle.bootstrap`, `extension SiteInfo for Settings` resolves.
  With this extension, a build that uses the plugin has a `siteInfo { }` block in its `settings { }` block.
- **Extensions are optional features.**
  `Linting` targets the `Documented` trait, so its `linting { }` block is available in each body that carries this trait and is not closed.
  It stays inactive until you write its block in a configuration, or in a [defaults rule](../language/defaults.md#rules) such as `Documented { linting { strict true } }`.
- **Lists compose.**
  `tags: [String]?` is a list property.
  A list cannot have a default in the schema, because the literals of the schema language are scalars only.
  Instead, a `defaults` rule of the settings file sets the value of the list for each project whose root matches its head.
  In the sample, you seed `tags ["demo"]` in the settings file, and append to it in `app/build.gradle.xdl`.
  The reaction reads the composed list.
  See [Lists and maps compose](builds.md#lists-maps-compose).
- **Build authors and plugin authors read the `///` doc comments.**
  Editors show them in hovers.
  The code generator copies them into the facades as documentation comments.
  See [Generated facades](#generated-facades).

Roots and block names are in [Language basics](../language/basics.md#roots), and traits, `with`, `for` and intersections are in [Traits and extensions](../language/extensions.md).

## Plugin descriptor: `com.example.greeting.xdl` { #the-descriptor }

Beside the schema is the *plugin descriptor*.
It is a configuration file, not a schema, of the `PluginDescriptor` root of the bootstrap schema.
Its top-level block name is `plugin`, and the plugin id is its file name without `.xdl`:

``` { .xdl .xdl-descriptor title="build-logic/src/main/xdl/com.example.greeting.xdl" }

--8<-- "greeting/build-logic/src/main/xdl/com.example.greeting.xdl"

```

The descriptor has four roles:

1. **Registration.**
    Gradle configures the build of the plugin with `displayName`, `description` and `tags`, through `java-gradle-plugin`.
    You do not repeat them in the build file.
    Gradle also generates the properties file of the plugin from them, `META-INF/gradle-plugins/<id>.properties`.

    The code generator registers a generated *carrier* plugin as the applied plugin.
    It attaches the reaction bindings, and the defaults and presets of the descriptor, to the carrier.
    The name of the carrier is `xdl.generated.plugins.<PascalCasedId>Plugin`, such as `xdl.generated.plugins.ComExampleGreetingPlugin` for `com.example.greeting`.

2. **Reaction binding.**
    `reactions [ :fully.qualified.Name, … ]` lists the reaction classes to bind.
    Each entry is the fully qualified name of a Java class, after a colon, such as `:a.b.C`.
    A nested class is `:a.b.Outer.Inner`, not its binary name with `$`.
3. **Defaults and presets of the plugin layer.**
    The `defaults [ … ]` list and the `presets [ … ]` map contain conventions for every build where Gradle applies the plugin.
    See [Defaults and presets of a plugin](#defaults-and-presets).
4. **Plugin dependencies.**
    An optional `plugins [ "com.example.base", … ]` list contains the ids of the plugins that this plugin depends on.
    The sample plugin depends on no other plugin, so its descriptor has no such list.
    For each plugin of the list:

    - When Gradle applies your plugin, it also applies this plugin, and the plugins that its descriptor lists.
    - Its defaults lose to yours where they conflict.
      This is the authority of your plugin.
      Your defaults also take precedence over the defaults of the plugins of their lists.
    - Your presets can reference or refine its presets.
      This applies only to the plugins of your own list, not to the plugins of their lists.
    - Its reactions run before yours.

    Between two plugins in a cycle of dependencies, there is no order of authority and no order of reactions.
    For when to write such a list, see [Work with other plugins](other-plugins.md#depend).
    Each id must be the id of a plugin on the dependency classpath of your plugin, or of another descriptor of the same project.
    When both exist, the other descriptor takes precedence.

The code generator validates the descriptor against all the schemas of the plugin.
It fails the build of the plugin on a wrong structure, an unknown trait or an unknown property.

## Build of the plugin project { #build-setup }

Without tests or publishing, the build of the plugin project can be declarative too.
For tests or publishing, you write its build script in Kotlin or Groovy, as in [Test the plugin](#test).
The Gradle distribution includes a built-in plugin, `declarative-plugins`.
In the `settings.gradle.xdl` file of the plugin project, you declare it, and in its `build.gradle.xdl` file, you use the `declarativePlugins` root.
For a plugin with reactions in Java, the setup is only these two files:

<div class="grid pair" markdown>

``` { .xdl .xdl-settings title="build-logic/settings.gradle.xdl" }

--8<-- "greeting/build-logic/settings.gradle.xdl"

```

``` { .xdl .xdl-project title="build-logic/build.gradle.xdl" }

--8<-- "greeting/build-logic/build.gradle.xdl"

```

</div>

The reaction of the `DeclarativePlugins` root applies `java-library`, `java-gradle-plugin` and the `xdl-gradle-plugin`, which is in the distribution.
With these plugins, Gradle generates the code, compiles the facades and registers the plugin.
The plugin id, its registration, its schemas, its reaction bindings, its defaults and its presets are in `src/main/xdl/` only.
`java-gradle-plugin` and `xdl-gradle-plugin` add a `gradleApi()` dependency for your reactions, which includes the XDL APIs for reactions.

To use libraries in your plugin, declare them in the root, in a `dependencies { }` block.
Its `api`, `implementation`, `compileOnly` and `runtimeOnly` lists map to the configurations of `java-library`.
You cannot declare repositories in a project file.
You declare them in the `dependencyResolutionManagement` block of the settings file.
See [Structure of settings.gradle.xdl](builds.md#settings-structure).

To write the reactions in Kotlin, use `declarativePluginsKotlin { }`.
This project root is the same as `declarativePlugins { }`, with a Kotlin toolchain.
In the settings file, you also declare the `embedded-kotlin` plugin, which puts the Kotlin toolchain of the Gradle version on the classpath of the build.
Gradle downloads the Kotlin compiler and its libraries from a repository, so you declare a repository in the settings file too.
Gradle resolves the `embedded-kotlin` plugin from the Gradle Plugin Portal, so with a mirror, you also declare `pluginManagement.repositories`.
When you run `gradle init --type kotlin-gradle-plugin --dsl xdl`, Gradle writes these two files.
See [Create new builds](../get-started/new-builds.md#plugin-project).

<div class="grid pair" markdown>

``` { .xdl .xdl-settings title="greeting-plugin/settings.gradle.xdl (excerpt)" }

--8<-- "init/kotlin-plugin/settings.gradle.xdl"

```

``` { .xdl .xdl-project title="greeting-plugin/build.gradle.xdl" }

--8<-- "init/kotlin-plugin/build.gradle.xdl"

```

</div>

In both variants, the applied `xdl-gradle-plugin` registers one task, `xdlCodegen`.
At each build, this task:

- reads each `.xdls` file directly under `src/main/xdl/`, not in subfolders, with the bootstrap schema, so that `extension … for Settings` resolves;
- generates the read-side Java types of the schema, the [generated facades](#generated-facades), into `build/generated/xdl/java/`, which the `main` source set includes;
- puts the source schemas in the jar, under `META-INF/xdl/`, so that Gradle finds them for the builds and plugins that use your [schema types](../glossary.md#schema-type);
- reads the `<plugin-id>.xdl` descriptor to register the plugin, and generates its carrier;
- validates the schema and the descriptor, and fails the build with diagnostics located as `file:line:column`.

## Reactions { #reactions }

A reaction is imperative Gradle code that acts on the effective definition.
Gradle passes it a typed *facade* over a node of the effective definition, and the live Gradle *context* to configure.
The interface is in `org.gradle.api.xdl`:

``` { .java .xdl-reaction title="org/gradle/api/xdl/Reaction.java (excerpt)" }
public interface Reaction<T, C> {
    void on(T data, C context, ReactionScope scope);
}
```

With `T`, you select what the reaction runs for:

| `T` is | The reaction runs for |
| --- | --- |
| A root facade, such as `GreetingApp` | The root of each evaluated `build.gradle.xdl` file. |
| An extension facade, such as `Linting` | Each activated occurrence of the extension. Gradle runs no reaction for an extension that is not activated. |
| A record facade | Each nested value of that record type. |
| A trait facade, such as `Documented` | Each root, extension or record declared `with` that trait. |

This is the reaction of the root of the sample plugin, the first class that the `reactions` list of the descriptor names.
It reads two escaped names.
The accessor of the property `for`, a Java keyword, is `for_()`.
The accessor of the optional property `letterCase` returns a `Provider<case_>`, where `case_` is the facade of the record `case`.

``` { .java .xdl-reaction title="build-logic/src/main/java/com/example/greeting/GreetingReaction.java (excerpt)" }

--8<-- "greeting/build-logic/src/main/java/com/example/greeting/GreetingReaction.java"

```

!!! note "Carrier and context are independent"

    The carrier of a plugin is always a `Plugin<Settings>`.
    The reactions are active only when Gradle applies the carrier, that is, when it applies the plugin.
    With `C`, you select where each reaction runs.
    A `Reaction<GreetingApp, Project>` bound on that carrier runs once for each project whose `build.gradle.xdl` file is a definition of the root.

Through the third parameter, `ReactionScope`, a reaction can read the facades around its position:

- `scope.ancestor(GreetingApp.class)` returns the nearest enclosing facade of that type, as an `Optional`;
- `scope.ancestors()` lists all the enclosing facades, from the nearest to the root.

A reaction on a nested record or on an extension can use them to read the root around it.

The reaction of the `Linting` extension reads the tags of the root around it, and registers a `lint` task that checks them.
With `strict true`, the task fails on a tag that is not lowercase.
Otherwise, it logs a warning.

``` { .java .xdl-reaction title="build-logic/src/main/java/com/example/greeting/LintingReaction.java (excerpt)" }

--8<-- "greeting/build-logic/src/main/java/com/example/greeting/LintingReaction.java"

```

When you write a root, or activate an extension, for which no reaction of any plugin runs, Gradle warns once for each context.
The text of the warning is `no reaction handles the activation of '<type>' in this context`.
Gradle does not warn about a record for which no reaction runs, because a record is a value that build authors write in many places.

### Reactions are stateless { #stateless }

A reaction must be *stateless*, and Gradle checks it:

- A reaction cannot have an instance field, anywhere in its class hierarchy.
  Gradle checks it when it registers the carrier, as it applies the plugin, and names the field in the failure.
- Do not rely on the identity of the instances, or on how many instances Gradle creates.
  Gradle can call a reaction at the same time for different projects.
- Read all the input of a reaction from the parameters of `on(…)`.

## Generated facades { #generated-facades }

You do not write the `GreetingApp` interface that `GreetingReaction` reads.
`xdlCodegen` generates read-side Java types for the schema, such as this interface for the root:

``` { .java .xdl-facade title="build-logic/build/generated/xdl/java/com/example/greeting/GreetingApp.java" }

--8<-- "greeting/build-logic/build/generated/xdl/java/com/example/greeting/GreetingApp.java"

```

Compare it with the schema.
Each part of the schema maps to a part of the interface.
The code generator also copies the `///` doc comments, as `///` Markdown documentation comments.
These are the conventions:

| Schema construct | Generated shape |
| --- | --- |
| `root GreetingApp` | `interface GreetingApp extends RootFacade`, named after the root, not after its block name `greetingApp`. |
| `extension Linting` | `interface Linting extends ExtensionFacade` |
| `record` | `interface … extends Facade`. A record declared `with` a trait extends the trait in place of `Facade`. A record that is a branch of a union also extends the union. |
| `trait Documented` | A plain `interface Documented extends Facade`. The facade of each schema type declared `with` the trait extends it too, so a trait intersection is several `extends`. |
| A leaf property, such as `greeting: String = "Hello"` | A method that returns a `Provider`, such as `Provider<String> greeting()`, not `getGreeting()`. Lists and maps are `Provider<List<E>>` and `Provider<Map<K,V>>`. |
| A property of a record type | The type of the sub-facade, with no `Provider` around it. For an optional property, the accessor returns a `Provider<R>`, as for an optional leaf, because a `Provider` can already have no value. |
| A property of a union or refinement type | A method that returns a `Provider`, such as `Provider<Sink> sink()`, also when the property is required. |
| A union alias | A `sealed interface … permits …`, which does not extend `Facade`. Its record branches extend it, and its primitive branch is a nested Java record, such as `Sink.StringValue`. Dispatch on the resolved branch. |
| A name that Java cannot spell, such as `for: String` or `record case` | A trailing underscore, as in `Provider<String> for_()` and `interface case_`, with a doc line that names the XDL name, `` /// xdl property `for`. ``. The code generator adds `_` to a name that Java reserves, or that already ends with `_`. With this rule, no two names map to the same Java name, and no check for collisions is necessary. Where you address data by name, as in `node.field("for")`, you use the XDL name. In a project file, you always write `for "…"`. The code generator does not escape Kotlin keywords, because in Kotlin code you write them in backticks. |
| A refinement type, such as `type Port = Int where …` | A Java record with one component, such as `record Port(int value)`. Two `Port` values with the same `value` are equal, but a `Port` is never equal to a `Timeout`. `toString` returns `Port[value=8080]`. Two facades are equal only when they are the same instance. A `Symbol` refinement to a set of symbols is a Java `enum`. |
| A transparent alias, such as `type Tags = [Symbol]` | No Java type. A property of this type has the type that the alias stands for. |

## Defaults and presets of a plugin { #defaults-and-presets }

Through the `defaults [ … ]` list of the descriptor, the plugin contributes conventions in the plugin layer of the [layers of defaults](builds.md#defaults-and-their-layers).
Gradle uses these defaults only in the builds where it applies the plugin.
For a property with one value, the value that a build author writes always takes precedence over them.
In the plugin layer, the defaults of a plugin take precedence over the defaults of the plugins that its `plugins [ … ]` list contains.

Through the `presets [ … ]` map, the plugin contributes presets, which are rules with a name that build authors invoke.

- The names of presets are API.
  In builds that you do not control, build authors invoke a preset by its name.
  To rename or remove a preset is a breaking change, as for the names of the schema.
- The head of a preset names a root, an extension or a record, or another preset, which the preset then refines.
  A refining preset is a preset of the same root, extension or record as its base, with the leaves of its base.
- The kind of the head of a preset is API too.
  When you change it, a preset that refines yours in another build can resolve to another scope.

For the side of the build that uses the plugin, see [Configure a Gradle build](builds.md#defaults-and-their-layers).
For where to invoke presets, see its [Presets](builds.md#presets) section.
The heads of rules, the composition of lists and maps, and the order of values are in [Defaults and presets](../language/defaults.md).
With the [tools for provenance](builds.md#provenance), build authors can find where each value is set.

## Test the plugin { #test }

[Download sample](../samples/greeting-plugin.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="greeting-plugin.zip" }

The `DeclarativePlugins` root has no property for tests.
To test the plugin, write the build script of the plugin project in Kotlin or Groovy, and keep its settings file in XDL.
The files of this section are files of the greeting-plugin sample, a plugin project with a Kotlin build script, `build.gradle.kts`.
Its plugin, `com.example.greeting`, is smaller than the plugin of the sections above.
Its only root, `Greeting`, has one property, `message`.
Its reaction registers a `greet` task, which prints the message.

``` { .text .xdl-file-tree title="File tree" }
--8<-- "greeting-plugin/tree.txt"
```

In a test, you run a test build in XDL with [Gradle TestKit](https://docs.gradle.org/current/userguide/test_kit.html).
In the test build, Gradle resolves the plugin from a Maven repository, as in the build of a build author.
Gradle reads the schemas of a plugin only from the plugin artifacts that it resolves.
With the `withPluginClasspath()` of TestKit, Gradle finds no schema of the plugin.

In `build.gradle.kts`, you set up the tests:

``` { .kotlin title="build.gradle.kts (excerpt)" }
--8<-- "greeting-plugin/excerpts/build-for-tests.gradle.kts"
```

- `xdl-gradle-plugin` does not apply `java-gradle-plugin`, so you apply both.
- In `publishing { }`, you declare the Maven repository `test`, in `build/repo`.
- The `testBuilds` task copies the test builds of `src/test/builds/` into `build/test-builds/`.
- Before the `test` task, Gradle runs `testBuilds`, and publishes the plugin to the repository `test`.
- You declare `build/test-builds/` as an [input](https://docs.gradle.org/current/userguide/incremental_build.html#sec:task_inputs_outputs) of the `test` task, so Gradle runs the tests again after you change a test build.

The test build is in `src/test/builds/greeting/`, with a settings file and a project file:

<div class="grid pair" markdown>

``` { .xdl .xdl-settings title="src/test/builds/greeting/settings.gradle.xdl" }

--8<-- "greeting-plugin/src/test/builds/greeting/settings.gradle.xdl"

```

``` { .xdl .xdl-project title="src/test/builds/greeting/app/build.gradle.xdl" }

--8<-- "greeting-plugin/src/test/builds/greeting/app/build.gradle.xdl"

```

</div>

In its settings file, you request the plugin by its id and by the `version` of the plugin project.
You name the repository by a relative path, which Gradle resolves against the folder of the settings file.
From `build/test-builds/greeting/`, the copy of the test build, `../../repo` is `build/repo`.

In the test, you run `:app:greet` in the copy of the test build, and check the output of the task:

``` { .java title="src/test/java/com/example/greeting/GreetingPluginTest.java (excerpt)" }
--8<-- "greeting-plugin/src/test/java/com/example/greeting/GreetingPluginTest.java"
```

Run the tests:

```bash title="Terminal"
./gradlew test
```

Gradle publishes the plugin, copies the test build, then runs the test and prints the result of the build:

``` { .text .xdl-output title="Output" }
--8<-- "greeting-plugin/output/test.txt"
```

## Publish the plugin { #publish }

[Download sample](../samples/greeting-plugin.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="greeting-plugin.zip" }

A declarative plugin is a Gradle plugin, and you publish it as any other Gradle plugin.
The `DeclarativePlugins` root has no property for publishing, so you publish the plugin as in the sample of [Test the plugin](#test):

``` { .kotlin title="build.gradle.kts (excerpt)" }
--8<-- "greeting-plugin/excerpts/build-for-publishing.gradle.kts"
```

`xdl-gradle-plugin` registers a plugin for each descriptor, with the `displayName` and the `description` of the descriptor.
From these registrations, `java-gradle-plugin` and `maven-publish` create the publications of the plugin.

- To publish to another Maven repository, add it to `publishing { }`, next to `test`.
- To publish to the Gradle Plugin Portal, apply the [Plugin Publish plugin](https://docs.gradle.org/current/userguide/publishing_gradle_plugins.html), `com.gradle.plugin-publish`, in place of `java-gradle-plugin` and `maven-publish`, because it applies both.
