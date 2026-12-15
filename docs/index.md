---
template: home.html
hide:
  - navigation
  - toc
  - footer
---

<section class="xdl-band xdl-hero" markdown>
<div class="xdl-wrap" markdown>

<p class="xdl-kicker">Declarative Gradle with XDL</p>

# Understandable builds <span class="xdl-gradient-text">for people and agents</span>

<p class="xdl-lead">With XDL, the eXtensible Data Language, build authors write only data, such as versions and dependencies, typed by the schemas of plugin authors. Your editor and Gradle validate every value, as you type and when you build. You and your coding agent can find where each value and property comes from.</p>

<div class="xdl-hero__actions" markdown>

[Get started](get-started/new-builds.md){ .md-button .md-button--primary }
[Try the playground&nbsp;→](playground.md){ .xdl-hero__link }

</div>

<div class="xdl-hero__meta" markdown>
<p markdown="span">This site is for Gradle [`{{ gradle_version }}`](get-started/new-builds.md#what-you-need).</p>
</div>

</div>
</section>

<section class="xdl-band" markdown>
<div class="xdl-wrap" markdown>

## What makes a great build language? { .xdl-center }

<figure class="xdl-quote">
<blockquote><p>The unique advantage of Gradle is its elegant and extensible declarative build language.</p></blockquote>
<figcaption><a href="https://gradle.org/about-us/">About Gradle</a></figcaption>
</figure>

<p class="xdl-lead xdl-center">In the design of XDL, the Gradle team follows the four value pillars of Gradle:</p>

<div class="xdl-pillars" markdown>

- **Comprehensibility**
  A clear and understandable way to express any build.
- **Scalability**
  Reusable conventions and composable plugins, from one project to a large monorepo.
- **Reliability**
  Types that Gradle and your editor validate, and tools that you can rely on.
- **Adaptability**
  Plugins that extend the build language to model any kind of build.

</div>

</div>
</section>

<section class="xdl-band xdl-band--subtle" markdown>
<div class="xdl-wrap" markdown>

## Four audiences, different needs { .xdl-center }

<div class="grid cards xdl-audiences" markdown>

-   ### Software developers

    You want to understand your build, change simple things, and move on.

    [Explore a sample build&nbsp;→](get-started/sample-build.md)

-   ### Build engineers

    You set the conventions of the build, and keep its projects consistent as the build grows.

    [Configure a Gradle build&nbsp;→](gradle/builds.md)

-   ### Plugin authors

    You extend the build language for new kinds of software.
    You want a clear and predictable model to extend.

    [Write declarative plugins&nbsp;→](gradle/plugins.md)

-   ### Coding agents

    Your coding agent reads and changes the build files, without running the build.
    It works best with data and schemas.

    [Start with a coding agent&nbsp;→](get-started/coding-agent.md)

</div>

</div>
</section>

<section class="xdl-band" markdown>
<div class="xdl-wrap" markdown>

## The definition in build files, the logic in plugins { .xdl-center }

<p class="xdl-lead xdl-center" markdown="span">A build script in Kotlin or Groovy is imperative code, and can hold both what to build and how to build it. With XDL, build files hold the [build definition](glossary.md#build-definition), what to build, as declarative data, and plugins hold the [build logic](glossary.md#build-logic), how to build it.</p>

--8<-- "starter-story.md"

</div>
</section>

<section class="xdl-band xdl-band--gradient" markdown>
<div class="xdl-wrap" markdown>

## Why XDL? { .xdl-center }

<div class="grid cards xdl-why" markdown>

-   <span class="xdl-why__pillar">Comprehensibility</span>

    ### Understand your build at a glance

    An XDL build file holds only data, in the concepts of your domain, such as an application and its dependencies.
    You and your coding agent find where each value comes from.

    [Configure a Gradle build&nbsp;→](gradle/builds.md)
    [Where values come from&nbsp;→](tools/editors/features.md#where-values-come-from)

-   <span class="xdl-why__pillar">Scalability</span>

    ### Spend less time on configuration

    You share values between projects in [defaults rules](glossary.md#defaults-rule) and [presets](glossary.md#preset), not in [convention plugins](glossary.md#convention-plugin).
    Gradle compiles no script for an XDL file, so it configures a build faster than in the Kotlin DSL:

    <span class="xdl-stat"><strong>{{ perf.first-use.vs-kotlin }}x</strong> on first use</span> <span class="xdl-stat"><strong>{{ perf.build-logic-change.vs-kotlin }}x</strong> after an [ABI change](glossary.md#abi-change) to build logic</span>

    [Performance&nbsp;→](gradle/performance.md)
    [Migrate an existing build&nbsp;→](get-started/existing-build.md#convention-plugins)

-   <span class="xdl-why__pillar">Reliability</span>

    ### Editor assistance you can trust

    Your editor uses the schemas that Gradle validates against.
    When your coding agent edits through the [language server](glossary.md#language-server), the server refuses a change with a new error.

    [Editor features&nbsp;→](tools/editors/features.md)
    [Start with a coding agent&nbsp;→](get-started/coding-agent.md)

-   <span class="xdl-why__pillar">Adaptability</span>

    ### Shape the language to your domain

    A plugin declares the concepts of your domain in a schema.
    It can extend the model of another plugin, or wrap an existing plugin.

    [Write declarative plugins&nbsp;→](gradle/plugins.md)
    [Wrap existing plugins&nbsp;→](gradle/other-plugins.md#wrap)

</div>

</div>
</section>

<section class="xdl-band" markdown>
<div class="xdl-wrap" markdown>

## Start in three steps { .xdl-center }

<p class="xdl-lead xdl-center" markdown="span">[Try both languages in your browser, with nothing to install&nbsp;→](playground.md)</p>

<div class="xdl-steps" markdown>

1. **Start with a build**

    Run `gradle init` to create a new build with XDL. You can also [explore a sample build](get-started/sample-build.md), [migrate an existing build](get-started/existing-build.md) one project at a time, or [start with a coding agent](get-started/coding-agent.md).

    [Create new builds&nbsp;→](get-started/new-builds.md)

2. **Set up your editor and your coding agent**

    Install the editor package for [IntelliJ IDEA](tools/editors/intellij.md), [VS Code](tools/editors/vscode.md), [Neovim](tools/editors/neovim.md) or [Emacs](tools/editors/emacs.md). Give your coding agent a [request](get-started/coding-agent.md), and it installs the agent skills of the distribution.

    [Tools in the distribution&nbsp;→](tools/distribution.md)

3. **Learn how the pieces fit**

    Read how plugins and build files fit together, then the pages for build authors and for plugin authors.

    [How XDL works in Gradle&nbsp;→](gradle/integration.md)

</div>

</div>
</section>

<section class="xdl-band xdl-band--subtle" markdown>
<div class="xdl-wrap" markdown>

<div class="xdl-panel" markdown>

<div class="xdl-panel__text" markdown>

<p class="xdl-panel__pill">Experimental</p>

## The status of XDL

XDL is experimental.
If you use XDL today, be ready to update your build at each Gradle release.
There are no published declarative plugins for Java, Kotlin or Android projects yet.

The declarative plugins of a build are usually local to it.
They can [wrap existing plugins](gradle/other-plugins.md#wrap).

[Project status&nbsp;→](resources/status.md){ .md-button }
[Roadmap&nbsp;→](resources/roadmap.md){ .md-button }

</div>

<div class="xdl-panel__card" markdown>

| Projects | Declarative plugins from | Status |
| --- | --- | --- |
| Java | Gradle | <span class="xdl-tag xdl-tag--wait">Planned</span> |
| Kotlin | JetBrains | <span class="xdl-tag xdl-tag--wait">Planned</span> |
| Android | Google | <span class="xdl-tag xdl-tag--wait">Planned</span> |
| Your build | You | <span class="xdl-tag xdl-tag--ok">Local plugins</span> |

</div>

</div>

</div>
</section>

<section class="xdl-band" markdown>
<div class="xdl-wrap" markdown>

## The documentation { .xdl-center }

<div class="grid cards xdl-docs" markdown>

-   <span class="xdl-docs__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5"/><path d="M9 13h6M9 17h4"/></svg></span>

    ### Gradle

    Configure builds, and write declarative plugins.

    - [How XDL works in Gradle](gradle/integration.md)
      <span>How plugins and build files fit together</span>
    - [Configure a Gradle build](gradle/builds.md)
      <span>The settings file, project files and layers of defaults</span>
    - [Write declarative plugins](gradle/plugins.md)
      <span>The schema, the plugin descriptor and the reactions</span>

-   <span class="xdl-docs__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M8 4c-2 0-3 1-3 3v2c0 1.5-1 2.5-2 3 1 .5 2 1.5 2 3v2c0 2 1 3 3 3"/><path d="M16 4c2 0 3 1 3 3v2c0 1.5 1 2.5 2 3-1 .5-2 1.5-2 3v2c0 2-1 3-3 3"/></svg></span>

    ### Language

    The two languages, and how defaults compose.

    - [Language basics](language/basics.md)
      <span>Roots, properties and comments in `.xdls` and `.xdl` files</span>
    - [Types and values](language/types.md)
      <span>Lists, maps, records, unions and refinement types</span>
    - [Defaults and presets](language/defaults.md)
      <span>Rules, layers, composition and presets</span>

-   <span class="xdl-docs__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="16" rx="2"/><path d="M7 10l3 2-3 2"/><path d="M12 15h5"/></svg></span>

    ### Tools

    Your editor, your coding agent, and the programs.

    - [Editors](tools/editors/intellij.md)
      <span>IntelliJ IDEA, VS Code, Neovim and Emacs</span>
    - [Agent skills](tools/agents/skills.md)
      <span>Skills for coding agents, from the Gradle distribution</span>
    - [Programs](tools/xdl-fmt.md)
      <span>`xdl-fmt`, `xdl-gradle-sync`, `xdl-lsp` and `xdl-lsp-client`</span>

</div>

</div>
</section>

<section class="xdl-band xdl-band--navy" markdown>
<div class="xdl-wrap" markdown>

## Get involved { .xdl-center }

<p class="xdl-lead xdl-center">XDL is open source, under the Apache License 2.0. The Gradle team uses your feedback to develop it.</p>

<div class="grid cards xdl-tiles" markdown>

-   ### Talk with the Gradle team

    Join [`#declarative-gradle`](https://gradle.org/slack-invite) on the Gradle community Slack, or open an issue. To show a problem, share a playground link.

    [Feedback&nbsp;→](resources/feedback.md)

-   ### Contribute

    The code of XDL is in two repositories, gradle/xdl and gradle/gradle. You can build both from source.

    [Contributing&nbsp;→](resources/contributing.md)

-   ### Governance

    The Code of Conduct, the security policy and the brand guidelines of Gradle, the open source project, hold for XDL.

    [Governance&nbsp;→](resources/governance.md)

</div>

</div>
</section>

<section class="xdl-band xdl-band--slim" markdown>
<div class="xdl-wrap" markdown>

<div class="xdl-note-card" markdown>

<div markdown>

## Coming from DCL?

XDL replaces the Declarative Configuration Language (DCL) prototype.
It is a new language, not a new version of DCL.
DCL works in Gradle 9.
On the [Roadmap](resources/roadmap.md#incubating), Gradle 10.0 removes it.

</div>

[The DCL prototype&nbsp;→](resources/dcl-prototype.md){ .md-button }

</div>

</div>
</section>

<section class="xdl-band xdl-band--gradient xdl-band--cta" markdown>
<div class="xdl-wrap xdl-split" markdown>

<div markdown>

## Try both languages in your browser

<p class="xdl-lead">The playground runs the language server and the formatter in your browser. You install nothing. What you type stays in your browser.</p>

</div>

[Open the playground&nbsp;→](playground.md){ .md-button }

</div>
</section>
