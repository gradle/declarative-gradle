---
template: home.html
hide:
  - navigation
  - toc
  - footer
---

<section class="xdl-band xdl-hero" markdown>
<div class="xdl-wrap" markdown>

<p class="xdl-kicker">Gradle's new declarative build language for</p>

# Builds that people <span class="xdl-gradient-text">and agents understand</span>

<p class="xdl-lead">Write your build as typed data. Your editor and Gradle validate every value. Your coding agent stops guessing.</p>

<div class="xdl-hero__actions" markdown>

[Get started](get-started/new-builds.md){ .md-button .md-button--primary }
[Try the playground&nbsp;<span class="xdl-hero__arrow">→</span>](playground.md){ .xdl-hero__link }

</div>

<div class="xdl-hero__shot xdl-ide" markdown>

``` { .kotlin title="build.gradle.kts" }
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}
android {
    namespace = "com.acme.store.mobile.feature.catalog"
    compileSdk = 36
    defaultConfig { minSdk = 24 }
    buildFeatures { compose = true }
}
dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    debugImplementation(libs.androidx.ui.tooling)
    implementation(project(":mobile:design-system"))
    implementation(project(":mobile:data"))
    implementation(project(":mobile:network"))
}
```

<div class="xdl-ide__arrow" aria-hidden="true">→</div>

``` { .xdl title="build.gradle.xdl" }
--8<-- "acme/mobile/feature/catalog/build.gradle.xdl"
```

</div>

<p class="xdl-hero__migrate">Already on Gradle? Migrate one project at a time. <a href="get-started/existing-build/">Migrate a build&nbsp;<span class="xdl-hero__arrow">→</span></a></p>

</div>
</section>

<section class="xdl-band xdl-band--proof" markdown>
<div class="xdl-wrap" markdown>

## Faster builds. Fewer wrong edits. { .xdl-center }

<p class="xdl-lead xdl-center">Less waiting on each run, and fewer runs to get a change right.</p>

<div class="xdl-proof">
<div class="xdl-proof__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M13 2 4 14h7l-1 8 9-12h-7z"/></svg></span><strong>{{ perf.first-use.vs-kotlin }}x</strong><p>faster to configure on first use than the Kotlin DSL</p></div>
<div class="xdl-proof__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 1 1-2.6-6.4L21 8"/><path d="M21 3v5h-5"/></svg></span><strong>{{ perf.build-logic-change.vs-kotlin }}x</strong><p>faster after an <a href="glossary/#abi-change">ABI change</a> to build logic</p></div>
<div class="xdl-proof__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m8 7-5 5 5 5"/><path d="m16 7 5 5-5 5"/></svg></span><strong>{{ perf.build-file-assistance.vs-kotlin }}x</strong><p>shorter wait for IDE assistance in build files on a fresh checkout</p></div>
<div class="xdl-proof__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="8" width="16" height="12" rx="3"/><path d="M12 4v4"/><path d="M9 14h.01"/><path d="M15 14h.01"/></svg></span><strong>94–99%</strong><p>agent edits correct, up from 85–94% with the Kotlin DSL</p></div>
</div>

<p class="xdl-caption" markdown="span">Benchmarked on a build of {{ perf.build.projects }} projects. Graded on three Claude models. [See the benchmarks&nbsp;→](gradle/performance.md)</p>

</div>
</section>

<section class="xdl-band xdl-band--gradient" markdown>
<div class="xdl-wrap" markdown>

## Why XDL? { .xdl-center }

<div class="grid cards xdl-why" markdown>

-   <span class="xdl-why__pillar">Comprehensibility</span>

    ### Read your build at a glance

    Just data, in the terms of your domain. Your editor shows where every value comes from.

    [Where values come from&nbsp;→](tools/editors/features.md#where-values-come-from)

-   <span class="xdl-why__pillar">Reliability</span>

    ### Self-describing builds

    Your plugins declare every property in a schema, with its type, its allowed values and a doc comment. Gradle, your editor and your agent validate against the same schemas.

    [Tools in the distribution&nbsp;→](tools/distribution.md)

-   <span class="xdl-why__pillar">Scalability</span>

    ### Conventions without convention plugins

    Share values across projects with [defaults](glossary.md#defaults-rule) and [presets](glossary.md#preset). No scripts to compile, so large builds configure fast.

    [Configure a Gradle build&nbsp;→](gradle/builds.md)

-   <span class="xdl-why__pillar">Adaptability</span>

    ### Shape the language to your domain

    Plugins declare your build's concepts in a schema and wrap the plugins you use today.

    [Write declarative plugins&nbsp;→](gradle/plugins.md)

</div>

</div>
</section>

<section class="xdl-band" markdown>
<div class="xdl-wrap" markdown>

## Data in build files. Logic in plugins. { .xdl-center }

<p class="xdl-lead xdl-center">A plugin declares the schema. Your project file holds the values. Gradle merges in the defaults and records where each value comes from.</p>

<div class="xdl-trio" markdown>

<div class="xdl-step" markdown>

<p class="xdl-step__label"><span class="xdl-step__num">1</span>The plugin declares</p>

```xdls title="Schema of the plugin"
--8<-- "init/starter/build-logic/src/main/xdl/demo-plugin.xdls"
```

</div>

<div class="xdl-step" markdown>

<p class="xdl-step__label"><span class="xdl-step__num">2</span>You write</p>

``` { .xdl .xdl-project title="app/build.gradle.xdl" }
--8<-- "init/starter/app/build.gradle.xdl"
```

</div>

<div class="xdl-step" markdown>

<p class="xdl-step__label"><span class="xdl-step__num">3</span>Gradle merges</p>

``` { .text .xdl-effective title="Effective definition" }
--8<-- "playground/starter-app.effective.txt"
```

</div>

<div class="xdl-step xdl-step--run" markdown>

<p class="xdl-step__label"><span class="xdl-step__num">4</span>You run</p>

``` { .console title="Terminal" }
$ ./gradlew -q :app:greet
--8<-- "init/output/greet.txt"
```

</div>

</div>

<p class="xdl-caption" markdown="span">[Follow a run of this build, from the settings file to the task&nbsp;→](gradle/integration.md#starter-run)</p>

</div>
</section>

<section class="xdl-band xdl-band--navy xdl-band--gradle" markdown>
<div class="xdl-wrap" markdown>

## Still Gradle underneath { .xdl-center }

<p class="xdl-lead xdl-center">XDL changes how you describe a build, not the engine that runs it.</p>

<div class="xdl-engine">
<div class="xdl-engine__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4.9 19A9 9 0 1 1 19.1 19"/><path d="m12 14 4-5"/><circle cx="12" cy="14" r="1.5"/><path d="M12 5v1.5M6.5 9.5l1 .8M17.5 9.5l-1 .8"/></svg></span><strong>The same engine</strong><p>Your tasks, incremental builds, the build cache, the configuration cache and isolated projects work as before.</p></div>
<div class="xdl-engine__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 2v5M15 2v5"/><path d="M6 7h12v4a6 6 0 0 1-12 0z"/><path d="M12 17v5"/></svg></span><strong>The plugins you use</strong><p>Declarative plugins wrap the plugins of the Gradle ecosystem, so your build keeps them.</p></div>
<div class="xdl-engine__item"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m8 7-5 5 5 5"/><path d="m16 7 5 5-5 5"/></svg></span><strong>Code when you need it</strong><p>When a build needs logic, you write it in a plugin, in Java or Kotlin.</p></div>
</div>

</div>
</section>

<section class="xdl-band xdl-band--subtle" markdown>
<div class="xdl-wrap xdl-split" markdown>

<div markdown>

## Built for coding agents

<p class="xdl-lead">Your build is unique, with its own plugins and defaults, and your agent was never trained on it. That does not matter, because your build is self-describing. Your agent reads the schemas of its plugins, and where each value comes from. The Gradle distribution includes agent skills and tools for XDL.</p>

</div>

[Start with an agent&nbsp;→](get-started/coding-agent.md){ .md-button .md-button--primary }

</div>
</section>

<section class="xdl-band xdl-band--gradient xdl-band--next" markdown>
<div class="xdl-wrap" markdown>

## Pick your next step { .xdl-center }

<div class="xdl-next">
<div class="xdl-next__card"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="18" height="18" rx="4"/><path d="M12 8v8M8 12h8"/></svg></span><span class="xdl-next__who">Software developer</span><strong>Start a new build</strong><p>Get a working build with XDL files from one command.</p><code>gradle init <span>--type</span> basic <span>--dsl</span> xdl</code><a href="get-started/new-builds/">Create a new build&nbsp;<span class="xdl-hero__arrow">→</span></a></div>
<div class="xdl-next__card"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 7h14l-4-4"/><path d="M20 17H6l4 4"/></svg></span><span class="xdl-next__who">Build engineer</span><strong>Migrate your existing build</strong><p>Update the wrapper, then move one project at a time.</p><code>./gradlew wrapper <span>--gradle-version</span> {{ gradle_version }}</code><a href="get-started/existing-build/">Migrate a build&nbsp;<span class="xdl-hero__arrow">→</span></a></div>
<div class="xdl-next__card"><span class="xdl-proof__icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 2 3 7v10l9 5 9-5V7z"/><path d="m3 7 9 5 9-5"/><path d="M12 12v10"/></svg></span><span class="xdl-next__who">Plugin author</span><strong>Write a declarative plugin</strong><p>Declare the concepts of your build in an XDL schema.</p><code>gradle init <span>--type</span> <span>java-gradle-plugin</span> <span>--dsl</span> xdl</code><a href="gradle/plugins/">Write a plugin&nbsp;<span class="xdl-hero__arrow">→</span></a></div>
</div>

<div class="xdl-next__more">
<div><p><strong>Not sure yet?</strong> Try XDL in your browser, with nothing to install.</p><a class="xdl-next__button" href="playground/">Open the playground&nbsp;<span class="xdl-hero__arrow">→</span></a></div>
<div><p><strong>Set up your editor</strong></p><span class="xdl-next__chips"><a href="tools/editors/intellij/">IntelliJ IDEA</a><a href="tools/editors/vscode/">VS Code</a><a href="tools/editors/neovim/">Neovim</a><a href="tools/editors/emacs/">Emacs</a></span></div>
</div>

</div>
</section>
