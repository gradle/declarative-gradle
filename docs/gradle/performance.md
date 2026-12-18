---
description: "How long Gradle takes to configure one build in XDL, in the Kotlin DSL and in the Groovy DSL, the reasons for the difference, and how long you wait before your IDE assists in the build files."
---

# Performance

A build file in XDL is data.
Gradle parses it and evaluates it, and compiles no script for it.
Without a script to compile, Gradle configures a build with XDL fast, also on a fresh checkout and after an [ABI change](../glossary.md#abi-change) to [build logic](../glossary.md#build-logic).
In these two cases, Gradle cannot reuse an entry of the [Configuration Cache](integration.md#configuration-cache).

<div class="xdl-proof xdl-proof--page">
<div class="xdl-proof__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M13 2 4 14h7l-1 8 9-12h-7z"/></svg></span><p><strong>{{ perf.first-use.vs-kotlin }}x</strong> faster on first use than the same build in the Kotlin DSL</p></div>
<div class="xdl-proof__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m8 7-5 5 5 5"/><path d="m16 7 5 5-5 5"/></svg></span><p><strong>{{ perf.build-file-assistance.vs-kotlin }}x</strong> shorter wait than with the Kotlin DSL before your IDE assists in the build files of a fresh checkout</p></div>
<div class="xdl-proof__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 1 1-2.6-6.4L21 8"/><path d="M21 3v5h-5"/></svg></span><p><strong>{{ perf.build-logic-change.vs-kotlin }}x</strong> faster after an ABI change to build logic than the same build in the Kotlin DSL</p></div>
<div class="xdl-proof__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="5" y="5" width="14" height="14" rx="2"/><rect x="9" y="9" width="6" height="6"/><path d="M9 2v3M15 2v3M9 19v3M15 19v3M2 9h3M2 15h3M19 9h3M19 15h3"/></svg></span><p><strong>{{ perf.profile.xdlShare }}%</strong> of the CPU samples of a build with a new daemon are in the XDL implementation</p></div>
</div>

## Numbers { #numbers }

In the chart, you see the time that Gradle takes to configure one build, written in three languages.
A shorter bar means that Gradle configures the build faster.

<!-- performance-chart -->

The test build has {{ perf.build.projects }} projects.
The build has one copy in each language, with the same {{ perf.build.includes }} include entries, the same {{ perf.build.projectDependencies }} project dependencies and the same {{ perf.build.tasks }} tasks.
The copies differ only in their language.

## Why Gradle configures a build with XDL faster { #why }

- With the Kotlin DSL and the Groovy DSL, Gradle compiles a script for each project.
  With XDL, it compiles none.
  On first use, Gradle compiles the scripts of all the projects.
  After an ABI change to a class of the build logic, the compiled scripts are invalid, so Gradle compiles them again.
- Gradle parses and evaluates XDL quickly.
  In a build with a new daemon, {{ perf.profile.xdlShare }}% of the CPU samples are in the XDL implementation, and {{ perf.profile.parsingShare }}% are in the lexers and the parsers.
- With a warm daemon and [Isolated Projects](integration.md#configuration-cache), Gradle takes almost the same time with the three languages.
  Gradle then spends most of the time on work that it does for every build.
- Your editor validates a build file as you type, with no Gradle process.
  See [xdl-lsp](../tools/xdl-lsp.md).

## In your IDE { #ide-sync }

Before an IDE, such as IntelliJ IDEA, assists you in the build files, it requires data about the build from Gradle.

With the Kotlin DSL, the IDE requires the model of the scripts, which Gradle gives after it compiles the scripts.
With XDL, the IDE requires only the schemas of the build.
It gets them from a run of [`xdl-gradle-sync`](../tools/xdl-gradle-sync.md).
The other [supported editors](../tools/editors/features.md) use the same schemas.

<!-- performance-chart ide-sync -->

In the chart, you see how long this step takes on the test build, with [Isolated Projects](integration.md#configuration-cache) on.
For the Kotlin DSL, the bar is the model of the scripts alone.
An IDE gets this model while it imports the build, so you wait at least this long.
The Groovy DSL has no bar: Gradle has no model with the plugins of the build for its scripts.
With the Groovy DSL, the IDE gets the data that it requires for the build files only from the import of the whole build.
On a fresh checkout of the test build, this import takes {{ perf.first-ide-sync.groovy }}.

- **On a fresh checkout, the step is much shorter with XDL.**
  It takes {{ perf.build-file-assistance.xdl }}.
  With the Kotlin DSL, it takes {{ perf.build-file-assistance.kotlin }}, because Gradle first compiles the script of every project.
- **With a warm daemon, the step takes about the same time with XDL and with the Kotlin DSL.**
  After a Configuration Cache miss, it takes {{ perf.build-file-assistance-warm.xdl }} with XDL, and {{ perf.build-file-assistance-warm.kotlin }} with the Kotlin DSL.
  The compiled scripts of the Kotlin DSL are then in the cache.
- **After an edit of a value or of the schema of a plugin, the step is not required again with XDL.**
  It is required again only in the cases of [When to re-sync](../tools/xdl-gradle-sync.md#when-to-re-sync), such as a new plugin in the settings file.

## Method of measurement { #method }

- For the configuration of the build, each run is a build of `{{ perf.method.command }}`, so Gradle configures the build and runs no task.
- For the step in your IDE, each run for XDL is `xdl-gradle-sync sync` on the copy of the test build in XDL.
  Each run for the Kotlin DSL is a fetch of the model `KotlinDslScriptsModel` through the Tooling API.
  For the import of the build with the Groovy DSL, the run is a fetch of the model `IdeaProject` through the Tooling API.
  No IDE runs.
  These runs have Isolated Projects on.
  A run on a fresh checkout starts with a fresh Gradle user home, a cold daemon and no compiled build logic.
  A run with a warm daemon starts with no entry of the Configuration Cache.
- Gradle {{ gradle_version }} runs from an installed distribution, so no time includes its download.
  For the script compilation of the Kotlin DSL in this version, see [What Gradle 9.x did for the Kotlin DSL](https://blog.gradle.org/what-gradle-9x-did-for-the-kotlin-dsl), on the Gradle blog.
- Gradle starts a new daemon for each run, except in the scenarios with a warm daemon.
- Gradle runs with a heap of {{ perf.method.heap }} and {{ perf.method.workers }} workers, on a machine with no other load.
  For `xdl-gradle-sync`, Gradle chooses the number of workers.
- Each number is the median of {{ perf.method.minRuns }} to {{ perf.method.maxRuns }} runs.
- The test builds are in the [benchmark repository]({{ perf.benchmarks }}).
  The Gradle Profiler scenarios and the script that runs them are in [`perf/gradle-configuration/` of gradle/xdl](https://github.com/gradle/xdl/tree/main/perf/gradle-configuration).
