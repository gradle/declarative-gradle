---
description: "xdl-lsp, the language server of XDL: how an editor finds it, how it finds the schemas of a build, and its initialization options."
---

# xdl-lsp

`xdl-lsp` is the language server of XDL, and provides most of the XDL support of each editor, such as completion and diagnostics.
Each editor requires its editor package: [IntelliJ IDEA](editors/intellij.md), [VS Code](editors/vscode.md), [Neovim](editors/neovim.md) or [Emacs](editors/emacs.md).
With this package, the editor starts the server.
In a trusted build whose Gradle version includes XDL, the editor starts the server of the build's Gradle installation by default.
You install no server for such a build.

## Language server and editors { #language-server-and-editors }

The language server serves `.xdls` schemas and `.xdl` configurations.
It uses LSP over standard input and output.
The server provides these features:

- diagnostics;
- completion, hover, go to definition, find references and rename;
- the type hierarchy of a schema declaration;
- the outline of a document, the symbols of the workspace, and folding;
- quick fixes and formatting;
- semantic tokens, inlay hints and code lenses.

See [Editor features](editors/features.md) for what each feature does, and in which editors.
With its package, each editor starts the server, and maps the two file types.
Any other LSP client can use the server too.
From the command line, [`xdl-lsp-client`](xdl-lsp-client.md) validates files and prints the answers of the server as JSON.
It connects to the server of the workspace, and starts a server when none listens.

`.xdls` is the file extension of the [schema language](../language/basics.md#two-languages), and `.xdl` is the file extension of the [configuration language](../language/basics.md#two-languages).
Each editor maps these two extensions to the language IDs `xdls` and `xdl`.
The Gradle files `settings.gradle.xdl` and `build.gradle.xdl` end in `.xdl`, so each editor maps them to `xdl` too.

The IntelliJ XDL plugin and the VS Code XDL extension are [GitHub releases of gradle/xdl](https://github.com/gradle/xdl/releases).
The Neovim and Emacs packages are in the [gradle/xdl](https://github.com/gradle/xdl) repository, under `editors/`.

## How editors find the language server { #find-the-language-server }

Each editor follows these steps in order, and starts the first server that it finds:

1. **The server path setting.** When you set it, the editor starts that program, and skips the other steps.
   Use it to run a server that you built from gradle/xdl.
2. **The build's Gradle installation.** The editor runs `./gradlew --quiet --print-tools-path` in the build, and starts `bin/xdl-lsp` from the printed folder.
   The server and the build then use the same version of XDL.
   It runs the wrapper once for each `distributionUrl` in a session, and keeps the answer.
   IntelliJ IDEA first looks for `tools/` in the Gradle installation of the linked Gradle project.
   It runs the wrapper only when IntelliJ IDEA has no Gradle installation for this project.
   An editor runs the wrapper only in a build that you trust.
   See [Trust](#trust).
3. **The fallback.** VS Code, Neovim and Emacs start `xdl-lsp` from `PATH`.
   IntelliJ IDEA starts the server bundled in the IntelliJ XDL plugin.

When the editor finds no server in these steps, it shows an error that names the three ways to get a server.

| Editor | Server path setting | Trust setting |
| --- | --- | --- |
| IntelliJ IDEA | Settings \| Advanced Settings \| XDL \| *Language server program*, with the ID `xdl.server.path`. | The trust of the project. |
| VS Code | `xdl.serverPath`. | The trust of the workspace. |
| Neovim | `vim.g.xdl_lsp_cmd`: the program, or a list of the program and its arguments. | `vim.g.xdl_lsp_gradlew`: `"ask"` (the default), `"always"` or `"never"`. |
| Emacs | `xdl-lsp-program`: the program, or a list of the program and its arguments. | `xdl-lsp-gradlew`: `ask` (the default), `always` or `never`. |

Neovim and Emacs start one server for each project root directory, and look for the wrapper from that directory up.
To make the folder of a build the project root directory in Emacs, see [Project root directory](editors/emacs.md#project-root-directory).

Outside a Gradle build, VS Code, Neovim and Emacs start the program of the server path setting, or else `xdl-lsp` from `PATH`.
For example, use the `bin/` folder of the [tools of a Gradle installation](distribution.md).
IntelliJ IDEA looks for no server on `PATH`.
Without the server path setting, it starts the server bundled in the IntelliJ XDL plugin.

### Restart after a change of Gradle version { #restart }

An editor finds the language server when it starts the server.
It does not restart a running server when the wrapper changes.
After you change the Gradle version of the build, restart the server in your editor:

- **IntelliJ IDEA:** stop the server, then restart it, with the steps in [IntelliJ IDEA](editors/intellij.md#restart).
- **VS Code:** run *Developer: Reload Window*.
- **Neovim:** run `:lsp stop xdl-lsp`, then `:e` in the buffer.
- **Emacs:** run `M-x eglot-shutdown`, then `M-x revert-buffer` in a buffer of the build.

Neovim with `:LspRestart`, and Emacs with `M-x eglot-reconnect`, start the same program again, and not the new server.

### Trust { #trust }

The wrapper, and the distribution that its `distributionUrl` names, are code that the authors of the repository choose.
An editor runs the wrapper only in a build that you trust.
Without that trust, the editor skips step 2, the build's Gradle installation.

- IntelliJ IDEA runs the wrapper only in a trusted project.
  In an untrusted project, it also skips the Gradle installation of the linked project, and starts the language server bundled in the IntelliJ XDL plugin.
- VS Code runs the wrapper only in a trusted workspace.
  In an untrusted workspace, it reads `xdl.serverPath` from your user settings only, and not from the settings of the workspace.
- Neovim and Emacs ask you once for each wrapper location, and keep your answer.
  With the trust setting at `always` or `never`, they do not ask.
  Emacs runs a wrapper whose location is in `trusted-content`, and asks no question.
- Neovim keeps the answers in `xdl/gradlew-answers.json`, under `stdpath("state")`.
  Emacs keeps them in the file of `xdl-lsp-gradlew-answers-file`, by default `xdl-lsp-gradlew.eld` under `user-emacs-directory`.
  To change an answer, delete its entry from the file.
  A question that you dismiss counts as a no for the session only.

### Newer editor packages { #skew }

The editor packages and Gradle have separate releases, so a package can be newer than the language server of a build.
IntelliJ IDEA checks which features the server announces.
When a feature is missing, IntelliJ IDEA shows which server runs, which Gradle version the build uses, and what to do.
It also reports a server that is newer than the IntelliJ XDL plugin, and asks you to update the plugin.
VS Code, Neovim and Emacs use only the features that each version of the language server provides.

## How the language server finds your schemas { #schema-discovery }

The language server serves each file from a [schema universe](xdl-gradle-sync.md#what-it-does), a set of schemas that a group of files resolves against.

### Without a sync

With no sync, the language server uses one universe for the workspace.
Its schemas are the `.xdls` files that git lists in each workspace folder, tracked or untracked, but not ignored.
Outside a git work tree, or when git fails, the schemas are the `.xdls` files under the folder.
In this case, the server skips the folders `.git`, `.gradle`, `build`, `node_modules`, `out` and `target`.
In both cases, it skips the copies of schemas under a `META-INF/xdl` folder.
The server evaluates each `.xdl` file against this universe.

### After a sync

Run [xdl-gradle-sync](xdl-gradle-sync.md) on the folder that your editor opens as its workspace folder.
Then the language server uses the universes of the build:

- The `settings.gradle.xdl` and `build.gradle.xdl` files of a build resolve against the build-scripts universe of that build.
  In a composite build, each build has a separate build-scripts universe.
- The schemas in `src/main/xdl` of a plugin project resolve against the plugin-sources universe of the project.
  When you add a schema to this folder, the server includes it in the universe with no new sync.
- The server serves a schema of another build of the workspace from its source file.
  With go to definition, the editor opens that file, and with a rename, the server changes all the files that use the schema.
- The server refuses to rename a schema that is read-only in the manifest, such as the [bootstrap schema](../gradle/builds.md#settings-structure).

The server loads a new manifest automatically.
It watches the `.gradle/xdl/lsp` folder of each workspace folder, and also reads it every 5 seconds.
It also loads the manifest again when the editor reports a change to it, and on the `xdl.refreshSchemas` command.
Without a manifest, the server serves the universe of the workspace.
It skips a universe file that it cannot read, or that a sync of another version wrote, and writes a warning in its [log](#language-server-log).
The editor then also shows a notification:

``` { .text .xdl-message title="Notification" }
xdl: N schema universe(s) under … failed to load — re-run xdl-gradle-sync (or upgrade the LSP for a newer format)
```

## Initialization options { #init-options }

Some features of the language server are off by default.
The editor turns them on with the initialization options of LSP, a JSON object that it sends when it starts the server.
The server reads them only when it starts, so restart the server after a change.
For where to set them, see the page of each editor:

- **IntelliJ IDEA:** the [Initialization Options](editors/intellij.md#options) field, which IntelliJ IDEA fills in.
- **VS Code:** the [`xdl.*` settings](editors/vscode.md#configure).
- **Neovim:** the table [`vim.g.xdl_lsp_init_options`](editors/neovim.md#options).
- **Emacs:** a [method of eglot, or the registration of lsp-mode](editors/emacs.md#options).

These features work with no initialization option:

- For a [poisoned cell](../language/defaults.md#conflicts), the server publishes a diagnostic with a code, and with each contribution as related information.
- The quick fixes of a poison are in the usual menu of code actions.
  With them, the server writes `reset`, sets the value, or swaps `append` and `prepend`.
- When it evaluates a build file, the server writes each default that a binary plugin contributes as a file under `.gradle/xdl/lsp/plugin-defaults/`.
  With go to definition on such a default, the editor opens this file.
  The server neither edits nor evaluates these files.

| Initialization option | Default | Effect |
| --- | --- | --- |
| `semanticTokens` | `false` | The server serves semantic tokens, and the editor colors the files with them. IntelliJ IDEA and VS Code have no other coloring for XDL files. Neovim and Emacs color the files with tree-sitter. |
| `eagerDiagnostics` | `false` | At each rebuild of a synced universe, the server also evaluates its configurations that are not open in the editor, and publishes their diagnostics. On a large build, it does more work. |
| `inlayHints.defaults` | `false` | At the `}` of a record, a hint lists the [defaulted](../language/basics.md#required-defaulted-optional) properties that you do not write in the configuration. |
| `inlayHints.branches` | `false` | After the `{` of an anonymous record at a union type, a hint names the branch that the server chose. |
| `inlayHints.refinements` | `false` | After each value of a refinement type, the editor shows its constraint in a hint, such as `in 1..65535`. |
| `inlayHints.extensions` | `false` | At the `}` of a record, a hint lists the extensions that you can activate in the record. |
| `inlayHints.composition` | `false` | After a composed property that you write in the configuration, a hint lists its contributions, its removals and its poisons. |
| `inlayHints.preserveLocations` | `false` | When you click a part of a hint, the editor uses its `location`, as LSP 3.17 defines it, and not a command of the server. VS Code turns it on. In IntelliJ IDEA, keep it off, because with `true` you cannot click a part of a hint. |
| `inlayHints.tooltipFormat` | `plaintext` | With `markdown`, the server sends the tooltips of the parts of a hint as Markdown. Any other value is `plaintext`. |
| `provenance.codeLens` | `false` | Above each composed property that you write in the configuration, you can run [*Explain Value at Cursor*](editors/features.md#explain-value) from a code lens. |
| `provenance.documentLens` | `false` | At the top of each configuration, you can run [*Show Effective Definition*](editors/features.md#show-effective-definition) from a code lens. |
| `suppressReadOnlySchemaDiagnostics` | `true` | The server publishes no diagnostics for the read-only schemas of a manifest. It still reports an error of these schemas on each configuration that is not valid because of the error. |

The server also provides the hints of `inlayHints.branches` and `inlayHints.refinements` in the rule bodies of a `defaults [ … ]` list.
When all the classes of hints are off, the server does not offer inlay hints, so it does no work for them.

Two more initialization options are for the IntelliJ XDL plugin, and IntelliJ IDEA turns them on.
With `classRefCompletion`, the server completes the class names of a `ClassRef` value.
Only the server of a Gradle distribution reads this initialization option.
With `editorModelChanged`, IntelliJ IDEA refreshes the Visual editor of the plugin after a change to another file.
The server of a Gradle distribution and the server bundled in the plugin both read it.

Use this JSON to turn on all the classes of hints and both code lenses.
The settings of VS Code, the table of Neovim and the lists of Emacs have the same shape:

```json title="Initialization options"
{
  "semanticTokens": true,
  "eagerDiagnostics": true,
  "inlayHints": {
    "defaults": true,
    "refinements": true,
    "branches": true,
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

The editor shows the inlay hints only when its setting for inlay hints is on:

- **IntelliJ IDEA:** Settings | Editor | Inlay Hints.
- **VS Code:** the setting `editor.inlayHints.enabled`.
- **Neovim:** `vim.lsp.inlay_hint.enable`.
- **Emacs:** with eglot, Emacs turns on `eglot-inlay-hints-mode` automatically.
  With lsp-mode, turn on `lsp-inlay-hint-enable`.

## Commands { #commands }

The language server has two commands, which an editor runs with `workspace/executeCommand`:

- With `xdl.explainValue`, *Explain Value at Cursor*, the server explains the value of the property at a position.
  Its arguments are the URI, then the line and the character, both counted from zero.
- With `xdl.showEffectiveDefinition`, *Show Effective Definition*, the server builds the [effective definition](../language/evaluation.md#effective-definition) of a document.
  Its argument is the URI.

For what you see in the editor, see [Where values are set](editors/features.md#where-values-are-set).
For each command, the server or the editor writes the output to a file under `.gradle/xdl/lsp/`.
This folder is in the synced build that contains the document, or else in the workspace folder of the document.
Then the server sends `window/showDocument`, and the editor opens the file.

- For *Explain Value at Cursor*, the server writes the explanation to `explain/<file name>.<property>.txt`, such as `explain/build.gradle.xdl.tags.txt`.
- For *Show Effective Definition*, the effective view is `effective/<stem>.effective.xdl`, such as `effective/build.effective.xdl`.
  Next to it, the server writes `<stem>.effective.json`, with the [provenance](../language/evaluation.md#provenance) of each value in the view.

When the editor can create files, the server sends the text of the view to the editor, and writes only the provenance file.
The editor opens the view as an unsaved buffer, and writes the file when you save it.

## Log file of the language server { #language-server-log }

The language server sends its log to the editor, as LSP `window/logMessage` messages.
Each editor shows these messages in a different place, and in some editors they are hard to find.
The server can also write its log to a file, with a command-line option or an environment variable:

```shell title="Terminal"
xdl-lsp --log-file /tmp/xdl-lsp.log     # flag (takes precedence), or:
XDL_LSP_LOG_FILE=/tmp/xdl-lsp.log xdl-lsp
```

When you set both, the server uses the command-line option, and ignores the environment variable.
With a `--log-file` that has no value or a blank value, the server writes no log file, and ignores the variable.
Set one of them where your editor starts the server, in the command or in its environment.
In VS Code and IntelliJ IDEA, the value of the server path setting is a program with no arguments.
There, set the variable in the environment of the editor, or point the setting to a script that adds the command-line option.
The server creates the parent folders of the file.
It appends to the file across restarts.
It writes each line at once, so `tail -f` follows the file.
The first line contains the process ID of the server.
When the server cannot open the file, it prints one line on standard error, and starts with no log file.

Each line is `<timestamp> <INFO|WARN> <message>`, in local time.
The next lines of a message are indented.
The messages that the server sends for the editor to show are in the file too, after `showMessage: `.
These three lines are useful for troubleshooting:

- `init: …` lists the initialization options that the server read.
- `workspace: scanned …` contains the number of schemas that the server found without a sync.
- `multiverse: no manifest under <dir>` names the folder to sync, which must be the workspace folder.

After an `xdl-gradle-sync sync`, look for lines like these:

``` { .text .xdl-output title="Output" }
2026-08-22T10:13:55.078 INFO manifest-watch: watching /path/to/build/.gradle/xdl/lsp
2026-08-22T10:14:07.311 INFO manifest-watch: manifest change under /path/to/build/.gradle/xdl/lsp — reloading universes
2026-08-22T10:14:07.402 INFO multiverse: multiverse-v7.manifest → 2 universe(s) under /path/to/build
      · build-scripts 'root build scripts': 1 selector(s), 5 member(s), pluginDefaults=[com.example.alpha]
      · plugin-sources ':build-logic schemas': 1 selector(s), 1 member(s)
```

- The server writes the `manifest-watch:` lines as it watches the manifest.
  The server writes the `watching` line when the folder exists, so after the first sync.
- When the editor requests a load, the server writes `multiverse: watched manifest changed — reloading universes`.
  After one sync, the server can write both lines.
- The number in the name of the manifest is the generation that the server loaded.
- `pluginDefaults=[…]` lists the applied plugins whose defaults are in the universe.

When no such line follows a sync, make sure that you ran the sync on the workspace folder of the editor.
