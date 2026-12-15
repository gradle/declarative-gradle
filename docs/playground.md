---
description: "In your browser, the playground validates a schema and a configuration as you type, and shows the effective view of the configuration."
template: playground.html
hide:
  - navigation
  - toc
---

# Try both languages, live

The playground has a schema in its left pane and a configuration in its right pane.
As you type, the playground validates the two texts, offers completions, and updates the effective view.
It runs the code of the [language server](glossary.md#language-server) and of the formatter of the [tools of the Gradle distribution](tools/distribution.md), compiled from Kotlin to JavaScript.
The playground does not send your text to a web server, so your text stays in your browser.
For the terms of the samples, such as trait and extension, see the [glossary](glossary.md).

<noscript markdown>
!!! warning "The playground requires JavaScript"
    Without JavaScript, the browser shows the two samples as static text in the panes.
    You can read them, but the playground does not validate them or offer completions.
</noscript>

<!-- playground -->

## The panes { #panes }

- **The schema:** a schema in the [schema language](language/basics.md#two-languages) declares roots, traits, extensions and [refinement types](language/types.md#refinements).
- **The configuration:** a configuration in the [configuration language](language/basics.md#two-languages) holds values for a root of the schema.
  The sample also has a `defaults` rule and a [preset](language/defaults.md#presets), a rule with a name that you invoke.
  The block `fast {}` is an invocation of the preset `fast`.
- **The effective view:** the [effective definition](language/evaluation.md#effective-definition) of the configuration, written as a `.xdl` file in the canonical format.
  With *Show Effective Definition*, your editor opens the same view.
  See [Where values come from](tools/editors/features.md#where-values-come-from).

The playground shows the diagnostics of a pane under it.
Click a diagnostic to select its range in the text.
When you click the *format* button of a pane, or press `Alt+Shift+F`, the playground writes its text in the canonical format.

## Provenance in the effective view { #provenance }

A chip at the right of a line has the [provenance](language/evaluation.md#provenance) of a value on this line, which is where the value comes from.
Its label is short, such as `@ config` or `@ schema default`.
Hover a chip to read the full provenance, and the position of the source, such as `config.xdl:4:17`.
Click a chip to select the text that the value comes from.
Click the name of a property to select its declaration in the schema.

In the playground, all the defaults rules and presets come from the configuration pane.
Their provenance names one [layer](language/defaults.md#layers), `playground`, as in the chip `@ playground default`.

## Share a snippet { #share }

When you click *Share*, the playground puts the two texts in the URL of the page, after the `#`, and copies the URL.
A browser does not send this part of a URL to the web server.
When you open such a link, the playground shows its texts in the panes, in place of the samples.
To restore the samples, click *Reset to the sample*.

On the language pages, click *Open in playground* under a pair, and the playground opens the pair in the same way.
The playground then names the page of the pair, with a link back to it.
