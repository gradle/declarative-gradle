---
description: "How to install the IntelliJ XDL plugin in IntelliJ IDEA or Android Studio, import a build, and use the XDL features of the IDE."
---

# IntelliJ IDEA

On this page, the IDE is IntelliJ IDEA or Android Studio.
The IDE runs `xdl-lsp` with LSP4IJ, a third-party plugin on JetBrains Marketplace.
With the IntelliJ XDL plugin, the IDE sets up the [language server](../xdl-lsp.md) for you.
It finds the server, and registers the file types, the [initialization options](../xdl-lsp.md#init-options) and the actions.
The plugin depends on LSP4IJ.
It is a GitHub release of gradle/xdl, and not on JetBrains Marketplace, so you install it from its `.zip` file.

![IntelliJ IDEA with the project file of the gateway of Acme Store, the sample build, in the text editor](../../assets/editors/intellij/text-editor.png){ loading=lazy }

!!! info "Requirements"

    - IntelliJ IDEA 2026.2 or later, or Android Studio Rabbit 2026.2 or later;
    - LSP4IJ, which the IDE offers to install with the IntelliJ XDL plugin.

## Install the plugin { #install }

1. Download `xdl-intellij-<version>.zip` from the newest release of the IntelliJ XDL plugin:

    [Download the IntelliJ XDL plugin](https://github.com/gradle/xdl/releases?q=IntelliJ+plugin&expanded=true){ .md-button .md-button--primary .xdl-download }

2. In Settings | Plugins, open the gear menu, choose *Install Plugin from Disk…*, and pick the `.zip` file.
   The IntelliJ XDL plugin requires LSP4IJ, so the IDE offers to install LSP4IJ from JetBrains Marketplace.
   Accept.
   When LSP4IJ is already installed, the IDE asks nothing.
3. Restart the IDE when it asks.
4. Open a `.xdl` file, such as `app/build.gradle.xdl` of the [starter build](../../get-started/new-builds.md#starter-build).
   Add a syntax error, such as a missing closing brace.
   The IDE underlines it in red within a second.
   Hover a property.
   The IDE shows a tooltip with the qualified name, the type and the value of the property.

To update the plugin, install the newer `.zip` file in the same way.
Each release has a new version, so the IDE installs it as an update.

## Import a build { #import }

When a build has only XDL build files, the IDE opens it as a plain folder, not as a Gradle build.
Add an empty `settings.gradle` file next to `settings.gradle.xdl`, so that the IDE imports the build as a Gradle build.
With both files, Gradle uses `settings.gradle.xdl`, and reports a warning in its problems report.

## Language server { #language-server }

In a trusted Gradle project, the IDE starts the language server of the build's Gradle installation.
It searches for `tools/` in the Gradle installation of the linked Gradle project.
When the IDE has no Gradle installation for this project, it runs `./gradlew --quiet --print-tools-path`.
During this first run, `./gradlew` can download the Gradle distribution of the build.
The IDE starts the server when the run ends, after 10 minutes at most.
Outside a Gradle build, or when the build's Gradle has no XDL tools, the IDE starts the server bundled in the IntelliJ XDL plugin.
The full order is in [How editors find the language server](../xdl-lsp.md#find-the-language-server).

Each server runs on the Java runtime of the IDE, so you need no JDK, no `PATH` entry and no server definition.
To run another server, such as a server that you built from gradle/xdl, name its program in Settings | Advanced Settings | XDL | *Language server program*.

## Features { #features }

For a description of each feature, see [Editor features](features.md).
In the IDE, you use the features in this way, with the default keys:

| Feature | In the IDE |
| --- | --- |
| Diagnostics | The IDE underlines the errors. |
| Completion | The IDE offers it as you type. To open it, use *Basic* (<kbd>⌃</kbd><kbd>Space</kbd> on Mac, <kbd>Ctrl</kbd><kbd>Space</kbd> on PC). |
| Hover | Hover with the mouse, or *Quick Documentation* (<kbd>F1</kbd> on Mac, <kbd>Ctrl</kbd><kbd>Q</kbd> on PC). |
| Go to definition | *Go to Declaration or Usages* (<kbd>⌘</kbd><kbd>B</kbd> on Mac, <kbd>Ctrl</kbd><kbd>B</kbd> on PC), or <kbd>⌘</kbd>+click on Mac, <kbd>Ctrl</kbd>+click on PC. |
| Find references | *Find Usages* (<kbd>⌥</kbd><kbd>F7</kbd> on Mac, <kbd>Alt</kbd><kbd>F7</kbd> on PC). |
| Rename | *Rename* (<kbd>⇧</kbd><kbd>F6</kbd> on Mac, <kbd>Shift</kbd><kbd>F6</kbd> on PC), in a dialog of LSP4IJ. |
| The outline | *File Structure* (<kbd>⌘</kbd><kbd>F12</kbd> on Mac, <kbd>Ctrl</kbd><kbd>F12</kbd> on PC), or the breadcrumbs. |
| Formatting | *Reformat Code* (<kbd>⌥</kbd><kbd>⌘</kbd><kbd>L</kbd> on Mac, <kbd>Ctrl</kbd><kbd>Alt</kbd><kbd>L</kbd> on PC). |
| Workspace symbols | *Go to Symbol* (<kbd>⌥</kbd><kbd>⌘</kbd><kbd>O</kbd> on Mac, <kbd>Ctrl</kbd><kbd>Alt</kbd><kbd>Shift</kbd><kbd>N</kbd> on PC). |
| Type hierarchy | *Type Hierarchy* (<kbd>⌃</kbd><kbd>H</kbd> on Mac, <kbd>Ctrl</kbd><kbd>H</kbd> on PC), in a schema. |
| Folding | The arrows in the gutter, or *Collapse All* (<kbd>⇧</kbd><kbd>⌘</kbd><kbd>-</kbd> on Mac, <kbd>Ctrl</kbd><kbd>Shift</kbd><kbd>-</kbd> on PC) and *Expand All* (<kbd>⇧</kbd><kbd>⌘</kbd><kbd>=</kbd> on Mac, <kbd>Ctrl</kbd><kbd>Shift</kbd><kbd>=</kbd> on PC). |
| Indent as you type | The IDE indents the line as you type. |
| Code actions | *Show Context Actions* (<kbd>⌥</kbd><kbd>↩</kbd> on Mac, <kbd>Alt</kbd><kbd>Enter</kbd> on PC), or the light bulb. |
| Code lenses | The IDE shows them as Code Vision items, above their lines. Click an item to run it. |
| Inlay hints | The IDE shows them, with the initialization options of the plugin. |
| Explain values | *Explain Value at Cursor* and *Show Effective Definition*, in the Tools \| XDL menu and in the context menu of an `.xdl` file. You can also click their code lenses. |

## Visual editor { #visual-editor }

In the Visual editor, the IDE shows the definition of an `.xdl` file as a tree, with a control for each value.
For each edit, the IDE uses the [edit planner](../../glossary.md#edit-planner) of the language server.

![IntelliJ IDEA with the same project file in the Text and Visual Editor layout, the text on the left and the Visual editor on the right](../../assets/editors/intellij/visual-editor.png){ loading=lazy }

The editor of an `.xdl` file has three layouts, *Text*, *Text and Visual Editor* and *Visual Editor*.
The IDE opens a file in the *Text* layout.
To show the Visual editor, choose Tools | XDL | *Open in Visual Editor* (<kbd>⌥</kbd><kbd>⇧</kbd><kbd>V</kbd> on Mac, <kbd>Alt</kbd><kbd>Shift</kbd><kbd>V</kbd> on PC), or switch the layout in the toolbar of the editor.

- **Controls:** the control of a value fits the type of its property, such as a checkbox, a text field or a list of choices.
  With the `+` button of a block, a list or a map, you add a property, an element or an entry.
- **An edit that replaces text:** some edits replace a part of the file, such as a switch to another root, or a preset that you apply.
  The IDE shows the change of such an edit first, and applies it only when you choose *Apply*.

## IntelliJ XDL plugin { #intellij-xdl-plugin }

- **File types:** XDLS and XDL, each with its icon.
  The IDE shows a `*.gradle.xdl` file with the Gradle icon.
  When another file type, such as Text, has a `*.xdl` pattern in Settings | Editor | File Types, the IDE uses that file type instead.
- **The Visual editor:** the IDE shows an `.xdl` file as a tree, with controls to edit the file.
  See [Visual editor](#visual-editor).
- **Completion of class names:** in a `ClassRef` value, the IDE completes the names of the classes of the project and of its libraries.
  An entry of the `reactions` list of a [plugin descriptor](../../gradle/plugins.md#the-descriptor) is such a value.
  This completion requires the language server of a Gradle installation, and the Java plugin of the IDE.
- **Completion on `:`:** when you type `:` where a symbol starts, such as after a property name, the IDE opens the completion at once.
- **Comments:** with *Comment with Line Comment* (<kbd>⌘</kbd><kbd>/</kbd> on Mac, <kbd>Ctrl</kbd><kbd>/</kbd> on PC), the IDE adds or removes `//` on the selected lines.
  When you press Enter in a `//` comment, the IDE continues the comment.

## Initialization options { #options }

The [initialization options](../xdl-lsp.md#init-options) are in the *Initialization Options* field of the *Configuration* tab, under Settings | Languages & Frameworks | Language Servers | XDL Language Server.
The IDE fills in the field with these values.
With them, the language server turns on more features than with its defaults:

```json title="Initialization options"
{
  "semanticTokens": true,
  "eagerDiagnostics": false,
  "classRefCompletion": true,
  "editorModelChanged": true,
  "inlayHints": {
    "defaults": true,
    "branches": true,
    "refinements": true,
    "extensions": true,
    "composition": true,
    "preserveLocations": false,
    "tooltipFormat": "plaintext"
  },
  "provenance": {
    "codeLens": true,
    "documentLens": true
  }
}
```

- With `classRefCompletion`, the server returns the class names for completion.
  With `editorModelChanged`, the IDE refreshes the Visual editor after a change to another file.
- Keep `inlayHints.preserveLocations` at `false`, because with `true` you cannot click a part of a hint.
- When the JSON is not valid, the IDE starts the server with these values, and writes a warning in `idea.log`.

The colors of the semantic tokens come from Settings | Editor | Color Scheme | Language Defaults.
The IDE shows the inlay hints only when they are on under Settings | Editor | Inlay Hints.
The server joins the defaults of a record with commas, on one line.
The IDE shows a code lens as a Code Vision item.
If the IDE shows no code lens, turn on Code Vision under Settings | Editor | Inlay Hints.

With `tooltipFormat` at `plaintext`, the IDE shows the Markdown of a tooltip without rendering it.
The IDE does not render all the Markdown of a tooltip well.
To try it, set `"tooltipFormat": "markdown"`, restart the server and hover a hint.
If the tooltip is empty, go back to `plaintext`.

### Restart the language server { #restart }

The IDE does not restart the language server when you change the initialization options.
Restart it after a change of the initialization options, of the server program, or of the build's Gradle version:

1. Open the Language Servers tool window, with View | Tool Windows | Language Servers.
2. Under *LSP Consoles*, right-click the process of the server, such as `started pid:1234`, and choose *Stop*.
3. Right-click it again, and choose *Restart*.
   The IDE offers *Restart* only for a stopped server.

## Alternative: a hand-registered language server { #manual }

Without the IntelliJ XDL plugin, you can register a language server of your choice in LSP4IJ, for example a server that you built from gradle/xdl.
This server does not come from the build's Gradle installation.

1. Install LSP4IJ.
   In Settings | Plugins | Marketplace, search for LSP4IJ, click *Install*, and restart the IDE.
2. Register `xdl-lsp` as a language server.
   In Settings | Languages & Frameworks | Language Servers, click `+`, then fill in these fields:

    | Field | Value |
    | --- | --- |
    | *Name* | `xdl-lsp` |
    | *Command* | `xdl-lsp`, or the absolute path of its launcher when it is not on the `PATH` of the IDE. |
    | *Mappings* \| *File name patterns* | `*.xdls` with the language ID `xdls`, and `*.xdl` with the language ID `xdl`. |

    The IDE starts the server the next time that you open a matching file.
    The launcher requires a Java runtime 17 or later, from `JAVA_HOME` or from the `PATH` of the IDE.

3. Open a `.xdls` or `.xdl` file, and make sure that the server works, as in [Install the plugin](#install).
4. Put the initialization options as JSON in the *Initialization Options* field of the *Configuration* tab of the server.
   Then [restart the server](#restart).
   These initialization options fit the IDE:

    ```json title="Initialization options"
    {
      "semanticTokens": true,
      "inlayHints": {
        "defaults": true,
        "branches": true,
        "refinements": true,
        "extensions": true,
        "tooltipFormat": "plaintext"
      },
      "provenance": {
        "documentLens": true
      }
    }
    ```

    - With `semanticTokens`, the server provides the colors, because the IDE has no other coloring for XDL files.
    - With `inlayHints`, the server returns four of the five classes of hints.
      Add `"composition": true` for the fifth.
    - With `provenance.documentLens`, the server adds a *Show Effective Definition* code lens at the top of each `.xdl` file.
      The IDE cannot run a command of a hand-registered server by name, from Find Action or from a key.
      With a hand-registered server, this code lens is the only way to run [*Show Effective Definition*](features.md#show-effective-definition).
    - With `provenance.codeLens`, the server adds a code lens above each composed property that you write in the file.
      With this code lens, you run *Explain Value at Cursor* on the property.

## Troubleshooting { #troubleshooting }

- **The language server does not start.**
  In the Language Servers tool window, under *LSP Consoles*, select the process of the server.
  The error is in its *Traces* tab, and the [log of the language server](../xdl-lsp.md#language-server-log) is in its *Logs* tab.
- **The IDE starts the wrong server.**
  In `idea.log`, the IDE writes the command of the server on a line that starts with `xdl-lsp command:`.
  The next line starts with `xdl-lsp source:`, and names the step where the IDE found the server.
  `BUNDLED` means that the IDE found no server in the build's Gradle installation.
  The reason is in the lines before it.
- **A hand-registered server does not start.**
  The usual cause is that `xdl-lsp` is not on the `PATH` that the IDE inherited.
  Put the absolute path of the launcher in the *Command* field.
- **A file has no diagnostics.**
  In the *Debug* tab of the server's settings, set *Trace* to `messages`.
  Open the file again, and read the *Traces* tab under *LSP Consoles*.
  When no `publishDiagnostics` follows the `didOpen`, make sure that the name of the file matches a mapping.
  The IDE sends no other file to the server.
