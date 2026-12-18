---
description: "How to write the settings file and the project files of a Gradle build in XDL, with defaults, their layers, presets and provenance."
---

# Configure a Gradle build

As a [build author](../glossary.md#build-author), you write the [build definition](../glossary.md#build-definition) of a build in two kinds of files: one settings file, and one project file for each project.
Gradle validates the settings file against the bootstrap schema, and both kinds against the schemas of the plugins that you declare in the settings file.
If the syntax of XDL is new to you, read [Language basics](../language/basics.md) first.

!!! tip "A run, step by step"

    For what Gradle does with these files, from the settings file to a task, see [A run of the starter build](integration.md#starter-run).

## Settings and project files { #two-files }

[Download sample](../samples/greeting-demo.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="greeting-demo.zip" }

The settings file is `settings.gradle.xdl`, at the root of the build.
Each project has a project file, `build.gradle.xdl`.

Both are XDL configuration files: one top-level block, properties written `name value`, and no imperative code.
The rules of the [configuration language](../language/basics.md#two-languages) apply to them, with no change.

Unless the text names another source, the examples on this page are files of the greeting sample.
In its root build, `greeting-demo`, Gradle applies the `com.example.greeting` plugin from an included build, `build-logic`.

``` { .text .xdl-file-tree title="File tree" }

--8<-- "greeting/tree.txt"

```

Without its defaults, the settings file of the sample has the name of the build, one plugin and two projects:

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }

--8<-- "greeting/excerpts/settings-without-defaults.gradle.xdl"

```

You choose the schemas of the build in the settings file.
The plugins that you declare in it contribute [roots](../language/basics.md#roots), and [traits and extensions](../language/extensions.md).
Gradle validates each project file of the build against them, and the rest of the settings file too.
An included build, such as `build-logic`, has a settings file and schemas of its own.
Gradle assembles the schemas when it evaluates the settings.
In a build whose settings file is not in XDL, Gradle rejects a `build.gradle.xdl` file with a message.

## Structure of `settings.gradle.xdl` { #settings-structure }

A settings file has one top-level block, `settings { }`.
Gradle validates it against the built-in bootstrap schema, in the package `xdl.gradle.bootstrap`.
All the nested blocks are optional:

- `pluginManagement`, `plugins`, `dependencyResolutionManagement`, `rootProject` and `include`;
- `defaults` and `presets`, which contain the defaults and the presets of the [schema types](../glossary.md#schema-type) and the traits of the plugins.

An empty `settings { }` block is valid.

After a [sync](../tools/xdl-gradle-sync.md), the bootstrap schema is in `<build-dir>/.gradle/xdl/bootstrap/settings-bootstrap.xdls`.
Here are two excerpts of it, without its doc comments.
The root `Settings` carries the traits `Defaults` and `Presets`, so `settings` also has their properties, `defaults` and `presets`:

```xdls title="settings-bootstrap.xdls (excerpt)"

--8<-- "greeting/excerpts/bootstrap-settings.xdls"

```

These are the schema types of the entries of `plugins`, of `pluginManagement` and of `rootProject`:

```xdls title="settings-bootstrap.xdls (excerpt)"

--8<-- "greeting/excerpts/bootstrap-records.xdls"

```

A value of `BuiltinRepository` is one of two symbols, `:gradlePluginPortal` and `:mavenCentral`.

This is the full settings file of the sample.
It also contains defaults for the build.
See [Defaults and their layers](#defaults-and-their-layers).
It is a file of the greeting sample, which is a complete build.

``` { .xdl .xdl-settings title="settings.gradle.xdl" }

--8<-- "greeting/settings.gradle.xdl"

```

### `pluginManagement`

In `pluginManagement`, you declare where Gradle finds the plugins of the settings.

- Each entry of `repositories` is a built-in symbol, `:gradlePluginPortal` or `:mavenCentral`, or a Maven URL as a string.
  A list can contain both kinds.
- The value of `includedBuilds` is a list of the directories of the included builds that contain plugins, as `includeBuild(path)` of Gradle accepts them.
  In the sample, `build-logic` is in this list, as in a Gradle build with [convention plugins](../glossary.md#convention-plugin).

### `plugins`

`plugins` is a list of plugin requests:

- `id` is required.
- `version` is optional.
  Leave it out for a plugin from an included build, or for a plugin of the distribution, such as `declarative-plugins`.
  In the settings file of a [plugin project](plugins.md#build-setup), you declare `declarative-plugins` with no version.
  A plugin of the distribution contributes its schema only when you declare it in the settings file.
- `apply` is `true` by default.
  With `apply false`, the plugin is on the classpath, but Gradle does not apply it.

The settings file of the test build of the [greeting-plugin sample](plugins.md#test) has a request with a version:

``` { .xdl .xdl-settings title="src/test/builds/greeting/settings.gradle.xdl (excerpt)" }

--8<-- "greeting-plugin/excerpts/test-build-plugins.gradle.xdl"

```

The settings file that `gradle init --type kotlin-gradle-plugin --dsl xdl` writes has a request with `apply false`, for `embedded-kotlin`:

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }

--8<-- "init/kotlin-plugin/excerpts/settings-plugins.gradle.xdl"

```

Gradle evaluates a settings file in two passes:

1. In the first pass, Gradle validates `pluginManagement` and `plugins` against the bootstrap schema, and applies the plugins.
   The jars of the plugins contain their schemas, under `META-INF/xdl/`.
2. In the second pass, Gradle builds the full set of schemas, from the bootstrap schema and the schemas of all the plugins.
   Then it validates the whole file against them, not only `pluginManagement` and `plugins`.

For example, `greetingApp` and `Documented` are not in the bootstrap schema.
The `defaults` of the sample can name them, because Gradle validates the `defaults` in the second pass.
They are in the schema of the plugin that you declare a few lines before.

### `dependencyResolutionManagement`

In `dependencyResolutionManagement`, you declare the repositories for the dependencies of all the projects.
The block accepts the same repository notation as `pluginManagement.repositories`: the two built-in symbols, or a Maven URL as a string.
It maps to the `dependencyResolutionManagement` of Gradle, in its default mode `PREFER_PROJECT`, so Gradle uses these repositories for all the projects.

The project roots on this site, such as `GreetingApp` and `DeclarativePlugins`, have no `repositories` property.
For them, you declare the repositories only here, once.
A plugin project with reactions in Kotlin requires this block.
See [Build of the plugin project](plugins.md#build-setup).
The settings file that `gradle init` writes for such a project has this block:

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }

--8<-- "init/kotlin-plugin/excerpts/settings-repositories.gradle.xdl"

```

### `rootProject`

In `rootProject`, you set the name of the root project.
When the block is there, `name` is required, so an empty `rootProject {}` is a validation error.

### `include`

`include` lists the paths of the subprojects, for example `include ["app", "greeter"]`.

A settings file can also contain two more things:

- The `defaults [ … ]` list and the `presets [ … ]` map, which are the topics of [Defaults and their layers](#defaults-and-their-layers) and [Presets](#presets).
- Blocks that plugins contribute.
  The bootstrap schema is small on purpose.
  A plugin adds configuration to the settings with an `extension … for Settings`, such as the `siteInfo` block of the sample plugin.
  A plugin can also add a block to an open built-in block, such as `dependencyResolutionManagement`.
  `pluginManagement` and the entries of `plugins` are [closed](../language/extensions.md#closed), so they accept no extension.
  To write such an extension, see [Write declarative plugins](plugins.md).

## Structure of a project file { #project-file-structure }

In a project file, you configure a root that a plugin contributes.
Its top-level block has the *block name* of the root, the name of the inner block of the root's declaration.
The sample plugin declares `root GreetingApp with Documented & Defaults { greetingApp { … } }`, so the project file starts with `greetingApp`.

``` { .xdl .xdl-project title="app/build.gradle.xdl" }

--8<-- "greeting/app/build.gradle.xdl"

```

A project file can contain only what the schemas declare for its root:

- The properties of the root.
  You write the properties of its traits in the same body.
- Its nested records.
  For example, with `letterCase { upper true }`, you set the property of the root whose type is the record `case`.
- The extensions that the root accepts.
  To activate an extension, write its block name as a nested block.
  For example, with `linting { strict true }`, you activate the `Linting` extension, which the sample plugin declares for its `Documented` trait.

Gradle rejects anything that the schema does not declare.

!!! warning "No plugins block in a project file"

    You declare plugins only in the settings file.
    When a `build.gradle.xdl` file has a top-level `plugins` body, Gradle fails the build with this message:
    `project-local plugins are not supported in v1; declare plugins in settings.plugins`.
    In the problems report, Gradle lists it as "Project-local plugins are not supported in XDL", under Gradle | Build Definition.

Gradle evaluates a project file in one pass, against the schemas that it assembled from the settings.
The order of the declarations does not matter, so you can write the properties in any order.

The [reactions](plugins.md#reactions) of the plugins read the effective definition of a project file, and act on its values.
In the sample, the reaction of `Linting` registers a `lint` task in `app`.
The task checks that the tags are lowercase.
With `strict true`, `./gradlew :app:lint` fails on a tag such as `Release`:

``` { .xdl .xdl-project title="app/build.gradle.xdl (excerpt)" }

--8<-- "greeting/variants/strict-lint/app/build.gradle.xdl"

```

``` { .text .xdl-output title="Output" }

--8<-- "greeting/variants/strict-lint/output.txt"

```

## Defaults and their layers { #defaults-and-their-layers }

Conventions in XDL are declarative too.
A settings file can contain defaults for the build, in a `defaults [ … ]` list of [defaults rules](../language/defaults.md#rules):

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }

--8<-- "greeting/excerpts/settings-defaults.gradle.xdl"

```

The [head](../language/defaults.md#heads) of the first rule is `greetingApp`, the block name of a root.
The head of the second rule is the trait `Documented`.
For how the head of a rule names its target, and how the defaults of several sources compose, see [Defaults and presets](../language/defaults.md).
Below are the layers that Gradle assigns to the rules, with examples from the greeting sample.

### Which default takes precedence { #which-default-wins }

Gradle orders defaults in *layers*.
A higher layer takes precedence over all the layers below it:

| Priority | Layer | Where the values are set |
| --- | --- | --- |
| 1, the lowest | schema | The default that the `.xdls` schema declares, such as `greeting: String = "Hello"`. |
| 2 | plugin | The rules in the descriptor of a plugin. Gradle uses them only when it applies the plugin. See [Write declarative plugins](plugins.md). |
| 3 | settings | The `settings { defaults [ … ] }` list, for the build. |
| 4 | project | A `defaults [ … ]` list in a project file whose root carries the trait `Defaults`, as the `GreetingApp` root of the sample does. |
| 5, the highest | config | A value that you write in a file. For a property with one value, it always takes precedence. |

In the plugin layer, the defaults of a plugin take precedence over the defaults of the plugins that its descriptor lists in `plugins [ … ]`.
This order is the [authority](../language/defaults.md#layers) of a plugin.

For example, in `app/build.gradle.xdl` above, the value of `greeting` is `"Hey"`.
The value that you write in the file takes precedence over the settings default `"Hi"`, which takes precedence over the schema default `"Hello"`.

### Lists and maps compose { #lists-maps-compose }

The defaults of a list or a map compose across the layers.
You write the [operations](../language/defaults.md#lists-maps) of the composition in the block of the property.
The sample has one such property, `tags`.
In the settings file, you seed it in a rule.
In `app/build.gradle.xdl`, you append to it, and do not seed it again:

<div class="grid pair" markdown>

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }

--8<-- "greeting/excerpts/settings-seed.gradle.xdl"

```

``` { .xdl .xdl-project title="app/build.gradle.xdl (excerpt)" }

--8<-- "greeting/excerpts/app-append.gradle.xdl"

```

</div>

A bare literal, such as `["demo"]`, is a seed.
The operation `append` composes with the seed of the settings file, but a seed in `app/build.gradle.xdl` takes precedence over it.
The effective value is `["demo", "release"]`, so the `greet` task prints `HEY, world! (for the 1.0 release) #demo #release`.
With the `effective` command, `xdl-lsp-client` reports the list element by element, each with its operation and its contribution.
This is part of its output:

``` { .json .xdl-output title="Output" }

--8<-- "greeting/output/effective-tags.json"

```

The file of `greeter` has no `tags`, so the value of `tags` is only the seed, `["demo"]`, with the plain provenance `settings default for root greetingApp`.
The provenance is a composition when the value has more than one contribution, or an operation other than `seed`.

Two contributions that have no order in the composition [poison their cell](../language/defaults.md#conflicts).
Gradle warns about a poisoned cell where it assembles the defaults.
It reports an error only in a project that uses the value of the cell.
One file is enough to poison a cell.
Here, two settings rules of the same specificity have different values for the same cell:

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }

--8<-- "greeting/variants/poisoned-cell/settings.gradle.xdl"

```

Gradle prints the warning once, and shows its place in the settings file in the problems report.
Gradle fails every project that uses the value of the cell.
It fails `app` too.
The `append` of `app` is sticky, so it composes on the poisoned seed, and does not replace it.

``` { .text .xdl-output title="Output" }

--8<-- "greeting/variants/poisoned-cell/output.txt"

```

To resolve the conflict, do one of these:

- In the settings file, merge the two rules, or give them different specificities.
- In a project file, write `tags { reset ["mine"] }` to clear the error for that project.
  A `reset` seals below, so the evaluator drops the poisoned seed.
  If you write a bare `tags ["mine"]` instead, the error stays, because a seed composes with the seeds below it.
- For a scalar cell, write the value in the project file.

When the conflict is between two plugins, you can still use the fixes in a project file.
Two more fixes are possible:

- The descriptor of one plugin lists the other plugin in `plugins [ … ]`, so that Gradle orders them by the authority of plugins.
- When they conflict on one sticky plane of a list, `prepend` or `append`, one of them uses the other plane instead.
  The two planes commute, so they do not conflict.

## Presets: defaults invoked by name { #presets }

[Download sample](../samples/greeting-demo-presets.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="greeting-demo-presets.zip" }

A *preset* is a [defaults rule with a name](../language/defaults.md#presets).
Gradle uses a preset only where you invoke it.
In a Gradle build, presets are entries `name: Head { body }` of a `presets [ … ]` map, beside `defaults`, in a settings file or in the descriptor of a plugin.

A defaults rule and a preset differ in where Gradle uses them:

| | Defaults rule | Preset |
| --- | --- | --- |
| Where Gradle uses it | Wherever it matches | Only where you invoke it |
| Use it for | Values that all the matching projects share | Values that only some projects share |

The descriptor of the sample plugin contains one preset.
The whole descriptor, not only its presets, is in [Write declarative plugins](plugins.md).

``` { .xdl .xdl-descriptor title="build-logic/src/main/xdl/com.example.greeting.xdl (excerpt)" }

--8<-- "greeting/excerpts/descriptor-presets.xdl"

```

To use a preset in a project, write the name of the preset where you would write the root, the extension or the record of the preset.
`friendlyGreeting` has a root as its head, so it can be the top-level block of a project file:

``` { .xdl .xdl-project title="greeter/build.gradle.xdl" }

--8<-- "greeting/greeter/build.gradle.xdl"

```

In the project file, the preset is at the project layer, so it takes precedence over the settings default `greeting "Hi"`.
A value that you write in the file would still take precedence over the preset.
See the [order of presets](../language/defaults.md#preset-priority).

For a preset whose head is a record, write its name where you would write a value.
For a preset whose head is an extension, write its name where you activate the extension.
To use both kinds, make three changes in the greeting sample.
The zip of this section contains the sample with these changes.

First, add two presets to the descriptor, beside `friendlyGreeting`.
The head of `shouting` is the record `case`, and the head of `strictLinting` is `linting`, the block name of the extension `Linting`:

``` { .xdl .xdl-descriptor title="build-logic/src/main/xdl/com.example.greeting.xdl (excerpt)" hl_lines="4-5" }

--8<-- "greeting/variants/presets/build-logic/src/main/xdl/com.example.greeting.xdl"

```

Then add a project, `shouter`, to the `include` list of the settings file:

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" hl_lines="2" }

--8<-- "greeting/variants/presets/settings.gradle.xdl"

```

In a project file, you write `shouting` where you would write a `case` value, and `strictLinting` where you would write the `linting` block.
Last, write the project file of `shouter`, which uses both presets:

``` { .xdl .xdl-project title="shouter/build.gradle.xdl" }

--8<-- "greeting/variants/presets/shouter/build.gradle.xdl"

```

- With `letterCase shouting {}`, the value of `letterCase` is a `case` with `upper true`.
  Its provenance names the preset.
- With `strictLinting {}`, you activate `linting`, with `strict true`.

Run the two tasks of `shouter`:

```bash title="Terminal"
./gradlew :shouter:greet :shouter:lint
```

`greet` prints the greeting in upper case.
`lint` fails, because the tag `Team` is not lowercase:

``` { .text .xdl-output title="Output" }

--8<-- "greeting/variants/presets/output.txt"

```

The effective definition is a plain `greetingApp`, and the name of the preset stays only in the provenance.
A reaction bound to `GreetingApp` runs the same way for `friendlyGreeting {}` and for a `greetingApp {}` written in full.

## Getting provenance and the effective definition { #provenance }

When Gradle evaluates a project file, it composes the *effective definition* of the file.
For each property of the root, the effective definition has the value, and a provenance record of where the value is set.

- The base labels are `(config)`, for a value that you write in a file, and `(default)`, for the default that the schema declares.
- For defaults rules and presets, the labels name the layers of the table above: `<layer> default for …` and `<layer> preset '<name>' for <scope>`.

The reactions of the plugins read this effective definition, and not the file.

Your editor shows the effective definition and the reasons for each value, with *Show Effective Definition* and *Explain Value at Cursor*.
See [Where values are set](../tools/editors/features.md#where-values-are-set).
After a [sync](../tools/xdl-gradle-sync.md), [`xdl-lsp-client`](../tools/xdl-lsp-client.md#exports) prints the same information as JSON, without running Gradle:

```shell title="Terminal"
xdl-lsp-client effective --root <build-dir> <build-dir>/greeter/build.gradle.xdl
xdl-lsp-client explain   --root <build-dir> <build-dir>/greeter/build.gradle.xdl
```

With `effective`, `xdl-lsp-client` reports that `greeting` is `"Hello there"` in `greeter/build.gradle.xdl`, with a provenance that names the `friendlyGreeting` preset.
With `explain`, `xdl-lsp-client` prints the contributions to a property, and why one of them takes precedence.

## Validate without running Gradle { #validate }

After a sync, the tools can validate the files of a Gradle build:

```shell title="Terminal"
# 1. Sync: a Tooling API build that builds the included plugin builds, then writes the schemas and their manifest.
#    It is not a full build.
#    <build-dir> is the root of the build, the folder of settings.gradle.xdl.
xdl-gradle-sync sync <build-dir>

# 2. Validate: runs no Gradle, and takes milliseconds.
#    Give every .gradle.xdl file that you changed, and always give --root.
xdl-lsp-client validate --root <build-dir> <build-dir>/settings.gradle.xdl <build-dir>/app/build.gradle.xdl
```

With `validate`, `xdl-lsp-client` exits with 0 when it finds no diagnostic, and with 1 when it finds diagnostics.
For its output and its other exit codes, see [xdl-lsp-client](../tools/xdl-lsp-client.md#validate).

Sync before the first validation, and again after a change of what Gradle resolves for the build, such as its plugins.
The cases are in [When to re-sync](../tools/xdl-gradle-sync.md#when-to-re-sync).

The two tools are part of the [tools of the Gradle distribution](../tools/distribution.md).
