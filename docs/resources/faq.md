---
description: "Answers to common questions about XDL: why XDL, XDL in your build, declarative plugins, the direction of Gradle, and other formats and languages."
---

# Frequently asked questions

This page has answers to common questions about XDL.
If your question is not here, ask it in the [`#declarative-gradle`](https://gradle.org/slack-invite) channel of the Gradle community Slack.
See [Talk with the Gradle team](feedback.md#slack).

## Why XDL { #why }

### What do I gain over my Kotlin DSL scripts? { #gain }

- **Data, not code.** A build file contains only data, and Gradle validates each of its values against the [schemas](../gradle/plugins.md#the-schema) of the plugins.
  You write the values that projects share in [defaults rules](../glossary.md#defaults-rule) and [presets](../glossary.md#preset), not in [convention plugins](../glossary.md#convention-plugin).
  See [Configure a Gradle build](../gradle/builds.md).
- **The concepts of your domain.** You write an application and its dependencies, not Gradle configurations and tasks.
  A plugin of your build declares these concepts in a schema.
  See [Write declarative plugins](../gradle/plugins.md).
- **Changes that tools can make.** Your editor completes and validates a build file as you type.
  When your coding agent changes a build file through the [language server](../glossary.md#language-server), the server refuses a change with a new error.
  See [Editor features](../tools/editors/features.md) and [Start with a coding agent](../get-started/coding-agent.md).
- **Provenance.** In the [effective definition](../glossary.md#effective-definition), each value has its [provenance](../glossary.md#provenance).
  Your editor shows where a value is set.
  See [Where values are set](../tools/editors/features.md#where-values-are-set).
- **Faster configuration.** Gradle compiles no script for an XDL file, so it configures the build faster on first use and after an [ABI change](../glossary.md#abi-change) to [build logic](../glossary.md#build-logic).
  See [Performance](../gradle/performance.md).

### Is XDL only for Gradle? { #other-hosts }

No.
XDL does not depend on Gradle.
The evaluator, the language server and the [formatter](../tools/xdl-fmt.md) of XDL are in [gradle/xdl](https://github.com/gradle/xdl), not in gradle/gradle.

A [host program](../language/basics.md#two-languages) runs the evaluator on its [configuration files](../language/basics.md#two-languages), and defines their [layers](../language/defaults.md#layers) of defaults.
Gradle is one host program, and the [playground](../playground.md) is another.
The playground runs the language server and the formatter in your browser, with no Gradle.

If you want to host XDL in a tool other than Gradle, [talk with the Gradle team](feedback.md#slack).

## XDL in your build { #your-build }

### Can I use XDL in my builds today? { #use-today }

Yes, if you are ready to update your build at each Gradle release.
XDL is [experimental](status.md){ .xdl-experimental }, so it can change in any release, without a deprecation period.
See [Experimental, in practice](status.md#experimental).
On the [Roadmap](roadmap.md#stable), the foundations become stable in 2027, and Gradle then changes them only after a deprecation.

### Can I use XDL for my Java, Kotlin or Android project? { #java-kotlin-android }

Yes, with [declarative plugins](../glossary.md#declarative-plugin) that you write in your build.
Your plugins wrap the existing plugins of your projects.
See [Wrap existing plugins](../gradle/other-plugins.md#wrap).
For a build whose plugins wrap the plugins for Java, Kotlin and Android projects, see [Explore a sample build](../get-started/sample-build.md).

There are no published declarative plugins for Java, Kotlin or Android projects yet ([Roadmap](roadmap.md#2027)).
For what works and what does not, see [Project status](status.md#works).

### Can I edit XDL files in Android Studio? { #android-studio }

Yes, with the IntelliJ XDL plugin, in Android Studio Rabbit 2026.2 or later.
See [IntelliJ IDEA](../tools/editors/intellij.md).

### Can I edit XDL files in Eclipse? { #eclipse }

Not yet.
On the [Roadmap](roadmap.md#2027), the Gradle team supports more editors in 2027, such as Eclipse with [Buildship](https://projects.eclipse.org/projects/tools.buildship), the Eclipse plugins for Gradle.

### Can I migrate an existing build step by step? { #existing-build }

Yes.
The steps are in [Migrate an existing build](../get-started/existing-build.md):

1. [Update the Gradle wrapper](../get-started/existing-build.md#wrapper) to a Gradle version that includes XDL.
2. [Migrate the settings file to XDL](../get-started/existing-build.md#settings), because a `build.gradle.xdl` file requires a `settings.gradle.xdl` file.
   If your settings script contains code, move this code to a settings plugin first.
   See [When the settings script contains more](../get-started/existing-build.md#settings-plugin).
3. [Migrate the projects to XDL](../get-started/existing-build.md#projects) one at a time.
   A project file contains the block of a [root](../glossary.md#root), which a declarative plugin contributes.
   First, write a declarative plugin that wraps the plugins of the project.
   For the [convention plugins](../glossary.md#convention-plugin) of your build, see [When projects use convention plugins](../get-started/existing-build.md#convention-plugins).
   You can [keep the build scripts](../get-started/existing-build.md#mixed) of the other projects in Kotlin or Groovy.

### Is there a converter from my Kotlin or Groovy scripts? { #converter }

No.
The steps of the migration are in [Migrate an existing build](../get-started/existing-build.md).
A coding agent with the [agent skills](../tools/agents/skills.md) of the distribution can help you write the settings file, the schemas and the project files.
To start, give it the [request to migrate a build](../get-started/coding-agent.md#migrate).

### Can I declare a plugin, or configure other projects, in a project file? { #project-files }

No.
You declare plugins only in `settings.gradle.xdl`, and a `build.gradle.xdl` file has no `plugins` block.
A project file contains only the values of its project, not of other projects.
For values that several projects share, use the [defaults](../gradle/builds.md#defaults-and-their-layers) of the settings file or of a plugin.
For a rule that you invoke by its name in a project file, use a [preset](../language/defaults.md#presets).

### How do I declare dependencies in XDL files? { #dependencies }

With the properties that the schema of a declarative plugin declares for them, such as an `implementation` list.
Gradle includes no shared schema for dependencies, so each declarative plugin declares its own.
A reaction of the plugin reads them, and adds them to the configurations of the project.
For an example, see [Migrate projects to XDL](../get-started/existing-build.md#projects).

On the [Roadmap](roadmap.md#incubating), base schemas for dependencies are among the foundations of Gradle 10.0.
With them, in your declarative plugins, you use the [schema types](../glossary.md#schema-type) for dependencies that Gradle includes, in place of a schema of your own.

### Can I use my version catalog? { #version-catalogs }

Yes.
Gradle generates the `libs` accessors for the Kotlin and Groovy scripts of your build, because it reads `gradle/libs.versions.toml` whatever the language of the settings file.
A [settings plugin](../get-started/existing-build.md#settings-plugin) can add more catalogs, as in any Gradle build.

In XDL files, you declare dependencies with the schemas of your declarative plugins, as in [How do I declare dependencies in XDL files?](#dependencies).
Such a schema can accept a [symbol](../glossary.md#symbol), such as `:libs.groovy.api`, as a dependency.
The reaction of the plugin then resolves the symbol with the version catalog API of Gradle.

On the [Roadmap](roadmap.md#incubating), support for version catalogs in XDL files is among the foundations of Gradle 10.0.
With it, an entry of your version catalog is a dependency in any XDL file.

### How do I make a value depend on the operating system, on CI, or on an environment variable? { #environment }

Put this logic in a [reaction](../gradle/plugins.md#reactions) of a declarative plugin, not in a project file, because a project file has no expressions.
Model the choice in the schema of the plugin, with a [union type](../language/types.md#unions) of a string and the symbol `:env`.
See [Values from the environment](../gradle/patterns.md#environment).

On the [Roadmap](roadmap.md#2027), Gradle adds the init layer of defaults in 2027, for the defaults of the machine owner.

### Where does a one-off piece of build logic go? { #one-off }

In a reaction of a declarative plugin of your build, like any other build logic.
Declare an [extension](../glossary.md#extension) for it in the schema of the plugin, and write its reaction.
Then activate the extension with one line in each project file where you need it.
See [One-off build logic](../gradle/patterns.md#one-off).

## Declarative plugins { #plugins }

### Can I configure a declarative plugin in a Kotlin or Groovy build script? { #build-scripts }

No.
You configure declarative plugins only in XDL files.
See [Keep your build scripts](../get-started/existing-build.md#mixed).

### How do I model named elements, such as source sets? { #named-elements }

With a [map](../language/types.md#maps) keyed by the name, and [records](../language/types.md#records) as values.
Bind a reaction to the root or the record that declares the map.
The reaction reads each name with its value, and can register a task for each.
See [Named elements](../gradle/patterns.md#named-elements).

### Can I publish a declarative plugin? { #publish }

Yes, with a caveat.
A declarative plugin is a Gradle plugin, so you publish it as any other Gradle plugin, from a build script in Kotlin or Groovy.
See [Publish the plugin](../gradle/plugins.md#publish).

But XDL can change in any release, so a build that uses your plugin can break after an upgrade of Gradle.
On the [Roadmap](roadmap.md#incubating), [plugin authors](../glossary.md#plugin-author) can start to publish with Gradle 10.0, when the foundations become incubating.

## Gradle's direction { #direction }

### Does XDL replace the Kotlin DSL and the Groovy DSL? { #kotlin-groovy }

No.
XDL is an additional option.
See the [Roadmap](roadmap.md#not-planned).
You can migrate a build to XDL one project at a time, and keep its other build scripts.
See [the steps for an existing build](#existing-build).

### What happened to DCL? { #dcl }

XDL replaces the Declarative Configuration Language (DCL), the language of the earlier prototype of Declarative Gradle.
XDL is a new language, not a new version of DCL.
DCL works in Gradle 9.
On the [Roadmap](roadmap.md#incubating), Gradle 10.0 removes it.
For what the Gradle team learned from it, and how XDL differs, see [DCL prototype](dcl-prototype.md).

## Other formats and languages { #formats-and-languages }

### Isn't XDL one more syntax to learn? { #one-more-syntax }

Yes.
Its blocks look like those of a Gradle build script, its lists like those of JSON, and its comments like those of many languages.
To learn it, read [Language basics](../language/basics.md), and open its examples in the [playground](../playground.md), in your browser.

To help you write it, the Gradle distribution includes the [language server](../glossary.md#language-server) and the [formatter](../tools/xdl-fmt.md).
With the language server, your editor completes and validates XDL files, and shows the doc comments of the schemas.
There are editor packages for IntelliJ IDEA, VS Code, Neovim and Emacs.
For coding agents, the distribution includes [agent skills](../tools/agents/skills.md).

### Why not TOML, YAML or JSON? { #toml-yaml-json }

A build requires extension points that several plugins can extend, and [layers](../language/defaults.md#layers) of defaults with provenance.
[TOML](https://toml.io/), [YAML](https://yaml.org/) and [JSON](https://www.json.org/), with [JSON Schema](https://json-schema.org/), have neither.

Like a TOML, YAML or JSON file, a [configuration file](../language/basics.md#two-languages) contains only data, with no expressions, no functions and no imports.
A TOML, YAML or JSON file can have a schema, written in JSON Schema.
Editors use this schema to complete and validate the file.
XDL differs in three ways:

- **Extension points.** A plugin can [extend the model of another plugin](../gradle/other-plugins.md#extend), with [traits and extensions](../language/extensions.md).
  An extension names its target, such as the trait `Documented` in `extension Linting for Documented`.
  The [schema](../language/basics.md#two-languages) that declares the target does not change.
  In JSON Schema 2020-12, the extended schema declares an extension point with `$dynamicAnchor`, and refers to it with `$dynamicRef`.
  The schema of an addition declares the same `$dynamicAnchor`, and refers to the extended schema.
  A validator then starts from the schema of the addition.
  With the additions of two plugins, a validator accepts both only through a schema that combines them.
  Gradle would have to generate one such schema for each build.
  The JSON language server of Microsoft, the YAML language server of Red Hat and Taplo, for TOML, do not follow `$dynamicRef`.
  They do not validate these additions.
- **Layers of defaults.** In a build, defaults are set in the schema, the plugins, the settings file and the project.
  Gradle orders them in layers.
  The evaluator records the provenance of each value in the effective definition.
  TOML, YAML, JSON and JSON Schema have no layers and no provenance, so the Gradle team would have to invent them.
- **A syntax for the model.** A [defaults rule](../glossary.md#defaults-rule) names its target in its head, such as `Documented { … }`.
  A list composes with operations, such as `append`.
  A [symbol](../glossary.md#symbol), such as `:mavenCentral`, is a value of its own type, not a string.
  In TOML, YAML or JSON, each of these would be a convention, which their parsers do not check.

In XDL, one evaluator implements traits, extensions and layers.
Gradle, the [language server](../glossary.md#language-server) and the [playground](../playground.md) run this evaluator, so they apply the same rules to a file.

For a file that you write by hand, JSON has issues of its own.
It has no comments, so you cannot explain a value in the `package.json` file of npm, for example.
A key is always in quotes, a comma after the last item is an error, and a backslash requires an escape, as in `"C:\\tools"`.
[JSON5](https://json5.org/) and [JSONC](https://jsonc.org/) have comments, but a JSON parser rejects their comments.
In XDL, you write `//` comments and names without quotes.
In a list, a newline is a separator.
A [raw string](../language/types.md#strings) has no escapes, as in `r"C:\tools"`.

### Why not XML and XSD? { #xml-xsd }

[XML](https://www.w3.org/XML/) with [XSD](https://www.w3.org/XML/Schema) is a mature pair.
Coding agents read and write it well.
In XSD, two parts of the model of a build require extension points in the schema, or code in the [host program](../language/basics.md#two-languages).
XML also requires escapes in a file that you write by hand.

- **Extensions of several plugins.** In XSD, the content of an element accepts the elements of several plugins only at an extension point of its schema, such as a wildcard.
  For example, the schema of the Maven `pom.xml` file declares the content of a plugin's `configuration` as a wildcard that validators skip.
  An element has one type, so it cannot have the derived types of two independent plugins at once.
  A wildcard accepts any global element of the namespaces that it allows, so a plugin author cannot choose where their elements are valid.
  In XDL, an extension names its targets, as in `extension Linting for Documented`.
  A body that is not [closed](../language/extensions.md#closed) accepts the extensions of several plugins, but two extensions with one [block name](../language/extensions.md#block-names) are both invalid in it.
- **Layers of defaults.** In XSD, only the schema declares defaults.
  For defaults from other files, a host program merges the XML files of a build with rules that it defines.
  For example, Maven merges the plugin configuration of a parent and a child `pom.xml` file by the rules that attributes such as `combine.children="append"` name.
  An editor that shows the effective definition requires the same rules.
  In XDL, Gradle defines the layers, and puts each source of defaults in one.
  The evaluator assembles the sources with the rules of the language, and records the provenance of each value.
  Gradle, the language server and the playground run this evaluator, so your editor shows the values that Gradle uses.
- **Escaping.** In an attribute value, and in text outside a `<![CDATA[…]]>` section, you escape `<` and `&`, so `?os=linux&arch=arm64` becomes `?os=linux&amp;arch=arm64`.
  In XDL, you write `"?os=linux&arch=arm64"` with no escape.

### Why not KDL? { #kdl }

[KDL](https://kdl.dev/) is a document language whose nodes look like XDL blocks, as in `javaLibrary { javaVersion 17 }`.
A KDL file contains only data, as a TOML, YAML or JSON file does.
The three differences in [Why not TOML, YAML or JSON?](#toml-yaml-json) are true for KDL too.

KDL has a schema language of its own, but its version 1.0.0, from 2021, has no defaults, and no way to extend another schema.
A KDL value is a string, a number, a boolean or null, so you write a list as several arguments, or as child nodes.
Neither KDL nor its schema language has layers of defaults.

### Why not Pkl, CUE or another typed configuration language? { #typed-configuration-languages }

[Pkl](https://pkl-lang.org/), [CUE](https://cuelang.org/), [Dhall](https://dhall-lang.org/), [KCL](https://www.kcl-lang.io/) and [Nickel](https://nickel-lang.org/) are typed configuration languages, with schemas, validation, editor support and a formatter.
They differ from XDL on what a build file can contain, on [layers](../language/defaults.md#layers) of defaults, and on extension points between plugins:

- **Logic in build files.** Pkl is a programming language for configuration, with functions, recursion and imports.
  In a Pkl build file, you can write the logic that computes a value.
  Gradle would then have to stop an evaluation with a timeout.
  CUE and Dhall are not Turing-complete, and in Dhall, an evaluation always ends.
  Still, in their files, you can compute a value from other values.
  KCL has functions that read files.
  Nickel has functions and recursion, as Pkl does.
  In XDL, a [configuration file](../language/basics.md#two-languages) contains only data, and the [build logic](../glossary.md#build-logic) is in plugins.
- **Layers of defaults.** In Pkl, a module amends one parent, so the modules form a chain.
  For the defaults of several plugins, Gradle would have to merge modules with rules of its own.
  CUE has no overrides, by design.
  Two different values in two files are a conflict, and a property with two different defaults has no value.
  With CUE, the defaults of a plugin and of the settings file cannot form two layers below the value of a project.
  In Dhall with `//`, and in KCL with `=`, the value of a later file takes precedence.
  With these operators, the result depends on the order of the files.
  Nickel has merge priorities, but you write the priority of a value in the file that contains the value.
  In Nickel, a list replaces a list of a lower priority, and two different lists of one priority are an error.
  In XDL, Gradle puts each source of defaults in a layer, and the evaluator records the [provenance](../glossary.md#provenance) of each value.
- **Extensions of several plugins.** In Pkl, a class is closed by default, and has one parent.
  In CUE, a definition that adds fields to another definition is closed, so the fields of one such definition are not allowed in another.
  In Dhall, a record type is closed, and in KCL and Nickel, a record type is closed by default.
  To use one of these languages, Gradle would have to generate one type that combines the additions of the plugins of each build.
  In XDL, an [extension](../language/extensions.md) names its targets, as in `extension Linting for Documented`.
  A body that is not closed accepts the extensions of several plugins.

### Why not Starlark, HCL or Jsonnet? { #starlark-hcl-jsonnet }

[Starlark](https://github.com/bazelbuild/starlark), [HCL](https://github.com/hashicorp/hcl) and [Jsonnet](https://jsonnet.org/) are configuration languages with expressions, and with no schema language of their own.
They differ from XDL on what a build file can contain, on schemas, and on [layers](../language/defaults.md#layers) of defaults:

- **Logic in build files.** Starlark is a dialect of Python, with functions and loops over finite sequences.
  In its specification, recursion is an error.
  Bazel forbids function definitions, `for` statements and `if` statements in its BUILD files.
  Still, in a BUILD file, you call macros, which are code in `.bzl` files.
  HCL has expressions, and functions that the host program provides, such as `file()` in Terraform, which reads a file.
  Jsonnet has functions and recursion, and is Turing-complete.
  In XDL, a [configuration file](../language/basics.md#two-languages) contains only data, and the [build logic](../glossary.md#build-logic) is in plugins.
- **Schemas.** You declare the attributes of a Bazel rule in Starlark code, as in `attr.string(default = …, doc = …)`.
  In HCL, the host program declares the schema in Go code.
  Jsonnet has no type declarations.
  To use one of them, the Gradle team would have to invent a schema language, with a way to describe extension points.
  In XDL, a [schema](../language/basics.md#two-languages) declares the types of the build files, with their doc comments.
  An [extension](../language/extensions.md) names its target, as in `extension Linting for Documented`.
- **Layers of defaults.** In Starlark, the values of a file are frozen after it is loaded, so you compose them in another file with code, as in `tags + ["mine"]`.
  HCL has no layers, so each host program defines both its layers and how they merge, as Terraform does with override files.
  In Jsonnet, the value of a later file takes precedence, so the result depends on the order of the files.
  In XDL, Gradle defines only the layers, and the language defines how they combine.
