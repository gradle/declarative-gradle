---
description: "How to read the effective definition of a configuration, the provenance of each value, and the diagnostics of the two languages of XDL."
---

# Effective definition and diagnostics

The evaluator validates a configuration against the schemas that the [host program](basics.md#two-languages) gives it.
As it validates the configuration, it computes the effective definition, with the provenance of each value.
On this page, you learn to read an effective definition and its provenance, and the diagnostics of both languages.
To try the pair of this page in the [playground](../playground.md), click *Open in playground* under it.

Validation is a part of evaluation:

- The parser reads the text of a file, and reports its syntax errors, such as `[1 2]`, with no separator between its two elements.
- The evaluator evaluates only a configuration with no syntax error, so a configuration with a syntax error has no effective definition.
- The evaluator validates the values against the schemas, and reports the other errors, such as a value that fails a [refinement type](types.md#refinements).

## Effective definition { #effective-definition }

The *effective definition* of a configuration is its [definition](basics.md#roots), with the final value of each property.
The evaluator computes it from the values of the file, the [schema defaults](basics.md#required-defaulted-optional) and the defaults of the [layers](defaults.md#layers).

This pair has the [three states of a property](basics.md#required-defaulted-optional), with `host` required, `port` defaulted and `banner` optional:

<div class="grid pair xdl-playground" markdown>

```xdls title="server.xdls"
--8<-- "language/evaluation/server/server.xdls"
```

```xdl title="server.xdl"
--8<-- "language/evaluation/server/server.xdl"
```

</div>

The effective definition of `server.xdl` contains the value of `host` that you write, and the schema default of `port`:

``` { .text .xdl-effective title="Effective definition of server.xdl" }
--8<-- "language/evaluation/server/server.xdl.effective.txt"
```

The lines of an effective definition have these forms:

- The first line is `<block name> (root <declared name>)`, the [root](basics.md#roots) of the definition.
- Below it, each property is `name: Type = value (provenance)`, one level deeper than the block that contains it.
- A property whose value is a [record](types.md#records), a list or a map is `name: Type (provenance)`.
  Its properties, elements or entries are on the lines below it, one level deeper.
- An [active extension](extensions.md#activation) is `<block name> (extension <declared name>)`, with its properties below it.

The effective definition contains:

- each value that you write in the file;
- a default for each property that you leave out, when a layer or the schema has one;
- each [extension that is active](extensions.md#activation), with its properties;
- no line for an optional property that has no value.

A required property with no value in the effective definition is an error.
See [Required, defaulted and optional properties](basics.md#required-defaulted-optional).
For the order between the defaults of several layers, see [Layers](defaults.md#layers).

In a Gradle build, the reactions of the plugins read the effective definition through [facades](../gradle/plugins.md#generated-facades), and not the file.
See [Reactions](../gradle/plugins.md#reactions).

## Provenance { #provenance }

The *provenance* of a value is where the value comes from.
In an effective definition, it is the label in parentheses at the end of the line of the value.
The label of a property has one of five forms:

| Label | Where the value comes from |
| --- | --- |
| `config` | A value that you write in the configuration. |
| `default` | The schema default of the property. |
| `<layer> default for <head>` | A [defaults rule](defaults.md#rules) of the layer `<layer>`, with the [head](defaults.md#heads) `<head>`. |
| `<layer> preset '<name>' for <head>` | The [preset](defaults.md#presets) `<name>`, with the head `<head>`. |
| `composed` | A list or a map with several contributions, or with an operation other than `seed`. Each element or entry has its provenance on its line. |

In these forms:

- `<layer>` is the name of a layer, as the host program names it, such as `settings` or `playground`.
- `<head>` is the head of the rule: `root <block name>`, `extension <block name>`, `trait <name>`, `trait <A & B>` or `record <name>`.
- A root or an extension has its block name in the label, whichever name you write in the head of the rule.

In the example of [Defaults rules](defaults.md#rules), a host program puts the rules of `workspace.xdl` in a layer named `settings`.
The effective definition of `library.xdl` then has the labels of both rules:

``` { .text .xdl-effective title="Effective definition of library.xdl" }
--8<-- "language/defaults/workspace/rules/library.xdl.effective.txt"
```

In the example of [Invoke a preset](defaults.md#invoke-preset), a host program also puts `workspace.xdl` in the layer `settings`.
There, you invoke the preset `java17Lib` in `app.xdl`:

``` { .text .xdl-effective title="Effective definition of app.xdl" }
--8<-- "language/defaults/workspace/invoke/app.xdl.effective.txt"
```

- The first line contains the root, `library (root Library)`, because a preset is not a root.
  The name of the preset is only in the provenance.
- The label names `settings`, the layer of the file where you define the preset.
  The evaluator orders the composition by the layer of the file where you invoke the preset, and no label names that layer.
  See [Priority of a preset](defaults.md#preset-priority).
- You can invoke a preset in the body of another preset.
  A value that comes from the invoked preset has the name of that preset in its label.

The example of [Records and extensions merge](defaults.md#deep-merge) requires a host program with a `plugin` layer and a `settings` layer, such as Gradle.
A rule of the Gradle plugin `com.acme.jvm` has an `append` with `-server`, and a rule of `settings.gradle.xdl` has an `append` with `-Xmx4g`.
In the configuration, you append `-Xlog:gc`:

``` { .text .xdl-effective title="Effective definition of service.xdl (excerpt)" }
--8<-- "language/defaults/merge/service.xdl.effective.excerpt.txt"
```

- Each element of the `composed` list has its provenance at the end of its line.
  It is `(config)`, or `(<contributor>, <layer>)`, where `<contributor>` names the file of the contribution, or its plugin in a Gradle build.
- For an element that comes from a preset, `preset '<name>'` follows the layer.
- A label names the head of its rule, and not the declaration that contains the property.
  For example, `toolchain` has the label `plugin default for root service`, though the extension `jvm` declares it.

The value of a property of a [union type](types.md#unions) has its branch after the `=`.
For example, take `type StringOrSymbol = String | Symbol`, and a root with `stringOrSymbol: StringOrSymbol` and `withDefault: StringOrSymbol = :default`.
When you write `stringOrSymbol "definitely a string"` and leave out `withDefault`, the effective definition has these lines:

``` { .text .xdl-effective title="Effective definition of unions.xdl (excerpt)" }
--8<-- "language/types/unions/unions.xdl.effective.excerpt.txt"
```

- When the elements of a list have a union type, each element has its branch in place of its type, as in `[1]: Symbol = :a-symbol`.
  The values of a map have their branch in place of their type too.
- For a record branch, the line ends with the branch and the provenance, and the properties of the record are on the lines below.

On the pages of this site, an effective definition is a text tree, `name: Type = value (provenance)`.
With *Explain Value at Cursor*, an editor shows this tree for one property.
With *Show Effective Definition*, an editor opens the *effective view* instead.
The effective view is a `.xdl` file in the canonical format, with the provenance of each value.
The playground shows it in its third pane.
In the effective view, the editors and the playground show the same provenance in another form.
For example, where the text tree has `default`, the playground shows the [chip](../playground.md#provenance) `@ schema default`.
See [Where values come from](../tools/editors/features.md#where-values-come-from), and, for a Gradle build, [Getting provenance and the effective definition](../gradle/builds.md#provenance).

## Diagnostics { #diagnostics }

A *diagnostic* has a location, a message and a severity, such as `error` or `warning`.
The location is `file:line:column`.
A file with an error is invalid, and a file with warnings and no error is valid.

A message often contains the fix:

- a `did you mean ...?` suggestion for a typo;
- the correct literal for a map key of the wrong form;
- the required block form for an extension.

These are the usual forms of the messages:

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/evaluation/message-forms/messages.txt"
--8<-- "language/evaluation/message-forms/missing-property/messages.txt"
--8<-- "language/evaluation/message-forms/unknown-root/messages.txt"
--8<-- "language/evaluation/message-forms/unknown-property/messages.txt"
```

The tools report the errors of the two languages in different ways:

- The evaluator collects the errors of a configuration in one run.
  When a property is invalid, the evaluator drops only that property, and evaluates the rest of the file.
- For a schema, the evaluator stops at its first error.

These schema diagnostics are warnings:

- [roots of two packages that share one block name](packages.md#qualified-names), at each root;
- a [second import](packages.md#packages) of one package;
- [two extensions with one block name](extensions.md#block-names) that one body accepts, with an error where you activate that block name;
- a [doc reference](packages.md#doc-references) that resolves to nothing or to several declarations.

When the evaluator composes defaults and presets, it warns about these cases:

- a [`sort`](defaults.md#lists-maps) in a defaults rule, which names a key that no contribution contains;
- a [`remove`](defaults.md#lists-maps) in a defaults rule, which matches nothing;
- an [empty seed](defaults.md#lists-maps), `[]` or `[:]`, when content of other contributions remains;
- a [poisoned cell](defaults.md#conflicts), where the evaluator assembles the sources, with an error at each definition with a property whose value comes from the cell;
- a [cycle of preset references](defaults.md#preset-heads), in the file where you define the presets, with an error where you invoke a preset of the cycle;
- a position that you name less specifically than [the preset applied there](defaults.md#bundles), such as `Heating` where `hot` is applied.

## Validate files { #validate }

In IntelliJ IDEA, VS Code, Neovim and Emacs, the language server, `xdl-lsp`, reports the diagnostics of both languages as you type.
See [xdl-lsp](../tools/xdl-lsp.md).

With no editor and no Gradle build, `xdl-lsp-client` validates `.xdls` and `.xdl` files with the parser and the evaluator of XDL:

```bash title="Terminal"
xdl-lsp-client validate <path-to-file> [<more-files>...]
```

`xdl-lsp-client` prints the diagnostics as a JSON array, and exits with 1 when it finds any.
For a description of the output, see [xdl-lsp-client](../tools/xdl-lsp-client.md#validate).

In a Gradle build, run [`xdl-gradle-sync`](../tools/xdl-gradle-sync.md) first, so that the tools read the schemas of the plugins of the build.
Then you can validate the build files without running Gradle.
See [Validate without running Gradle](../gradle/builds.md#validate).

The [playground](../playground.md) also validates a schema and a configuration as you type, in your browser.
