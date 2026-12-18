---
description: "The XDL features of the editors, such as diagnostics, completion, rename, the provenance of values and code actions."
---

# Editor features

In each editor, the language server [`xdl-lsp`](../xdl-lsp.md) provides most of the XDL features.
After a [sync](../../glossary.md#sync), the features work with each [declarative plugin](../../glossary.md#declarative-plugin) of your build, local or published, because yours is a [self-describing build](../../glossary.md#self-describing-build).
This page has a description of each feature.
The keys and the commands differ from one editor to another.
They are in the Features section of each editor page:

- [IntelliJ IDEA](intellij.md#features)
- [VS Code](vscode.md#features)
- [Neovim](neovim.md#features)
- [Emacs](emacs.md#features)

A feature with editor tags after its name, such as <span class="xdl-tag xdl-tag--ok">IntelliJ IDEA</span>, works only in these editors.
The other features work in all the supported editors, with their editor packages.
For the limits of another setup, such as lsp-mode in Emacs, see the page of the editor.

Some features require an [initialization option](../xdl-lsp.md#init-options) of the server, and their description names it.
With the IntelliJ XDL plugin, IntelliJ IDEA turns on all these initialization options, except `eagerDiagnostics`.
For the other editors, see the page of each editor.

## Basics { #basics }

- **Diagnostics:** the editor validates each open file against its schemas, and marks the errors in the file.
  With the initialization option `eagerDiagnostics`, the editor also reports the errors of the configurations that are not open in the editor, in a [synced](../xdl-gradle-sync.md) build.
- **Completion:** in a block, the editor offers the properties that are not in the block yet, with their types.
  In a schema, it offers the names of the types.
- **Completion of class names** <span class="xdl-tag xdl-tag--ok">IntelliJ IDEA</span>: in a `ClassRef` value, IntelliJ IDEA also offers the classes of the project and of its libraries.
  An entry of the `reactions` list of a [plugin descriptor](../../gradle/plugins.md#the-descriptor) is such a value.
- **Hover:** on a property, the editor shows a tooltip with its qualified name, its type, its value and the [layer](../../language/defaults.md#layers) of the value.
  The tooltip ends with the doc comment of the property.
- **Go to definition:** on a property of a configuration, the editor opens the declaration of the property in its schema.
  On a [reaction](../../gradle/plugins.md#reactions) of a plugin descriptor, it opens the Java class.
  On a default of a binary plugin, it opens a copy of the default, under `.gradle/xdl/lsp/plugin-defaults/`.
- **Find references:** the editor lists the uses of a schema declaration, in the schemas, the configurations, the plugin descriptors and the doc comments.
- **Rename:** the editor renames a schema declaration and each of its uses, in every file of the workspace.
  It rejects the rename of a declaration of a read-only schema, such as the [bootstrap schema](../../gradle/builds.md#settings-structure).
- **Formatting:** the editor formats the document in the canonical format, as [`xdl-fmt`](../xdl-fmt.md#editors) does.
- **Indent as you type** <span class="xdl-tag xdl-tag--ok">IntelliJ IDEA</span> <span class="xdl-tag xdl-tag--ok">VS Code</span> <span class="xdl-tag xdl-tag--ok">Emacs</span>: the editor indents a new line when you press Enter.
  It also indents a line when you type `}` or `]` at its start.
- **Folding** <span class="xdl-tag xdl-tag--ok">IntelliJ IDEA</span> <span class="xdl-tag xdl-tag--ok">VS Code</span> <span class="xdl-tag xdl-tag--ok">Neovim</span>: you can fold each block of the document.
- **Colors:** with the initialization option `semanticTokens`, the editor colors each token of the file by its kind.
  IntelliJ IDEA and VS Code have no other colors for XDL files.
  Neovim and Emacs also color the files with tree-sitter.

## Search and structure { #structure }

- **The outline:** the editor lists the blocks and the properties of the document, as a tree.
- **Workspace symbols:** the editor finds a schema declaration by its name, in all the schemas of the workspace.
- **Type hierarchy:** in a schema, the editor shows the traits that a declaration has, and the declarations that have a trait.
- **The Visual editor** <span class="xdl-tag xdl-tag--ok">IntelliJ IDEA</span>: IntelliJ IDEA shows a configuration as a tree, with controls to edit the values.
  See [Visual editor](intellij.md#visual-editor).

## Where values come from { #where-values-come-from }

The value of a property comes from your file, or from a default of one of the layers.
With three features, the editor shows where the values come from.

### Inlay hints { #inlay-hints }

With the initialization options `inlayHints.*`, the editor shows hints in the text.
For example, it shows the [defaulted](../../language/basics.md#required-defaulted-optional) properties of a record, or the contributions to a composed property.
Each of the five classes of hints has its initialization option, such as `inlayHints.defaults`.
See [Initialization options](../xdl-lsp.md#init-options).

### Explain Value at Cursor { #explain-value }

Run *Explain Value at Cursor* on a property, and the editor opens an explanation of its value.
The explanation has the type of the property, and its value with the [provenance](../../language/evaluation.md#provenance) of each element.
It also has the contributions, in their order of composition.
For the file that contains the explanation, see [Commands](../xdl-lsp.md#commands).

- **The code lens of a property** <span class="xdl-tag xdl-tag--ok">IntelliJ IDEA</span> <span class="xdl-tag xdl-tag--ok">VS Code</span> <span class="xdl-tag xdl-tag--ok">Neovim</span>: with the initialization option `provenance.codeLens`, the editor shows it above each composed property.
  When you run it, the editor runs *Explain Value at Cursor* on the property.

### Show Effective Definition { #show-effective-definition }

Run *Show Effective Definition* in a configuration, and the editor opens its effective view.
The effective view is a `.xdl` file in the canonical format.
It contains the [effective definition](../../language/evaluation.md#effective-definition) of the configuration, defaults included.
For the files that contain the view, see [Commands](../xdl-lsp.md#commands).

- **Chips:** next to each value, the editor shows a chip with the provenance of the value.
- **Hover:** hover a value to read its provenance.
- **Go to definition:** on a value, the editor opens the file and the line where the value comes from.
  On a name, it opens the declaration of the name in its schema.
- **The code lens of the view** <span class="xdl-tag xdl-tag--ok">IntelliJ IDEA</span> <span class="xdl-tag xdl-tag--ok">VS Code</span> <span class="xdl-tag xdl-tag--ok">Neovim</span>: at the top of the view, the editor shows the name of the configuration.
  When you run this code lens, the editor opens the configuration.
  After you change the configuration, the editor marks the code lens as stale.
  Then, when you run the code lens, the editor updates the view.
- **The code lens of a configuration** <span class="xdl-tag xdl-tag--ok">IntelliJ IDEA</span> <span class="xdl-tag xdl-tag--ok">VS Code</span> <span class="xdl-tag xdl-tag--ok">Neovim</span>: with the initialization option `provenance.documentLens`, the editor shows it at the top of the configuration.
  When you run it, the editor runs *Show Effective Definition*.

## Code actions { #code-actions }

The editor lists the code actions in its menu of code actions.
With a quick fix, the editor corrects the problem of a diagnostic at the cursor.
With a refactor, the editor changes code that has no diagnostic.

### Write a configuration { #configuration-actions }

- **Replace with '&lt;name&gt;':** for a name that matches no declaration, the editor writes a close name in its place.
  The editor offers one quick fix for each close name.
- **Add missing '&lt;property&gt;':** for a required property that is not in the block, the editor adds the property, with a placeholder value.
- **Qualify as '&lt;qualified name&gt;':** for a block name that matches declarations of several packages, the editor writes the qualified name of one declaration.
- **Disambiguate as '&lt;branch&gt;':** an anonymous block can match several record branches of a [union type](../../language/types.md#unions).
  The editor writes the name of one branch before the `{`.

### Compose defaults { #defaults-actions }

- **Compose as '&lt;operation&gt;':** on a list literal or a map literal, the editor wraps the literal in an [operation](../../language/defaults.md#lists-maps).
  The operations are `append` and `prepend` for a list, and `put` for a map.
  For example, `tags ["a"]` becomes `tags { append ["a"] }`.
- **Set '&lt;property&gt;' to &lt;value&gt;:** for a [conflict](../../language/defaults.md#conflicts) of defaults, the editor writes one of the conflicting values in the configuration.
  The editor offers one quick fix for each value.
- **Own '&lt;property&gt;': reset here:** for a conflict on a list or a map, the editor writes a `reset` of the property in the configuration.
- **Flip 'append' to 'prepend':** for two `append` operations that conflict, the editor changes the `append` of the configuration to a `prepend`.
  For two `prepend` operations, the editor offers *Flip 'prepend' to 'append'*.
- **Convert to '{ reset [] }':** in the effective definition, a `[]` of the configuration has the elements of the defaults.
  The editor writes `{ reset [] }` in its place, so that the list is empty.
  For a map, it writes `{ reset [:] }`.
- **Remove redundant default:** two [rules](../../language/defaults.md#rules) of one contributor can have the same value for a property, at the same [specificity](../../language/defaults.md#specificity).
  The editor deletes the repeated value.

### Write a schema and a plugin { #plugin-actions }

- **Add import &lt;package&gt;:** for a name that another package declares, the editor adds the `import` of that package.
- **Remove duplicate import:** when the schema has the same `import` twice, the editor deletes the second `import`.
- **Add Reaction** <span class="xdl-tag xdl-tag--ok">IntelliJ IDEA</span> <span class="xdl-tag xdl-tag--ok">VS Code</span> <span class="xdl-tag xdl-tag--ok">Emacs</span>: on a declaration of a plugin schema, the editor writes a [reaction](../../gradle/plugins.md#reactions) class.
  The editor offers it on a root, an extension, a trait or a record.
  For `Foo` in the package `a.b` of `src/main/xdl`, the editor creates `src/main/java/a/b/FooReaction.java`.
  It also adds the class to the `reactions` list of the plugin descriptor, and opens the class at its `// TODO`.
  For a trait or a record, the editor offers *Add Reaction (Project)* and *Add Reaction (Settings)*, one for each context of the reaction.
- **Go to reaction:** when the reaction class of the declaration exists, the editor offers this refactor in place of *Add Reaction*.
  With it, the editor opens the class.
