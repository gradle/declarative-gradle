---
description: "The repositories of XDL, gradle/xdl and gradle/gradle, how to build each with your change, and how users get a change."
---

# Contributing

XDL is open source, under the Apache License 2.0.
Its code is in two repositories:

| Repository | Content |
| --- | --- |
| [gradle/xdl](https://github.com/gradle/xdl) | The two languages and their specification, the [language server](../glossary.md#language-server) and the command-line tools, the editor packages, the playground, and the `xdl-authoring` agent skill. |
| [gradle/gradle](https://github.com/gradle/gradle), under `platforms/dsl` | The Gradle integration: the evaluation of `.gradle.xdl` files, the Gradle API for declarative plugins, `org.gradle.api.xdl`, the code generator, `xdl-gradle-sync`, and the agent skills `xdl-gradle-authoring` and `xdl-gradle-plugin-authoring`. |

There are two more repositories.
[gradle/xdl-sample-build](https://github.com/gradle/xdl-sample-build) contains Acme Store, the sample build, and [gradle/declarative-gradle](https://github.com/gradle/declarative-gradle) contains this website.

Before you start a large change, talk about it with the Gradle team in an issue or on [Slack](feedback.md#slack).

## Build gradle/xdl { #build-xdl }

You need a JDK 17.
Gradle compiles the modules for Java 17.

```bash title="Terminal"
git clone https://github.com/gradle/xdl.git
cd xdl
./gradlew build
```

Some other tasks:

| Command | What it does |
| --- | --- |
| `./gradlew test` | Runs the tests of all the modules. |
| `./gradlew :xdl-schema:test` | Runs the tests of one module. |
| `./gradlew :playground-app:serve` | Builds the playground and serves it at <http://localhost:8080/>. |

Start with `CONTRIBUTING.md` in the repository.
It has links to the conventions of the project and to the design specifications.
The tree-sitter grammars require more tools, which `tree-sitter/README.md` lists.

## Build Gradle with your change of gradle/xdl { #build-gradle }

The Gradle integration is part of Gradle.
Follow the [contribution guide of gradle/gradle](https://github.com/gradle/gradle/blob/master/CONTRIBUTING.md).
The XDL modules are under `platforms/dsl`.

The build of gradle/gradle uses a published version of the XDL libraries.
To try a change of gradle/xdl in Gradle, include your clone of gradle/xdl in the Gradle build:

```bash title="Terminal"
./gradlew --include-build ../xdl <task>
```

Dependency verification stays on, because the verification file of gradle/gradle also lists the dependencies of gradle/xdl.

## How users get a change { #get-a-change }

1. In a release of gradle/xdl, the Gradle team publishes all its modules with one version.
2. In a pull request of gradle/gradle, the Gradle team upgrades the XDL libraries of Gradle to that version.
3. The next milestone, release candidate or release of Gradle includes this XDL version, with the tools in its distribution.

The Gradle team releases the editor packages from gradle/xdl on their own schedule, not with Gradle.
For the versions of XDL that your build and your editor use, see [Experimental, in practice](status.md#experimental).
