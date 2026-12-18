---
description: "Where to talk with the Gradle team, how to report a problem, and how to tell others about XDL."
---

# Feedback

XDL is [experimental](status.md){ .xdl-experimental }, and the Gradle team uses your feedback to develop it.
Tell the Gradle team what works for you, what does not, and what you miss.
The Gradle team looks for answers to these questions in particular:

- As a [build author](../glossary.md#build-author), what stops you from migrating a project to XDL?
- As a [plugin author](../glossary.md#plugin-author), could you publish a declarative plugin with the API of `org.gradle.api.xdl`?
- Whatever your role, do the editors and the tools work in your environment?

The answers to common questions are in [Frequently asked questions](faq.md).

## Talk with the Gradle team { #slack }

Join the `#declarative-gradle` channel on the [Gradle community Slack](https://gradle.org/slack-invite).
Use it for questions, ideas and first impressions.
If you do not know where a problem belongs, ask there first.

## Report a problem { #issues }

Open an issue in the repository of the part that has the problem:

| Part | Repository |
| --- | --- |
| The two languages, the [language server](../glossary.md#language-server), the formatter, [`xdl-lsp-client`](../tools/xdl-lsp-client.md), the editor packages, the playground, and the `xdl-authoring` agent skill | [gradle/xdl](https://github.com/gradle/xdl/issues) |
| The Gradle integration: `.gradle.xdl` files, plugins and their [reactions](../glossary.md#reaction), `xdl-gradle-sync`, and the agent skills `xdl-gradle-authoring` and `xdl-gradle-plugin-authoring` | [gradle/gradle](https://github.com/gradle/gradle/issues) |
| Acme Store, the sample build | [gradle/xdl-sample-build](https://github.com/gradle/xdl-sample-build/issues) |
| This website | [gradle/declarative-gradle](https://github.com/gradle/declarative-gradle/issues) |

### What to put in a report { #report-content }

- The Gradle version of the build, from `./gradlew --version`.
- The smallest XDL files with the problem.
  For a problem in the languages, a playground link is the easiest.
  Enter the schema and the configuration in the [playground](../playground.md), click *Share*, and paste the link in the issue.
  The link contains the two texts.
- For a problem in an editor: the editor, the version of the editor package, and the [log file of the language server](../tools/xdl-lsp.md#language-server-log).
- What you expected, and what happened.

## Tell others about XDL { #tell-others }

If you write or talk about XDL, tag the [official Gradle accounts](https://community.gradle.org/#social-media), so that the Gradle team can share it.
