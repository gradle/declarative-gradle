---
description: "How to install the Emacs modes from a clone of gradle/xdl, with Spacemacs or plain Emacs, and use the XDL features with eglot."
---

# Emacs

The Emacs package is in `editors/emacs/` of a clone of [gradle/xdl](https://github.com/gradle/xdl).
It has two tree-sitter major modes, `xdls-ts-mode` for `.xdls` files and `xdl-ts-mode` for `.xdl` files.
Its Spacemacs layer has the declarations of the modes.
With this layer, Emacs uses eglot to start the [language server](../xdl-lsp.md).

!!! info "Requirements"

    - Emacs 31 or later, built with tree-sitter (`treesit.el`);
    - a clone of [gradle/xdl](https://github.com/gradle/xdl);
    - the tree-sitter CLI, Node.js and a C compiler, to build the tree-sitter grammars;
    - a JDK 17 or later, for the Gradle build of the clone.

## Install the modes { #install }

Build the tree-sitter grammars once, from the root of the gradle/xdl clone:

```bash title="Terminal"
./gradlew :tree-sitter:rebuildGrammars
```

When Emacs first loads a mode, it links the grammar of the mode into the `tree-sitter/` folder of `user-emacs-directory`, such as `~/.emacs.d/tree-sitter/`.
A rebuild of the grammars requires no new link.

### Spacemacs

1. Add the parent folder of the layer to `dotspacemacs-configuration-layer-path`, where `/path/to/xdl` is your clone of gradle/xdl:

    ```elisp title=".spacemacs"
    (setq-default
      dotspacemacs-configuration-layer-path
        '("/path/to/xdl/editors/emacs/spacemacs-layer/"))
    ```

2. Add `xdl` to `dotspacemacs-configuration-layers`.
3. Press `SPC f e R` to reload the configuration, then open a `.xdl` file, such as `app/build.gradle.xdl` of the [starter build](../../get-started/new-builds.md#starter-build).
   The file has colors.
   Add a syntax error, such as a missing closing brace, and Emacs underlines it with flymake.

### Plain Emacs

Add the folders of the two modes to `load-path`, and declare the modes:

```elisp title="init.el"
(let ((root "/path/to/xdl/editors/emacs/spacemacs-layer/xdl/local/"))
  (add-to-list 'load-path (concat root "xdls-ts-mode"))
  (add-to-list 'load-path (concat root "xdl-ts-mode")))

(use-package xdls-ts-mode :mode "\\.xdls\\'")
(use-package xdl-ts-mode :mode "\\.xdl\\'")
```

Then load the eglot setup of the layer, and start the language server from the hooks of the modes:

```elisp title="init.el"
(load "/path/to/xdl/editors/emacs/spacemacs-layer/xdl/packages.el")
(xdl-eglot-setup)

(dolist (hook '(xdls-ts-mode-hook xdl-ts-mode-hook))
  (add-hook hook #'xdl-lsp-ensure))
```

With `xdl-eglot-setup`, Emacs registers the server in `eglot-server-programs` for both modes.
With `xdl-lsp-ensure`, Emacs finds the server of the buffer, and starts it with eglot.

## The language server { #language-server }

When you open a `.xdls` or `.xdl` file, Emacs starts the language server with eglot.
Emacs starts the first server that it finds:

- the program of `xdl-lsp-program`, when you set it;
- in a [trusted](../xdl-lsp.md#trust) Gradle build whose Gradle version includes XDL, the server of the build's Gradle installation;
- else, `xdl-lsp` from `exec-path`.

The full order is in [How editors find the language server](../xdl-lsp.md#find-the-language-server).

Emacs inherits `PATH` from the process that starts it.
When a desktop launcher starts Emacs, install [`exec-path-from-shell`](https://github.com/purcell/exec-path-from-shell).
You can also start Emacs from a terminal in which `which xdl-lsp` finds the launcher.

To use the features of the server in Emacs, see [Features](#features).

While Emacs runs the wrapper to find the XDL tools of the build, it shows `xdl-lsp: Asking the Gradle of <dir> for its XDL tools …` in the echo area.
Emacs starts the server when the run ends.
When Emacs finds no server, it shows an error that names the three ways to get a server.

After you change the Gradle version of the build, run `M-x eglot-shutdown`, then `M-x revert-buffer` in a buffer of the build.
With `M-x eglot-reconnect`, Emacs starts the same program again, so it does not use the new server.

### The project root directory { #project-root-directory }

Emacs starts one language server for each project, at the project root directory of `project.el`.
This root is the root of the git repository, or else the folder of the buffer.
To make the folder of a build its project root directory, name the settings files as extra root markers:

```elisp title="Emacs configuration"
(setq project-vc-extra-root-markers
      '("settings.gradle.xdl" "settings.gradle.kts" "settings.gradle"))
```

## Features { #features }

For a description of each feature, see [Editor features](features.md).
With eglot 1.24, the eglot of Emacs 31, you use the features with these keys and commands:

| Feature | In Emacs |
| --- | --- |
| Diagnostics | With flymake, Emacs underlines the errors. To list them, run `M-x flymake-show-buffer-diagnostics`. |
| Completion | `C-M-i`. For a menu as you type, install a completion front end, such as company or corfu. |
| Hover | With eldoc, Emacs shows the hover text in the echo area. To read it in a buffer, press `C-h .`. |
| Go to definition | `M-.`. To go back, press `M-,`. |
| Find references | `M-?`. |
| Rename | `M-x eglot-rename`. |
| The outline | `M-g i` (`imenu`). |
| Formatting | `M-x eglot-format-buffer`. |
| Workspace symbols | `C-M-.` (`xref-find-apropos`). |
| Type hierarchy | `M-x eglot-show-type-hierarchy`, in a schema. |
| Indent as you type | Emacs indents the line when you press `RET`, or type `}` or `]`. |
| Code actions | `M-x eglot-code-actions`. |
| Inlay hints | Emacs shows them. To set their initialization options, see [Initialization options](#options). |
| Explain values | `M-x xdl-explain-value` and `M-x xdl-show-effective-definition`. |

Before Emacs applies an edit to a file that is not open, such as the new class of *Add Reaction*, it asks you to confirm.
Emacs leaves the changed buffers unsaved.

## Initialization options { #options }

### eglot

Emacs sends the value of the generic function `eglot-initialization-options` as the [initialization options](../xdl-lsp.md#init-options) of the language server.
With the layer, Emacs registers the server under its class `xdl-lsp-server`, so add a method for this class.
Spacemacs loads the layer before `dotspacemacs/user-config`.
In plain Emacs, put the method after the `load` of `packages.el`.

```elisp title="Emacs configuration"
(with-eval-after-load 'eglot
  (cl-defmethod eglot-initialization-options ((_ xdl-lsp-server))
    '(:semanticTokens t
      :eagerDiagnostics t
      :inlayHints (:defaults t :branches t :refinements t :extensions t
                   :composition t)
      :provenance (:codeLens t))))
```

Then run `M-x eglot-shutdown`, then `M-x revert-buffer`, so that the server reads the new initialization options.

- Do not define the class `xdl-lsp-server`, and do not add an entry for the two modes to `eglot-server-programs`.
  The layer has both.
  To start another program, set `xdl-lsp-program`.
- Emacs colors the files with tree-sitter, so you can leave `semanticTokens` off.
  Emacs shows the colors of the server only with `eglot-semantic-tokens-mode`, which it turns on in each buffer that it manages with eglot.
- Emacs turns on `eglot-inlay-hints-mode` in each buffer that it manages with eglot.
  It shows only the text of a hint, with no tooltip.
- With eglot, Emacs shows no code lens, so the two `provenance` initialization options have no effect.

### lsp-mode { #lsp-mode }

The layer has only an eglot setup.
To use lsp-mode, register the language server yourself.
With this registration, Emacs starts `xdl-lsp` from `PATH`, and not from the build's Gradle installation:

```elisp title="Emacs configuration"
(with-eval-after-load 'lsp-mode
  (add-to-list 'lsp-language-id-configuration '(xdls-ts-mode . "xdls"))
  (add-to-list 'lsp-language-id-configuration '(xdl-ts-mode . "xdl"))
  (lsp-register-client
   (make-lsp-client :new-connection (lsp-stdio-connection "xdl-lsp")
                    :major-modes '(xdls-ts-mode xdl-ts-mode)
                    :server-id 'xdl-lsp)))
(add-hook 'xdls-ts-mode-hook #'lsp-deferred)
(add-hook 'xdl-ts-mode-hook #'lsp-deferred)
```

- To start the server of a Gradle installation, write the path of its `bin/xdl-lsp` in place of `"xdl-lsp"`.
  To find it, see [Tools in the distribution](../distribution.md).
- To pass initialization options, add `:initialization-options` to `make-lsp-client`, with a function that returns them as a plist.
- To show the inlay hints, set `lsp-inlay-hint-enable` to `t`.
- The commands `xdl-explain-value` and `xdl-show-effective-definition` work only with eglot.
  With lsp-mode, Emacs shows the code lenses of the `provenance` initialization options.
- With the layer, Spacemacs also starts eglot from the hooks of the modes.
  To start only lsp-mode, remove these hooks in `dotspacemacs/user-config`:

    ```elisp title=".spacemacs"
    (remove-hook 'xdls-ts-mode-hook #'xdl-lsp-ensure)
    (remove-hook 'xdl-ts-mode-hook #'xdl-lsp-ensure)
    ```

## Troubleshooting { #troubleshooting }

- **`xdls tree-sitter grammar not found`, or the same for `xdl`.**
  Build the grammars with the steps of [Install the modes](#install).
- **The links point at an old path.**
  Emacs replaces a link that points at nothing, but keeps a link to an old copy of the grammars.
  In that case, delete `libtree-sitter-xdls.so` and `libtree-sitter-xdl.so` from the `tree-sitter/` folder of `user-emacs-directory`.
  Emacs makes the link of a mode again the next time that it loads the mode.
- **Emacs has no tree-sitter.**
  In an Emacs with tree-sitter, `M-: (treesit-available-p)` returns `t`.
- **The language server does not start.**
  `*Messages*` has the reason, such as `No xdl-lsp language server found`, or the failure of the wrapper.
- **The server sends no diagnostics.**
  Run `M-x eglot-events-buffer` to read the JSON-RPC messages of the server.
