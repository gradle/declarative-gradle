---
description: "Requests with which your coding agent creates a build with XDL, explores Acme Store or migrates a build, and installs the agent skills."
---

# Start with a coding agent

Your build is unique, with its own plugins and defaults, so your coding agent was never trained on it.
Your agent still works on it, because it is a [self-describing build](../glossary.md#self-describing-build).
The schemas of its plugins declare the blocks and properties of its build files, and the allowed values of these properties.
Their [doc comments](../language/basics.md#comments) contain the meaning of each property.
Your agent reads these schemas, and where each value comes from, with the same [language server](../glossary.md#language-server) as your editor.

Your coding agent can set up XDL for you.
Choose a path of this page: create a new build, explore a sample build, or migrate an existing build.
In each path, the agent installs the [agent skills](../tools/agents/skills.md) from the Gradle distribution of the build.
With the skills, the agent reads and writes XDL files, and uses the XDL tools.

## What you need { #what-you-need }

- A coding agent that runs shell commands and reads web pages, such as Claude Code, Codex or Antigravity.
- Java 17 or later, to run Gradle.
- The `curl` and `unzip` commands, to create a build.
- Git, JDK 17 and JDK 21, and an Android SDK with platform 36, to explore Acme Store.
  For the details, see [What you need](sample-build.md#what-you-need) on "Explore a sample build".

The first request of each path ends with the same steps, whatever your agent.
The agent prints the folder of the XDL tools, then installs the skills into the build by running `xdl-gradle-sync skills`.
The command copies the skills into the `.agents/skills` folder of the build.
It also links them from `.claude/skills` with relative symbolic links, because Claude Code reads its skills there.
The skills describe the Gradle version that the wrapper of the build names, and its version of XDL.
Then the agent tells you how to reload the skills, because a running agent loads them only after you reload it or start it again.

The skills are files of the build, not of your agent.
Each teammate gives the same request in their checkout, or you commit `.agents/skills` and `.claude/skills` with the build.
The skills follow the [Agent Skills](https://agentskills.io/) standard, so any agent that supports it loads them from `.agents/skills`.
For the standard, and for a filesystem without symbolic links, see [Folders of the skills](#skill-folders).

## Create a new build { #create }

Start here when you have no build with XDL yet.
Create an empty folder for the build, and start your agent in it:

```bash title="Terminal"
mkdir greeting-demo
cd greeting-demo
```

The agent downloads Gradle to a temporary folder, runs `gradle init` with it in your folder, then deletes the temporary folder.

``` { .text .xdl-command .xdl-request title="Your agent" }
Create a Gradle build with XDL in your working directory.
1. Create a temporary folder with mktemp -d. In it, download and unzip the Gradle version that includes XDL, with these commands:
--8<-- "gradle/download.sh:1:2"
2. In your working directory, run this command, where <gradle> is the folder of the unzipped Gradle:
<gradle>/bin/gradle init --type basic --dsl xdl --no-daemon
3. Delete the temporary folder.
4. Print the folder of the XDL tools:
--8<-- "tools-path.sh:1:1"
5. Add the skills to this build by running this command, where <folder> is the printed folder and <project-dir> is the root of the build:
<folder>/bin/xdl-gradle-sync skills <project-dir>
6. Tell me how to reload the skills.
```

The agent creates the starter build of [Create new builds](new-builds.md#starter-build), with a [declarative plugin](../glossary.md#declarative-plugin) in `build-logic/` and an `app` project.
With the skills loaded, try the requests of [Work with your agent](#requests) on the new build.

## Explore a sample build { #explore }

Start here to see XDL in a larger build.
Acme Store is a sample build that is configured fully in XDL, with shared libraries, backend services, an Android app and internal tools.
Clone the build, and start your agent in its folder:

```bash title="Terminal"
--8<-- "acme/clone.sh"
```

``` { .text .xdl-command .xdl-request title="Your agent" }
Install the XDL skills of this Gradle build.
1. From the root of the build, print the folder of the XDL tools:
--8<-- "tools-path.sh:1:1"
2. Add the skills to this build by running this command, where <folder> is the printed folder and <project-dir> is the root of the build:
<folder>/bin/xdl-gradle-sync skills <project-dir>
3. Tell me how to reload the skills.
```

The wrapper of Acme Store names a Gradle version that includes XDL.
For what is in the build, see [Explore a sample build](sample-build.md#layout).
With the skills loaded, ask your agent about the build, as in [Explore the build](#ask-explore).

## Migrate an existing build { #migrate }

Start here with a Gradle build that uses Kotlin DSL or Groovy DSL scripts.
Create a new branch of your build first, because the agent changes its Gradle wrapper and its build files.
Then start your agent at the root of the build.
With the first request, the agent prepares the build and installs the skills.
With the next requests, it migrates the settings file, then one project at a time.

``` { .text .xdl-command .xdl-request title="Your agent" }
Prepare this Gradle build for XDL.
1. From the root of the build, update the Gradle wrapper with this command:
--8<-- "gradle/wrapper.sh:1:1"
2. Print the folder of the XDL tools:
--8<-- "tools-path.sh:1:1"
3. Add the skills to this build by running this command, where <folder> is the printed folder and <project-dir> is the root of the build:
<folder>/bin/xdl-gradle-sync skills <project-dir>
4. Tell me how to reload the skills.
```

Then, with the skills loaded, give your agent the migration of the settings file:

``` { .text .xdl-command .xdl-request title="Your agent" }
Migrate the settings file of this build to XDL, by the steps of https://declarative.gradle.org/get-started/existing-build/index.md.
```

The agent translates the settings script into a `settings.gradle.xdl`, by the steps of [Migrate an existing build](existing-build.md).
Gradle still runs the scripts of the projects, so you can run your build as before.

Then give your agent the migration of one project:

``` { .text .xdl-command .xdl-request title="Your agent" }
Migrate the project <project> of this build to XDL, by the steps of https://declarative.gradle.org/get-started/existing-build/index.md.
```

Start with the simplest projects, which are often the projects that depend on no other project of the build.
After each project, run your build, then give the request again for the next project.
The agent writes declarative plugins in your build that wrap the existing plugins of the projects, as in [Wrap existing plugins](../gradle/other-plugins.md#wrap).
Projects of the same kind, such as your libraries, use the same [root](../glossary.md#root) of one plugin.
For convention plugins, the agent follows the steps of [When projects use convention plugins](existing-build.md#convention-plugins).

## Work with your agent { #requests }

With the skills, your agent answers questions on a build, and changes its XDL files.
You can give these requests in the starter build and in Acme Store.

### Explore the build { #ask-explore }

Ask your agent how the build is configured, and where its values come from.
The plugins of the build contribute the [roots](../glossary.md#root) and the [extensions](../glossary.md#extension) that you write in its build files.
The agent gets its answers from the [language server](../glossary.md#language-server), which validates the build files against the same schemas as Gradle.

``` { .text .xdl-command .xdl-request title="Your agent" }
Which roots and extensions does this build make available, and which plugin contributes each?
```

The agent syncs the build with [`xdl-gradle-sync`](../tools/xdl-gradle-sync.md), then reads the declarations of its [schema universe](../glossary.md#schema-universe) with [`xdl-lsp-client catalog`](../tools/xdl-lsp-client.md#exports).

``` { .text .xdl-command .xdl-request title="Your agent" }
Where does each value of the project file of <project> come from?
```

The agent reads the contributions to each property with `xdl-lsp-client explain`.

### Change the build { #ask-change }

Ask your agent to change the build files, in the terms of the plugins of the build.
You can write the values that several projects share in a [defaults rule](../glossary.md#defaults-rule) of the settings file.
The agent validates the files after each change.

``` { .text .xdl-command .xdl-request title="Your agent" }
Add a project that uses the same root as <project>.
```

The agent edits the settings file, writes the new project file, and validates both with `xdl-lsp-client validate`.

``` { .text .xdl-command .xdl-request title="Your agent" }
Which values do several projects share? Move them into a defaults rule of the settings file.
```

The agent compares the [effective definitions](../glossary.md#effective-definition) of the projects, then edits the files with [`xdl-lsp-client edit`](../tools/xdl-lsp-client.md#edit), which refuses a change with a new error.

### Write build logic { #ask-build-logic }

Ask your agent to change a plugin in `build-logic/`.
The plugin declares the terms of the build files in its schema, and configures the projects in its [reactions](../glossary.md#reaction).

``` { .text .xdl-command .xdl-request title="Your agent" }
Add a property with a default to a root of the plugin in build-logic, and read it in the reaction.
```

The agent changes the schema and the reaction with the skill `xdl-gradle-plugin-authoring`, syncs the build, and validates the build files.

## Folders of the skills { #skill-folders }

The skills follow the [Agent Skills](https://agentskills.io/) standard.
Each skill is a folder with a `SKILL.md` file, under `skills/` in the folder of the tools.
`xdl-gradle-sync skills` installs them into `.agents/skills`, the usual folder of this standard, and links them from `.claude/skills` for Claude Code.
An agent that supports the standard loads them from `.agents/skills`.

The command installs every skill of the distribution together, because the skills refer to each other.
On a filesystem without symbolic links, the command skips the links.
Then it tells you to copy the skill folders into `.claude/skills`, for Claude Code.

## Update the skills after a change of the wrapper { #update-after-wrapper }

The skills describe one Gradle version, and its version of XDL.
After you or your agent change the wrapper to another version, the installed skills describe a Gradle version that the build does not use.

With the version check of a [Gradle skill](../tools/agents/skills.md#skills), your agent compares the Gradle version in the skill with the version of the wrapper.
It runs the check when it loads the skill, and again after a change of the wrapper in the session.
When the versions differ, the agent stops, names both versions, and offers to install the skills again or to go on.
When you accept the install, the agent runs `xdl-gradle-sync skills`, then asks you to reload it or start it again.
`xdl-authoring` covers the version of XDL that the Gradle version of its distribution includes.
It has no version check, but `xdl-gradle-sync skills` installs it again with the Gradle skills.

!!! warning "An install deletes your changes to the skills"

    For each skill of the distribution, `xdl-gradle-sync skills` deletes the entry of the same name in `.agents/skills` and in `.claude/skills`.
    Then it installs the skill again.
    The command deletes your changes to an installed skill at each run.
    Keep your changes outside these folders, or make them again after each install.

To install the skills again at any time, give your agent this request:

``` { .text .xdl-command .xdl-request title="Your agent" }
Install the XDL skills of this build again.
1. From the root of the build, print the folder of the XDL tools:
--8<-- "tools-path.sh:1:1"
2. Add the skills to this build by running this command, where <folder> is the printed folder and <project-dir> is the root of the build:
<folder>/bin/xdl-gradle-sync skills <project-dir>
3. Tell me how to reload the skills.
```

When you commit the skills with the build, commit the skills that you installed again with the change of the wrapper.

## Where to go next { #where-next }

- [Agent skills](../tools/agents/skills.md): what each skill does, and what the agent runs with it.
- [Editor features](../tools/editors/features.md): follow the changes of your agent in your editor, and see where each value comes from.
- [Create new builds](new-builds.md), [Explore a sample build](sample-build.md) and [Migrate an existing build](existing-build.md): the same paths, step by step, in a terminal.
- [Configure a Gradle build](../gradle/builds.md): the settings file, the project files, and the layers of defaults.
