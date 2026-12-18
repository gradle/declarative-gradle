---
description: "The parts that the files of the two languages of XDL share: roots and block names, properties, separators, names and keywords, and comments."
---

# Language basics

On this page, you learn the parts that the files of the two languages of XDL share: roots, properties, separators, names and comments.
The definitions of the terms of XDL are in one place, in the [glossary](../glossary.md).

!!! tip "Try it as you read"

    The [playground](../playground.md) runs the XDL tools on a schema and a configuration, in your browser, with no install.
    It validates the text and offers completions as you type, and formats a pane when you click its *format* button.
    Under a pair of the language pages, click *Open in playground* to open the pair in the playground.
    Look at the diagnostics and the [effective view](../playground.md#panes) as you change the text.
    An example that requires several files has no such link, and its text names these files.

## Two languages { #two-languages }

XDL, the eXtensible Data Language, has two languages.
The *schema language* is the language of `.xdls` files, which declare roots, [records](types.md#records), [traits](extensions.md#traits), [extensions](extensions.md#extensions) and [type aliases](types.md#type-aliases).
The *configuration language* is the language of `.xdl` files, which contain values for the roots of these schemas.
A configuration file contains only data, with no expressions and no functions.

A configuration contains only the blocks and properties that a schema declares, because the evaluator validates each of its values against the schemas.
In a configuration file, you cannot add a property or [activate](extensions.md#activation) an extension that no schema declares.
You cannot change the type of a property either.

Most examples of the language pages are pairs, with the schema on the left and a configuration on the right:

<div class="grid pair xdl-playground" markdown>

```xdls title="hello.xdls"
--8<-- "language/basics/hello/hello.xdls"
```

```xdl title="hello.xdl"
--8<-- "language/basics/hello/hello.xdl"
```

</div>

The schema `hello.xdls` declares the root `JavaLibrary`, with no properties.
The configuration `hello.xdl` is valid for this root, with no value.

A *host program* runs the evaluator on its configuration files, and gives it the schemas.
The host program also orders the sources of defaults in [layers](defaults.md#layers).
These programs are host programs:

- Gradle, where declarative Gradle plugins contain schemas, and the files `settings.gradle.xdl` and `build.gradle.xdl` are configurations (see [How XDL works in Gradle](../gradle/integration.md));
- the playground;
- the tools, such as the [language server](../tools/xdl-lsp.md) and [`xdl-lsp-client`](../tools/xdl-lsp-client.md).

To write configurations, read this page, [Types and values](types.md), and the [activation of extensions](extensions.md#activation).
To write schemas, read the language pages in their order.

## Roots and block names { #roots }

A *root* is the declaration of a kind of top-level body of a configuration file, with the properties of this body.
A root has a *declared name*, such as `JavaApplication`, and a *block name*, such as `javaApp`.

<div class="grid pair xdl-playground" markdown>

```xdls title="java.xdls"
--8<-- "language/basics/roots/java.xdls"
```

```xdl title="app.xdl"
--8<-- "language/basics/roots/app.xdl"
```

</div>

- In a schema, the body of a root is one block, named by its block name, and never a bare list of properties.
- A configuration file contains one *top-level body*, the block name of a root followed by a block of values.
  The body can also start with the name of a [preset](defaults.md#invoke-preset) of the root.
  This body is a *definition* of the root.
  Here, the top-level body of `app.xdl` has the block name `javaApp`, so it is a definition of `JavaApplication`.
- A configuration has no import.
  The evaluator finds the root by its block name in the *validation environment*, the schemas that the host program gives it.
- A schema file can contain many declarations: roots, records, traits, extensions and [type aliases](types.md#type-aliases).
- A record and a trait have only a declared name.
  An extension has a declared name and a block name, as a root has.
- When roots of two [packages](packages.md#packages) share a block name, you [qualify the block name](packages.md#qualified-names) with the package of the root, as in `org.gradle.jvm.dsl.javaLib { … }`.

When the block name has a typo, as in `javaLibrary {}`, the evaluator reports it:

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/basics/roots/typo/messages.txt"
```

### One top-level body for each file { #one-body }

A configuration file contains one top-level body, so it contains the definition of one root.
A second top-level body is an error, even with the same block name:

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/basics/roots/two-bodies/messages.txt"
```

## Properties { #properties }

A schema declares each property with `name: Type`, in the body of a root, a record, a trait or an extension.
In a configuration, you assign a value to a property with `name value`.

<div class="grid pair xdl-playground" markdown>

```xdls title="library.xdls"
--8<-- "language/basics/properties/library.xdls"
```

```xdl title="library.xdl"
--8<-- "language/basics/properties/library.xdl"
```

</div>

- A space between the name and the value is necessary only where the two would otherwise form one token, as in `version 8`.
  `name"x"` and `ports[80]` are valid with no space.
- No `=` and no `:` stand between the name and the value.
  The form `name: value` is only for the entries of a [map](types.md#maps).
- The order of the properties has no meaning, in a schema and in a configuration.
- In a body, you assign each property at most once.
- You assign the properties of a [trait](extensions.md#traits) in the body of the root, the record or the extension that carries it.

With the schema `library.xdls`, `javaLib { version 8, version 9 }`, `javaLib { version = 8 }` and `javaLib { version: 8 }` are errors:

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/basics/properties/repeated/messages.txt"
--8<-- "language/basics/properties/equals/messages.txt"
--8<-- "language/basics/properties/colon/messages.txt"
```

### Required, defaulted and optional properties { #required-defaulted-optional }

Each property is *required*, *defaulted* or *optional*, by the form of its declaration.
The three states differ when you leave the property out of a definition.

<div class="grid pair xdl-playground" markdown>

```xdls title="server.xdls"
--8<-- "language/basics/server/server.xdls"
```

```xdl title="server.xdl"
--8<-- "language/basics/server/server.xdl"
```

</div>

The [effective definition](evaluation.md#effective-definition) of `server.xdl` contains the final value of each property, with its [provenance](evaluation.md#provenance), where the value is set:

``` { .text .xdl-effective title="Effective definition of server.xdl" }
--8<-- "language/basics/server/server.xdl.effective.txt"
```

The value of `host` is the one that you wrote.
The value of `port` is its *schema default*, the value after `=` in its declaration.
`banner` has no line, because it has no value.

When you leave a property out, and no [defaults rule](defaults.md#rules) or [preset](defaults.md#presets) contains a value for it, the result depends on its state:

| Form | State | Result |
| --- | --- | --- |
| `name: Type` | Required. | The evaluator reports an error. |
| `name: Type = value` | Defaulted. | The value of the property is the schema default, with the provenance `default`. |
| `name: Type?` | Optional. | The property has no value, and no provenance. |

- **Required.** The effective definition must contain a value for each required property.
  This value can be set in the configuration, by a defaults rule or by a preset.
  The evaluator reports an error only when none of them contains a value for the property.
- **Defaulted.** A value that you write takes precedence over the schema default.
- **Optional.** `?` does not mark a type as nullable, as it does in Kotlin.
  The configuration language has no `null` value.
- **`?` belongs to the property, not to its type.** A list or a map property can be optional, as in `tags: [String]?`.
  `[String?]` is not a type.
- **A schema default is one literal.** Its type is a primitive type, a [refinement type](types.md#refinements), or a [union](types.md#unions) of these, as in `withDefault: StringOrSymbol = :default`.
  A list, a map or a record property has no schema default.
  For such a property, write the default in a defaults rule.

With the schema `server.xdls`, `server {}` is an error, because it has no value for `host`:

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/basics/server/missing-host/messages.txt"
```

!!! warning "Optional and defaulted exclude each other"

    `port: Int? = 3` is a schema error, with the diagnostic `optional property 'port' cannot have a default value`.
    With a schema default, the value of the property is this default when you leave it out of a definition.
    An optional property has no value when you leave it out of a definition, and no defaults rule or preset sets a value for it.
    Choose one.

You cannot see in your configuration file whether a property is required, defaulted or optional, because its declaration is in the schema.
Set up the [language server](../tools/xdl-lsp.md) early, so that your editor shows the type and the value of a property when you hover it.

## Separators { #separators }

Separators stand between the items of a block, a list or a map.
The two languages have different rules for newlines and commas.

<div class="grid pair xdl-playground" markdown>

```xdls title="points.xdls"
--8<-- "language/basics/separators/points.xdls"
```

```xdl title="points.xdl"
--8<-- "language/basics/separators/points.xdl"
```

</div>

In the configuration language:

- A newline and a comma are both separators.
  Wherever a separator may stand, a run of separators may stand too.
- In a block, separators may stand before, between and after the assignments, but none is necessary.
  For example, `{ x 1, y 2 }` and `{ x 3 y 4 }` are both valid.
- In a list or a map, at least one separator stands between two items.
  Here, a newline stands between the second and the third points.
- A separator may also follow the `[` and precede the `]`, so `[1, 2,]` and `[,]` are valid.
  `[,]` is the empty list.
- Blank lines and comment lines may stand wherever a newline may.
- In a map entry, no newline stands between the key and its `:`.

In the schema language:

- A newline is only white space.
- In the body of a root, a record, a trait or an extension, a comma may stand between two properties, as in `record Point { x: Int, y: Int }`.
  A comma may also stand before the first property, after the last property, or twice in a row.
- In a refinement, commas stand between the values of a set, as in `it in [:debug, :info]`.
  Anywhere else in a schema, a comma is an error.
- You join the traits of a `with` clause, and the targets of a `for` clause, with `&` (see [Targets of an extension](extensions.md#targets)).

In both languages:

- At the top level of a file, a comma is an error.
- The [formatter](../tools/xdl-fmt.md) removes the commas of a block.
- When a block, a list or a map has a comma after its last item, the formatter writes one item on each line.
  The formatter does the same for the branches of a union with a `|` after its last branch.

In a list, `[1 2]` is an error, because it has no separator between its two elements:

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/basics/separators/no-separator/messages.txt"
```

## Names and keywords { #names-keywords }

Identifiers are ASCII.
Most keywords of the schema language are also valid names.
In this pair, `type`, `package`, `for` and `with` are names, in both languages:

<div class="grid pair xdl-playground" markdown>

```xdls title="manifest.xdls"
--8<-- "language/basics/names/manifest.xdls"
```

```xdl title="manifest.xdl"
--8<-- "language/basics/names/manifest.xdl"
```

</div>

- In the schema language, an identifier matches `[a-zA-Z_][a-zA-Z0-9_]*`.
- In the configuration language, a hyphen may also follow the first character, so an identifier matches `[a-zA-Z_][a-zA-Z0-9_-]*`.
  For example, `groovy-core: "v"` is a valid map entry.
- The ten *structural keywords* of the schema language, `package`, `import`, `root`, `record`, `trait`, `extension`, `type`, `with`, `for` and `closed`, are *contextual*.
  Where a name must stand, such a word is a name.
  A structural keyword can be one of these names:
    - roots, records, traits, extensions and type aliases;
    - properties and block names;
    - the segments of qualified names;
    - the traits of a `with` clause and the targets of a `for` clause;
    - union branches.
- Of these ten words, `closed` is the only modifier.
  Only a `closed` right before `root`, `record`, `trait` or `extension` is the modifier (see [Closed bodies](extensions.md#closed)).
  Elsewhere, it is an ordinary name.
- `where`, `it`, `length`, `matches` and `in` are keywords only inside a refinement.
- `default` is the name of a built-in type, not a keyword (see [Properties for defaults rules and presets](defaults.md#defaults-presets)).
- The names of the operations on lists and maps, such as `seed` and `append`, are property names (see [Composing lists and maps](defaults.md#lists-maps)).
- The schema language has seven reserved names: `Bool`, `Int`, `Float`, `String`, `Symbol`, `true` and `false`.
  To use one of them as a name is an error.
- In the configuration language, only `true` and `false` are reserved.
  Every other keyword or reserved name of the schema language is an ordinary name in a configuration, as `type` is in `type "java"`.

In a schema, `record String {}` is an error.
In a configuration, `manifest { true "x" }` is an error:

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/basics/names/reserved-type/messages.txt"
--8<-- "language/basics/names/reserved-value/messages.txt"
```

## Comments and doc comments { #comments }

Both languages have line comments, which start with `//`, and doc comments, which start with `///`.
A doc comment, written in Markdown, is the documentation of the item that follows it.

<div class="grid pair xdl-playground" markdown>

```xdls title="java-library.xdls"
--8<-- "language/basics/comments/java-library.xdls"
```

```xdl title="library.xdl"
--8<-- "language/basics/comments/library.xdl"
```

</div>

- A line comment contains the rest of its line, and may stand wherever a newline may stand.
- Neither language has a block comment.
- Inside a string, `//` is text, not a comment.
- A run of `///` lines is one doc comment, and belongs to the next item.
- In a schema, a doc comment stands before a top-level declaration, a property, or a branch of a union.
  Before a `closed` declaration, the doc comment stands before `closed`.
- In a configuration, a doc comment stands before a top-level body, a property assignment, a map entry or a list element.
- A doc comment anywhere else, or with no item after it, is a syntax error.
  For a plain remark, use `//`.
- With the [language server](../tools/xdl-lsp.md), editors show doc comments in the hover and the completion.
- In a schema, a name in brackets in a doc comment, such as `[JavaLibrary]`, is a [doc reference](packages.md#doc-references).
- A doc comment on the entry of a preset is the documentation of this preset (see [Preset heads and references](defaults.md#preset-heads)).

A `///` between the name and the value of a property is a syntax error:

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/basics/comments/misplaced/messages.txt"
```
