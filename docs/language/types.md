---
description: "The types of the schema language, with the literal forms of their values: primitives, lists, maps, records, type aliases, union types and refinement types."
---

# Types and values

This page contains the types of the [schema language](basics.md#two-languages), each with the literal form of its values in the [configuration language](basics.md#two-languages).
In a schema, each [property](basics.md#properties) has a type.
In a configuration, you write the value of a property in the literal form of its type.
A configuration has no type expression, such as `[Int]`, `?` or `|`.

In a configuration, you write the declared name of a [root](basics.md#roots), a record, a [trait](extensions.md#traits) or an [extension](extensions.md#extensions) only in three places:

- the type name of a [typed record definition](#typed-record-definitions), which names the branch of a union;
- the [head of a defaults rule](defaults.md#heads);
- the [head of a preset](defaults.md#preset-heads).

A [top-level body](basics.md#roots) starts with a [block name](basics.md#roots), bare or [qualified](packages.md#qualified-names), or with the name of a [preset](defaults.md#invoke-preset) of the root.
It does not start with a declared name.

To try a pair of this page in the [playground](../playground.md), click *Open in playground* under the pair.

## Primitives { #primitives }

XDL has five primitive types, `Bool`, `Int`, `Float`, `String` and `Symbol`.
Each has a different literal form:

<div class="grid pair xdl-playground" markdown>

```xdls title="primitives.xdls"
--8<-- "language/types/primitives/primitives.xdls"
```

```xdl title="primitives.xdl"
--8<-- "language/types/primitives/primitives.xdl"
```

</div>

- A `Bool` literal is `true` or `false`.
  These two words are [reserved](basics.md#names-keywords) in both languages.
- An `Int` literal is a sequence of digits, and a `Float` literal has a decimal point.
  See [Numbers](#numbers).
- A `String` literal is between double quotes, or in the raw form `r"…"`.
  See [Strings and raw strings](#strings).
- A `Symbol` literal starts with a colon.
  See [Symbols](#symbols).
- The schema language has the same literals, for a [schema default](basics.md#required-defaulted-optional) and for the predicate of a [refinement](#refinements).

### Numbers { #numbers }

An `Int` literal is a sequence of digits, such as `42`.
A `Float` literal has digits on both sides of a decimal point, such as `1.0` or `1.5`.

- A number has no sign.
- A number has no exponent, no hexadecimal form and no digit separator.
- The evaluator does not widen an `Int` to a `Float`.
  For example, it rejects `float 42` with `type mismatch: expected Float, got Int`.
- The same rule applies to a schema default.
  For example, `ratio: Float = 1` is a schema error: `default value of type Int does not match declared type Float`.
  Write the default as `1.0`.
- An `Int` literal fits in 64 bits.
  The parser rejects a larger literal with `integer literal out of range`.

### Strings and raw strings { #strings }

A regular string is a `String` literal between double quotes, on one line.
For a value with many backslashes, such as a regular expression or a Windows path, write a *raw string*, `r"…"`, which has no escapes:

<div class="grid pair xdl-playground" markdown>

```xdls title="patterns.xdls"
--8<-- "language/types/patterns/patterns.xdls"
```

```xdl title="patterns.xdl"
--8<-- "language/types/patterns/patterns.xdl"
```

</div>

- In a regular string, the escapes are `\\`, `\"`, `\n`, `\r` and `\t`.
  The evaluator reads any other `\x` as `x`.
- A regular string ends at the end of its line.
  With a newline in it, the parser reports the literal as unterminated.
- In a raw string, no space stands between the `r` and the opening `"`.
- A raw string has no escapes, so its backslashes stay as you write them.
- A raw string can contain newlines.
- The first `"` after the opening `"` ends a raw string, so a raw string cannot contain a `"`.
- The raw form belongs to the literal, not to the type.
  In the schema, `semver` and `windowsPath` are ordinary `String` properties.
- Both languages have raw strings.
  In a schema, the pattern of a [refinement](#refinements) is often a raw string.

### Symbols { #symbols }

A *symbol* is a name that stands for itself, such as `:info`, with no quotes.
`Symbol` is a type of its own, apart from `String`, for two uses:

- a name from a fixed set, like a constant of a Java enum, as in the [refinement type](#refinements) `type LogLevel = Symbol where it in [:trace, :debug, :info, :warn, :error]`;
- a reference to something by its name, such as an entry of a version catalog.
  In the [union](#unions) `type DependencyNotation = String | Symbol`, a symbol is a reference, and a string is free text.

You write a symbol in this form:

- A symbol starts with a colon, then a letter or an underscore.
- Then it contains letters, digits, underscores, dots and hyphens, as in `:libs.groovy.api`, `:a-very-long-symbol` or `:meat_lover`.
- No space stands after the colon.
- A symbol has no quotes and no escapes, and the text after the colon is its value.
- A bare [identifier](basics.md#names-keywords), with no colon and no quotes, is not a value, except as a [map key](#maps).
  For `mode fast`, the parser reports `unexpected identifier 'fast'; bare identifiers are only valid as map keys`.
  Write `"fast"` for a string, or `:fast` for a symbol.

## Lists { #lists }

A list type is `[T]`, where the element type `T` is any type, a list type included, as in `[[Int]]`.
A list value is `[a, b, …]`, with a comma or a newline between two elements:

<div class="grid pair xdl-playground" markdown>

```xdls title="lists.xdls"
--8<-- "language/types/lists/lists.xdls"
```

```xdl title="lists.xdl"
--8<-- "language/types/lists/lists.xdl"
```

</div>

- `[]` is the empty list, and so is `[,]`.
- A comma may follow the last element.
  With it, the [formatter](../tools/xdl-fmt.md) keeps the list on several lines.
  See [Separators](basics.md#separators).
- `ints` is not in the configuration, because the schema declares it [optional](basics.md#required-defaulted-optional), with `[Int]?`.
- The `?` of an optional list follows the list type.
  An element type has no `?`, so `[Int?]` is not a type.
- When a [defaults rule](defaults.md#rules) or a [preset](defaults.md#presets) also contains a value for a list, the list that you write composes with it as a `seed`.
  An empty `[]` is then an empty seed, and the elements of a `prepend` or an `append` of the rule or the preset stay.
  See [Composing lists and maps](defaults.md#lists-maps).

## Maps { #maps }

A map type is `[K: V]`.
The key type `K` is a primitive type or a [refinement](#refinements) of a primitive type.
The value type `V` is any type.
A map value is `[k: v, …]`, and you write each key in the literal form of the key type:

<div class="grid pair xdl-playground" markdown>

```xdls title="maps.xdls"
--8<-- "language/types/maps/maps.xdls"
```

```xdl title="maps.xdl"
--8<-- "language/types/maps/maps.xdl"
```

</div>

- A bare identifier key is short for the string of the same spelling, so `baz: "gazonk"` means `"baz": "gazonk"`.
- An [identifier](basics.md#names-keywords) of the configuration language can contain hyphens, so a key such as `groovy-core` requires no quotes.
  A string key that is not an identifier requires quotes.
- A key can be a literal of any primitive type, such as `[true: "on", false: "off"]`, `[0.5: :half, 1.0: :whole]` or `[:cold: 1]`.
  A map accepts only the keys of its key type.
- The evaluator rejects a record, a list or a map as a key, and drops the entry.
  For a record at a `String` key, it reports `type mismatch: expected String, got record`.
- `[:]` is the empty map, and `[]` is not an empty map.
  Where the declared type is `[String: Int]`, the evaluator rejects `[]` with `type mismatch: expected [String: Int], got list`.
- The keys of a map are unique.
  The evaluator reports a duplicate key as an error, and drops the duplicate entry from the [effective definition](evaluation.md#effective-definition).
- A bare identifier key and its quoted form are one key.
  For `[foo: 1, "foo": 2]`, the evaluator reports `duplicate map key "foo"`.
- Two spellings of one number are one key.
  For `[1.0: "a", 1.00: "b"]`, the evaluator reports `duplicate map key 1.0`.
- Each entry has its `:`, with no newline before it.
  For `[a: 1, b 2]`, the parser reports `expected ':' after map key 'b'`.
- The entries of a map that you write keep the order in which you write them.
- The value of a map entry can be a record, as in the [version catalog](#version-catalog).
- When a defaults rule or a preset also contains a value for a map, your map composes with it, as a list does.

## Records { #records }

A *record* is a named group of properties, like a data class in Kotlin.
Unlike a [root](basics.md#roots), a record has no block name, and its body is a list of properties.
The value of a property can be one record, a list of records or a map with records as values:

<div class="grid pair xdl-playground" markdown>

```xdls title="pizza-menu.xdls"
--8<-- "language/types/pizza-menu/pizza-menu.xdls"
```

```xdl title="menu.xdl"
--8<-- "language/types/pizza-menu/menu.xdl"
```

</div>

- In the schema, the type of a property names the record, as in `dailySpecial: Pizza`.
- A record value is a block, `{ name value … }`, with the form of a body.
- You write a record value on one line or on several, as in the elements of `regulars`.
- At a property of a record type, you write no type name, because the schema declares the type of the property.
- A record can carry [traits](extensions.md#traits) with `with`, and then has their properties.
- At a property of a record type, a type name before the block is an error, such as `dailySpecial Pizza { … }`.
  There, you can write only the name of a [preset](defaults.md#invoke-preset) of the record, to invoke that preset.
- At a property of a union type, a type name before the block names the branch, as a [typed record definition](#typed-record-definitions).
  There, you can also write the name of a preset of a record branch before the block, to invoke that preset.

## Type aliases { #type-aliases }

With a *type alias*, `type Name = …`, you give a name to a type.
Most aliases name a [union type](#unions) or a [refinement type](#refinements), which you write only in an alias.

<div class="grid pair xdl-playground" markdown>

```xdls title="aliases.xdls"
--8<-- "language/types/aliases/aliases.xdls"
```

```xdl title="server.xdl"
--8<-- "language/types/aliases/server.xdl"
```

</div>

- An alias of a type that is not a union or a refinement is *transparent*.
  It is another name for its type, and has no type of its own.
  Here, `listen` is an `Int` property, and `tags` is a `[Symbol]` property.
- A [typed record definition](#typed-record-definitions) names the record, and not a transparent alias of it.
- An [extension](extensions.md#targets) cannot target an alias.
- The aliases of a schema form no cycle.
  A cycle is a schema error, such as `type alias 'A' has a cycle: A → B → A`.

## Union types { #unions }

A *union type* accepts a value of any one of its branch types.
You declare it only as a [type alias](#type-aliases), with `|` between its branches:

<div class="grid pair xdl-playground" markdown>

```xdls title="unions.xdls"
--8<-- "language/types/unions/unions.xdls"
```

```xdl title="unions.xdl"
--8<-- "language/types/unions/unions.xdl"
```

</div>

- The evaluator selects the branch of a primitive value by its literal form, such as `String` for `"a string"` and `Symbol` for `:a-symbol`.
- It selects the list branch for a list literal, and the map branch for a map literal.
- It selects a record branch by [structural inference](#structural-inference), or by a [typed record definition](#typed-record-definitions).
- The value of `withDefault` is its schema default, `:default`, and `optional` has no value.
- A `|` in the type of a property is a syntax error: `unexpected '|'; union types must be declared via 'type' alias`.
- A branch is a primitive type, a list type, a map type, or the name of a record, a refinement or another union.
  A branch can be a transparent alias of one of these types too.
- A `|` may follow the last branch.
- A [doc comment](basics.md#comments) can precede each branch.

A branch can be another union.
The outer union is then *flattened*, and has the branches of the inner union in the place of the inner union:

<div class="grid pair xdl-playground" markdown>

```xdls title="union-composition.xdls"
--8<-- "language/types/union-composition/union-composition.xdls"
```

```xdl title="union-composition.xdl"
--8<-- "language/types/union-composition/union-composition.xdl"
```

</div>

- `StringOrSymbolOrInt` has three branches, `String`, `Symbol` and `Int`.
- A union is a set.
  When two composed unions share a type, the composition has it once.
  For example, `R | S` and `R | T` compose into `R | S | T`.
- One type written twice in one declaration is an error.
  For `R | R`, the error is `union branch 'R' collides with branch 'R': both are R; a union may list a type only once`.

!!! note "Rule for the set of branches"

    After flattening, a union has at most one branch for each primitive type, one list branch and one map branch.

    - A refinement counts as its base type.
      For example, `Small | Int`, where `Small` refines `Int`, is a schema error, and so is a union of two refinements of `Int`.
    - Two list branches, such as `[Int] | [String]`, are a schema error, whatever their element types are.
      Two map branches are a schema error too.
    - A transparent alias of a list type or a map type counts as that type.
    - A union can have any number of record branches, and often has several.
    - The named branches of a union, its records and refinements, have distinct [simple names](packages.md#name-resolution).
      For example, `type U = a.Rec | b.Rec`, with two records `Rec` from two packages, is a schema error.

    One reason for this rule is the empty `[]`.
    It has no element, so it fits both `[Int]` and `[String]`.
    With one list branch, the evaluator selects the branch of a list by its brackets, and never by its elements.
    With one branch for each primitive type, a string or a symbol matches only one branch.

### Structural inference { #structural-inference }

With *structural inference*, the evaluator selects the record branch of a block with no type name from the names that you write in it.
It selects the only record branch that accepts all these names:

<div class="grid pair xdl-playground" markdown>

```xdls title="structural.xdls"
--8<-- "language/types/structural/structural.xdls"
```

```xdl title="structural.xdl"
--8<-- "language/types/structural/structural.xdl"
```

</div>

- The first element of `what` contains `this`, which only `This` declares, so the element is a `This`.
  The second element contains `that`, so it is a `That`.
- A record branch accepts the names of its properties, and the block names of the [extensions](extensions.md#block-names) that the record accepts.
  A block that contains the block of such an extension matches the record.
- When several record branches accept all the names of a block, you name its branch with a [typed record definition](#typed-record-definitions).
- An empty block, `{}`, contains no name.
  At a union with one record branch, the evaluator selects that branch.
  At a union with two or more record branches, `{}` is an error.

For example, `One` has one record branch, and `Two` has two:

<div class="grid pair xdl-playground" markdown>

```xdls title="box.xdls"
--8<-- "language/types/box/box.xdls"
```

```xdl title="box.xdl"
--8<-- "language/types/box/box.xdl"
```

</div>

The evaluator selects `Alpha` for `one {}`, and rejects `two {}`:

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/types/box/messages.txt"
```

### Typed record definitions { #typed-record-definitions }

A *typed record definition*, `BranchName { … }`, names the branch of a union.
You write a typed record definition where several record branches accept the names of a block, as with two records that both declare `id`:

<div class="grid pair xdl-playground" markdown>

```xdls title="ambiguous-union.xdls"
--8<-- "language/types/ambiguous-union/ambiguous-union.xdls"
```

```xdl title="records.xdl" hl_lines="5 6"
--8<-- "language/types/ambiguous-union/records.xdl"
```

</div>

- In one list, you can leave the branch of some elements to structural inference, and name the branch of others.
  Here, the evaluator infers the branch of the first two elements, and the type names of the last two elements name their branch.
- A bare type name names a record branch by its simple name.
- A qualified type name, such as `a.Rec { … }`, names a record by its qualified name.
  See [Qualified names in a configuration](packages.md#qualified-names).
- The type name names the record, and not a transparent [alias](#type-aliases) of it.
- At a value position, no newline stands between the type name and its `{`.
- A union with ambiguous record branches is legal, but the [definitions](basics.md#roots) that contain its values are longer.
  When you write a schema, give the record branches of a union different structures.

When an element matches several branches and has no type name, or when its type name names no branch, the evaluator rejects it:

```xdl title="records.xdl"
--8<-- "language/types/ambiguous-union/untyped/records.xdl"
```

``` { .text .xdl-message title="Diagnostics" }
--8<-- "language/types/ambiguous-union/untyped/messages.txt"
```

## Refinement types { #refinements }

A *refinement type* is a type alias that constrains a primitive base type with a predicate, as in `type T = Base where predicate`.
With a refinement type, you state a contract in the schema, such as the range of a port number.
The evaluator validates each value against it:

<div class="grid pair xdl-playground" markdown>

```xdls title="refinements.xdls"
--8<-- "language/types/refinements/refinements.xdls"
```

```xdl title="server.xdl"
--8<-- "language/types/refinements/server.xdl"
```

</div>

A refinement has one predicate, in one of these forms:

| Predicate | Form | Base |
| --- | --- | --- |
| Comparison | `it == v`, `it != v`, `it < v`, `it <= v`, `it > v`, `it >= v` | The type of the literal must match the base. |
| Range membership | `it in lo..hi`, with both ends included | `Int` and `Float` bases. |
| Set membership | `it in [v1, v2, …]` | The types of the literals must match the base. |
| String length | `length <op> N` or `length in lo..hi` | `String` only. |
| Pattern match | `it matches "…"`, or with a raw string, `it matches r"…"` | `String` only. |

- The subject of a predicate is `it`, the value, or `length`, the length of a `String` value.
- Set membership on a `Symbol` base is the usual form of an enumeration, as in `LogLevel`.
- `matches` matches the whole string, not a part of it, so `"aab"` fails `it matches "a+"`.
- A string of more than 8,192 characters fails a `matches` predicate.
- A pattern that can backtrack without end, such as `(a+)+`, is a schema error.
- A pattern is often a [raw string](#strings), as in `SemVer`, so that its backslashes stay single.
- The base must resolve to a primitive type: `Bool`, `Int`, `Float`, `String` or `Symbol`.
- A refinement does not refine another refinement, so `type Low = Port where it < 1024` is an error.
- The parser accepts a value that fails the predicate, such as `port 0`, and the evaluator rejects it.
- A refinement can be the key type of a [map](#maps), and counts as its base type in a [union](#unions).

## A version catalog { #version-catalog }

This pair is a version catalog in the style of Gradle, close to production use.
It has maps, lists, records and unions:

<div class="grid pair xdl-playground" markdown>

```xdls title="version-catalog.xdls"
--8<-- "language/types/version-catalog/version-catalog.xdls"
```

```xdl title="version-catalog.xdl"
--8<-- "language/types/version-catalog/version-catalog.xdl"
```

</div>

- `versions`, `libraries`, `bundles` and `plugins` are optional map properties.
- Each notation union has a `String` short form beside richer record forms.
  You write `"com.acme:lib:1.0"` when it is enough, and a record when it is not.
  When you write a schema, give a union a `String` branch for the short form of its values.
- In `libraries`, `acme1` is a string, and `groovy-core` is a `Library` record, as the value of a map entry.
- The `version` of `groovy-core` is a `VersionRef`, and the `version` of `commons-lang3` is a `VersionConstraints`.
- Each union has one record branch, or record branches of different structures.
  The evaluator selects each record branch by [structural inference](#structural-inference), and the configuration has no typed record definition.
- Several branches of the unions have a doc comment.
- Keys such as `groovy-core` contain hyphens, with no quotes.
- `VersionRef` is an ordinary record.
  The evaluator does not resolve `ref "groovy"` to the `groovy` entry of `versions`.

In [Extend a record](extensions.md#extend-record), an extension targets the `Library` record of this catalog.
