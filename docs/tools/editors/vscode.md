---
description: "How to install the VS Code XDL extension from its .vsix file, configure it, and use the XDL features in VS Code."
---

# VS Code

With the VS Code XDL extension, VS Code starts the [language server](../xdl-lsp.md) `xdl-lsp`.
The server provides most of the features.
With the extension, VS Code adds or removes line comments, with `Cmd+/` or `Ctrl+/`.
The extension also has two commands in the Command Palette, *XDL: Explain Value at Cursor* and *XDL: Show Effective Definition*.
For a description of the two commands, see [Where values come from](features.md#where-values-come-from).
The extension is a GitHub release of gradle/xdl, and not on the Visual Studio Marketplace, so you install it from its `.vsix` file.

!!! info "Requirements"

    - VS Code 1.85 or later.

## Install the extension { #install }

1. Download `xdl-vscode-<version>.vsix` from the newest release of the VS Code XDL extension:

    [Download the VS Code XDL extension](https://github.com/gradle/xdl/releases?q=VS+Code+extension&expanded=true){ .md-button .md-button--primary .xdl-download }

2. In VS Code, run *Extensions: Install from VSIX…* from the Command Palette, and pick the file.
3. Open a `.xdl` file, such as `app/build.gradle.xdl` of the [starter build](../../get-started/new-builds.md#starter-build).
   Add a syntax error, and VS Code underlines it in red within a second.
   Hover a property.
   VS Code shows a tooltip with the qualified name, the type and the value of the property.

To run the extension from its source instead, go to `editors/code/` in a clone of [gradle/xdl](https://github.com/gradle/xdl), and run these commands:

```bash title="Terminal"
npm install
code --extensionDevelopmentPath="$(pwd)"
```

VS Code opens a second window, with the extension active.

## The language server { #language-server }

In a trusted workspace, VS Code starts the language server of the build's Gradle installation.
It searches for `gradlew` in the first folder of the workspace and above it.
Then it runs `./gradlew --quiet --print-tools-path` there.
Open the folder of the build, not only one of its files, because VS Code runs no wrapper in a window with no folder.
Outside a Gradle build, VS Code starts `xdl-lsp` from its `PATH`.
The full order is in [How editors find the language server](../xdl-lsp.md#find-the-language-server).

While the wrapper runs, VS Code shows `XDL: asking the Gradle of <dir> for its tools` in the status bar.
On the first run, the wrapper can download the Gradle distribution of the build, which can take minutes.
In the Output panel, under `xdl-lsp`, VS Code writes which server it started.
When the build's Gradle provided no server, it also writes why.

To run another server, set `xdl.serverPath` to the absolute path of its launcher.

The server also formats the files.
See [In an editor](../xdl-fmt.md#editors).

## Features { #features }

For a description of each feature, see [Editor features](features.md).
In VS Code, you use the features in this way, with the default keys of macOS:

| Feature | In VS Code |
| --- | --- |
| Diagnostics | VS Code underlines the errors, and lists them in the Problems view (`Shift+Cmd+M`). |
| Completion | VS Code offers it as you type. To open it, press `Ctrl+Space`. |
| Hover | Hover with the mouse, or press `Cmd+K Cmd+I`. |
| Go to definition | *Go to Definition* (`F12`), or `Cmd`+click. |
| Find references | *Go to References* (`Shift+F12`), or *Find All References* (`Shift+Option+F12`) for the References view. |
| Rename | *Rename Symbol* (`F2`). |
| The outline | The Outline view, the breadcrumbs, or *Go to Symbol in Editor* (`Shift+Cmd+O`). |
| Formatting | *Format Document* (`Shift+Option+F`). |
| Workspace symbols | *Go to Symbol in Workspace* (`Cmd+T`). |
| Type hierarchy | *Show Type Hierarchy*, in the context menu of a declaration. |
| Folding | The arrows in the gutter, or *Fold* (`Option+Cmd+[`) and *Unfold* (`Option+Cmd+]`). |
| Indent as you type | VS Code indents the line as you type. |
| Code actions | The light bulb, or *Quick Fix* (`Cmd+.`). |
| Code lenses | Click the code lens. |
| Inlay hints | VS Code shows them. See [Configure](#configure). |
| Explain values | *XDL: Explain Value at Cursor* and *XDL: Show Effective Definition*, in the Command Palette, or the code lenses of `xdl.provenance.codeLens` and `xdl.provenance.documentLens`. |

## Configure { #configure }

The settings are in the Settings editor, under Extensions | XDL, or in `settings.json`.
Except `xdl.serverPath`, each setting is an [initialization option](../xdl-lsp.md#init-options) of the language server, with the prefix `xdl.`:

- `xdl.semanticTokens` and `xdl.eagerDiagnostics`;
- the five classes of inlay hints, `xdl.inlayHints.defaults`, `xdl.inlayHints.refinements`, `xdl.inlayHints.branches`, `xdl.inlayHints.extensions` and `xdl.inlayHints.composition`;
- `xdl.inlayHints.preserveLocations` and `xdl.inlayHints.tooltipFormat`;
- `xdl.provenance.codeLens` and `xdl.provenance.documentLens`.

Two settings have other defaults than the server:

- `xdl.inlayHints.preserveLocations` is `true`, because VS Code uses the `location` of a part of a hint.
- `xdl.inlayHints.tooltipFormat` is `"markdown"`, because VS Code renders the Markdown of a tooltip.

After you change an `xdl.*` setting, run *Developer: Reload Window* from the Command Palette, because VS Code reads the settings when it loads the extension.

VS Code shows the inlay hints when `editor.inlayHints.enabled` is `on`, its default, or `onUnlessPressed`.

## Troubleshooting { #troubleshooting }

- **VS Code finds no language server.**
  VS Code shows the error `No xdl-lsp language server found`.
  The reason is in the Output panel, under `xdl-lsp`.
  Use a Gradle version that includes XDL for the build, put `xdl-lsp` on `PATH`, or set `xdl.serverPath`.
- **The server does not start, with `ENOENT` in the message.**
  The program that the message names does not exist.
  When it comes from `xdl.serverPath`, correct the setting.
- **VS Code does not load the extension.**
  Open Help | Toggle Developer Tools, then its Console.
  When you open an XDL file, VS Code writes `[xdl-lsp] activating`, then `[xdl-lsp] launching server: …`.
  Without the first line, VS Code did not load the extension.
- **The server sends no diagnostics.**
  The [log of the language server](../xdl-lsp.md#language-server-log), with its errors at startup, is in the Output panel, under `xdl-lsp`.
