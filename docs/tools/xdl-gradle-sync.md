---
description: "How to run xdl-gradle-sync, which writes the schema manifest for the language server and installs the agent skills, when to run it again, and how to trace a validation problem."
---

# xdl-gradle-sync

`xdl-gradle-sync` configures your build once, through the Tooling API, and writes the schema manifest that the XDL language server reads.
On this page, you learn how to run it, when to run it again, and how to find the cause of a validation problem.

## What it does { #what-it-does }

The schemas of a `settings.gradle.xdl` or a `build.gradle.xdl` file depend on your build.
They are the [bootstrap schema](../gradle/builds.md#settings-structure) of Gradle and the schemas of each plugin of the build, composed across the included builds.
A separate tool, `xdl-gradle-sync`, computes these schemas, and writes them for the language server, `xdl-lsp`, because the server does not run Gradle.
The server then validates these files against the schemas that Gradle uses, in an [editor connected to it](xdl-lsp.md).

`xdl-gradle-sync` configures your Gradle build once, with the Tooling API, and finds its *schema universes*, the sets of schemas that groups of files resolve against.
It writes them as JSON files, named after their content, with a manifest, under `<build-dir>/.gradle/xdl/`.
The server watches that manifest, and resolves `.gradle.xdl` files against it.
Without a manifest, the server resolves them against the `.xdls` files of the workspace, without the bootstrap schema or the schemas of binary plugins.

Three points to know before the details:

- **You or your coding agent run it.**
  An agent with the [agent skills](agents/skills.md#runs) runs it before the first validation, and after a change to the schemas of the build.
  The editor, the language server and Gradle do not run it.
  The `.gradle.xdl` support in Gradle itself does not depend on the language server.
- **No restart after a sync.**
  After a sync, the running server reads the new manifest, with no restart and no editor command.
- **A sync is not a build.**
  Gradle evaluates the settings files, and configures the projects.
  It runs only the tasks that build the plugins of included builds and of `buildSrc`, because it must compile a plugin to apply it.
  Then the sync writes the schema manifest.
  To check a file after it, use `xdl-lsp-client validate`, which runs no Gradle.
  See [Validate without running Gradle](../gradle/builds.md#validate).

On the test build of [Performance](../gradle/performance.md#ide-sync), with {{ perf.build.projects }} projects, a sync takes {{ perf.xdlGradleSync.firstUse }} on a fresh checkout.
With a warm Gradle daemon, it takes {{ perf.xdlGradleSync.warmDaemon }}.

With its `skills` command, `xdl-gradle-sync` also installs the [agent skills](agents/skills.md) of the distribution into a build.
It runs no Gradle, and does not read or write the schema manifest.
See [Install the agent skills](#install-skills).

## Usage { #usage }

### Find the program

`xdl-gradle-sync` is in the Gradle distribution, with the other [XDL tools](distribution.md).
The build must use a [Gradle version that includes XDL](../get-started/existing-build.md#wrapper).
From the root of the build, add the tools of its Gradle installation to your `PATH`, and run the sync:

```bash title="Terminal"
--8<-- "tools-on-path.sh"
xdl-gradle-sync sync .
```

By default, the sync configures the build with the Gradle installation that contains `xdl-gradle-sync`, so the sync and the build use the same Gradle.
In the examples below, `xdl-gradle-sync` has no path.

### Commands

```shell title="Terminal"
xdl-gradle-sync sync   <build-dir>   [--gradle-installation <dir>]  # discover + write universes
xdl-gradle-sync skills <project-dir> [--gradle-installation <dir>]  # install the agent skills
xdl-gradle-sync show   <build-dir>   [--format tree|html] [-o <file>]  # render the discovered universes
xdl-gradle-sync gc     <build-dir>   [--keep N] [--dry-run]         # prune stale generations
xdl-gradle-sync help
```

| Command | Options | What it does |
| --- | --- | --- |
| `sync <build-dir>` | `--gradle-installation <dir>` | Configures the build through the Tooling API, and writes the universes and a new generation of the manifest. With its only option, `--gradle-installation`, the sync configures the build with another Gradle installation. By default, the sync uses the Gradle installation that contains it. |
| `skills <project-dir>` | `--gradle-installation <dir>` | Installs the agent skills of the distribution into the build. It copies them into `<project-dir>/.agents/skills`, and links each from `<project-dir>/.claude/skills` with a relative symbolic link. It runs no Gradle. With `--gradle-installation`, it takes the skills from another Gradle installation. By default, it takes them from the installation that contains it, so they match the wrapper of the build. See [Install the agent skills](#install-skills). |
| `show <build-dir>` | `--format tree` or `--format html`, and `-o` or `--output <file>` for the HTML page | Shows the universes that the last sync found. By default, it prints a text tree on standard output. It only reads files, and runs no Gradle. |
| `gc <build-dir>` | `--keep <N>`, 1 by default and at least 1, and `-n` or `--dry-run` | Deletes the generations of older syncs. It only works on files, and runs no Gradle. |
| `help`, also `-h` or `--help` | None. | Prints the usage. |

An unknown command or option is a usage error, with exit code 2.
The program accepts only the commands and options of the table.

### Run your first sync

!!! warning "Sync the root of the build"

    Give the folder that contains `settings.gradle.xdl`, not the folder of a subproject, which contains a `build.gradle.xdl`.
    One sync at the root writes the universes of the root build, the builds that it includes and its `buildSrc`, except the [skipped builds](#skipped-builds).

From the root of the build, run:

```shell title="Terminal"
xdl-gradle-sync sync .
```

While the sync runs, it prints the output of Gradle on standard error.
The sync prints its result on standard output, as one line:

``` { .text .xdl-output title="Output" }
--8<-- "greeting/output/sync.txt"
```

When the sync cannot model one of the builds, it adds this text at the end of the parentheses: `; 1 build(s) skipped — could not be modelled`.
The sync continues with the other builds.
See [Skipped builds](#skipped-builds).

### What a sync writes

The sync writes all its files under `<build-dir>/.gradle/xdl/`:

``` { .text .xdl-file-tree title="File tree" }
<build-dir>/.gradle/xdl/
  universes/<sha256[:16]>.json     one universe per file, content-addressed, deduped
  lsp/multiverse-v<N>.manifest     one generation; text, one content-address per line
  bootstrap/<documentName>         materialized shipped bootstrap schema, referenced by path
  derived/<documentName>           materialized text-carried member (extracted from a binary jar)
```

This layout has useful properties:

- A sync writes the manifest last, in one step, so the language server never reads a partly written generation.
  The sync writes it at each run, also when no universe changed, so that the server loads it after each sync.
- `<N>` is a count of the syncs.
  Only the latest generation is current, and the older generations stay on disk until `gc` deletes them.
  Nothing deletes them automatically.
- The sync names a universe file after a hash of its content, so a universe with the same content keeps the same file name.
  After a sync that finds nothing new, the server loads the new manifest, and rebuilds no universe.
- The universe files contain absolute paths, so you sync again after you move or rename the build.

### Check your files after a sync

To check your files, run a sync, then [`xdl-lsp-client validate`](xdl-lsp-client.md#validate) on the files that you changed.
Only the sync runs Gradle.
The two commands are in [Validate without running Gradle](../gradle/builds.md#validate).
`validate` returns diagnostics in milliseconds, so use it to check your files.
`./gradlew build` is a full build, for when you need to run the build.
The sync requires Gradle, but you do not have to run a full build to check a file.
The language server also uses the same manifest for the [exports of the evaluator](xdl-lsp-client.md#exports), such as the effective values and their provenance.
For the provenance of a value in a Gradle build, see [Configure a Gradle build](../gradle/builds.md#provenance).

## When to re-sync { #when-to-re-sync }

The manifest is a snapshot of the schemas that Gradle composes for your build.
It becomes stale only when that composition changes, so run `sync` again in these three cases:

1. **Before the first validation** of a `.gradle.xdl` file in a build.
   Without a manifest, the language server has no bootstrap schema, and reports `'settings' is not a valid root` for the settings file.
2. **After a change of what Gradle resolves for the build.**
   This is a change of `pluginManagement`, `plugins` or `include` in `settings.gradle.xdl`, or of the dependencies of a plugin project.
   A change of a value in the settings file requires no new sync.
3. **After a change of the `plugins [ … ]` list of a [plugin descriptor](../gradle/plugins.md#the-descriptor),** `<plugin-id>.xdl`.
   The server warns when this list differs from the manifest.
   A change of the rest of a descriptor in the workspace, such as a descriptor of an included build, requires no new sync.
   The server reads the descriptor from its file, so it uses the new defaults at once.
   For descriptors, see [Plugin descriptor](../gradle/plugins.md#the-descriptor).

!!! note "Schema edits require no new sync"

    When you edit the `.xdls` schema of a plugin, in a source folder or in an included build, you need no new sync.
    A universe lists its source files with *selectors*, rules on folders that the server applies to the files as they are on disk.
    With these selectors, the server reads an edited schema at once, and the file name of the universe stays the same.
    When you add or delete a schema in the folder of a plugin project, the server updates the universe of that project at once.
    For the files of the builds where you declare the plugin, the server includes the change at the next load of the manifest.
    The server loads it after a sync, or on its `xdl.refreshSchemas` command.
    A universe lists one by one, as members, only what Gradle resolves for the build: the bootstrap schema, and the schemas from binary jars.

A diagnostic that you cannot explain, on a root that is not valid or an unknown property, can be the result of a missing or stale manifest.
A new sync is step 2 of the [order of diagnosis](#troubleshooting) below.

## Inspecting state: show and gc { #inspecting-state }

### show: what the sync found

`show` reads `.gradle/xdl/` and shows the universes that the sync found.
It never runs Gradle.
By default, it prints a short text tree on standard output.
This is its output for a root build with one included plugin build, `build-logic`:

``` { .text .xdl-output title="Output" }
--8<-- "greeting/output/sync-show.txt"
```

`<version>` stands for the version of Gradle.
How to read it:

- Each `●` block is one universe.
    - The language server resolves the `*.gradle.xdl` files of a build against its `build-scripts` universe.
      The included build `build-logic` has a separate `build-scripts` universe, for its `.gradle.xdl` files.
    - A `plugin-sources` universe contains the schema and descriptor sources of a plugin project.
- `selector` lines are the selectors of the note above, the rules on folders.
- `member` lines are documents that Gradle resolved for the build, such as the bootstrap schema of Gradle, or the schemas of the plugins of `build-logic`.
  They are read-only.
- An `R3←` line is a fold of the schemas of another universe into this universe.
  Here, the universe of the root build also has the schemas of the included build.
  For a project dependency between two projects of one build, the sync also writes a fold.

The tree is correct only when `show` writes no warning on standard error.
A warning names a universe file that is missing, a version skew with its direction, or a path that the sync dropped.

`show --format html` writes one HTML page, on standard output, or with `-o`, to a file.
With `-o`, it then prints `wrote <file>`.
It contains a Mermaid flowchart, with the builds as boxes, the universes as nodes and the folds as dashed edges.
It also has a section of details for each universe.
The file has no JavaScript of its own, and your browser loads Mermaid from `cdn.jsdelivr.net`.
Offline, your browser shows the source of the diagram in a `<details>` block.

You can also use `show` for troubleshooting.
When it shows a correct tree, the manifest is fine, so the cause is probably a missing `--root` on the `xdl-lsp-client` call.
See [Troubleshooting](#troubleshooting).

The [export commands of `xdl-lsp-client`](xdl-lsp-client.md#exports) read the same manifest, and print more information.
They print the effective values and their provenance, the declarations that a file can use, and the `.gradle.xdl` files of the build.

### gc: delete older generations

Each sync adds a new generation, and leaves the older files in place, where you can read and compare them.
To free the space, run `gc`.
It keeps the `N` most recent generations of the manifest, with `N` set by `--keep`, 1 by default.
It deletes:

- the older manifests;
- the universe files that no kept manifest lists;
- the files under `bootstrap/` and `derived/` that no kept universe references.

It never deletes source folders.

```shell title="Terminal"
xdl-gradle-sync gc . --keep 2 --dry-run
```

It reports on one line.
After three syncs, the line contains the number of files that `gc` would delete, by kind:

``` { .text .xdl-output title="Output" }
--8<-- "greeting/output/sync-gc.txt"
```

Without `--dry-run`, such a line starts with `gc: removed` instead.
When `gc` has nothing to delete, the line starts with `gc: nothing to prune`.
With a valid command line, `gc` exits with 0, also without a manifest.

## Install the agent skills { #install-skills }

The `skills` command installs the [agent skills](agents/skills.md) of the distribution into a build.
With them, a coding agent reads and writes XDL files, and uses the XDL tools.
It runs no Gradle, and it does not read or write the schema manifest.

```shell title="Terminal"
xdl-gradle-sync skills .
```

It installs every skill of the distribution: `xdl-authoring`, `xdl-gradle-authoring` and `xdl-gradle-plugin-authoring`.
It takes them from the `skills/` folder of the tools of the installation that contains it.
With the program of the wrapper's installation, the skills match the wrapper of the build.
With `--gradle-installation <dir>`, it takes them from another installation instead.

Pass the root of the build as `<project-dir>`.
The command uses the path as it is, and does not search the parent folders for the root of the build.
For each skill, it:

- copies the skill folder into `<project-dir>/.agents/skills/<name>/`, the folder that the [Agent Skills](https://agentskills.io/) standard uses;
- links it from `<project-dir>/.claude/skills/<name>` with a relative symbolic link, so that Claude Code finds it.

At each run, the command deletes the skills of the distribution from both folders, then installs them again.
To repair an install that failed in part, run the command again.
It deletes only the entries with the name of a skill of the distribution, and keeps any other skill in these folders.

The command fails with exit 1, and changes nothing, when the installation has no skills, as in a Gradle version that does not include XDL.
It also fails when `.agents/skills` and the `skills/` folder of the installation overlap.
On a filesystem without symbolic links, the command skips the links, and tells you to copy the skill folders into `.claude/skills`.

The command prints its result on standard output, as one line:

``` { .text .xdl-output title="Output" }
--8<-- "greeting/output/skills.txt"
```

`removed` counts the skills that the command deleted before it installed them again.
It is `0` at the first install, and the number of skills at each later install.
When the command skips the links, the line says so in place of the link count.

To set up a build with an agent, see [Start with a coding agent](../get-started/coding-agent.md).
For the version check of the [Gradle skills](agents/skills.md#skills), see [Update the skills after a change of the wrapper](../get-started/coding-agent.md#update-after-wrapper).

## Troubleshooting { #troubleshooting }

### Order of diagnosis for a root that is not valid or an unknown property

A diagnostic such as `'settings' is not a valid root`, or `unknown property 'linting'` for the block of an extension, has three possible causes.
With the first two causes, you get the same diagnostic as with an error in the file.
Always check in this order:

1. **A missing `--root <build-dir>` on the `xdl-lsp-client` call.**
   Without it, the client uses the top level of the git work tree as the workspace.
   See [Workspace and --root](xdl-lsp-client.md#root).
   This is wrong for a build inside a larger repository.
   The usual symptom is `'settings' is not a valid root`, while the manifest is correct.
   When `xdl-gradle-sync show <build-dir>` shows a correct tree, this is the cause.
2. **A missing or stale manifest.**
   No sync has run yet, or the composition of schemas changed since the last sync.
   See [When to re-sync](#when-to-re-sync).
   Run `xdl-gradle-sync sync <build-dir>` and validate again.
3. **Only then, a real error in the file.**
   When you have excluded the first two causes, the diagnostic is right, and you must correct the file.
   To read it, see [Diagnostics](../language/evaluation.md#diagnostics).

Check in the same order when `xdl-lsp-client` prints an empty result for `effective`, `explain`, `catalog` or `list-scripts`, or reports a root that is not valid.
They read the same manifest, so they have the same two causes that are not errors in the file.

### Did the language server reload?

After a sync, a running language server reloads automatically, and records the reload in [its log file](xdl-lsp.md#language-server-log).
When the log has no reload, run the `xdl.refreshSchemas` command of the server to force a reload.

### Skipped builds { #skipped-builds }

The sync skips each build that it cannot model, for example a build whose root project Gradle cannot configure.
The sync continues, and counts the build in its result line: `; 1 build(s) skipped — could not be modelled`.
The language server provides no support for the files of a skipped build.

The sync configures the builds in a lenient mode.
In this mode, the sync does not fail on errors in the values of a project file, and it reads the project anyway.
The sync fails on an error in the settings file of the root build.

### Version skew

The sync and the language server of one Gradle distribution always use the same format for the universe files.
Skew is possible only when the server is not the one of the Gradle distribution:

- a server on `PATH`;
- the server bundled in the IntelliJ XDL plugin;
- a server path that you set in your editor.

The server detects skew for each universe file, and reports its direction:

- a lower version means that the writer, `xdl-gradle-sync`, is older than the server;
- a higher version means that the reader, the server, is older, and that you must upgrade it.

The server skips only the universe file with skew.
It keeps the rest of the manifest, and drops nothing without a message.

### show with no manifest

`show` before any sync exits with 1, and prints a message on standard error that names the fix:

``` { .text .xdl-output title="Output" }
--8<-- "greeting/output/sync-no-manifest.txt"
```

### Exit codes { #exit-codes }

| Code | Meaning |
| --- | --- |
| `0` | Success. |
| `1` | A build or connection failure of `sync`, a build folder of `sync` that does not exist, a read failure of `show`, or, for `skills`, an installation with no skills, a source that overlaps the destination, or a skill that failed to install. |
| `2` | A usage error: an unknown command or option, or an argument that is missing or not valid. |

When a sync fails, the program prints each different message of the chain of causes on standard error.
The first line starts with `xdl-gradle-sync:`, and the next lines with `caused by:`.
Often, the useful cause is in a `caused by:` line, so read past the first line.
