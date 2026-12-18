# Contributing to the XDL website

This file is for changes to [declarative.gradle.org](https://declarative.gradle.org/), the website of XDL.

- To contribute to XDL, not to its website, read [Contributing](https://declarative.gradle.org/resources/contributing/) on the site.
- To report a problem, read [Report a problem or give feedback](README.md#report-a-problem-or-give-feedback) in the README.

## Make a change

1. Set up the local preview server, as described in [Preview the site on your computer](README.md#preview-the-site-on-your-computer).
2. Edit the pages in `docs/`.
   Each page is a Markdown file.
   When you add a page, also add it to `nav` in `mkdocs.yml`, and give it a `description` in its front matter.
   For the description, see [Markdown copies for coding agents](#markdown-copies-for-coding-agents).
3. Build the site the same way as CI:

    ```bash
    mkdocs build --strict
    ```

   The strict build fails when MkDocs finds a warning, for example a broken link or anchor.
4. To look at the result of the strict build, serve the `_site/` folder with browser caching turned off:

    ```bash
    python tools/serve.py 8000 _site
    ```

   Unlike declarative.gradle.org, this site has no analytics or cookie banner, and its `/llms.txt` has no line "Base URL:".

5. Open a pull request.

## Pull requests and deployment

- The `ci.yml` workflow runs `./gradlew check` and then the strict build, for each pull request to `main` and for each push to `main`.
  When the secret `PREVIEW_DEPLOYMENT_KEY` is available, it also publishes the preview of the pull request, and adds a comment with its link.
  For a pull request from a fork, GitHub passes no repository secret, so the workflow publishes no preview and adds no comment.
- After a merge to `main`, the `cd.yml` workflow builds the site and deploys it to GitHub Pages.
- Each day, the `bump-gradle.yml` workflow opens a pull request when `updateSnippets` finds a newer Gradle version ([Pull requests for a new Gradle version](#pull-requests-for-a-new-gradle-version)).

## Sources of truth

The site is about one Gradle version, the *documented Gradle version*, and the XDL version that its distribution pins.
The facts of these pages, and the documented Gradle version, come from these sources:

| Pages | Source |
| --- | --- |
| The documented Gradle version | The files in `snippets/gradle/`, which `./gradlew updateSnippets` writes. |
| The language pages | The specification in [gradle/xdl](https://github.com/gradle/xdl), at the tag of the XDL version that this Gradle version pins. The specification is not on the site. |
| The tool and editor pages | The documentation in gradle/xdl, at the same tag. |
| The Gradle integration, including `xdl-gradle-sync` | [gradle/gradle](https://github.com/gradle/gradle), under `platforms/dsl`, at this version. |
| The greeting sample on "Configure a Gradle build" and "Write declarative plugins", except in "Test the plugin" and "Publish the plugin" | `samples/greeting/`, a complete build, and its variants in `samples/greeting-variants/`. `./gradlew updateSnippets` writes the files and the outputs for the pages into `snippets/greeting/`. |
| "Test the plugin" and "Publish the plugin" on "Write declarative plugins" | `samples/greeting-plugin/`, a plugin project with its tests. `./gradlew updateSnippets` writes the files and the output for the page into `snippets/greeting-plugin/`. |
| "Patterns for declarative plugins" | `samples/one-off/`, `samples/named-elements/` and `samples/environment/`, three complete builds. `./gradlew updateSnippets` writes the files and the outputs for the page into `snippets/one-off/`, `snippets/named-elements/` and `snippets/environment/`. |
| The sample of "Work with other plugins", except in "Wrap existing plugins" | `samples/other-plugins/`, a complete build, and its variants in `samples/other-plugins-variants/`. `./gradlew updateSnippets` writes the files and the outputs for the page into `snippets/other-plugins/`. |
| "Wrap existing plugins" on "Work with other plugins" | `samples/wrap-plugins/`, a complete build. `./gradlew updateSnippets` writes the files and the output for the section into `snippets/wrap-plugins/`. |
| "Migrate an existing build" | `samples/existing-build/`, the build before the migration, and its variants in `samples/existing-build-variants/`, one for each step. `./gradlew updateSnippets` writes the files, the excerpts and the output for the page into `snippets/existing-build/`. |
| "Create new builds", and the starter build on "How XDL works in Gradle" and on the home page | The files in `snippets/init/`, which `./gradlew updateSnippets` copies from runs of `gradle init` of this version, and from a run of the starter build after the change of its `init` entry in `automation/snippets/build.gradle.xdl`. The effective definition of its project file, `snippets/playground/starter-app.effective.txt`, comes from the playground bundle. The story of a run of the build, with its prose, is in `snippets/starter-story.md`, which "How XDL works in Gradle" includes with the line `--8<-- "starter-story.md"`. Write the links of the story from `docs/`, as in `/glossary.md#facade`, so that they work from any page that includes it. The templates and the tests of `gradle init` are in gradle/gradle, under `platforms/software/build-init`. |
| "Explore a sample build" | The files in `snippets/acme/`, which `./gradlew updateSnippets` copies or renders from [Acme Store](https://github.com/gradle/xdl-sample-build), the sample build. `snippets/sources.properties` names the tag of its release and the commit of the tag. |
| "Start with a coding agent" | The files in `snippets/` that its requests include. The snippet build does not run the requests. After you change a request, run it with Claude Code on the starter build and on Acme Store. |
| "Performance", and the numbers on the home page and on "xdl-gradle-sync" | `snippets/performance/report.json`, the copy of a report of `perf/gradle-configuration/measure.py` in gradle/xdl, which measures the test builds of [gradle/bt-performance-templates](https://github.com/gradle/bt-performance-templates). `./gradlew updateSnippets` writes the copy, and `snippets/performance/source.properties` names the commit and the path of the report. `snippets/performance.json` names the scenarios of the report that the site shows, and contains the size of the test build. |
| The pictures on "IntelliJ IDEA" | `docs/assets/editors/intellij/text-editor.png` and `visual-editor.png`, two assets of a release of the IntelliJ XDL plugin in gradle/xdl. The release workflow of the plugin takes them on Acme Store, the sample build. `snippets/editors/intellij.properties` names the tag of the release. |

This file names no Gradle version, so it does not change with the documented Gradle version.

## Update the snippets

The files in `snippets/gradle/`, `snippets/acme/`, `snippets/init/` and `snippets/<sample>/` depend on the documented Gradle version, on Acme Store or on the samples.
`./gradlew updateSnippets` writes them, and `snippets/sources.properties`, which contains this version, and the tag and the commit of Acme Store.
It also writes `snippets/playground/`, the effective definitions that the playground bundle returns for the pairs of `automation/playground/build.gradle.xdl`.
It also writes `docs/assets/playground/xdl-playground-app.js`, the bundle of the playground, from gradle/xdl.
`./gradlew check` checks that the committed files match what `updateSnippets` writes for this version and this commit.
After `updateSnippets` with a new Gradle version, run `check` in a build of its own.
In a build with both tasks, Gradle reads the version for `check` from `snippets/sources.properties` when it configures the build, before `updateSnippets` writes a new version there.
The snippet build runs on the Gradle of its wrapper, and on Java 25.

`./gradlew updateSnippets` also writes `snippets/language/`, the code blocks, the messages and the effective definitions of the language pages, from the examples of `language/`.
The build runs each example in the playground bundle, in Node.js.
It runs an example with several schema files or a layer on the XDL libraries of the documented Gradle instead.

`./gradlew updateSnippets` also writes `snippets/performance/`, the copy of a performance report of gradle/xdl, with the commit and the path of the report.
`automation/performance/build.gradle.xdl` names the repository, a commit of it and the folder of the reports.
`updateSnippets` takes the report of the last date at that commit, so the copy stays the same when gradle/xdl gets new commits.
To take a new report, set this commit to a commit of gradle/xdl that contains the report.
To update only this copy, run `./gradlew :automation:performance:updateSnippets`.
Then run `mkdocs build --strict`, which fails when the new report lacks a scenario that `snippets/performance.json` names.
Then read the pages that show performance numbers again, because a sentence about the old numbers can be false for the new ones.

By default, `updateSnippets` uses the newest Gradle version of the stream that you set in `automation/snippets/build.gradle.xdl`.
This version is at or above the floor of that file, and below its ceiling.
The ceiling excludes the versions of a newer Gradle line, such as the milestones of the next major version, until you raise it.
With these Gradle properties, you change its sources:

- `-PgradleVersion=<version>`: a version from services.gradle.org.
- `-PgradleInstallation=<folder>`: a local Gradle installation. Then pass the same property to `check`.
- `-Ptools=<folder>`: the folder of the XDL tools, for a Gradle installation that does not include them. The snippet build runs `xdl-fmt`, `xdl-gradle-sync`, `xdl-lsp` and `xdl-lsp-client`.
- `-PacmeRef=<ref or folder>`: a branch, a tag or a commit of Acme Store, or a local clone.
- `-PperformanceRef=<ref or folder>`: a branch, a tag or a commit of gradle/xdl, or a local clone, for the performance report. With a local clone, pass the same property to `check`.

In `automation/snippets/build.gradle.xdl`, you list the files that Gradle copies, and the lines of each excerpt.
When an excerpt changes in a review, check that it still has the right lines.
For how the snippet build works, and when it fails, see [`build-logic/README.md`](build-logic/README.md).

### Pull requests for a new Gradle version

Each day, the `bump-gradle.yml` workflow runs `updateSnippets`.
When `updateSnippets` finds a newer Gradle version than the documented version, the workflow also updates the wrapper of the snippet build to this version.
Then the workflow opens a pull request, or updates the open pull request.
When the snippet build fails on the new version, the workflow says so in the body of the pull request.
Then fix the build in the branch of the pull request.
While this branch contains the newest version, the workflow does not change it.
When `updateSnippets` finds a newer version before the merge, the workflow resets the branch, and drops your commits.

GitHub runs the workflows of a pull request that a workflow opens only after a maintainer clicks "Approve workflows to run" in its merge box.
GitHub asks for this approval again after each push of the workflow to the branch.
The `ci.yml` workflow then runs `./gradlew check` and the strict build on the new version.
Read the release notes of the new version, the changed snippets and the preview, then merge the pull request.
No workflow merges the pull request.

To try a change to the workflow, push it to a branch.
Then start the workflow on that branch with "Run workflow" in the Actions tab.
GitHub runs the version of the workflow on that branch.
With the input `gradle-version`, the workflow passes `-PgradleVersion` to `updateSnippets`, which then takes that version instead of the newest version.
With the input `base`, the workflow opens the pull request into that branch instead of the branch of the run.

## Update the pictures of the IntelliJ XDL plugin

The pictures on "IntelliJ IDEA" show the plugin of one release, the release that `snippets/editors/intellij.properties` names.
Take both pictures from the same release, so that they show the same plugin.
After a new release of the plugin, take its pictures:

```sh
gh release download intellij-plugin-v<version> --repo gradle/xdl --dir docs/assets/editors/intellij --pattern '*.png' --clobber
```

Then write the tag of the release into `snippets/editors/intellij.properties`.
Then read "Visual editor" on the page again, because a sentence about the old picture can be false for the new one.

## Check the external links

`./gradlew check` also checks each external link of the site, in the pages, the snippets, the templates of the theme and `mkdocs.yml`.
To check only the links, run `./gradlew checkExternalLinks`.
`checkExternalLinks` fails on a URL under no base URL of the `links` block of `automation/links/build.gradle.xdl`, and on a URL under `allowed` that does not work.
It also fails on a base URL of this block that matches no URL of the site.
When you link to a new site, add its base URL to the `allowed` list of this block.
For the lists `allowed`, `unchecked` and `untilLaunch`, and how `checkExternalLinks` works, see [Links](build-logic/README.md#links) in `build-logic/README.md`.

## Rules for the content

### Versions and links

- Never write a version, a download URL, a Maven coordinate, a clone URL or a checksum from memory.
  Copy it from its source.
- Do not write the Gradle version in a page.
  Include the files in `snippets/gradle/` with `--8<--`.
  Inside a line, such as in the label of a button, write the token `{{ gradle_version }}`, which `hooks/gradle_version.py` replaces.
  Each page, except the home page, has a pill above its title, with the version of `snippets/gradle/version.txt`.
  `hooks/gradle_version.py` reads this version for the templates of the theme.
- The performance numbers are only in `snippets/performance/report.json`, the copy of the report that `./gradlew updateSnippets` writes.
  Do not edit this copy.
  `snippets/performance.json` names the scenarios of the report that the site shows, with their names on the site and their charts.
  In a page, write a token, such as `{{ perf.first-use.vs-kotlin }}`, and `hooks/performance.py` replaces it with a value of the report.
  For the chart, write `<!-- performance-chart -->`, and the hook draws the chart in its place.
  For the chart of the scenarios with a `chart` key, such as `ide-sync`, write `<!-- performance-chart ide-sync -->`.
  Do not copy a number into a page.
  Never write in a page the Gradle version that the benchmark measured.
- The command to find the tools of a build is only in two files of `snippets/`: `tools-path.sh` and `tools-on-path.sh`.
  Include these files, and do not copy the command.
  If the command changes, only these files change.
- A link to a source file in gradle/xdl, gradle/gradle or gradle/xdl-sample-build names a tag or a commit, not a branch.
  A branch moves, and the file can then differ from the text of the page.
  For Acme Store, use the link references in `snippets/acme/links.md`.

### Code examples

- On the Gradle pages, use only the greeting domain: a build that greets, and the plugins that such a build uses, such as `com.example.docs`.
  Each sample of this domain is a build in `samples/`.
  Its greeting plugin has the id `com.example.greeting`.
  The code of Acme Store appears only on "Explore a sample build".
  "Wrap existing plugins" on "Work with other plugins" contains a link to that page, for the wrappers of a complete build.
  On the language pages, use the examples of the specification.
- On the Gradle pages, include each XDL block from `snippets/`, so that the snippet build checks it.
  It comes from a sample, a variant, a build that `gradle init` writes, or a file that a sync of a sample writes.
  The commands of a "Terminal" block stay in the page.
- Include each file tree of a sample, of the starter build or of Acme Store from `snippets/` too.
  Its notes, its collapsed folders and its hidden entries are in the entry of its build in `automation/snippets/build.gradle.xdl`.
- On a language page, an effective definition is a text tree, `name: Type = value (provenance)`, in a block with the class `xdl-effective` and the title "Effective definition".
  The title can name the file, such as "Effective definition of server.xdl".
- An example on a language page can require several files, such as a defaults rule in a settings layer.
  For such an example, write that it works only in a host program that sets up its layers, and name the layers.
- On a language page, include each XDL block, message and effective definition from `snippets/language/`, so that the build checks it.
  To change an example, edit it in `language/<page>/<example>/`, then run `./gradlew updateSnippets`.
  Include the files of one example in as many places as you need, also on several pages.
  Make a second example only when its files differ, and a variant for a smaller difference, in `variants/<name>/` of the example.
- The run of an example or of a variant must give no message, unless its `example.properties` declares `messages=true` or `messages.<variant>=true`.
  Then `messages.txt` lists them, and the build compares them with the messages of the run.
  A block that shows fewer messages includes a line range of the file, as in `--8<-- "language/packages/qualified/bare/messages.txt:3:3"`.
  For the other keys of `example.properties`, see [`build-logic/README.md`](build-logic/README.md#descriptors).
- On the Gradle pages, the snippet build writes the messages and the effective definitions, from its runs of the variants, of `toolRuns` and of `effective`.
- Give a pair the class `xdl-playground` when the playground evaluates its schema and its configuration as written, as in `<div class="grid pair xdl-playground" markdown>`.
  `hooks/playground_links.py` then writes the link *Open in playground* under the pair.
  Give no class to a pair that works only with other files or layers.
  The strict build fails when a pair with the class does not contain one schema and then one configuration.
  The check fails when a pair with the class includes an example that the playground bundle cannot validate, such as an example with layers.
- Give the same class to a picture of a build, such as the story of the starter build in `snippets/starter-story.md`, as in `<div class="xdl-picture xdl-playground" markdown>`.
  The hook then writes the link under the picture.
  The link contains the only schema and the only project file of the picture.
  The strict build fails when the picture does not contain one schema and one project file.
  List the two files in `pairs` of `automation/playground/build.gradle.xdl`, so that `./gradlew check` validates them with the playground bundle.
  With `effective` in the entry of the pair, `./gradlew updateSnippets` also writes the effective definition of the pair, a text tree, and `./gradlew check` compares it.
- To change a file of a sample, edit it in `samples/<sample>/`, then run `./gradlew updateSnippets`.
  The files of a sample have no comments, except the doc comments of its schemas, because their explanations are on the pages.
  A block with another state of the build, such as an error, comes from a variant.
  Its changed files are in `samples/<sample>-variants/<name>/`.
  You declare the run of the variant in the entry of the sample in `automation/snippets/build.gradle.xdl`.
  With `base`, the snippet build applies another variant first.
  With `removes`, it deletes files of the build before it copies the files of the variant.
  For an example of both, see the variants of `existing-build`.
- Put a "Download sample" button at the start of the section with the files of a sample.
  When several sections of a page contain the files of one sample, put the button at the start of the first section.
  Repeat it at the start of a later section that a reader can reach directly, such as "Publish the plugin".
  Write it as `[Download sample](../samples/<name>.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="<name>.zip" }`, where `<name>` is the name of the root project of the sample.
  `hooks/sample_zips.py` builds the zip of each folder of `samples/`, except the variants, with the Gradle wrapper of `snippets/gradle/wrapper/`.
  When a section has steps where the reader makes the changes of a variant, set `zip true` on the variant in `automation/snippets/build.gradle.xdl`.
  The hook then builds `<name>-<variant>.zip`, the sample after the changes of the variant and of its `base` variants.
  Put the button for this zip at the start of that section, with the same label.
  On a page with the steps of one sample, such as "Migrate an existing build", label the button of each step "Download the result".
  Its zip contains the build after the step.
  Do not link to the folders of the samples on GitHub.
  "Explore a sample build" has an outlined button beside the clone, for the archive of Acme Store at the commit of the snippets.
  Its link is `[acme-zip]` of `snippets/acme/links.md`.
- In the entry of a sample, the `command` is the command on the page, with the same options, such as `-q`.
- To show the output of a tool of the distribution, such as `xdl-gradle-sync`, add a run to `toolRuns` in the entry of a sample.
  Its `command` is the command on the page.
  For text piped into the tool, as in `printf '…' | xdl-fmt --lang xdl`, `command` is the tool and its arguments, and `stdin` is the text.
- Start Java code at its class or its interface, without the `package` line and the imports, and add "(excerpt)" to its title.
  For a file of a sample, set `lines` in its entry in `automation/snippets/build.gradle.xdl`, such as `lines "10:"`.
  Show a generated facade with its `package` line and its imports, as the code generator writes them.
- The names of `samples/greeting/`, such as `GreetingApp`, `greetingApp` and `recipient`, are also the names that `gradle init` generates.
  With them, the examples of the Gradle pages fit a generated build.
  Do not rename a name only on the site.
  To rename one of these names, change the templates of `gradle init` first, and then update the Gradle pages and "Create new builds".
  Also rename it in the samples that have it, with their variants: `greeting`, `other-plugins`, `one-off`, `named-elements`, `environment`, `wrap-plugins`, and the variants of `existing-build`.
  A smaller sample, such as `samples/greeting-plugin/`, can have other names, such as `Greeting` and `message`.
- Do not edit the files in `snippets/gradle/`, `snippets/acme/`, `snippets/init/`, `snippets/playground/` and `snippets/<sample>/`, or `snippets/sources.properties`.
  `./gradlew updateSnippets` writes them, and `./gradlew check` fails when they differ.
  To change an Acme Store file, change Acme Store first.
  To change a file of the starter build, change the templates of `gradle init` first.
- Each XDL example must be valid for the specification, except an example with its diagnostics or its error output after it.
  These mistakes are frequent:
    - In a configuration, you set a property with `name value`.
      `name = value` and `name: value` are wrong, except as entries of a map literal.
    - In a schema, an optional property has no default.
    - In a Gradle build, you declare plugins only in `settings.gradle.xdl`.
      A `build.gradle.xdl` file has no `plugins` block.
- Tag a code block with `xdl` for a configuration, `xdls` for a schema, `elisp` for Emacs Lisp and `lua` for Lua.
- Give every code block a title.
  Material for MkDocs shows the title in a bar above the block.
  With the CSS rules of `docs/assets/css/xdl.css`, the browser adds an icon to the bar, and a role tag for a file of a Gradle build.
  `hooks/code_titles.py` fails the strict build when a block has no title.
  Choose the title and the classes by the content of the block:

  | The content of the block | Its opening line |
  | --- | --- |
  | A whole file | `` ```xdl title="hello.xdl" `` |
  | A part of a file | `` ```xdl title="settings.gradle.xdl (excerpt)" `` |
  | A file of a Gradle build, whole or in part | Its role class too, such as `` ``` { .xdl .xdl-settings title="settings.gradle.xdl" } ``. The role classes are `.xdl-settings`, `.xdl-project`, `.xdl-descriptor`, `.xdl-reaction` and `.xdl-facade`. |
  | Shell commands | `` ```bash title="Terminal" `` |
  | The output of a command | `` ``` { .text .xdl-output title="Output" } `` |
  | A file tree | `` ``` { .text .xdl-file-tree title="File tree" } `` |
  | Commands typed in another tool | `` ``` { .text .xdl-command title="Claude Code" } `` |
  | Diagnostics or a notification | `` ``` { .text .xdl-message title="Diagnostics" } `` |
  | An effective definition | `` ``` { .text .xdl-effective title="Effective definition of server.xdl" } `` |
  | An editor configuration | The file that it goes in, such as `` ```lua title="init.lua" ``, or "Emacs configuration" when the page names no file. |
  | Anything else | A short title in sentence case, such as "List operations". |

### Steps

- In a step where the reader runs a command or checks something, show what success looks like.
  Show the output of the command, its last line, or what the editor shows.
  A reader who sees nothing cannot tell a success from a failure.
- In a step, use what the reader created in the steps before it.
  When the reader uses a file in a step, name the file, such as `app/build.gradle.xdl` of the starter build.

### Admonitions

- Pick the kind of an admonition from its content and from the text around it.
  Each kind has one purpose and one color, so that the reader knows from the color what the box contains.
  Use only these four kinds:
  - `tip`: optional help for the task of the section, such as a shortcut, another way, a step to skip, or a page that explains more.
  - `note`: a fact that the reader needs to read the text around it right, such as a limit of its scope, an exception or a precise rule.
  - `warning`: a mistake that the readers of the section are likely to make, and what it causes.
  - `info`: the requirements of a tool, and nothing else.
- The same box can have another kind on another page, for other readers.
  "No plugins block in a project file" is a `note` on "Explore a sample build", where the reader explores a build.
  It is a `warning` on "Configure a Gradle build", where the reader writes project files.

### Terms

- The *Gradle team* develops XDL and this site.
  Name it in the third person, and do not write "we".
- A *software developer* and a *build engineer* are people, with their jobs.
  Use these terms only for who someone is, as in "Two roles" on "How XDL works in Gradle".
- A *build author* edits the build definition, and a *plugin author* writes build logic.
  These are roles, and a software developer or a build engineer can have either.
  Use these terms for the work, everywhere else.
- The *build definition* is what to build, and the *build logic* is how to build it.
  In a build with XDL, the build files contain the build definition, and the plugins contain the build logic.
- The *data* of an XDL file is what the file contains, and a *value* is the content of one property.
  The data of a file is made of its values, such as a version or a list of dependencies.
  Write "data" for the content of a file, and "value" for the content of one property.
  Write that a file *contains* its data, and that the value of a property *is* something, as in "the value of `port` is `8080`".
  Do not write that a property holds or has a value, and do not write "`port` is `8080`".
  For the absence of a value, write that the property has no value, as in "`banner` has no value".
  A property has what the schema declares for it, such as its type, its schema default and its doc comment.
- Write *contains* for what something has inside it, such as a definition, a rule, a list, a plugin or a folder, as for a file.
  Do not write "holds" in the pages.
  For a rule or a policy that is valid for something, write "applies to".
- Defaults come in *layers*.
  The tools use this word in their diagnostics and their JSON, so do not use a synonym.
  Write "the layers of defaults", not "the layers ladder".
  In a Gradle build, the layers are schema, plugin, settings, project and config.
  A value that you write in a file is in `config`, the highest layer.
- *Authority* is the order between two contributors of one layer, such as two plugins.
  Do not use it for the order of the layers, and do not write "tiers of authority".
- The *priority* of a contribution depends on its layer, then on the authority of its contributor, then on the specificity of its rule.
  Write "priority" for this order, not "rank".
- A property is *required*, *defaulted* or *optional*.
  A defaulted property has a schema default, written `= value` in its declaration.
- A defaults rule and a preset have a *head*, which names their *targets*, the schema types and the traits that they contain defaults for.
  An extension has targets too, which its `for` clause names.
  Do not write "head" for an extension, for the block name of a top-level body, or for the type name of a typed record definition.
- A *preset* is a rule with a name, which the evaluator uses only where you invoke it.
  Do not call it a defaults rule, which is ambient.
  A preset whose head names another preset is a *refining preset*.
- A *refinement type* is a primitive type with a constraint, such as `type Port = Int where it in 1..65535`.
  Do not write "refinement" for a refining preset.
- A type that a schema declares is a *schema type*: a root, a record, an extension, or a union type or refinement type that a type alias declares.
  Traits, transparent type aliases, primitive types, list types, map types and `default` are not schema types.
  Write "schema type" where a reader can take it for a Java type, such as a facade.
  Bare "type" is fine where the sentence already says "the schema language", or names the kind, as in "a record type".
  Where "root", "record" or "extension" is the precise word, write that word.
- The top-level body of a configuration file is a *definition* of its root.
  Do not call it a configuration.
- A root has a declared name, such as `DeclarativePlugins`, and a block name, such as `declarativePlugins`.
  Name a root by its declared name in a sentence about the schema, and by its block name in a sentence about a configuration.
- A list composes on three *planes*: the seed, the prepends and the appends.
  Use "plane" only for these.
- The built-in type `default` is the type of a defaults rule.
  Do not write "quotation type".
- The *provenance* of a value is where the value is set.
  The tools use this word in their options and their JSON, so do not write "origin".
  On the `xdl-lsp-client` page, the provenance of a node is its *source*, the term of the edit planner of gradle/xdl.
- Gradle, the evaluator and the editor *validate* a file or a value against the schemas.
  Do not write "check" for this act.
- In XDL, you *declare* a plugin in the settings file.
  In a Kotlin or Groovy script, you *apply* a plugin to the settings or to a project.
  Gradle applies each declared plugin that has no `apply false`, and a reaction can apply other plugins.
  Do not write "apply" for what you do in an XDL file.
- Write *Configuration Cache* and *Isolated Projects* with capital letters, as the Gradle user manual does.
  Do not change the case of an identifier, an anchor or a URL, such as `#configuration-cache`.
- A *schema universe* is a set of schemas that a group of files resolves against.
  A sync finds several universes in a build.
  Do not write "schema catalog" for a universe.
- `xdl-lsp-client` prints the *exports of the evaluator* with `effective`, `explain`, `catalog` and `list-scripts`.
  Do not write "queries" for them.
- An *edit operation* is a change that you give `xdl-lsp-client edit`.
  An *operation* alone is an operation on a list or a map, such as `append`.
- A body is *closed* when its declaration has the `closed` modifier.
  Write "a body that is not closed", not "an open body".
  Do not write "closed" for a file that is not open in the editor.
- An XDL *extension* is an optional block.
  A Gradle extension of a project is a *project extension*.
  Write "extension" alone only for an XDL extension.
- *Compose* names how the contributions to a list or a map combine, how schemas extend each other, and how two unions combine.
- A reaction reads the *effective definition*, through facades.
  Do not write "the evaluated configuration".
- When a Gradle version can evaluate XDL files, the version and its distribution *include XDL*.
  Do not write "ships XDL" or "with XDL" for it.
  "A build with XDL" is another concept, a build that uses XDL.
- A Gradle *distribution* is the ZIP file of a Gradle version.
  A Gradle *installation* is a local folder of Gradle, such as the folder where the wrapper unpacks the distribution.
  The distribution includes the tools, and an editor starts them from an installation.
  Write "includes" or "is in the distribution", not "ships".
  Do not write "Gradle home" for an installation.
- The *programs* are the four tools of `tools/bin/`: `xdl-fmt`, `xdl-gradle-sync`, `xdl-lsp` and `xdl-lsp-client`.
  The *tools* are these programs and the agent skills.
- In prose, the skills of XDL are the *agent skills*.
  "XDL skills" stays only in the text of a request.
- A *self-describing build* is a Gradle build whose build files are in XDL, and whose declarative plugins declare in schemas the blocks and properties that these files can contain.
  The editors and coding agents read the schemas of these plugins, and the provenance of each value, with the tools of the Gradle distribution.
  Use the term for why coding agents work on a build that they were never trained on.
  Do not write "self-documenting build", because the description is more than the doc comments.
- A *declarative plugin* is a Gradle plugin that contains a schema, a plugin descriptor and reactions.
  On the language pages, it is also a *declarative Gradle plugin*, which names its host.
  The two names are for one concept.
- A *project root* is a root for project files, such as `JavaLibrary`.
  The root folder of an editor project is its *project root directory*.
- A *typed record definition*, `BranchName { … }`, names the branch of a union.
  Do not write "typed form" or "explicit typed record".
- The *bootstrap schema* is the built-in schema of the settings file.
  Do not write "settings schema".
- The *language server* is `xdl-lsp`.
  Write "language server" in a heading, and at the first mention in each section.
  After it, you can write "the server" in the same section.
  Where another server is near, such as the web server of a page, write "language server" each time.
- Write *the IntelliJ XDL plugin* in full, also after a mention of IntelliJ IDEA.
- On the IntelliJ IDEA page, *the IDE* is IntelliJ IDEA or Android Studio.
  Name one of the two products there only for a fact that is true for that product only, such as its version.
- `xdl-fmt` writes a file in the *canonical format*.
  Do not write "canonical form" or "formatter-canonical".
- XDL has "two languages", the schema language and the configuration language.
  Do not write "two-tier".
- With the `effective` command, `xdl-lsp-client` prints JSON.
  Do not show a text tree, `name: Type = value (provenance)`, as the output of this command.
  With *Explain Value at Cursor* (`xdl.explainValue`), an editor shows this tree for one property.
  The third pane of the playground is not this tree either.
  It is the effective view, a `.xdl` file in the canonical format, with the provenance of each value.

### Markdown copies for coding agents

- `hooks/markdown_copies.py` writes a Markdown copy of each page for coding agents, as `index.md` next to its `index.html`.
  The home page and the Playground have no copy.
  It also writes `/llms.txt`, the list of the pages in the format of llmstxt.org, and `/llms-full.txt`, with most of these copies in one file.
- The hook converts the HTML of each page, so you write a page as usual.
  After you change a page, read its copy in `_site/<page>/index.md`.
  For the form of tabs, admonitions and the other markup of Material for MkDocs in a copy, see the docstring of the hook.
- Give each page of the nav, except the home page, a `description` in its front matter, as in `description: "How to …"`.
  Write a phrase that names the content of the page, under the [Writing style](#writing-style).
  The description is the note of the page in `/llms.txt`, and Material for MkDocs writes it into the `<meta name="description">` of the page.
  The hook fails the strict build when a page of `/llms.txt` has no description.
  The home page is not in `/llms.txt`, so it requires no description.
- The hook writes a section of `/llms.txt` for each top-level section of the nav.
  When a top-level section of the nav starts with other sections, such as Documentation, the hook writes a section of `/llms.txt` for each of them.
- `extra.llms` in `mkdocs.yml` contains the summary of `/llms.txt`, and the pages of its section "Optional".
  `/llms-full.txt` has no copy of these pages.

## Writing style

These rules are for the prose, the headings and the diagram labels of the pages in `docs/`, and for the README, `build-logic/README.md` and this file.
They are not for the headings of the home page.
They are not for:

- code blocks and code spans;
- text quoted from elsewhere, such as the heading of another document, a message or a menu item.

These rules are an adaptation of rules 3, 7 and 11 to 16 of the code comment guide of gradle/xdl, `contributing/code-comments.md`.
That guide is based on George Orwell's essay "Politics and the English Language", and on ASD-STE100, Simplified Technical English.

### How to use the rules

The reader of a page wants to use XDL, and reads the page to learn it.
They work in their editor and in their build.
They know the actors of a page by their roles: you, a build author, a plugin author, the editor, Gradle and the tools.
Write each sentence so that the reader understands it on the first reading.

- Each rule has numbered checks, such as check 4.2, most of them with their reason.
- When a sentence is harder to understand under a check of rules 3 to 8, break that check for that sentence.
  A reviewer can question the break.
  Even with a break, the sentence has at most 30 words.
  For example, a sentence of 26 to 30 words is right where a split would separate a term from its definition.
- Never break rules 1, 2 and 9.
  The reader believes a false sentence, and takes a second term for a second concept.
- Do not get around a rule with a substitute, such as "solely" for "only".
  The reader reads the substitute as the word that it stands for, and a reviewer reads it as avoidance.

### 1. Describe things as they are, in the present tense

**1.1** Say what XDL, Gradle and the tools are and do, in the present tense.
Do not say what they were, what changed, or what they will do.
The Roadmap and "DCL prototype" are the exceptions, because their subjects are what comes next and what came before XDL.
The reader uses the documented Gradle version, so a sentence about another state describes what they cannot see.

> Bad: "Gradle now validates each project file against the schemas of its plugins."
>
> Good: "Gradle validates each project file against the schemas of its plugins."

### 2. Keep a sentence only when it is true

**2.1** A sentence that is ambiguous, incomplete, out of date or wrong is worse than no sentence.
Correct it, or delete it.

**2.2** When you change a sentence, rewrite it for its intent, and do not patch its words.
The old sentence is a claim, not a source.
Check each of its statements against the [sources of truth](#sources-of-truth) before you keep it.
A wrong statement in a better sentence is still wrong.

**2.3** Use an absolute, such as "every", "never", "always" or "nothing", only where the source states it with no exception.
Otherwise, state the condition under which the statement is true.
An absolute is false at its first exception, and the reader takes it to be true everywhere.

> Bad: "IntelliJ IDEA always starts the language server of the build."
>
> Good: "In a trusted project, IntelliJ IDEA starts the language server of the build's Gradle installation."

### 3. Give a sentence one topic and at most 25 words

**3.1** A sentence has one topic.
It contains a fact and at most its reason or its consequence, with "because", "since", "so" or "so that".
A fact with its reason and its consequence makes two sentences.
With three of them in one sentence, the reader must remember all three before they understand any of them.

**3.2** A sentence has at most 25 words.
Count the words between the spaces.
A code span and an editor tag each count as one word.
The label of a list item, such as **Diagnostics:**, does not count.
In a list item or a table cell, count the words of each sentence apart from the text around it.
Cut every word that adds nothing.
In a long sentence, the reader must remember its start until its end.
ASD-STE100 has the same limit for a descriptive sentence.

**3.3** When its cases make a sentence longer than 25 words, write the cases as a list.
When no split fits a sentence, that place of the page contains too many facts.

> Bad: "`updateSnippets` resolves the Gradle distribution and runs `gradle init` with it, then copies the Acme Store snippets from the commit that `-PacmeRef` names, and records that commit."
>
> Good: "`updateSnippets` resolves the Gradle distribution, and runs `gradle init` with it. Then it copies the Acme Store snippets from the commit that `-PacmeRef` names."

**3.4** Do not start a sentence with "So", or with a substitute, such as "Thus", "Therefore", "As a result" or "That is why".
The reader understands such a sentence only with the sentence before it.
"So" has several uses, such as before a consequence, an example or an instruction, and the reader has to find which use it has.
Replace "So" with what fits its use:

- for a consequence, one sentence with its cause, joined by "because" or "so", or only the consequence, when the reader understands it without its cause;
- for an example, "For example";
- for an instruction, the imperative, with its condition first;
- for a summary of the sentences before it, a sentence with its new fact, or no sentence when it contains no new fact.

You can start a sentence with "Then" for a step that follows another step, as in the example of check 3.3.

> Bad: "VS Code reads the `xdl.*` settings when it loads the extension. So after you change a setting, run *Developer: Reload Window*." "So `ratio: Float = 1` is a schema error."
>
> Good: "After you change an `xdl.*` setting, run *Developer: Reload Window*, because VS Code reads the settings when it loads the extension." "For example, `ratio: Float = 1` is a schema error."

### 4. Name the actor, and give a thing only the verbs of what is true of it

**4.1** Name the actor of each act by its role, as the reader knows it.
The actors are you, a build author, a plugin author, the Gradle team, and the programs that run.
These programs are the editor, Gradle, a Gradle plugin and its reactions, a Gradle task, and the wrapper.
They are also the language server, the evaluator, the tools, such as `xdl-fmt`, and a coding agent.
In this file and the READMEs, they are also MkDocs, its hooks, the workflows, the browser and the benchmark.
The reader looks for these actors in each sentence, because they work with them.

**4.2** A program can be the subject of a verb that names what it does.
Examples are "Gradle validates the file" and "the editor formats the document".
A verb that names a search or a computation stays, as in "the evaluator finds the conflict".

**4.3** Anything else is not an actor, such as:

- a file, a schema, a value, a rule, a cell or a message;
- a page, a section, a link, a key or a tag;
- an editor package.

Such a thing can be the subject of a verb that names what is true of it, such as "has" or "contains".
It can also be the subject of a relation that the language defines, such as "matches", "takes precedence over", "composes" or "seals".
A schema declares its types, because a declaration is a term of the language.
A defaults rule or a preset sets values for the definitions that it applies to.
The operations of its body, such as `seed` and `append`, are still acts of the author, as in "you seed `tags`".
Such a thing is never the subject of an act, such as "runs", "starts", "applies", "seeds", "shows" or "tells".
Name the actor of the act instead.

> Bad: "A package runs the wrapper only in a build that you trust." "The settings file seeds `tags`." "As [Presets](gradle/builds.md#presets) tells."
>
> Good: "The editor runs the wrapper only in a build that you trust." "In the settings file, you seed `tags`." "See [Presets](gradle/builds.md#presets)."

**4.4** No thing, a program included, is the subject of a verb that names a state in a mind.
These verbs are "see", "notice", "know", "learn", "understand", "remember", "forget", "want", "need" and "try".
Other such verbs are "decide", "avoid", "rely on", "expect", "assume", "care", "believe", "hope" and "tell apart".
Write the effect in the program instead, because the reader looks for an effect, not for a state in a mind.
For "need" and "expect", the effect can be "requires", "works only with" or "accepts only".
You can also tell the reader what to do, as in "Install the tree-sitter CLI".

> Bad: "The plugin knows the schemas of its dependencies." "The task needs the tree-sitter CLI."
>
> Good: "The plugin has the schemas of its dependencies on its classpath." "To build the grammars, install the tree-sitter CLI."

**4.5** Give a program a plain action verb, such as "uses", "reads", "returns", "builds" or "rejects".
Do not give it a figure of speech, such as "rides", "lands on" or "answers to".
For a call, write "calls X", not "goes through X".
With a figure, the reader translates it into the fact, and two readers can translate it into two facts.

### 5. Use the passive voice only when the actor is unknown or does not matter

**5.1** Use the passive voice only when the actor is unknown or does not matter, as in "the file is read once".
When the actor is known, name it.
A person is a known actor too, such as you, a build author or a plugin author.
When the reader acts, the actor is "you".

**5.2** A passive with a "by" phrase names its actor, so write it in the active voice.
Write "Gradle applies the plugin", not "the plugin is applied by Gradle".

**5.3** When the active voice requires a verb of check 4.4, state the fact that the verb stands for.
For example, write "the language server reads the manifest of the sync" for "the manifest is expected by the language server".

**5.4** A participle that describes a state or a value is not the passive voice.
Examples are "the method is deprecated" and "the rules, sorted by name".
With such a participle, the sentence stays on what it is about.
Its "by" phrase can name a thing that does not act.

> Bad: "The universe files are written, and then the manifest is written."
>
> Good: "The sync writes the universe files, and then the manifest."

### 6. Use plain words

**6.1** Use everyday words.
Write "use", not "utilize", "so", not "consequently", "for example", not "e.g.", and "that is", not "i.e.".
Do not write "etc.", but name the items.
Write "only X", not "X alone", and "the only X", not "the one X".
Repeat the noun instead of "the one" or "this one".
Write "when" or "after", not "once", as a conjunction.
The terms of XDL (root, trait, preset), of Gradle (settings, plugin, task) and of programming (classpath, cache) are not jargon.
The reader understands an everyday word on the first reading.

**6.2** Write an abbreviation in full at its first use on a page, such as "the Configuration Cache (CC)".
These abbreviations require no full form: JVM, JDK, JSON, JSON-RPC, ABI, API, ID, IDE, CI, CLI, CPU, SDK, LSP, URL, URI, DSL, FAQ and SHA-256.
Neither do the names of languages, such as XDL, YAML and CSS.

**6.3** Use American spelling, such as "behavior" and "color".
With one spelling for each word, a search for the word finds every use of it.

**6.4** Write the plain fact, not a figure of speech.
Write "in the implementation", not "under the hood", "by default", not "out of the box", and "with no extra work", not "for free".
State a fact, and do not coin it into a slogan.
A word that the specification defines as a term, such as poison, floor or seal, is not a figure.

**6.5** Write the word, not a symbol that stands for it, such as "to" or "becomes" for `→`.
Write a range in words, such as "lines 5 to 11", never with `..` or in interval notation.
A symbol has several readings, and the reader has to find the right reading.
Write a menu path as IntelliJ IDEA shows it, with `|` between its items, such as Settings | Languages & Frameworks.
Write each key of a shortcut in a `<kbd>` element, with nothing between the keys.
For macOS, write the symbols of the modifiers, such as `<kbd>⌥</kbd><kbd>⌘</kbd><kbd>L</kbd>`.
For Windows and Linux, write the names of the keys, such as `<kbd>Ctrl</kbd><kbd>Alt</kbd><kbd>L</kbd>`.
Give both shortcuts, as "… on Mac, … on PC", where PC stands for Windows and Linux.

**6.6** A link or a button to read on, such as "Read the guide", can end with `→`.
There, the arrow marks the link and stands for no word.
Join it to the last word with `&nbsp;`, as in `[Read the guide&nbsp;→](gradle/builds.md)`, so that the browser never breaks the line before it.

### 7. Do not emphasize

**7.1** Cut a word that only adds emphasis, such as "exactly", "very", "really", "simply", "just" or "genuinely".
Without such a word, the sentence names the same thing and states the same fact.
Keep "own", "whole" and "itself" only for a contrast that the sentence states, as in "its own layer, not the layers above".
Write "is not an X", not "is no X".
"Exact" is not emphasis where it means equality, as in "the exact version".
After a word of emphasis, the reader looks for a contrast, and without one, they look for a contrast that is not there.

**7.2** Do not use capital letters, bold or italics for emphasis.
Give the contrast in words, such as "the first match, not the last".
Bold marks a label, such as the first words of a list item.
Italics mark a term at its definition, and the name of an editor command.

**7.3** There is one exception: the word "experimental", in a sentence about the status of XDL.
It is bold and red, as the "Experimental" ribbon of the site is, so that no reader misses it.
Write `{ .xdl-experimental }` after the word in bold, or after the link: `**experimental**{ .xdl-experimental }`.
Its color in each scheme is in `docs/assets/css/xdl.css`.

### 8. Use no dash, and no colon between two clauses

**8.1** Do not use an em dash (`—`) or an en dash (`–`), and do not use ` -- ` or ` - ` in their place.
A hyphen is only for a compound word, such as "byte-for-byte".
A dash has many uses, and the reader has to find which use it has.
Replace a dash with what fits its use:

- before a list, a colon;
- before an explanation, a new sentence, or "because";
- before a consequence, a new sentence;
- around an aside, commas or parentheses;
- before a contrast, "but";
- in a range, "to".

A heading of another document, a name or a message, quoted as it is, keeps its dashes.

**8.2** Do not join two clauses with a colon.
Between two clauses, the reader cannot tell from a colon whether the second clause is a reason, a consequence or a case.
Write a period or "because" instead.
Use a colon before a list, a quotation, a code block, or the text after a label.
A label with no verb, or a sentence with a verb, can end with a colon before a list.
A case followed by its explanation is two clauses too, such as "No sync: the server uses one universe."
Write it as a sentence, or with "when" or "without".
Use a semicolon only before a contrast, or at the end of a list item that continues the sentence before the list.

> Bad: "The settings file is special: it is the only file that declares plugins." "No sync: the server uses one universe."
>
> Good: "You declare plugins only in the settings file." "Without a sync, the language server uses one universe."

### 9. Use one term for each concept

**9.1** Use one term for each concept, and the same term on every page.
Do not change the term for variety, and do not use one term for two concepts.
The reader takes a second term for a second concept, and one term for one concept.

**9.2** When the specification or the tools have a term for a concept, use that term.
The terms in [Terms](#terms) are fixed.
Before you coin a term, search the pages and [Terms](#terms) for one.
When you coin a term close to a term of the specification, say how the two differ.

**9.3** In prose, the name of the languages is XDL.
The two languages are the schema language and the configuration language.
Write `xdl` and `xdls` only as file extensions or as code.

**9.4** Take care with close concepts.
For example, a root has a declared name, such as `JavaLibrary`, and a block name, such as `javaLibrary`.
Write "the declared name of the root" or "the block name of the root", because "the name of the root" fits both.

**9.5** At the first use of a term on a page, link to the section with its definition, unless the definition is on the page itself.
At the link, the reader reaches the definition from the first use of the term.

### 10. Start a heading with its topic, not with an article

**10.1** Start a heading that names a topic with its noun, not with "The", "A" or "An".
Write "Language server", not "The language server", and "Status of XDL", not "The status of XDL".
The reader scans the headings by their first words, and "The" contains no information.

**10.2** These checks are also for the title of an admonition.
Keep the article in a heading or a title that is a sentence, such as "The playground requires JavaScript".

## Files that are easy to break

- `./gradlew updateSnippets` writes `docs/assets/playground/xdl-playground-app.js`, from gradle/xdl.
  Do not edit it.
- `./gradlew updateSnippets` writes `snippets/language/`, from the examples of `language/`.
  Do not edit it, and edit the examples instead.
- The playground samples are `overrides/playground/schema.xdls` and `overrides/playground/config.xdl`.
  `./gradlew check` validates them, and the other pairs of `automation/playground/build.gradle.xdl`, with the playground bundle, in Node.js.
  To check only these pairs, run `./gradlew :automation:playground:check`.
- With `redirect_maps` in `mkdocs.yml`, MkDocs keeps old URLs working.
  Do not remove an entry.
  When you move or rename a page that is on declarative.gradle.org, add a redirect from its old path.
- Do not move `docs/gradle/builds.md` and `docs/gradle/plugins.md`.
  The comments of the builds that `gradle init` generates link to `/gradle/builds/` and `/gradle/plugins/`.
  A build author can keep these comments for years.
- Only the build that deploys declarative.gradle.org turns on analytics, through the `SITE_ANALYTICS` variable in `cd.yml`.
  Do not set `extra.analytics.provider` in `mkdocs.yml` to a fixed value.
  The reason is in the comment in `mkdocs.yml`.
- Only the build that deploys declarative.gradle.org writes the line "Base URL:" of `/llms.txt`, through the `LLMS_BASE_URL` variable in `cd.yml`.
  Do not set `extra.llms.base_url` in `mkdocs.yml` to a fixed value.
  With a fixed value, an agent resolves the relative links of a preview of a pull request against declarative.gradle.org.
- The colors are in `docs/assets/css/xdl.css`, and the colors of the Playground are in `docs/assets/css/playground.css`.
  When you change a color, look at it in the light scheme (`default`) and in the dark scheme (`slate`).
  Text must have a contrast of 4.5 to 1 or more on its background, in both schemes, with two exceptions:
    - the code blocks and the playground, which have the colors of XDL in IntelliJ IDEA, with its Darcula theme;
    - the white text on the gradient of gradle.org, in the announcement banner and in two bands of the home page, as on gradle.org.
- `docs/assets/brand/social-card.png` is the image of the link previews of every page, on Slack and on social sites.
  It has the title of the home page.
  When you change that title, change it in `social-card.svg` too, next to the image.
  Then render the image again, with the font Lato installed:

  ```bash
  cd docs/assets/brand && rsvg-convert -w 1200 -h 630 social-card.svg -o social-card.png
  ```

- When another page links to a heading, give the heading an explicit anchor, for example `## Update the Gradle wrapper { #wrapper }`.
  With an explicit anchor, the link still works after you change the text of the heading.
