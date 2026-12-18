---
description: "How to validate .xdls and .xdl files, read the exports of the evaluator, and edit a file from the command line with xdl-lsp-client."
---

# xdl-lsp-client

`xdl-lsp-client` validates `.xdls` and `.xdl` files, and prints the answers of the [language server](xdl-lsp.md) as JSON.
It runs from the command line, with no editor, and it never runs Gradle.
An agent that uses the [agent skills](agents/skills.md) runs it, and you can run it in a terminal.

`xdl-lsp-client` ships next to the server, in the [tools of the Gradle distribution](distribution.md).
In a Gradle build, run [`xdl-gradle-sync`](xdl-gradle-sync.md) first, so that the server has the schemas of the plugins of the build.

The program has eight commands:

| Commands | What they do |
| --- | --- |
| `validate` | Print the diagnostics of files. |
| `effective`, `explain`, `catalog`, `list-scripts` | Print the exports of the evaluator for a file or a build. |
| `model`, `edit`, `undo` | Read the model of a configuration file, change the file through the server, and put it back. |

## Validate files { #validate }

```shell title="Terminal"
xdl-lsp-client validate --root <workspace> <file>...
```

`validate` prints the diagnostics of all the files as one JSON array, with one diagnostic on each line.
It prints `[]` when there is none.
A diagnostic has these fields:

- `file`, the absolute path of the file;
- `severity`, one of `error`, `warning`, `info` and `hint`;
- `range`, with the 1-based `line`, `col`, `endLine` and `endCol`;
- `message`, and the `source` and the `code` when the language server provides them.

`validate` exits with 0 when it finds no diagnostic, and with 1 when it prints at least one.

A file whose name ends in `.xdls` is a schema, and any other file is a configuration.
In a Gradle build, give every `.gradle.xdl` file that you changed:

```shell title="Terminal"
xdl-lsp-client validate --root <build-dir> <build-dir>/settings.gradle.xdl <build-dir>/app/build.gradle.xdl
```

## Read the exports { #exports }

Four commands print an export of the evaluator, as one JSON object:

| Command | Prints |
| --- | --- |
| `effective <file>` | The [effective definition](../language/evaluation.md#effective-definition) of a configuration file: the value, the type and the [provenance](../language/evaluation.md#provenance) of each property. |
| `explain <file>` | The contributions of defaults to each property of a configuration file, in the order in which the evaluator applies them. |
| `catalog <file>` | The declarations of the [schema universe](../glossary.md#schema-universe) of a file: its roots, extensions, traits, records, unions and refinement types. |
| `list-scripts` | The `.gradle.xdl` files of the build in `--root`, relative to it, the settings file first. |

Each export starts with `"format": N`, the version of its shape.

- For a configuration with errors, `effective` prints a partial effective definition, without the properties that have errors.
  `validate` reports the errors.
- `effective` and `explain` refuse a schema, and a configuration that has syntax errors or names no root.
- `list-scripts` reads the [manifest](xdl-gradle-sync.md#what-it-does) of `xdl-gradle-sync`, and prints an empty list when there is none.

For `effective` and `explain` on a project file of the greeting sample, see [Provenance](../gradle/builds.md#provenance).

## Edit a file { #edit }

With three commands, you read the model of a configuration file, change the file through the language server, and put it back.
You name each change as an edit operation, in JSON.
The [edit planner](../glossary.md#edit-planner) of the server plans the change, and evaluates the result.
Then `edit` writes the file.
It refuses the change when it cannot evaluate the result, or when something other than the node that you named would change.
Agents that use the [agent skills](agents/skills.md) edit files this way.

### Read the model { #model }

```shell title="Terminal"
xdl-lsp-client model --root <workspace> --dump <file>
```

`model --dump` prints one line for each node of the effective definition of the file, also for the values that are not in the file.
Its first line is `textSha <hash>`, the hash of the text that it read.
For example, after a sync of the [greeting sample](../gradle/builds.md), run this command from the root of the build:

```shell title="Terminal"
xdl-lsp-client model --root "$PWD" --dump greeter/build.gradle.xdl
```

Here is the line of the property `greeting` in its output:

``` { .text .xdl-output title="Output" }
--8<-- "greeting/output/model-dump.txt"
```

A node line contains the name, the type and the state of the node, in this order.
After the state, the line contains the value and the source of the node, each when the node has one.
The first line of the doc comment of a node can be a `# heading`.
The node line then contains the text of this heading, the display name of the node, in quotes after the name.
The end of a node line can contain more parts, such as the values that fit, in brackets.

- Each line is indented under the line of its parent.
  The ID of a node is its path from the root, which you write as the `node` of an edit operation.
  Examples are `port`, `resources.cpu`, `dependencies.implementation[1]`, `environment["TZ"]` and `loggingDestinations[:error]`.
  A list index is the position of the element in the effective list, not in the file.
  A `+` before a name marks an extension, whose ID is the name without the `+`.
- The state is one of `SET_HERE`, `INHERITED`, `NOT_SET`, `MISSING`, `AVAILABLE`, `ACTIVE`, `REMOVED`, `INVALID` and `CONFLICT`.
  For example, `SET_HERE` means that the value is in the file, and `AVAILABLE` marks an extension that you can activate in the file.
- The source is where the value comes from, its [provenance](../glossary.md#provenance), such as `config`, `schema default`, `settings default` or a preset.
- A line that starts with `~`, under a node, contains the summary of its doc comment.
- When you can write more than one root in the file, a line that starts with `roots:` contains their block names.

Without `--dump`, `model` prints the same model as JSON.
With `--node <id>`, `model` prints only the subtree of that node.

### Make the edit { #edit-command }

```shell title="Terminal"
xdl-lsp-client edit --root <workspace> <file> '[
  {"op": "set", "node": "port", "literal": "9090"},
  {"op": "reset", "node": "logLevel"}
]'
```

`edit` accepts one edit operation, or a JSON array of edit operations.
With `-` in their place, it reads them from standard input.

- The language server plans the edit operations in order, each edit operation on the result of the edit operations before it.
  `edit` writes all of them, or none.
- When the result has an error that the file did not have, `edit` refuses with exit code 3, and prints the message of the evaluator.
- After a branch switch or a new element, a required property can be empty.
  `edit` still writes that result, and the answer lists the property under `needs`.
- `literal` is the value as XDL text, so a string has its quotes inside the JSON string, as in `"literal": "\"org.example\""`.
  A symbol is `":debug"`, a number is `"8080"`, and a list is `"[\"a\", \"b\"]"`.
- `edit` still drops or retypes a value in the file when an edit operation requires it.
  The answer lists the lost values under `lost`, and `edit` prints the `undo` command on standard error.
- To set a property of a record in the state `NOT_SET` or `MISSING`, `add` the record first, in the same array.
  For an extension in the state `AVAILABLE`, `activate` it first.
- `"node": "$2"` names the result of edit operation 2, and `"$2.version"` names a path below it.
- With `"expect": {"value": "\"p\"", "state": "INHERITED"}` on an edit operation, `edit` refuses it when the node no longer has that value or that state.
- With a `textSha` before or after the edit operations, `edit` first checks that the file is still the text of that hash.
  Otherwise, it exits with 4 and writes nothing.
- With `--dry-run`, `edit` plans the edit operations but writes nothing, and the answer includes the edits.

The answer is JSON.
It contains `written`, the `resultSha` of the new text, and for each edit operation its `label` and the node `now`, after the change.
`changed` contains the lines that `edit` wrote, before and after.
The server evaluates the result before `edit` writes the file, so you do not have to run `validate` after the edit.

`undo <file> <resultSha>` puts the file back as it was before the edit that wrote `<resultSha>`.
It works only while the file is still the result of that edit, and requires no server.

### Edit operations { #edit-operations }

| Operation | Arguments | What `edit` does |
| --- | --- | --- |
| `set` | `node`, `literal` | Sets a property, an element or an entry. It also writes the property and the blocks around it, when they are not in the file. |
| `reset` | `node` | Deletes the value of the node from the file, so that the node has its inherited or default value again. |
| `override` | `node` | Writes the inherited value into the file, so that the value stays the same when the defaults or the presets change. |
| `add` | `node` | Writes an empty record, list or map, or `""`, for a property that has no value. |
| `activate`, `deactivate` | `node`, an extension | Writes `name {}`, or deletes the activation in the file. |
| `switchBranch` | `node`, `branch`, optional `literal` | Changes a union value to another branch, and keeps the values that fit. The answer contains `dropped` and `added`. |
| `switchRoot` | `root`, with no `node` | Changes the top-level root of the file, and keeps the values that fit. |
| `addElement` | `node` (a list), optional `literal`, `branch`, and `at` (`"start"` or `"end"`) or `index` | Adds an element. When the list inherits elements, it writes an `append` or a `prepend`. |
| `addEntry` | `node` (a map), `key`, optional `literal` and `branch` | Adds or overrides an entry. When the map inherits entries, it writes a `put`. |
| `removeElement` | `node` (an element or an entry) | Deletes an element or an entry in the file. For an inherited element or entry, it writes a `remove`. |
| `restoreElement` | `node` (a `REMOVED` element) | Deletes the `remove` in the file. |
| `moveElement` | `node` (an element in the file), `index` | Moves the element. |
| `renameKey` | `node` (an entry in the file, or a preset), `key` | Renames the key. |
| `own` | `node` (a list or a map) | Writes `reset [<current content>]`, so that the value stays the same and is local to the file. |
| `addRule`, `removeRule`, `moveRule` | `node` (a `defaults` list or one of its rules), `head`, `at` or `index` | Changes the rules of a `defaults` list. |
| `addPreset`, `removePreset` | `node` (a `presets` map or one of its presets), `key`, `head` | Changes the named presets. |
| `setHead` | `node` (a rule or a preset), `head` | Changes the head of a rule or a preset, and keeps the properties that the declarations of the new head have. |
| `addOp`, `removeOp`, `moveOp` | `node` (a list or a map in a rule), `opName` (such as `append` or `put`), `index` | Changes the operations on a list or a map inside a rule. |
| `applyPreset` | `node` (`""` for the top-level root, or a property or an extension), `preset` | Applies a preset there. |
| `clearPreset` | `node` | Stops using a preset, and writes the values of the preset as values of the file. |

Inside a rule or a preset, the ID of a node starts with the ID of the rule, such as `defaults[1].logLevel`.

The commands do not write new files, schemas, comments or doc comments.
They do not make a change that no edit operation expresses either.
Make those changes by hand, then run `validate`.

## Workspace and --root { #root }

The workspace is the folder whose `.xdls` files the language server reads, with the manifest that `xdl-gradle-sync` writes in it.
`--root <dir>` names the workspace.
Without `--root`, the workspace is the top level of the git work tree of the current folder.
Outside a git work tree, it is `$CLAUDE_PROJECT_DIR` when this variable is set, else the current folder.

- In a Gradle build inside a larger repository, always give `--root <build-dir>`.
  Without it, the workspace is the repository, not the build, and `validate` reports `'settings' is not a valid root`.
  For the order in which to look for the cause, see [Troubleshooting](xdl-gradle-sync.md#troubleshooting).
- Give an absolute path.
  The client finds the server of a workspace from its path as written.
  For `.` and for its absolute form, the client connects to two different servers.

The options can come before or after the command.

## Language server { #language-server }

The client connects to a running `xdl-lsp` over a Unix socket, with a socket for each workspace.
When no language server listens, the client starts a server, and the next runs use it.
It starts the `xdl-lsp` of its own installation, in the same `bin` folder, else the `xdl-lsp` of your `PATH`.

- The server runs until you stop its process.
  It serves one run at a time, and a second run waits.
- The socket is in `$XDG_RUNTIME_DIR` when this variable is set, else in `$HOME/.cache/xdl`.
  Next to the socket, a file `xdl-lsp-<hash>.pid` contains the process ID of the server.
- The server keeps the version that it started with.
  After you move the build to another Gradle version, kill the process that the `.pid` file names.
  At the next run, the client starts the server of the new version.
- An agent with the [agent skills](agents/skills.md) uses the same server through `xdl-lsp-client`.

A server of another version can answer in a format that the client does not read.
Then the client fails with `xdl-lsp export format mismatch` or `xdl-lsp edit planner version mismatch`.
The message contains the `kill` command that stops that server.

## Output and exit codes { #exit-codes }

On standard output, the client prints only the answer: the diagnostics, an export, the text of `model --dump`, or the answer of `edit` or `undo`.
After a failure, standard output is empty.
The client prints one line on standard error, `xdl-lsp-client: <summary>`, sometimes with details after it.

| Code | Meaning |
| --- | --- |
| `0` | `validate` found no diagnostic, or the command printed its answer. |
| `1` | `validate` printed at least one diagnostic. No other command exits with 1. |
| `2` | The client did not validate, export, edit or restore anything. |
| `3` | The language server refused the edit. The reason is on standard error. |
| `4` | The file changed, so the client wrote or restored nothing. |

The most frequent summaries of an exit with 2:

- `cannot read file`: the client cannot read a path of the command line, so it contacts no server.
- `xdl-lsp server not available`: no server listens, and no server starts within a minute.
  The reason is in the details, for example no `xdl-lsp` next to the client or on `PATH`.
- `xdl-lsp export format mismatch` and `xdl-lsp edit planner version mismatch`: the server is of another version than the client.
  For what to do, see [Language server](#language-server).
- `no effective definition for this document`: `effective` or `explain` received a schema, or a configuration that has syntax errors or names no root.
