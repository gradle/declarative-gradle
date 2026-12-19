---
description: "Where the XDL tools are in a Gradle distribution that includes XDL, what each tool does, and how to run them."
---

# Tools in the distribution

A Gradle distribution that includes XDL also contains the XDL tools, for editors and coding agents.
On this page, you learn where they are, what each tool does, and how to run them.

!!! note "The editor packages are separate downloads"
    The editor packages are not in the distribution.
    With its package, each editor starts the language server of the build's Gradle installation by default, in a trusted build whose Gradle version includes XDL.
    See [How editors find the language server](xdl-lsp.md#find-the-language-server).
    To install them, see the pages of [IntelliJ IDEA](editors/intellij.md), [VS Code](editors/vscode.md), [Neovim](editors/neovim.md) and [Emacs](editors/emacs.md).

The distribution contains the XDL tools in a `tools/` folder, next to its `lib/` folder.
To find this folder, run this command from the root of the build:

```bash title="Terminal"
--8<-- "tools-path.sh"
```

The command prints one line and starts no Gradle daemon.
The line is the absolute path of the folder, in the Gradle installation that the wrapper unpacked, such as:

``` { .text .xdl-output title="Output" }
/home/you/.gradle/wrapper/dists/gradle-<version>-bin/<hash>/gradle-<version>/tools
```

When the wrapper downloads the distribution, it prints the progress of the download on standard output, unless the command has `--quiet`.

If the Gradle of the build has no XDL tools, the command prints nothing on standard output, and exits with 1.
The tools in `tools/` have the same version as the XDL support in the Gradle that runs the build.

| Path | Content |
| --- | --- |
| `bin/xdl-fmt` | Formats `.xdls` and `.xdl` files. See [xdl-fmt](xdl-fmt.md). |
| `bin/xdl-gradle-sync` | Reads the schemas of a build for the language server. See [xdl-gradle-sync](xdl-gradle-sync.md). |
| `bin/xdl-lsp` | The language server for both languages, which the editors start. See [xdl-lsp](xdl-lsp.md). |
| `bin/xdl-lsp-client` | Validates files, and prints the answers of the language server as JSON, from the command line. See [xdl-lsp-client](xdl-lsp-client.md). |
| `skills/` | The skills for coding agents. See [Agent skills](agents/skills.md). |

On Windows, each program has a `.bat` script, for example `bin\xdl-lsp.bat`.
The programs run on the Java of `JAVA_HOME`, or else of your `PATH`, which must be Java 17 or later.

On the other pages, these tools appear in commands without their path, for example `xdl-gradle-sync sync .`.
To run them this way, add their `bin` folder to your `PATH`, from the root of the build:

```bash title="Terminal"
--8<-- "tools-on-path.sh"
```

The command changes the `PATH` of this terminal only.
If the Gradle of the build has no XDL tools, your shell does not find them.

The path changes when you move the build to another Gradle version.
After you change the wrapper, run the command again.
