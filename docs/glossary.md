---
description: "The terms of XDL and of its Gradle integration, in alphabetical order, each with a link to the section about the term."
---

# Glossary

Here are the terms of XDL and of its Gradle integration, in alphabetical order.
Each entry has a link to the section about its term, with examples.

ABI change { #abi-change }
:   A change to the part of a module that is visible outside the module, such as a public method that you add or remove.
    A change to the rest of a module, such as the body of a method, is a non-ABI change.
    See [Why Gradle configures a build with XDL faster](gradle/performance.md#why).

Block name { #block-name }
:   The name that a schema declares for the block of a root or of an extension, such as `javaLib` in `javaLib { … }`.
    The schema declares the block name of a root and of an extension.
    For example, the root `JavaLibrary` has the block name `javaLib`, and the extension `HotReloadExtension` has `hotReload`.
    A record and a trait have no block name.
    A root and an extension also have a declared name, the name of their declaration in the schema.
    See [Roots and block names](language/basics.md#roots).

Bootstrap schema { #bootstrap-schema }
:   The schema that Gradle has built in, in the package `xdl.gradle.bootstrap`.
    It declares the `settings` block of a settings file, the `plugin` block of a plugin descriptor, and traits such as `Defaults`.
    See [Structure of `settings.gradle.xdl`](gradle/builds.md#settings-structure).

Build author { #build-author }
:   The role of a person who edits the [build definition](#build-definition), in the settings file and the project files of a build.
    A software developer mostly has this role, and a build engineer has it for the settings file.
    See [Two roles](gradle/integration.md#roles).

Build definition { #build-definition }
:   What to build, such as the kind of software, its dependencies and its checks.
    In a build with XDL, the build files contain the build definition, as data, with one [definition](#definition) in each file.
    See [Two roles](gradle/integration.md#roles).

Build logic { #build-logic }
:   How to build: the tasks to register, the tools to run and the conventions to apply.
    In a build with XDL, the plugins contain the build logic, such as in their [reactions](#reaction), and the build files contain none.
    See [Two roles](gradle/integration.md#roles).

Carrier { #carrier }
:   The plugin class that the code generator generates for a declarative plugin.
    It contains the reaction bindings, and the defaults and presets of the plugin descriptor.
    See [Plugin descriptor](gradle/plugins.md#the-descriptor).

Closed body { #closed-body }
:   A root, a record, an extension or a trait declared with the `closed` modifier.
    It accepts no extension, and to name it as the target of an extension is an error.
    See [Closed bodies](language/extensions.md#closed).

Configuration language { #configuration-language }
:   The language of `.xdl` files, which contain values for the roots of a schema.
    See [Two languages](language/basics.md#two-languages).

Convention plugin { #convention-plugin }
:   A plugin of a build with Kotlin or Groovy scripts, often in `buildSrc` or `build-logic`, that applies plugins and sets values that several projects share.
    Convention plugins are a pattern of Gradle builds, not a concept of XDL.
    In a build with XDL, the defaults rules and presets of the settings file contain these values.
    The reactions of a declarative plugin apply the plugins.
    See [When projects use convention plugins](get-started/existing-build.md#convention-plugins), and the pattern in the [Gradle user manual](https://docs.gradle.org/current/userguide/sharing_build_logic_between_subprojects.html#sec:sharing_logic_via_convention_plugins).

Declarative plugin { #declarative-plugin }
:   A Gradle plugin that ships a schema, a plugin descriptor and reactions.
    See [What a declarative plugin is](gradle/plugins.md#what-a-plugin-is).

Defaults rule { #defaults-rule }
:   An element of a `[default]` list, such as the `defaults [ … ]` list of a settings file.
    Its head names a root, a trait, a record, an extension, or an intersection of traits.
    Its body contains default values for everything that matches the head.
    See [Defaults rules](language/defaults.md#rules).

Definition { #definition }
:   The values that you set in a configuration for one root.
    It is the top-level body of a configuration file, and all that it contains.
    See [Roots and block names](language/basics.md#roots).

Edit planner { #edit-planner }
:   The part of the language server that turns an edit operation into a change of the text of a configuration file.
    It evaluates the result, and refuses the change when the result has a new error, or when another node changes.
    `xdl-lsp-client edit` and the Visual editor of IntelliJ IDEA use it.
    See [Edit a file](tools/xdl-lsp-client.md#edit).

Effective definition { #effective-definition }
:   The definition with the final value of each property, after the evaluator merges in the defaults.
    See [Effective definition](language/evaluation.md#effective-definition).

Effective view { #effective-view }
:   The effective definition of a file, written as a `.xdl` file in the canonical format, with the provenance of each value.
    An editor opens it with *Show Effective Definition*, and the playground shows it in its third pane.
    See [Where values come from](tools/editors/features.md#where-values-come-from).

Extension { #extension }
:   An optional block that a schema declares for the roots, records, extensions and traits that its `for` clause names.
    With a trait as its target, each body that carries the trait and is not closed accepts the extension.
    You activate it when you write its block in a configuration.
    You also activate it when you write its block in the body of a defaults rule.
    See [Extensions](language/extensions.md#extensions).

Facade { #facade }
:   The Java interface that the code generator generates for a root, a record, an extension or a trait of the schema of a plugin.
    A reaction reads the effective definition through it.
    See [Generated facades](gradle/plugins.md#generated-facades).

Host program { #host-program }
:   A program that runs the evaluator on its configuration files, and gives it the schemas.
    It also orders the sources of defaults in layers.
    Gradle, the playground and the tools of XDL are host programs.
    See [Two languages](language/basics.md#two-languages).

Language server { #language-server }
:   `xdl-lsp`, the program that provides the XDL support of the editors, such as completion and diagnostics.
    It ships in the tools of the Gradle distribution.
    See [xdl-lsp](tools/xdl-lsp.md).

Layer { #layer }
:   A level in the order of the sources of defaults.
    The host program of the configuration puts each source in a layer, and orders the layers.
    In a Gradle build, they are schema, plugin, settings, project and config.
    A value that you write in the configuration is in the highest layer, `config`.
    See [Layers](language/defaults.md#layers).

Optional property { #optional-property }
:   A property declared with `?`, such as `banner: String?`.
    You can leave it out of a configuration, and then the property has no value.
    `?` does not mean nullable, because the language has no `null`.
    See [Required, defaulted and optional properties](language/basics.md#required-defaulted-optional).

Plugin author { #plugin-author }
:   The role of a person who writes [build logic](#build-logic), in a plugin of a build or in a published plugin.
    A build engineer has this role for the plugins local to a build, and so does the author of a published plugin.
    See [Two roles](gradle/integration.md#roles).

Plugin descriptor { #plugin-descriptor }
:   The configuration file `<plugin-id>.xdl` of a declarative plugin.
    The code generator reads it to register the plugin.
    It can contain defaults and presets.
    See [Plugin descriptor](gradle/plugins.md#the-descriptor).

Preset { #preset }
:   A rule with a name, which you invoke in a configuration when you write its name before a block.
    It has a head and a body, as a defaults rule has.
    Presets are the value of a property of type `[String: default]` of a root, such as the `presets [ … ]` map of a settings file.
    See [Presets](language/defaults.md#presets).

Provenance { #provenance }
:   Where a value comes from: the configuration, a schema default, a defaults rule and its layer, or a preset and its layer.
    See [Provenance](language/evaluation.md#provenance).

Reaction { #reaction }
:   The JVM code of a declarative plugin, which contains its [build logic](#build-logic).
    It reads the effective definition through facades, and configures the Gradle settings or project.
    A reaction is [stateless](gradle/plugins.md#stateless).
    See [Reactions](gradle/plugins.md#reactions).

Record { #record }
:   A named group of properties, like a data class in Kotlin.
    The value of a property can be one record, a list of records, or a map with records as values.
    See [Records](language/types.md#records).

Refinement type { #refinement-type }
:   A primitive type with a constraint, such as `type Port = Int where it in 1..65535`.
    See [Refinement types](language/types.md#refinements).

Root { #root }
:   The [schema type](#schema-type) of a top-level body of a configuration file, with the properties of this body.
    A configuration file contains values for one root.
    See [Roots and block names](language/basics.md#roots).

Schema default { #schema-default }
:   The default value in a property declaration, such as `8080` in `port: Int = 8080`.
    It is the default of the lowest layer.
    See [Required, defaulted and optional properties](language/basics.md#required-defaulted-optional).

Schema language { #schema-language }
:   The language of `.xdls` files, which declare roots, records, traits, extensions and type aliases.
    See [Two languages](language/basics.md#two-languages).

Schema manifest { #schema-manifest }
:   The file that `xdl-gradle-sync` writes under `.gradle/xdl/lsp/`, which lists the schema universes of a build.
    The language server reads it.
    See [What it does](tools/xdl-gradle-sync.md#what-it-does).

Schema type { #schema-type }
:   A type that a schema declares: a root, a record, an extension, or a union type or refinement type that a type alias declares.
    It is not a Java type.
    The code generator generates Java types from it, such as the facade `GreetingApp` of the root `GreetingApp`.
    Traits, transparent type aliases, primitive types, list types, map types and `default` are not schema types.
    See [Types and values](language/types.md).

Schema universe { #schema-universe }
:   A set of schemas that a group of files resolves against, such as the schemas of the build files of one build.
    A sync finds the universes of a Gradle build.
    See [What it does](tools/xdl-gradle-sync.md#what-it-does).

Self-describing build { #self-describing-build }
:   A Gradle build whose build files are in XDL, and whose [declarative plugins](#declarative-plugin) declare in schemas the blocks and properties that these files can contain.
    The schemas define the structure of the build files and the type of each property, and their [doc comments](language/basics.md#comments) contain its meaning.
    Editors and coding agents both use the [tools](tools/distribution.md) of the Gradle distribution.

    Editors use the [language server](#language-server) to get the schemas of the build, and complete and validate the build files with them.
    With the doc comments, the [provenance](#provenance) and the [effective definition](#effective-definition), they show what a property means and where its value comes from.

    Agents use the same schemas and tools to answer questions on a build that they were never trained on.
    They change the build files with the [edit planner](#edit-planner), which plans structured edits, and refuses an edit with a new error.

    See [Start with a coding agent](get-started/coding-agent.md).

Structural inference { #structural-inference }
:   How the type of a record value with no type name follows from the properties that it contains.
    With it, the evaluator selects the branch of a union, for example.
    See [Structural inference](language/types.md#structural-inference).

Symbol { #symbol }
:   A name that stands for itself, such as `:info`, with no quotes.
    It is a value from a fixed set, like a constant of a Java enum, or a reference to something by its name.
    See [Symbols](language/types.md#symbols).

Sync { #sync }
:   A run of `xdl-gradle-sync`.
    It configures the build once, and writes its schema universes for the language server.
    See [xdl-gradle-sync](tools/xdl-gradle-sync.md).

Trait { #trait }
:   A named label that roots, records and extensions carry with `with`, a little like an interface in Java or Kotlin.
    A body that carries a trait has the properties of the trait.
    When the body is not closed, it also accepts the extensions that target the trait.
    See [Traits](language/extensions.md#traits).

Type alias { #type-alias }
:   A name for a type expression, declared with `type`, such as `type Tags = [Symbol]`.
    You declare union types and refinement types as type aliases.
    See [Type aliases](language/types.md#type-aliases).

Typed record definition { #typed-record-definition }
:   A record value that starts with the name of its branch, `BranchName { … }`, where the declared type is a union type.
    It names the branch where several record branches accept the names of the block.
    See [Typed record definitions](language/types.md#typed-record-definitions).

Union type { #union-type }
:   A type that accepts a value of any one of its branch types, such as `type StringOrInt = String | Int`.
    See [Union types](language/types.md#unions).

Validation environment { #validation-environment }
:   The schemas that the host program gives the evaluator for a configuration file.
    The evaluator finds the root of the file by its block name in these schemas, so a configuration has no import.
    See [Roots and block names](language/basics.md#roots).

XDL { #xdl }
:   The eXtensible Data Language: the [schema language](#schema-language) and the [configuration language](#configuration-language).
    A Gradle version that includes XDL evaluates the `settings.gradle.xdl` and `build.gradle.xdl` files of a build.
    See [How XDL works in Gradle](gradle/integration.md).
