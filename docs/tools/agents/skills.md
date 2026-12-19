---
description: "The agent skills of a Gradle distribution that includes XDL: what each skill is for, and the commands that a coding agent runs with them."
---

# Agent skills

Your build is unique, with its own plugins and defaults, so your coding agent was never trained on it.
Your agent still works on it, because it is a [self-describing build](../../glossary.md#self-describing-build).
The skills are about XDL, its Gradle integration and its tools.
With the [tools](../distribution.md), your agent reads the schemas of the plugins of the build, and where each value is set.

A Gradle distribution that includes XDL contains skills for coding agents, in the `skills/` folder of its [tools](../distribution.md).
With the skills, an agent can read and write XDL files, and use the XDL tools.

To set up a build with your agent, see [Start with a coding agent](../../get-started/coding-agent.md).
In a build whose wrapper is for a Gradle version that includes XDL, give your agent this request:

``` { .text .xdl-command .xdl-request title="Your agent" }
Install the XDL skills of this Gradle build.
1. From the root of the build, print the folder of the XDL tools:
--8<-- "tools-path.sh:1:1"
2. Add the skills to this build by running this command, where <folder> is the printed folder and <project-dir> is the root of the build:
<folder>/bin/xdl-gradle-sync skills <project-dir>
3. Tell me how to reload the skills.
```

The agent installs the skills with [`xdl-gradle-sync skills`](../xdl-gradle-sync.md#install-skills).
The command copies them into `.agents/skills`, and links them from `.claude/skills` for Claude Code.

The skills are in the same distribution as the tools, so they are for the Gradle version of the wrapper, and its version of XDL.
After the wrapper names another version, install the skills again, as in [Update the skills after a change of the wrapper](../../get-started/coding-agent.md#update-after-wrapper).
When your agent loads a [Gradle skill](#skills), it compares the Gradle version in the skill with the wrapper.
When they differ, the agent offers to install the skills again.

## What the skills are for { #skills }

The distribution contains three skills, each a folder with a `SKILL.md` file:

| Skill | What an agent does with it |
| --- | --- |
| `xdl-authoring` | Reads, writes and validates `.xdls` schemas and `.xdl` configurations, without Gradle. See [Language basics](../../language/basics.md). |
| `xdl-gradle-authoring` | Reads and writes `settings.gradle.xdl` and `build.gradle.xdl` files. Tells where an effective value is set, and which roots and extensions a build can use. See [Configure a Gradle build](../../gradle/builds.md). |
| `xdl-gradle-plugin-authoring` | Writes Gradle plugins that contribute XDL schemas, with their `.xdls` schema, [plugin descriptor](../../gradle/plugins.md#the-descriptor), [facades](../../gradle/plugins.md#generated-facades), [reactions](../../gradle/plugins.md#reactions) and build. See [Write declarative plugins](../../gradle/plugins.md). |

Each Gradle version includes one version of the XDL language, and `xdl-authoring` is for the version that its distribution includes.
The two Gradle skills, `xdl-gradle-authoring` and `xdl-gradle-plugin-authoring`, name the Gradle version of their distribution.

The agent uses a skill when your request matches the description of the skill, so you do not have to name the skill.
For requests to try, see [Work with your agent](../../get-started/coding-agent.md#requests).

## What the agent runs { #runs }

With the Gradle skills, `xdl-gradle-authoring` and `xdl-gradle-plugin-authoring`, the agent runs these commands in a Gradle build:

| Command | What it does | Runs Gradle | When the agent runs it |
| --- | --- | --- | --- |
| `./gradlew --version` | Reads the Gradle version of the build, to compare it with the Gradle version in the skill. See [Update the skills after a change of the wrapper](../../get-started/coding-agent.md#update-after-wrapper). | No build, and no daemon. | First, each time the agent loads a Gradle skill, before any other command, and again after a change of the wrapper. |
| `./gradlew --quiet --print-tools-path` | Prints the folder of the XDL tools of the build. See [Tools in the distribution](../distribution.md). | No build, and no daemon. | Once, before the first XDL tool. |
| `xdl-gradle-sync sync` | Configures the build with the Tooling API, and writes the schemas of its plugins for the language server. See [`xdl-gradle-sync`](../xdl-gradle-sync.md). | Gradle configures the projects. It runs only the tasks that build the plugins of included builds and of `buildSrc`. | Before the first validation, and when the schemas of the build can have changed, such as after a change to a plugin. See [When to re-sync](../xdl-gradle-sync.md#when-to-re-sync). |
| `xdl-lsp-client` | Validates files, reads effective values, and edits configuration files, with the `xdl-lsp` language server. It starts the server when none listens. See [`xdl-lsp-client`](../xdl-lsp-client.md). | No. | After each edit, and for each question on a value. |
| `./gradlew` with tasks, such as `./gradlew build` | Runs the build. | Yes. | Only when the build has to run, not to check an XDL file. |

The agent runs `xdl-gradle-sync` and `xdl-lsp-client` by their full path in the folder of the tools.
You do not have to put the tools on your `PATH`.

The agent changes a configuration file with `xdl-lsp-client`, which sends the change to the language server.
The server refuses a change after which the file has a new error, and the file stays as it was.
The agent writes new files, schemas and comments without the server, then validates them.
See [Edit a file](../xdl-lsp-client.md#edit).

The language server runs until you or your agent stop its process.
See [Language server](../xdl-lsp-client.md#language-server), on the `xdl-lsp-client` page.

When the Gradle version of the build does not include XDL, or outside a Gradle build, the agent uses the tools on your `PATH`.
Without them, the agent writes XDL from the reference files of the skills, with no validation, and tells you so once.

To report a problem with a skill, see [Report a problem](../../resources/feedback.md#issues), on the Feedback page.
