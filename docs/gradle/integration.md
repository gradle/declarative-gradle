---
description: "How declarative plugins, build files and the tools fit together in a Gradle build with XDL, at configuration time and in your editor."
---

# How XDL works in Gradle

You configure a Gradle build in XDL with [declarative plugins](../glossary.md#declarative-plugin).
Plugin authors write the plugins, and build authors write the build files that use them.
On this page, you see how these pieces fit, and which page to read about each piece.

## Two roles { #roles }

A build has two parts: the [build definition](../glossary.md#build-definition), what to build, and the [build logic](../glossary.md#build-logic), how to build it.
With XDL, the two parts are in separate files.
You write each part in one of two roles:

- **Build authors** write the build definition: the settings file, `settings.gradle.xdl`, and a project file for each project, `build.gradle.xdl`.
  These files contain only data, in the [configuration language](../language/basics.md#two-languages), and no code.
- **Plugin authors** write the build logic, in [declarative plugins](plugins.md).
  A plugin ships a schema, a [plugin descriptor](../glossary.md#plugin-descriptor), and [reactions](../glossary.md#reaction) in JVM code.
  The schema declares the blocks and properties that the build files can contain.

A role is about the work, not about the person.
A software developer is mostly a build author, and the author of a published plugin is a plugin author.
A build engineer has both roles, and writes the plugins local to the build and the settings file.
A build engineer sets the conventions of the build, as [defaults](builds.md#which-default-wins) in the schemas, the plugin descriptors and the settings file.
A build engineer also cares about the performance, the stability and the maintenance of the build.
The starter build of [Create new builds](../get-started/new-builds.md) has such a local plugin, in `build-logic/`, next to the build that uses it.

## A run of the starter build { #starter-run }

This is a run of the task `greet` in the starter build, from the settings file to the task.

--8<-- "starter-story.md"

## What happens at configuration time { #configuration-time }

Any build with XDL has the same pieces as the starter build.

<figure class="xdl-figure">
<svg class="xdl-diagram" viewBox="0 0 680 500" role="img" aria-labelledby="xdl-build-title xdl-build-desc">
<title id="xdl-build-title">The pieces of a Gradle build with XDL</title>
<desc id="xdl-build-desc">A declarative plugin, local to the build or published, contains a schema, a plugin descriptor and reactions. The schema declares the blocks and properties that build files can contain. The descriptor lists the reactions, and contains defaults and presets. The build files, settings.gradle.xdl and a build.gradle.xdl for each project, contain only data. Gradle reads the schemas, the reactions and the defaults from the plugins, and the data from the build files. It validates the build files, composes their effective definitions, then runs the reactions, which configure the projects with their tasks and dependencies.</desc>
<defs><marker id="xdl-head-build" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse"><path class="head" d="M2 1L8 5L2 9"/></marker></defs>
<rect class="group" x="40" y="36" width="280" height="244" rx="16"/>
<text class="t" x="60" y="66">Declarative plugin</text>
<text class="s" x="300" y="66" text-anchor="end">Local or published</text>
<rect class="node plugin" x="60" y="84" width="240" height="52" rx="8"/>
<text class="t" x="180" y="106" text-anchor="middle">Schema (.xdls)</text>
<text class="s" x="180" y="125" text-anchor="middle">Blocks and properties of build files</text>
<rect class="node plugin" x="60" y="148" width="240" height="52" rx="8"/>
<text class="t" x="180" y="170" text-anchor="middle">Plugin descriptor</text>
<text class="s" x="180" y="189" text-anchor="middle">Reactions, defaults, presets</text>
<rect class="node plugin" x="60" y="212" width="240" height="52" rx="8"/>
<text class="t" x="180" y="234" text-anchor="middle">Reactions</text>
<text class="s" x="180" y="253" text-anchor="middle">JVM code that configures projects</text>
<rect class="group" x="360" y="36" width="280" height="244" rx="16"/>
<text class="t" x="380" y="66">Build files</text>
<rect class="node build" x="380" y="84" width="240" height="52" rx="8"/>
<text class="t" x="500" y="106" text-anchor="middle">settings.gradle.xdl</text>
<text class="s" x="500" y="125" text-anchor="middle">Plugins, projects, defaults, presets</text>
<rect class="node build" x="380" y="148" width="240" height="52" rx="8"/>
<text class="t" x="500" y="170" text-anchor="middle">build.gradle.xdl</text>
<text class="s" x="500" y="189" text-anchor="middle">One for each project, only data</text>
<text class="s" x="500" y="238" text-anchor="middle">Configuration language only</text>
<line class="arrow" x1="180" y1="280" x2="180" y2="322" marker-end="url(#xdl-head-build)"/>
<text class="s" x="192" y="305">schemas, reactions, defaults</text>
<line class="arrow" x1="500" y1="280" x2="500" y2="322" marker-end="url(#xdl-head-build)"/>
<text class="s" x="512" y="305">data</text>
<rect class="node neutral" x="40" y="326" width="600" height="56" rx="8"/>
<text class="t" x="340" y="350" text-anchor="middle">Gradle</text>
<text class="s" x="340" y="370" text-anchor="middle">Validates the build files, composes their effective definitions, then runs the reactions</text>
<line class="arrow" x1="340" y1="382" x2="340" y2="418" marker-end="url(#xdl-head-build)"/>
<rect class="node neutral" x="220" y="422" width="240" height="56" rx="8"/>
<text class="t" x="340" y="446" text-anchor="middle">The configured projects</text>
<text class="s" x="340" y="466" text-anchor="middle">Their tasks and dependencies</text>
</svg>
</figure>

Gradle reads the files of the build in this order:

1. It reads the settings file in two passes.
   In the first pass, Gradle applies the plugins.
   Then Gradle composes the defaults of the settings file and of the plugins, in their [layers](builds.md#defaults-and-their-layers).
   In the second pass, Gradle validates the file against the schemas of the plugins and the [bootstrap schema](../glossary.md#bootstrap-schema), with these defaults.
   Then Gradle runs the [reactions](plugins.md#reactions) of the plugins on the settings.
   For the details, see [Structure of `settings.gradle.xdl`](builds.md#settings-structure).
2. It evaluates each project file against the same schemas, with the same defaults.
   To evaluate a file, Gradle validates it, and composes its [effective definition](../glossary.md#effective-definition).
   When a file has an error, Gradle fails the build, and shows the file, the line and the error.
3. It runs the reactions of the plugins on the effective definition of each project.
   The reactions configure the projects, for example with tasks such as `greet`.

With XDL, only the configuration of a build changes.
Gradle runs the tasks of the projects as in any Gradle build, with [incremental builds](https://docs.gradle.org/current/userguide/incremental_build.html) and the [build cache](https://docs.gradle.org/current/userguide/build_cache.html).

<div id="configuration-cache" markdown>

!!! note "Configuration Cache and Isolated Projects"
    A build with XDL works with the [Configuration Cache](https://docs.gradle.org/current/userguide/configuration_cache.html) and with [Isolated Projects](https://docs.gradle.org/current/userguide/isolated_projects.html).
    A build file contains only data, so it contains no code that configures another project.
    Gradle passes each reaction only the project that it configures.
    When your reactions configure only that project, the build stays ready for Isolated Projects.
    When Gradle creates a build with `gradle init`, it turns on the Configuration Cache for that build.

</div>

## In your editor { #editor }

<figure class="xdl-figure">
<svg class="xdl-diagram" viewBox="0 0 680 140" role="img" aria-labelledby="xdl-editor-title xdl-editor-desc">
<title id="xdl-editor-title">How the language server reads the schemas of a build</title>
<desc id="xdl-editor-desc">xdl-gradle-sync configures the build once, and writes its schemas. The language server, xdl-lsp, reads these schemas, and validates the build files as you type. The editor shows completion, diagnostics and the provenance of each value.</desc>
<defs><marker id="xdl-head-editor" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse"><path class="head" d="M2 1L8 5L2 9"/></marker></defs>
<rect class="node neutral" x="40" y="40" width="180" height="72" rx="8"/>
<text class="t" x="130" y="64" text-anchor="middle">xdl-gradle-sync</text>
<text class="s" x="130" y="84" text-anchor="middle">Configures the build,</text>
<text class="s" x="130" y="100" text-anchor="middle">writes its schemas</text>
<line class="arrow" x1="220" y1="76" x2="246" y2="76" marker-end="url(#xdl-head-editor)"/>
<rect class="node neutral" x="250" y="40" width="180" height="72" rx="8"/>
<text class="t" x="340" y="64" text-anchor="middle">xdl-lsp</text>
<text class="s" x="340" y="84" text-anchor="middle">Reads the schemas,</text>
<text class="s" x="340" y="100" text-anchor="middle">validates as you type</text>
<line class="arrow" x1="430" y1="76" x2="456" y2="76" marker-end="url(#xdl-head-editor)"/>
<rect class="node build" x="460" y="40" width="180" height="72" rx="8"/>
<text class="t" x="550" y="64" text-anchor="middle">Your editor</text>
<text class="s" x="550" y="84" text-anchor="middle">Completion, diagnostics</text>
<text class="s" x="550" y="100" text-anchor="middle">and provenance</text>
</svg>
</figure>

The [language server](../glossary.md#language-server) of your editor never runs Gradle.
It reads the schemas of a build under `.gradle/xdl/`.
[xdl-gradle-sync](../tools/xdl-gradle-sync.md#what-it-does) configures the build once, and writes them there.
Then, as you type, the server validates the build files against the same schemas as Gradle, and offers completions.
With *Explain Value at Cursor* and *Show Effective Definition*, the editor shows where each value comes from.
See [Where values come from](../tools/editors/features.md#where-values-come-from).
Run the sync again when the plugins of the build change.
See [When to re-sync](../tools/xdl-gradle-sync.md#when-to-re-sync).

Your coding agent reads the same schemas, and where each value comes from, with [`xdl-lsp-client`](../tools/xdl-lsp-client.md).
With these schemas, the build is a [self-describing build](../glossary.md#self-describing-build), so your agent works with plugins that it was never trained on.

## What the distribution includes, and what you provide { #what-the-distribution-includes }

- The Gradle distribution includes XDL, the bootstrap schema, and the [tools](../tools/distribution.md) for editors and coding agents.
- Only the distribution includes XDL, so no plugin can add XDL to a Gradle version.
  A Gradle version that does not include XDL does not read `.gradle.xdl` files.
  To choose a version that includes XDL, see [Update the Gradle wrapper](../get-started/existing-build.md#wrapper).
- The `declarative-plugins` plugin, which builds declarative plugins, also ships in the distribution.
  See [Build of the plugin project](plugins.md#build-setup).
- Gradle has no roots of its own for project files, so plugins contribute all of them.
- There are no published declarative plugins for Java, Kotlin or Android projects yet ([Roadmap](../resources/roadmap.md#2027)).
  For such a project, you write a declarative plugin in your build, such as the plugin in `build-logic/` of the starter build.

A build with XDL is a Gradle build, so it works with [Develocity](https://develocity.ai) and its Build Scans.

## Where to read next { #next }

1. [Language basics](../language/basics.md), if the syntax of XDL is new to you, because the pages below have examples in it.
2. [Configure a Gradle build](builds.md): the settings file, the project files, the layers of defaults, and presets.
3. [Write declarative plugins](plugins.md): the schema, the plugin descriptor, the reactions and the generated facades.
   Plugin authors write the schema in the [schema language](../language/basics.md#two-languages).
4. [Work with other plugins](other-plugins.md): depend on a plugin, share a schema, extend the model of a plugin, and expose an API for plugins.
5. [xdl-gradle-sync](../tools/xdl-gradle-sync.md): what the sync writes, and when to run it again.
6. [Performance](performance.md): how fast Gradle configures a build with XDL, and why.
