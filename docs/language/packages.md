---
description: "How a schema declares a package and imports packages, how names resolve, where a configuration contains a qualified name, and how doc comments reference declarations."
---

# Packages and doc references

With packages, the authors of schemas reuse the [roots](basics.md#roots) and [extensions](extensions.md#extensions) of other schemas, with no conflict between their names.
On this page, you learn how a schema declares a package and imports other packages, and how the names of a schema resolve.
You also learn where you write a qualified name in a configuration, and how a [doc comment](basics.md#comments) of a schema names a declaration.
This page is mostly for the authors of schemas and of Gradle plugins.

A configuration has no import.
In a configuration, you write a qualified name or a qualified block name only in the places of [Qualified names in a configuration](#qualified-names).
You write one when the bare name matches several roots or declarations.

The [playground](../playground.md) contains one schema, so it contains at most one package.
The examples of this page with two packages require a [host program](basics.md#two-languages), such as Gradle, that gives the evaluator both schemas.

## Packages and imports { #packages }

A schema file can declare a *package*, such as `org.gradle.jvm.dsl`, which contains its declarations.
With an *import*, you use the declarations of another package in the file by their simple names.

In this pair, a root and an extension are in two packages, as when they come from two modules:

<div class="grid pair" markdown>

<div markdown>

```xdls title="jvm.xdls"
--8<-- "language/packages/jvm/jvm.xdls"
```

```xdls title="jvm-dependencies.xdls"
--8<-- "language/packages/jvm/jvm-dependencies.xdls"
```

</div>

```xdl title="javaLib.xdl"
--8<-- "language/packages/jvm/javaLib.xdl"
```

</div>

With both schemas in the [validation environment](basics.md#roots), this definition is valid.
With the import, you write `JavaComponent` in `jvm-dependencies.xdls`, and not `org.gradle.jvm.dsl.JavaComponent`.

- A schema file has at most one `package` declaration.
- The order in a file is the package, then the imports, then the other declarations.
  A second `package` declaration, or a `package` after an import or a declaration, is an error.
- An import names a package, such as `org.gradle.jvm.dsl`, and never a declaration.
  You then use a declaration of the package by its simple name, unless the name is ambiguous or hidden.
  See [Name resolution](#name-resolution).
- An import of a package that no schema of the validation environment declares is a schema error.
- A second import of one package in a file is a schema warning.
  The second import has no effect on name resolution.
- A configuration has no import.
  The evaluator finds its root in the validation environment, by the [block name](basics.md#roots) of its top-level body.
- In a Gradle build, the schema of a plugin can import the package of the [bootstrap schema](../glossary.md#bootstrap-schema), `xdl.gradle.bootstrap`, or of another plugin.
  See [Write declarative plugins](../gradle/plugins.md#the-schema) and [Extend the model of another plugin](../gradle/other-plugins.md#extend).

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/packages/jvm/unknown-import/messages.txt"
```

## Name resolution { #name-resolution }

Each declaration of a schema has a *simple name*, such as `JavaComponent`.
Its *qualified name* is its package and its simple name, joined by a dot.
For example, the qualified name of the [trait](extensions.md#traits) `JavaComponent` of `jvm.xdls` is `org.gradle.jvm.dsl.JavaComponent`.

These rules apply to each name in a schema that names a declaration.
Examples are the type of a property, and a name in a `with` or `for` clause.

- A qualified name names the declaration with that qualified name, with or without an import of its package.
  For example, with no import in `jvm-dependencies.xdls`, you write `for org.gradle.jvm.dsl.JavaComponent`.
- A simple name names the declaration of that name in the package of the schema.
  When this package has none, it names the declaration of that name in an imported package.
- When two imported packages declare a simple name, and the package of the schema does not, the name is ambiguous.
  An ambiguous name is a schema error, so you write its qualified name instead.
- Declarations of every kind share one namespace in a package.
  Two declarations with one qualified name are a schema error, even when one is a [record](types.md#records) and the other is a trait.
- A declaration of the package of the schema hides an imported declaration with the same simple name.
  For example, a trait `Foo` of the package hides an imported record `Foo`.
  A property of type `Foo` is then an error, because a trait is not a type.
- A schema with no `package` declaration is in the *empty package*, which every such schema shares.
  The declarations of the empty package have only a simple name.
- No import can name the empty package.
  In a schema, you can name a declaration of the empty package only when the schema has no `package` declaration.

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/packages/ambiguous/messages.txt"
```

## Qualified names in a configuration { #qualified-names }

A [block name](basics.md#roots) is not a qualified name, so roots of two packages can declare one block name.
When they do, you qualify the block name at the top level with the package of the root.

Here, a second schema declares a second root with the block name `javaLib`.
The qualified block name of the configuration names the root of `jvm.xdls`:

<div class="grid pair" markdown>

<div markdown>

```xdls title="jvm.xdls"
--8<-- "language/packages/qualified/jvm.xdls"
```

```xdls title="acme-jvm.xdls"
--8<-- "language/packages/qualified/acme-jvm.xdls"
```

</div>

```xdl title="javaLib.xdl"
--8<-- "language/packages/qualified/javaLib.xdl"
```

</div>

- The *qualified block name* of a root is its package and its block name, joined by a dot.
  It contains the whole package, as in `org.gradle.jvm.dsl.javaLib`, and never a part of it, such as `dsl.javaLib`.
- When roots of two packages declare one block name, each of these roots has a schema warning.
  Both roots stay valid.
- At the top level, a bare block name that several roots declare, such as `javaLib { … }`, is an error.
  Its message contains the qualified block name of each root.
- A qualified block name is valid also when no other root declares the block name.
- At the top level, you name a root by its block name, and never by its [declared name](basics.md#roots).
  The evaluator rejects `org.gradle.jvm.dsl.JavaLibrary { … }`, and suggests `org.gradle.jvm.dsl.javaLib`.
- Only a package separates two roots with one block name.
  Roots of one package that share a block name share their qualified block name too, so you rename all of them but one.
- A root of the empty package has no qualified block name.
  When it shares its block name only with other roots of the empty package, you rename all of them but one.
  When it shares its block name with a root of another package, you rename it.

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/packages/qualified/bare/messages.txt:3:3"
--8<-- "language/packages/qualified/declared/messages.txt:3:3"
```

At the top level, a qualified block name names a root, and elsewhere a qualified name names a declaration:

| Place | What the qualified name names | Example |
| --- | --- | --- |
| The start of a top-level body | A root, by its qualified block name. | `org.gradle.jvm.dsl.javaLib { … }` |
| A [typed record definition](types.md#typed-record-definitions) | The record branch of a [union](types.md#unions), by the qualified name of its record. | `a.Rec { … }` |
| The head of a [defaults rule](defaults.md#heads) | A root, a record, an extension or a trait, by its qualified name. | `tools.Library { … }` |
| The head of a [preset](defaults.md#preset-heads) | A root, a record or an extension, by its qualified name. | `tools.Library { … }` |
| A part of an [intersection of traits](defaults.md#heads), in the head of a defaults rule | A trait, by its qualified name. | `tools.Publishable & Testable { … }` |

The two spellings follow from the declarations that you can name in each place.
A configuration file starts with the block name of its root, so at the top level, you name a root by its block name.
In the other places, you can also name a record or a trait, which has only a declared name.

- A qualified head of a defaults rule or a preset never names a block name.
  `tools.Library { … }` names the root `Library` of the package `tools`, and `tools.library { … }` names nothing.
  For the message of `tools.library { … }`, see [Head of a rule](defaults.md#heads).
- In an intersection, you qualify each part separately, or leave it bare.
- The name of a preset has no package, so you write it bare where you [invoke the preset](defaults.md#invoke-preset).

## Doc references { #doc-references }

In a [doc comment](basics.md#comments) of a schema, a name in brackets, such as `[FooRoot]`, is a *doc reference*.
It is a link to a declaration, a property or a branch of a union.

````xdls title="doc-comments.xdls"
--8<-- "language/packages/doc-comments/doc-comments.xdls"
````

A doc reference has one of these forms:

| Form | Example | It names |
| --- | --- | --- |
| `[Decl]` | `[FooRoot]` | A root, a record, a trait, an extension or a [type alias](types.md#type-aliases). |
| `[pkg.Decl]` | `[org.gradle.jvm.dsl.JavaComponent]` | A declaration, by its qualified name. |
| `[Decl.prop]` | `[Bar.baz]` | A property of a declaration, declared in its body or by one of its traits. |
| `[prop]` | `[baz]`, in the doc comment of `Bar` or of one of its properties | A property of the declaration that the doc comment documents, or of the declaration of the documented property. |
| `[Union.Branch]` | `[BazNotation.String]` | A branch of a union, by its label. |
| `[Union.[]]`, `[Union.[:]]` | `[Notation.[]]`, for a union `Notation` with a list branch | The list branch or the map branch of a union. |
| `[root:blockName]`, `[extension:blockName]` | `[root:foo]`, `[extension:hotReload]` | A root or an extension, by its block name or its declared name. |
| `[text][Name]` | `[bar][FooRoot.bar]` | What `Name` names, shown as `text`. |

- The label of a branch is the name of its primitive type, of its record, or of the alias of its [refinement type](types.md#refinements).
- Each label is unique in a union, because of [the rule for the set of branches](types.md#unions).
- Brackets in a code span or a fenced code block are not doc references, and neither is a Markdown link, `[text](url)`.
- A doc reference resolves like the other names of its file, in the package of the schema first, then in its imports.
  See [Name resolution](#name-resolution).
- A doc reference that resolves to nothing, or to several declarations, is a schema warning.
  The editor and the code generator for declarative Gradle plugins keep it as the text that you wrote, with no link.
- No Gradle build fails because of a doc reference.
- Doc references exist only in schemas.
  In a configuration, brackets in a doc comment are text.
- With [go to definition](../tools/editors/features.md#basics) on a doc reference, the editor opens the schema at the item that the reference names.
- In a declarative Gradle plugin, the code generator writes each resolved doc reference into the [generated facades](../gradle/plugins.md#generated-facades) as a documentation link.

Write doc comments for all that matters to the users of a schema.
With the [language server](../tools/xdl-lsp.md), the editor shows them in the hover and the completion.
