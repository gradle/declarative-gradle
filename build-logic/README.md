# The site build

`build-logic/` contains the four declarative plugins of the build of this site:

- `local.snippets` writes and checks the snippets, the files in `snippets/` that the pages include.
  It also checks the playground samples.
  To run it, see [`CONTRIBUTING.md`](../CONTRIBUTING.md#update-the-snippets).
- `local.language` writes and checks the examples of the language pages, the files in `snippets/language/`.
  To run it, see [`CONTRIBUTING.md`](../CONTRIBUTING.md#update-the-snippets).
- `local.performance` writes and checks the copy of the performance report of gradle/xdl, the files in `snippets/performance/`.
  To run it, see [`CONTRIBUTING.md`](../CONTRIBUTING.md#update-the-snippets).
- `local.links` checks the external links of the site.
  To run it, see [`CONTRIBUTING.md`](../CONTRIBUTING.md#check-the-external-links).

Gradle applies the four plugins from the `plugins` list of `settings.gradle.xdl`.
`automation/snippets/build.gradle.xdl` contains the `snippets` block, `automation/playground/build.gradle.xdl` contains the `playgroundSamples` block, and `automation/language/build.gradle.xdl` contains the `languageExamples` block.
`automation/performance/build.gradle.xdl` contains the `performanceReport` block, and `automation/links/build.gradle.xdl` contains the `links` block.
The `playgroundSamples` and `languageExamples` blocks carry the trait `NodeRuntime`, and a defaults rule of `settings.gradle.xdl` gives its Node.js version to both.
The tasks resolve the paths of the repository, such as `snippets/` and `docs/`, from the root of the repository.
A task that checks committed files runs after the tasks that write them, but does not depend on them.
So a check updates no file.
`SiteBuild` in `local.common` lists these tasks, the `updateSnippets` tasks of the projects in `automation/`, except `:automation:links`.

## Snippets

### Tasks

- `updateSnippets` writes the snippets into `snippets/`, and the bundle of the playground into `docs/assets/playground/`.
- `check` writes them again under `automation/snippets/build/`, and compares them with the committed files.

### Versions

By default, the plugin uses the newest Gradle version of the stream in `automation/snippets/build.gradle.xdl`, at or above its floor and below its ceiling.
`updateSnippets` records this version, and the commit of Acme Store with its tag, in `snippets/sources.properties`.
`check` reads the versions from this file, so it does not fail after the release of a new Gradle version.

### Sources

You configure the sources of the snippets in the `snippets` block of `automation/snippets/build.gradle.xdl`.
`build-logic/src/main/xdl/snippets.xdls` declares this block, with a doc comment on each property.

The plugin writes every file in `snippets/`, except `performance.json`, the files in `performance/`, and the two shell snippets `tools-path.sh` and `tools-on-path.sh`.
In `snippets/gradle/wrapper/`, it writes the Gradle wrapper of the documented version, from a run of `gradle wrapper`.
For a local installation, this run does not test the URL of the distribution, because the nightly of its version can be gone.
The zips of the samples contain this wrapper, and `hooks/sample_zips.py` builds them during `mkdocs build`.
The plugin renders the file tree of Acme Store from the files of its commit in git, not from the working tree of the clone.
For a variant, the plugin starts from the sample, or from the variant that its `base` names.
Then it deletes the paths of the `removes` of the variant, and copies the files of the variant over the result.
The plugin lists the variants with `zip true` in `snippets/<sample>/variant-zips.txt`, and the hook also builds a zip for each of them.
For each such variant, the plugin writes these steps in `snippets/<sample>/variants/<name>/zip.txt`, and the hook repeats them to build the zip.

### The playground bundle

The plugin also writes the bundle of the playground, `docs/assets/playground/xdl-playground-app.js`, from the module `org.gradle.xdl:xdl-playground-app-bundle` of gradle/xdl.
It takes the version of this module from the documented Gradle: the version of the `xdl-*.jar` in its `lib/` folder.
Gradle reads this version when it plans the tasks, so the plugin resolves the Gradle installation then, in `DocumentedGradle` and not in a task.
It takes `xdl-playground-app.js` out of the zip of the module, and minifies it with the Closure Compiler of the `playground` block, in `SIMPLE` mode.
When no repository has the module at the XDL version of the documented Gradle, pass a checkout of gradle/xdl with `--include-build`.
The plugin shares the minified bundle with `:automation:language`, through a variant with the usage `xdl-playground-bundle-minified`.
With `-PgradleInstallation` or `-PgradleVersion`, the variant contains the bundle of `updateSnippets`, and else the bundle of `check`.
Gradle then takes its project `:xdl-playground-app-bundle` in place of the module, whatever the version.

Two builds of the bundle from one commit can differ in the order of the interfaces of some classes, which the Kotlin/JS compiler writes.
`check` can then fail when Gradle builds the bundle again in the checkout, such as with `--rerun-tasks`.

### Checks

`updateSnippets` and `check` fail when:

- no Gradle version matches the stream, the floor and the ceiling;
- one of the XDL tools is not in the `tools/` folder of the Gradle installation, or in the folder that `-Ptools` names;
- the `projects` task of Acme Store fails with this Gradle version, which `checkAcme` runs before `generateAcmeSnippets`;
- a run of `gradle init`, or the build of its output, fails;
- the starter build has no line for the change of the `init` entry, or `:app:greet` fails after the change;
- the run of `gradle wrapper` fails;
- the build of a sample fails, or the build of a variant does not end with the outcome in `automation/snippets/build.gradle.xdl`;
- a tool run of a sample does not exit with the code in `automation/snippets/build.gradle.xdl`;
- `xdl-fmt --check` fails on an XDL snippet that the plugin writes;
- an XDL snippet that the plugin writes does not parse;
- the `lib/` folder of the documented Gradle contains no `xdl-*.jar`, or `xdl-*.jar` of several versions;
- no repository and no included build has the module of the playground bundle at the XDL version of the documented Gradle.

`xdl-fmt --check` runs on the snippets, not on the whole files of the `gradle init` runs, because only the snippets are on the pages.

For a file that does not parse, `xdl-fmt --check` exits with 2, and the plugin shows the parse error in its failure.

`check` also fails when a file in `snippets/`, or the bundle of the playground, differs from what the plugin writes.

### The playground samples

The playground samples are `overrides/playground/schema.xdls` and `overrides/playground/config.xdl`.
`check` runs `checkPlaygroundSamples`, which checks the pairs of the `playgroundSamples` block with the committed playground bundle.
These pairs are the playground samples, and the pairs of the pages outside the language examples, such as the starter build of the home page.
For a pair with an `effective` file, `updateSnippets` of `:automation:playground` writes the effective definition that the bundle returns, and `checkPlaygroundSamples` fails when the file differs.
`copyPlaygroundCheckScript` copies the script of the check, a resource of the plugin, into `automation/playground/build/playground/`.
`checkPlaygroundSamples` runs this script in Node.js, and fails in two cases:

- `validate` of the bundle returns a diagnostic for one of the files;
- `formatSchema` or `formatConfig` of the bundle returns a text that differs from the file.

With the rules of the playground, `validate` accepts the `fast {}` of `config.xdl`, which `xdl-lsp-client validate` rejects.
For a file that does not parse, the format functions return its text unchanged, and `validate` returns its parse error.

The task `nodeSetup` of the node-gradle plugin, `com.github.node-gradle.node`, downloads the Node.js version of the trait `NodeRuntime` from nodejs.org.
It unpacks Node.js in `automation/playground/.gradle/nodejs/`.
The node-gradle plugin adds the repository of Node.js to its project.
Gradle then resolves the dependencies of that project from this repository only, not from the repositories of `settings.gradle.xdl`.
The check has a project of its own, `:automation:playground`, because `:automation:snippets` resolves Closure and the playground bundle from those repositories.
`checkPlaygroundSamples` runs after `:automation:snippets:updateSnippets`, which can write a new bundle.

## Language examples

### Tasks

- `updateSnippets` writes the snippets of the language pages into `snippets/language/`.
- `check` writes them again under `automation/language/build/language/`, and compares them with the committed files.

`planLanguageExamples` reads the examples and their descriptors.
`runBundleExamples` runs them in the playground bundle, and `runJvmExamples` runs them on the XDL libraries.
`writeLanguageSnippets` checks the runs, and writes the snippets.

### Examples

Each example is a folder `language/<page>/<example>/`, with its `.xdls` and `.xdl` files.
The `.xdls` files are the schemas, and the `.xdl` files are the configurations.
A variant is a folder `variants/<name>/` of its example, with only the files that differ.
The plugin lays the files of a variant over those of its example, and runs each example and each variant.
For each run, it writes into `snippets/language/<page>/<example>/`, or into its subfolder `<variant>/`:

- the files of the example or of the variant, except the hidden ones;
- `excerpts/<file>`, the excerpts of these files;
- `messages.txt`, the messages of the run, when the run declares them;
- `<file>.effective.txt`, the effective definition of each configuration, and `<file>.effective.excerpt.txt`, its excerpt.

### Descriptors

The `example.properties` of an example contains the exceptions to these conventions, with these keys:

| Key | Meaning |
| --- | --- |
| `hidden=<file>,…` | The files of the example that the plugin does not copy, because no page shows them. |
| `excerpt.<file>=<lines>` | The lines of an excerpt, such as `15:21,27:31`, as in `automation/snippets/build.gradle.xdl`. |
| `effective.<file>=<lines>` | The lines of an excerpt of the effective definition of a configuration. |
| `layer.<file>=plugin` or `settings` | The layer of a configuration with defaults rules or presets. |
| `document.<file>=<name>` | The name of the document of a file, such as `com.acme.jvm`, which the provenance labels show. |
| `messages=true` | The run of the example gives messages, and `messages.txt` lists them. |
| `canonical=false` | The files of the example are not in the canonical format, on purpose. |

`excerpt`, `effective`, `layer` and `document` can name a file of a variant, as in `layer.invoke/workspace.xdl=settings`.
The layer and the document name of a file of the example also apply to its variants.
`messages.<variant>=true` and `canonical.<variant>=false` apply to one variant.

### Runs

The plugin runs each example in the playground bundle, in Node.js, as `checkPlaygroundSamples` does.
It runs an example with several schema files, or with a layer, on the XDL libraries instead.
The XDL libraries run in a worker, with a classloader of their own.
In the worker, a host puts each file with a `layer` key in its layer, and evaluates the other configurations in the layer `config`.
It names each document after its file, or after its `document` key.
For every example, the plugin compares each file with its canonical format, which the bundle gives.

The plugin resolves the XDL libraries at the XDL version of the documented Gradle, as `local.snippets` resolves the playground bundle.
With `-PgradleInstallation` or `-PgradleVersion`, it takes that Gradle, and else the Gradle of `snippets/sources.properties`.
With `--include-build`, Gradle takes the projects of the gradle/xdl checkout in place of these libraries.
`compileLanguageHost` compiles the host, the resource `local/language/host/JvmHost.java` of the plugin, against these libraries.
So the host compiles and runs against one XDL version, and build-logic names no XDL type.
The worker calls the host by reflection, with JDK types.
The node-gradle plugin adds the repository of Node.js to the project, so the `languageExamples` block lists the repositories of the XDL libraries.
`runBundleExamples` runs the minified bundle of the variant of `:automation:snippets`, which the `bundleProject` of the block names.
So the bundle and the XDL libraries have one XDL version, and `checkSnippets` proves that this bundle is the committed one.

### Checks

`updateSnippets` and `check` fail when:

- the messages of a run differ from its `messages.txt`, or a run gives messages that its descriptor does not declare;
- a file is not in the canonical format, unless its example or its variant declares `canonical=false`;
- a pair of a language page has the class `xdl-playground`, and includes an example that runs on the XDL libraries;
- a descriptor has a key that the plugin does not know, or names a file or a variant that the example does not have.

`check` also fails when a file in `snippets/language/` differs from what `updateSnippets` writes.

## Performance report

### Tasks

- `updateSnippets` writes `snippets/performance/report.json`, the copy of the last performance report of gradle/xdl, and `snippets/performance/source.properties`.
- `check` takes the report again, and compares it with the committed copy.

### Source

You configure the source of the report in the `performanceReport` block of `automation/performance/build.gradle.xdl`.
`build-logic/src/main/xdl/performance.xdls` declares this block, with a doc comment on each property.
The block names the repository of the reports, a ref of it, and its folder of the reports.
This folder contains a folder for each measurement, named after its date, with a `report.json`.

`updateSnippets` clones the repository into `automation/performance/build/`, and takes the report of the last date at the ref.
It copies the report byte for byte.
It records the commit and the path of the report in `source.properties`.
`check` reads the commit and the path from this file, so it does not fail after a new report.

With `-PperformanceRef=<ref>`, `updateSnippets` takes another branch, tag or commit of the repository.
With `-PperformanceRef=<folder>`, it takes the commit that a local clone has checked out, and `check` looks for the commit of `source.properties` in this clone.

The plugin does not read the content of the report.
`hooks/performance.py` reads it during `mkdocs build`, with `snippets/performance.json`, which names the scenarios of the report that the site shows.
So `mkdocs build`, and not `check`, fails when the report lacks one of these scenarios, or has another format.

### Checks

`updateSnippets` fails when:

- the repository does not have the ref;
- the commit has no `report.json` in a folder of the folder of the reports.

`check` fails when:

- `snippets/performance/source.properties` is missing;
- the repository has no such commit, or the commit has no such report;
- `snippets/performance/report.json` or `snippets/performance/source.properties` differs from what `updateSnippets` writes for this commit.

## Links

### Tasks

- `extractLinks` writes each URL of the site, with its locations, into `automation/links/build/links/links.txt`.
  It also writes the unique URLs, without their fragment, into `urls.txt`, in the same folder.
  When `updateSnippets` runs in the same build, `extractLinks` runs after it, because it reads `snippets/`.
- `checkExternalLinks` checks each URL of `urls.txt`, and `check` depends on it.

### Where the URLs come from

`extractLinks` reads the Markdown of `docs/`, the files of `snippets/` and `overrides/`, and `mkdocs.yml`.
It skips `snippets/gradle/wrapper/`, because the files of the wrapper are not on the pages.
It skips `snippets/performance/report.json` too, because the pages show the numbers of the report, and not its URLs.
A URL starts at `http://` or `https://`.
It ends before whitespace, `<`, `>`, a quote, a backtick, `]`, or a `)` that no `(` of the URL matches.
A final `.`, `,`, `;`, `:`, `!` or `?` is not a part of the URL.
A location is in the file that contains the URL, such as a file of `snippets/`.

A line of `links.txt` is `path:line:column`, a tab, then the URL.
The column starts at 1, and the lines are sorted by location.

### The lists

`build-logic/src/main/xdl/links.xdls` declares the `links` block, which contains three lists of base URLs:

- `allowed`: `checkExternalLinks` requests each URL under these base URLs, and fails when one does not work.
- `unchecked`: the task allows these URLs, and requests none of them, such as `http://localhost:8080`.
- `untilLaunch`: the base URLs that work only after the launch of the site, each with `waitsOn`, the event after which its URLs work.
  For a URL that fails, the task warns at each of its locations.
  When a URL of this list works, the task fails, so that you remove its base URL from the list.

A base URL covers the same URL, and the URLs that continue it with `/`, `?` or `#`.
It covers every URL that starts with it when it ends with `/`.
For example, `https://github.com/gradle/xdl` does not cover `https://github.com/gradle/xdl-sample-build`.
When two base URLs cover a URL, the task takes the longer base URL.
The task fails on a URL under no base URL, and does not request it.
A base URL matches a URL when the task takes it for that URL.
The task fails on a base URL that matches no URL of the site, so that you remove it from its list.

### Requests

`checkExternalLinks` requests each URL of `urls.txt` with `HEAD`, then with `GET` when the server answers 403 or 405.
A 2xx answer after the redirects is a success.
After a timeout, a connection error, or a 429, 500, 502, 503 or 504 answer, the task sends the request again, up to 3 attempts.
Between two attempts, it waits 1 second, then 2 seconds, or the `Retry-After` of the server, up to 30 seconds.
It sends up to 8 requests at once, and up to 4 to one host.
It fails once, with each failing URL and each of its locations.

### When the task runs again

`checkExternalLinks` is up to date for the same URLs, the same lists, and the same day.
A day starts at 4am, in the time zone of the machine.
After an edit that only moves a link in a page, the task stays up to date.
To check the URLs again on the same day, run the task with `--rerun`.
With `--offline`, the task applies the lists, and requests no URL.
