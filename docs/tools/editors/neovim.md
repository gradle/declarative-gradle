---
description: "How to install the Neovim plugin from a clone of gradle/xdl, build its tree-sitter grammars, and use the XDL features in Neovim."
---

# Neovim

The Neovim plugin is in `editors/nvim/` of a clone of [gradle/xdl](https://github.com/gradle/xdl), with the layout of a standard plugin.
With the plugin, Neovim detects the two file types, colors and folds them with tree-sitter, and starts the [language server](../xdl-lsp.md).

!!! info "Requirements"

    - Neovim 0.12 or later;
    - a clone of [gradle/xdl](https://github.com/gradle/xdl);
    - the tree-sitter CLI, Node.js and a C compiler, to build the tree-sitter grammars;
    - a JDK 17 or later, for the Gradle build of the clone.

## Install the plugin { #install }

1. Build the tree-sitter grammars, from the root of the gradle/xdl clone:

    ```bash title="Terminal"
    ./gradlew :tree-sitter:rebuildGrammars
    ```

    The plugin has links to the grammars that this task builds.
    Neovim loads a grammar once in a session, so it reads a rebuilt grammar in the next session.

2. Add the plugin folder to your runtime path.
   With lazy.nvim, where `/path/to/xdl` is your clone of gradle/xdl:

    ```lua title="lazy.nvim"
    { dir = "/path/to/xdl/editors/nvim", name = "xdl-nvim" }
    ```

    With packer.nvim, write `use("/path/to/xdl/editors/nvim")`.
    Without a plugin manager, write `vim.opt.runtimepath:append("/path/to/xdl/editors/nvim")`.

3. Open a `.xdl` file, such as `app/build.gradle.xdl` of the [starter build](../../get-started/new-builds.md#starter-build), and make sure that it has colors and folds.
   All the folds are open at first.
   Press `zM` to close them all, and `za` to open or close the fold under the cursor.
4. Add a syntax error, such as a missing closing brace, and Neovim underlines it.
   The underline comes from the language server.
   See [The language server](#language-server).

## The language server { #language-server }

When you open an XDL file, Neovim starts the language server with `vim.lsp.start`.
Neovim starts the first server that it finds:

- the program of `vim.g.xdl_lsp_cmd`, when you set it;
- in a [trusted](../xdl-lsp.md#trust) Gradle build whose Gradle version includes XDL, the server of the build's Gradle installation;
- else, `xdl-lsp` from `PATH`.

The full order is in [How editors find the language server](../xdl-lsp.md#find-the-language-server).

Neovim starts one server for each project root directory.

While Neovim runs the wrapper to find the XDL tools of the build, it shows the message `xdl-lsp: Asking the Gradle of <dir> for its XDL tools …`.
Neovim starts the server when the run ends.
When Neovim finds no server, it shows an error that names the three ways to get a server.
The tree-sitter features keep working.

After you change the Gradle version of the build, run `:lsp stop xdl-lsp`, then `:e` in the buffer.
With `:lsp restart`, or with `:LspRestart` of nvim-lspconfig, Neovim starts the same program again, so it does not use the new server.

The server also formats the files.
See [In an editor](../xdl-fmt.md#editors).

## Initialization options { #options }

Neovim passes the table `vim.g.xdl_lsp_init_options` to `vim.lsp.start`, as the [initialization options](../xdl-lsp.md#init-options) of the language server.
Set it before you open the first `.xdls` or `.xdl` buffer:

```lua title="init.lua"
vim.g.xdl_lsp_init_options = {
  semanticTokens = true,
  eagerDiagnostics = true,
  inlayHints = {
    defaults = true,
    branches = true,
    refinements = true,
    extensions = true,
    composition = true,
    -- Neovim's renderer shows no inlay-hint tooltip; "markdown" is for
    -- a client that renders MarkupContent tooltips on label parts.
    -- Switch to "plaintext" if you're sharing settings with an editor whose
    -- LSP client ignores MarkupContent on label parts.
    tooltipFormat = "markdown",
  },
  provenance = {
    codeLens = true,
  },
}
```

Neovim colors the files with tree-sitter, so you can leave `semanticTokens` off.

Neovim shows the inlay hints when its renderer is on.
To turn on the renderer in each buffer of a client:

```lua title="init.lua"
vim.api.nvim_create_autocmd("LspAttach", {
  callback = function(ev)
    vim.lsp.inlay_hint.enable(true, { bufnr = ev.buf })
  end,
})
```

Neovim shows only the text of a hint, with no tooltip.
To show the code lenses and run them, see [Features](#features).

## Features { #features }

For a description of each feature, see [Editor features](features.md).
In Neovim 0.12, you use the features with these keys and functions:

| Feature | In Neovim |
| --- | --- |
| Diagnostics | Neovim marks each error with a sign and an underline. Press `]d` or `[d` to move to the next or the previous diagnostic, and `<C-W>d` to read its message. |
| Completion | `<C-x><C-o>`. For a menu as you type, call `vim.lsp.completion.enable` with `autotrigger`, as below. |
| Hover | `K`. |
| Go to definition | `<C-]>`. |
| Find references | `grr`. Neovim lists the references in the quickfix list. |
| Rename | `grn`. Neovim also changes the files that are not open, so run `:wall` to save them. |
| The outline | `gO`. Neovim lists the outline in the location list. |
| Formatting | `:lua vim.lsp.buf.format()`. |
| Workspace symbols | `:lua vim.lsp.buf.workspace_symbol()`. |
| Type hierarchy | `:lua vim.lsp.buf.typehierarchy("supertypes")`, or `"subtypes"`. |
| Folding | Press `zM` to close all the folds, and `za` to open or close the fold under the cursor. |
| Code actions | `gra`. |
| Code lenses | Call `vim.lsp.codelens.enable(true, { bufnr = 0 })`, and Neovim shows them as virtual lines above their lines. Press `grx` to run the code lens of the cursor's line. |
| Inlay hints | Turn on the renderer. See [Initialization options](#options). |
| Explain values | `:XdlExplain` and `:XdlEffective`, in a `.xdl` buffer, or the code lenses. |

To get the completion menu as you type, turn it on for each buffer of the client:

```lua title="init.lua"
vim.api.nvim_create_autocmd("LspAttach", {
  callback = function(ev)
    vim.lsp.completion.enable(true, ev.data.client_id, ev.buf, { autotrigger = true })
  end,
})
```

### The explain commands { #explain }

Neovim opens the file of `window/showDocument`, so it shows the output of [*Explain Value at Cursor*](features.md#explain-value) and [*Show Effective Definition*](features.md#show-effective-definition).

Without the filetype plugin (ftplugin) of the Neovim plugin, send the request of *Explain Value at Cursor* yourself.
Its arguments are in [Commands](../xdl-lsp.md#commands):

``` { .lua .xdl-command title="Neovim" }
local client = vim.lsp.get_clients({ bufnr = 0, name = "xdl-lsp" })[1]
local params = vim.lsp.util.make_position_params(0, client.offset_encoding)
vim.lsp.buf_request(0, "workspace/executeCommand", {
  command = "xdl.explainValue",
  arguments = { params.textDocument.uri, params.position.line, params.position.character },
})
```

## Troubleshooting { #troubleshooting }

- **The language server does not start.**
  Run `:checkhealth vim.lsp`, and Neovim lists the active clients, with their commands.
  When `xdl-lsp` is not in the list, run `:messages` to read the reason, such as `No xdl-lsp language server found`.
- **The server sends no diagnostics.**
  Run `:lua vim.print(vim.lsp.get_clients())`, and make sure that Neovim prints a client with `name = "xdl-lsp"`.
  Then read the log at `:lua vim.print(vim.lsp.log.get_filename())`, which holds the standard error of the server.
- **A file has no colors.**
  Run `:checkhealth vim.treesitter`, and look for the parsers `xdls` and `xdl` in the list.
  When a parser is missing, make sure that you built the grammars.
