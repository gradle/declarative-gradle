---
description: "The Declarative Gradle prototype before XDL, with its Declarative Configuration Language (DCL): what the Gradle team learned, how to migrate to XDL, and a timeline."
---

# DCL prototype

Before XDL, Declarative Gradle was a prototype, and its language was the Declarative Configuration Language (DCL).
The Gradle team developed it publicly from 2023, in [gradle/gradle](https://github.com/gradle/gradle) and [gradle/declarative-gradle](https://github.com/gradle/declarative-gradle), and released three early access previews.
XDL replaces it.
The Gradle team does not develop the DCL prototype.
On this site, the Gradle team documents only the migration from DCL to XDL.
DCL works in Gradle 9, and Gradle 10.0 removes it ([Roadmap](roadmap.md#incubating)).
There is no converter from DCL to XDL.

!!! tip "Archive"

    The [`dcl-archive` tag](https://github.com/gradle/declarative-gradle/tree/dcl-archive) of gradle/declarative-gradle contains the documentation of DCL and its prototype plugins.
    For reference, the source of DCL is in the `declarative-dsl-*` and `project-features*` modules of Gradle 9.9, under [`platforms/core-configuration/`](https://github.com/gradle/gradle/tree/v9.9.3/platforms/core-configuration) of gradle/gradle.

## What DCL was { #what-dcl-was }

The prototype had three parts:

- **The language.** DCL files were named `settings.gradle.dcl` and `build.gradle.dcl`. The language was a small subset of the Kotlin syntax.
- **Project types.** Plugins contributed project types, such as `javaApplication` or `androidApplication`, and you configured one of them in each project file. The plugins defined the project types in Java or Kotlin code. The apply action of a project type read the values of its block, and configured the project. Other plugins worked with the project type through its build model.
- **Prototype plugins and tools.** The `org.gradle.experimental.jvm-ecosystem`, `org.gradle.experimental.kmp-ecosystem` and `org.gradle.experimental.android-ecosystem` plugins contributed project types, with more prototypes for C++ and Swift. Android Studio, IntelliJ IDEA, VS Code and Eclipse had preview support.

A DCL project file looked like this:

```kotlin title="build.gradle.dcl"
javaApplication {
    javaVersion = 21
    mainClass = "com.example.App"

    dependencies {
        implementation(project(":java-util"))
        implementation("com.google.guava:guava:32.1.3-jre")
    }
}
```

## What the Gradle team learned from DCL { #what-the-gradle-team-learned }

XDL has the goals of Declarative Gradle: build files that software developers read easily, flexibility for build engineers, and builds that tools can analyze fully.
With DCL, the Gradle team learned how to reach these goals, and where they were harder to reach with the design of DCL.

What worked in DCL is still in XDL:

- Data-oriented configuration is the right direction for build files.
- Tools are exact only with a schema.
  The tools base completion, validation and edits on the schema, not on guesses.
- Defaults and conventions belong in the model, not in build scripts.
- With DCL, the Gradle team found what plugins require to extend and compose their models.
  The [schema language](../language/basics.md#two-languages) of XDL has [traits and extensions](../language/extensions.md) for these requirements.

With DCL, the Gradle team also had three recurring problems:

- **A subset of Kotlin.**
  DCL looked like Kotlin, so [build authors](../glossary.md#build-author) tried to use Kotlin features that it did not have.
  The Gradle team also had to use the Kotlin syntax in unusual ways to model composability and extensibility.
  This subset of Kotlin had neither the conciseness nor the expressiveness of Kotlin.
  XDL is a small language for configuration data, not a subset of Kotlin.
- **A schema of annotated JVM types.**
  Plugins defined their schemas with annotated Java or Kotlin types.
  This was the same problem at the level of the schema, because the editors presented all of the JVM model as available.
  Composability and extensibility were also hard to model with classes.
  Because of the workarounds for this, each plugin took longer to write.
  In XDL, you write a schema in the schema language, not with JVM types.
- **Plugin collaboration through build models.**
  For plugins to work together, DCL required a new Build Model API.
  The configuration and the collaboration used the same mechanism, so the complexity grew at each step.
  The Gradle team could release neither of them without the other.
  XDL is decoupled from the collaboration between plugins, and from Gradle too.
  Gradle is one use of the language.
  See [How XDL works in Gradle](../gradle/integration.md).

XDL has no new way for the [build logic](../glossary.md#build-logic) of plugins to work together.
The Gradle team deferred this work, to release the configuration first.
Plugins work together through their schemas and the Gradle API.
See [Work with other plugins](../gradle/other-plugins.md).

## From DCL to XDL { #from-dcl-to-xdl }

XDL is a new language, not a new version of DCL.
The constructs of DCL have these counterparts in XDL:

<div class="xdl-compare" markdown>

| | DCL | XDL |
| --- | --- | --- |
| Build files | `settings.gradle.dcl`, `build.gradle.dcl` | `settings.gradle.xdl`, `build.gradle.xdl` |
| Syntax | A subset of Kotlin, with `name = value` | Its own syntax, with [`name value`](../language/basics.md#properties) |
| Lists and maps | `listOf(…)` and `mapOf(…)`, with `+=` to add elements | [`[a, b]`](../language/types.md#lists) and [`[k: v]`](../language/types.md#maps), with [operations](../language/defaults.md#lists-maps) such as `append` and `put` to add elements |
| Enum values | An enum constant, unqualified, such as `VERSION_17` | A [symbol](../language/types.md#symbols), such as `:debug`, from the set of a [refinement type](../language/types.md#refinements) |
| Plugins | `plugins { id("…") }` in the settings file | `plugins [{ id "…" }]` in the [settings file](../gradle/builds.md#settings-structure) |
| The block of a project file | One project type, such as `javaApplication { }` | One [root](../glossary.md#root), by its block name, such as `javaApplication { }` |
| Configuration in build scripts | You can also configure a project type in a Kotlin DSL script | You configure a [declarative plugin](../glossary.md#declarative-plugin) only in XDL files, not in Kotlin or Groovy build scripts ([Keep your build scripts](../get-started/existing-build.md#mixed)) |
| Optional blocks | Project features, used where you configure them | [Extensions](../language/extensions.md#extensions), active where you activate them |
| Named elements | `buildType("debug") { }`, in a container such as `buildTypes` | A map keyed by the name, with records as values ([Named elements](../gradle/patterns.md#named-elements)) |
| Files | `layout.projectDirectory.file("…")` | Paths as plain strings, because XDL has no type for files |
| Defaults | `defaults { }` in the settings file, for each project type | [`defaults [ ]`](../gradle/builds.md#defaults-and-their-layers) in the [plugin descriptor](../glossary.md#plugin-descriptor), the settings file, or a project file. [`presets [ ]`](../gradle/builds.md#presets) in the plugin descriptor or the settings file. |
| What plugins declare | Project types and project features, in Java or Kotlin code | Roots, [traits and extensions](../language/extensions.md), in `.xdls` [schemas](../gradle/plugins.md#the-schema) |
| How plugins use the configuration | Apply actions, which read the values of a block | [Reactions](../gradle/plugins.md#reactions), which read the [effective definition](../glossary.md#effective-definition) |
| How plugins work together | Composed definitions and build models | [Composed schemas](../gradle/other-plugins.md) and [the Gradle API](../gradle/other-plugins.md#collaboration) |
| Plugins for Java, Kotlin and Android | The `org.gradle.experimental.*-ecosystem` plugins | No published declarative plugins yet ([Roadmap](roadmap.md#2027)). Local declarative plugins [wrap existing plugins](../gradle/other-plugins.md#wrap). |

</div>

### Choices before Gradle 10.0 { #dcl-choices }

DCL was always experimental, and never incubating or stable.
Gradle 9 runs DCL files, and reports no deprecation warning for them.
Gradle 10.0 removes DCL.
Before Gradle 10.0, you have three choices for a DCL build:

- stay on DCL until you upgrade to Gradle 10.0;
- migrate the build to XDL;
- go back to Kotlin DSL scripts.

The Gradle team advises you to migrate the build to XDL.
You cannot wait for the published declarative plugins, on the [Roadmap](roadmap.md#2027) for 2027, before you migrate, because Gradle 10.0 removes DCL.
Until these plugins exist, you write local declarative plugins that wrap the existing plugins, as in [Migrate a build on the prototype plugins](#prototype-plugins).

### Migrate a build on the prototype plugins { #prototype-plugins }

There are no published declarative plugins for Java, Kotlin or Android projects yet.
Instead, you write local declarative plugins that apply and configure the existing plugins, as in [Wrap existing plugins](../gradle/other-plugins.md#wrap).
The `local.*-ecosystem` plugins of [Acme Store](../get-started/sample-build.md) wrap the existing plugins for Java, Kotlin and Android projects in this way.
When published declarative plugins exist, you replace your local declarative plugins with them ([Roadmap](roadmap.md#2027)).

### Migrate a build with its own plugins { #own-plugins }

You rewrite each DCL plugin of your build as a declarative plugin, as in [Write declarative plugins](../gradle/plugins.md).
For a project type, you declare a root in the schema, and for a project feature, an extension.
You move the code of each apply action into a reaction.
When an apply action applies and configures existing plugins, the reaction does the same, as in [Wrap existing plugins](../gradle/other-plugins.md#wrap).
Build models have no counterpart in XDL.
Plugins work together through their schemas and the Gradle API, as in [Work with other plugins](../gradle/other-plugins.md).

### Migrate one project at a time { #one-project-at-a-time }

In both cases, migrate the settings file first, because a `build.gradle.xdl` file requires a `settings.gradle.xdl` file.
In `settings.gradle.xdl`, declare the DCL plugins of `settings.gradle.dcl` next to your declarative plugins, then delete `settings.gradle.dcl`.
Gradle then runs the `build.gradle.dcl` files of the projects, with the project types of these DCL plugins.
The [head](../language/defaults.md#heads) of a [defaults rule](../glossary.md#defaults-rule) cannot name a project type, so move the values of the DCL `defaults` block into the `build.gradle.dcl` files.
Then migrate the projects to XDL one at a time, with the counterparts of the [table](#from-dcl-to-xdl).
For the steps of a migration, see [Migrate an existing build](../get-started/existing-build.md).

### What happens to the DCL assets { #dcl-assets }

- **The prototype plugins:** the `org.gradle.experimental.*` plugins stay on the Gradle Plugin Portal, and are deprecated.
- **The repositories:** these repositories of the Gradle team are archived:
    - the samples, `gradle/declarative-samples-java-app`, `-kotlin-app`, `-android-app` and `-agp-app`;
    - the language server of DCL, `gradle/declarative-lsp`, and its extension for VS Code, `gradle/declarative-vscode-extension`.
- **The issues:** the Gradle team closed the DCL issues on 2026-12-15. For a problem of DCL that XDL also has, [open a new issue](feedback.md#issues).
- **Eclipse:** the Gradle team will remove the support for DCL from Buildship.
- **Android Studio and IntelliJ IDEA:** Google and JetBrains will remove the support for DCL from these IDEs, at a time that is up to them.
- **The Kotlin ecosystem plugin:** JetBrains [showed this plugin for DCL](https://youtu.be/25Ngfn9Bhqc) at KotlinConf 2026. JetBrains will adapt it to XDL.

## Timeline { #timeline }

| Date | Event |
| --- | --- |
| November 2023 | [Project announcement](https://blog.gradle.org/declarative-gradle) |
| April 2024 | [Build Propulsion Lab](https://www.youtube.com/watch?v=TF_EuVeLND0), an interview at Devoxx France |
| May 2024 | [Developer-first Gradle builds](https://github.com/gradle/declarative-gradle/blob/dcl-archive/docs/publications/2024-05-kotlinconf.md), a talk at KotlinConf 2024 |
| May 2024 | [Declarative Gradle and Gradle history](https://youtu.be/xZRR71VtmGc), an interview with Adam Murdoch |
| July 2024 | [First early access preview](https://blog.gradle.org/declarative-gradle-first-eap) |
| September 2024 | [Declarative Gradle on Android](https://github.com/gradle/declarative-gradle/blob/dcl-archive/docs/publications/2024-09-droidcon-nyc.md), a talk at Droidcon NYC 2024 |
| November 2024 | [Second early access preview](https://blog.gradle.org/declarative-gradle-november-2024-update) |
| April 2025 | [Third early access preview](https://blog.gradle.org/declarative-gradle-april-2025-update) |
| May 2026 | [A Tale of the Gradle DSLs](https://www.youtube.com/watch?v=k8T9IOnXPao), a talk at KotlinConf 2026, with a first look at the new language |
| December 2026 | [Introducing XDL for Declarative Gradle](https://blog.gradle.org/declarative-gradle-xdl), the announcement of XDL |

## Read more { #read-more }

- [Declarative Gradle in IntelliJ IDEA](https://blog.jetbrains.com/idea/2024/11/declarative-gradle-in-intellij-idea/), by the JetBrains team, November 2024.
- [Groovy Who? Exploring Declarative Gradle](https://www.liutikas.net/2025/01/24/Groovy-Who-Exploring-Declarative-Gradle.html), by Aurimas Liutikas, January 2025.
- The samples of the prototype: [Java](https://github.com/gradle/declarative-samples-java-app), [Kotlin](https://github.com/gradle/declarative-samples-kotlin-app), [Android](https://github.com/gradle/declarative-samples-android-app), and [Now in Android](https://github.com/gradle/nowinandroid/tree/main-declarative).
