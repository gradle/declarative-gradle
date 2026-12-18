---
description: "The direction of XDL in Gradle, step by step, with what you can expect and do at each step, and what is not planned."
---

# Roadmap

On this page, you find the direction of XDL in Gradle, and what you can expect and do at each step.
It is not a promise.
The content of each step, and its Gradle version, can change.
For what works today, see [Project status](status.md).

## Today: experimental { #today }

XDL is [experimental](status.md){ .xdl-experimental } in the Gradle version of this site.
It has:

- the [configuration language](../language/basics.md#two-languages) and the [schema language](../language/basics.md#two-languages), with [defaults and presets](../language/defaults.md);
- XDL [settings and project files](../gradle/builds.md), and [declarative plugins](../gradle/plugins.md);
- [`gradle init`](../get-started/new-builds.md), which creates a build with XDL;
- the [language server and the tools](../tools/distribution.md) in the distribution, the [editor packages](../tools/distribution.md), and the [agent skills](../tools/agents/skills.md).

What to expect:

- XDL can change in any release, without a deprecation period.
- There are no published declarative plugins for Java, Kotlin or Android projects yet.

What you can do:

- Use XDL in your builds, and be ready to update them at each Gradle release.
- Try XDL in a new build with [`gradle init`](../get-started/new-builds.md), or in [an existing build](../get-started/existing-build.md).
- Write declarative plugins in your build that wrap the plugins you use today.
  See [Wrap existing plugins](../gradle/other-plugins.md#wrap).
- Tell the Gradle team what works and what is missing.
  See [Feedback](feedback.md).

## Incubating foundations in Gradle 10.0 { #incubating }

In Gradle 10.0, the foundations of XDL become incubating.
The foundations are:

- the two languages, with defaults and presets;
- the settings files and the project files;
- the Gradle API for declarative plugins;
- base schemas for dependencies;
- version catalogs in XDL files;
- the language server and the tools for editors;
- the tools and the skills for coding agents;
- this documentation.

What to expect:

- The Gradle team commits to the foundations.
  They can still change.
  The release notes of each Gradle version list the changes.
  See Gradle's [feature lifecycle](https://docs.gradle.org/current/userguide/feature_lifecycle.html#sec:incubating_state).
- There are still no published declarative plugins for Java, Kotlin or Android projects.
- Gradle 10.0 removes DCL, the language of the [earlier prototype](dcl-prototype.md).

What you can do:

- Keep wrapping existing plugins in your build.
- In your declarative plugins, use the [schema types](../glossary.md#schema-type) for dependencies that Gradle includes, in place of a schema of your own.
  Today, Gradle includes no shared schema for dependencies, so each declarative plugin declares its own.
- Use an entry of your version catalog as a dependency in any XDL file.
- As a [plugin author](../glossary.md#plugin-author), start to publish declarative plugins, so that other builds can use them.

## In 2027 { #2027 }

After the foundations, Gradle adds what most builds use:

- declarative plugins for Java projects, such as a Java library, a Java application and Checkstyle;
- versions for schemas, with annotations to mark a part of a schema as incubating, deprecated or replaced;
- more data in XDL, such as dependency verification, dependency locking and build options;
- common schema types for the schemas of plugins;
- the init [layer](../language/defaults.md#layers) of defaults, for the defaults of the machine owner.

The Gradle team works with key ecosystems, such as Kotlin and Android, on their declarative plugins.

The Gradle team adds XDL features to all the supported editors, and supports more editors, such as Eclipse with [Buildship](https://projects.eclipse.org/projects/tools.buildship), the Eclipse plugins for Gradle.

What you can do:

- Try the declarative plugins for Java, Kotlin and Android projects, and replace your local declarative plugins with them.
  Where their schemas differ from the schemas of your local plugins, update your project files.
- Move more data of your build to XDL, such as dependency verification, dependency locking and build options.
- As a machine owner, such as the owner of CI agents, set your defaults in the init layer.
- As a plugin author, use the common schema types in your schemas.
  Give your schemas versions, and mark their parts as incubating, deprecated or replaced.
- Edit XDL files in more editors, such as Eclipse.

## Stable foundations in 2027 { #stable }

In 2027, the foundations become stable.
The stable foundations include the languages, the Gradle API for declarative plugins, the generated [facades](../glossary.md#facade), the [reactions](../glossary.md#reaction), and the interfaces that editors use.
Then the plugins for Java, Kotlin and Android projects can become stable on them.

What to expect:

- Gradle changes the foundations only after a deprecation, and removes a deprecated part only in a major release.
  See Gradle's [backward compatibility policy](https://docs.gradle.org/current/userguide/feature_lifecycle.html#backwards_compatibility).

What you can do:

- Upgrade to each Gradle minor release, and fix the deprecation warnings of your build before the next major release.
- As a plugin author, publish declarative plugins that use the stable foundations.

## Not planned { #not-planned }

- Gradle adds no new way for the logic of plugins to work together.
  Plugins use the Gradle API of today.
  See [Collaborate through an API for plugins](../gradle/other-plugins.md#collaboration).
- XDL does not replace the Groovy DSL and the Kotlin DSL.
  XDL is an additional option.
