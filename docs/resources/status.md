---
description: "The status of XDL, which is experimental, what works and what does not, and what experimental means in practice."
---

# Project status

XDL is **experimental**{ .xdl-experimental }.
Its languages, its tools and its Gradle API can change in any release, without a deprecation period.
The Gradle API for [declarative plugins](../glossary.md#declarative-plugin), in the package `org.gradle.api.xdl`, is marked `@Incubating`.
This annotation marks an API that can change.
XDL is not an incubating feature in the sense of Gradle's [feature lifecycle](https://docs.gradle.org/current/userguide/feature_lifecycle.html), despite this annotation.
For what comes next, see the [Roadmap](roadmap.md).

## What works, and what does not { #works }

You can write the settings file and the project files of a build in XDL, and write declarative plugins.
The [language server](../glossary.md#language-server), the other tools and the agent skills ship in the [Gradle distribution](../tools/distribution.md).

There are no published declarative plugins for Java, Kotlin or Android projects.
For such a project, you write declarative plugins in your build, to wrap the existing plugins.
See [Wrap existing plugins](../gradle/other-plugins.md#wrap).

## When to use XDL { #when }

For each situation, here is when to use XDL:

| If you… | Then… |
| --- | --- |
| Start a new build or a side project | Use XDL now. See [Create new builds](../get-started/new-builds.md). |
| Maintain an existing build | Try XDL on a branch of the build. See [Migrate an existing build](../get-started/existing-build.md). |
| Write plugins | Use XDL now, and tell the Gradle team about the API before it becomes incubating in [Gradle 10.0](roadmap.md#incubating). |
| Cannot update at each release | Wait for the stable foundations, planned for 2027 on the [Roadmap](roadmap.md#stable). |
| Need published declarative plugins | Wait for the plugins for Java, Kotlin and Android, planned for 2027 on the [Roadmap](roadmap.md#2027). |
| Use DCL | Migrate to XDL now, because Gradle 10.0 removes DCL. See [What happened to DCL?](faq.md#dcl). |

## Experimental, in practice { #experimental }

- A Gradle version that includes XDL pins one XDL version, and its language server and its tools have this version.
  The wrapper of your build pins one Gradle version.
  You get a new XDL version only when you upgrade Gradle, and the language can differ in the new version.
- The Gradle team releases the editor packages on their own schedule, apart from the releases of Gradle.
  The language server that a package starts comes with the Gradle version of your build.
  IntelliJ IDEA reports a feature of the IntelliJ XDL plugin that the server of your build does not serve, or serves in another version.
  See [Newer editor packages](../tools/xdl-lsp.md#skew).
- After an upgrade, run the build and the [sync](../glossary.md#sync) again, [install the agent skills again](../get-started/coding-agent.md#update-after-wrapper), and fix what Gradle and `xdl-gradle-sync` report.
- When you use XDL today, be ready to update your build at each Gradle release, until the [foundations are stable](roadmap.md#stable).
- Tell the Gradle team what works and what is missing.
  See [Feedback](feedback.md).
