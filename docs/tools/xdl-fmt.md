---
description: "How to format .xdls and .xdl files, or standard input, to the canonical format of XDL with xdl-fmt, and what its exit codes mean."
---

# xdl-fmt

XDL has one canonical format.
`xdl-fmt` formats `.xdls` and `.xdl` files to this format, from the shell.
In editors, the [language server](xdl-lsp.md) formats files on a `textDocument/formatting` request.

`xdl-fmt` ships next to the server, in the [tools of the Gradle distribution](distribution.md).

## Format files { #files }

To check files without changing them:

```bash title="Terminal"
xdl-fmt --check settings.gradle.xdl app/build.gradle.xdl
```

`xdl-fmt` reads the language of a file from its name: `.xdls` for a schema, `.xdl` for a configuration.
For a file with another name, `xdl-fmt` reports an error, and goes on with the next file.

- With no option, `xdl-fmt` prints each file in the canonical format on standard output.
- With `-w`, `xdl-fmt` rewrites each file that would change, and leaves the other files untouched.
- With `--check`, `xdl-fmt` changes nothing.
  It prints the path of each file that would change on standard error.
  When a file would change, it exits with 1, for CI or a pre-commit hook.
- `-w` and `--check` together are a usage error.
  After `--`, every argument is a file, also an argument that starts with `-`.

## Format standard input { #stdin }

With no file, `xdl-fmt` formats its standard input.
Give the language with `--lang`, `xdls` or `xdl`:

```bash title="Terminal"
printf 'javaLib {version 17  }\n' | xdl-fmt --lang xdl
```

``` { .text .xdl-output title="Output" }
--8<-- "greeting/output/fmt-stdin.txt"
```

With `--check`, it prints nothing, and exits with 1 when the input would change.
An editor can run `xdl-fmt` this way, as a filter on a buffer.

## Exit codes { #exit-codes }

| Code | Meaning |
| --- | --- |
| `0` | Success, or with `--check`, nothing to change. |
| `1` | With `--check`, standard input or a file would change. |
| `2` | A usage error, standard input or a file that does not parse, or a file whose language is unknown, or that `xdl-fmt` cannot read or write. |

For input that does not parse, `xdl-fmt` prints its first parse error on standard error, with its line and its column, in every mode.
With several files, `xdl-fmt` exits with the highest code among them.
In CI, 1 means that a file is not formatted, and 2 that the run failed.

## In an editor { #editors }

In each editor, you can format a file through the language server:

- **IntelliJ IDEA:** *Reformat Code* (`Ctrl+Alt+L`, or `Cmd+Alt+L` on macOS).
  LSP4IJ has no option to format a file on save.
- **VS Code:** *Format Document*.
- **Neovim:** `vim.lsp.buf.format()`.
  To format on save, run it from a `BufWritePre` autocommand:

    ```lua title="init.lua"
    vim.api.nvim_create_autocmd("BufWritePre", {
      pattern = { "*.xdls", "*.xdl" },
      callback = function() vim.lsp.buf.format({ async = false, timeout_ms = 1000 }) end,
    })
    ```

    With conform.nvim, you can format with `xdl-fmt`, and with the server when `xdl-fmt` is not on `PATH`.

- **Emacs:** `M-x eglot-format-buffer`.
  To format on save, add it to `before-save-hook` in each mode:

    ```elisp title="Emacs configuration"
    (add-hook 'xdls-ts-mode-hook
              (lambda () (add-hook 'before-save-hook #'eglot-format-buffer nil t)))
    (add-hook 'xdl-ts-mode-hook
              (lambda () (add-hook 'before-save-hook #'eglot-format-buffer nil t)))
    ```

- **Other LSP clients:** the formatting command of the editor.
