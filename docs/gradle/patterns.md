---
description: "Patterns for the schema and the reactions of a declarative plugin: one-off build logic, named elements and values from the environment, each with a sample."
---

# Patterns for declarative plugins

This page contains patterns for common questions about the schema and the [reactions](../glossary.md#reaction) of a [declarative plugin](../glossary.md#declarative-plugin):

- [One-off build logic](#one-off): a few lines of logic for a project, such as a task.
- [Named elements](#named-elements): a group of elements that each have a name, such as source sets.
- [Values from the environment](#environment): a value that depends on the machine, on CI or on the command line.

Each pattern has a separate sample, a complete build with an `app` project and an included build, `build-logic`, that contains the plugin.

## One-off build logic { #one-off }

[Download sample](../samples/one-off.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="one-off.zip" }

You have a few lines of [build logic](../glossary.md#build-logic), such as the registration of a task, that you would write in a build script.
Put the logic in a reaction of a declarative plugin of your build, as any other build logic.

The one-off sample has a greeting plugin, whose reaction registers a `greet` task in `app`:

<div class="grid pair xdl-playground" markdown>

```xdls title="build-logic/src/main/xdl/greeting.xdls"

--8<-- "one-off/excerpts/base.xdls"

```

``` { .xdl .xdl-project title="app/build.gradle.xdl" }

--8<-- "one-off/excerpts/base-app.gradle.xdl"

```

</div>

Now you add one-off build logic to this build, a `farewell` task in `app`.
Gradle runs a reaction for each value of the [schema type](../glossary.md#schema-type) that you bind it to.
Such a value can be a [root](../glossary.md#root), or an [extension](../glossary.md#extension) that you activate in a project file.
You write the logic in a new reaction, bound to an extension that you declare in the schema and activate in `app`:

1. In the schema of the plugin, declare an extension for the logic.
    An extension with no property is valid.

    ```xdls title="build-logic/src/main/xdl/greeting.xdls (excerpt)" hl_lines="1-3"
    --8<-- "one-off/excerpts/farewell.xdls"
    ```

2. In IntelliJ IDEA, VS Code or Emacs, run the code action [*Add Reaction*](../tools/editors/features.md#plugin-actions) on the extension.
    The editor writes the class of the reaction, and adds the class to the `reactions` list of the [plugin descriptor](../glossary.md#plugin-descriptor):

    ``` { .xdl .xdl-descriptor title="build-logic/src/main/xdl/com.example.greeting.xdl" hl_lines="6" }
    --8<-- "one-off/build-logic/src/main/xdl/com.example.greeting.xdl"
    ```

3. In the body of the reaction, register the task:

    ``` { .java .xdl-reaction title="build-logic/src/main/java/com/example/greeting/FarewellReaction.java (excerpt)" hl_lines="4 5" }
    --8<-- "one-off/build-logic/src/main/java/com/example/greeting/FarewellReaction.java"
    ```

4. In the project file of `app`, activate the extension with one line:

    ``` { .xdl .xdl-project title="app/build.gradle.xdl" hl_lines="3" }
    --8<-- "one-off/app/build.gradle.xdl"
    ```

For logic that stays in one project, an extension is more work than a few lines in a build script.
To use the logic in more projects, you add the same line to each of their project files, with completion, validation and provenance.

Run the two tasks of `app`:

```bash title="Terminal"
./gradlew -q :app:greet :app:farewell
```

Gradle prints the greeting, then the farewell:

``` { .text .xdl-output title="Output" }
--8<-- "one-off/output/run.txt"
```

## Named elements { #named-elements }

[Download sample](../samples/named-elements.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="named-elements.zip" }

A project has several elements of one kind, each with a name, such as the source sets or the test suites of a Java project.

Declare a [map](../language/types.md#maps) keyed by the name, with [records](../language/types.md#records) as values.
In a project file, you write each element under its name, as an entry of the map.
Bind the reaction to the root or the record that declares the map, so that the reaction reads each name with its value.
When the elements differ, the values of the map can be a [union type](../language/types.md#unions) of records.

In the named-elements sample, the value of `greetings` is a map of the greetings of `app`, by name:

<div class="grid pair xdl-playground" markdown>

```xdls title="build-logic/src/main/xdl/greeting.xdls"

--8<-- "named-elements/build-logic/src/main/xdl/greeting.xdls"

```

``` { .xdl .xdl-project title="app/build.gradle.xdl" }

--8<-- "named-elements/app/build.gradle.xdl"

```

</div>

The reaction registers a task for each name, as Gradle does for each source set:

``` { .java .xdl-reaction title="build-logic/src/main/java/com/example/greeting/GreetingReaction.java (excerpt)" }
--8<-- "named-elements/build-logic/src/main/java/com/example/greeting/GreetingReaction.java"
```

Run the task of each greeting:

```bash title="Terminal"
./gradlew -q :app:greetEnglish :app:greetFrench
```

Gradle prints the two greetings:

``` { .text .xdl-output title="Output" }
--8<-- "named-elements/output/run.txt"
```

## Values from the environment { #environment }

[Download sample](../samples/environment.zip){ .md-button .md-button--primary .xdl-download .xdl-sample download="environment.zip" }

A value depends on the machine, on CI or on an option of the command line, such as a version that CI sets.

A project file has no expressions, so Gradle reads the same values from it on every machine.
Put the logic in a reaction, which reads the environment with the Gradle API, as any plugin does:

- environment variables, such as `CI`;
- system properties, such as `os.name`;
- Gradle properties, from `gradle.properties` or a `-P` option.

In the schema, model the choice with a [union type](../language/types.md#unions) of a string and a [symbol](../glossary.md#symbol).
The symbol `:env` stands for the environment, and a string is the value itself.
With a [refinement](../language/types.md#refinements), `:env` is the only symbol of the type, so the evaluator rejects a mistyped symbol.
Explain both cases in the [doc comment](../language/basics.md#comments) of the property, because your editor shows the doc comment where you write the value.

In the environment sample, `greeting` has the default `:env`, and `app/build.gradle.xdl` contains no word:

<div class="grid pair xdl-playground" markdown>

```xdls title="build-logic/src/main/xdl/greeting.xdls"

--8<-- "environment/build-logic/src/main/xdl/greeting.xdls"

```

``` { .xdl .xdl-project title="app/build.gradle.xdl" }

--8<-- "environment/app/build.gradle.xdl"

```

</div>

In `greeter/build.gradle.xdl`, you write the word:

``` { .xdl .xdl-project title="greeter/build.gradle.xdl" }
--8<-- "environment/greeter/build.gradle.xdl"
```

With `:env`, the reaction reads the Gradle property `greeting.word`, else the system property of the same name, else the environment variable `GREETING_WORD`:

``` { .java .xdl-reaction title="build-logic/src/main/java/com/example/greeting/GreetingReaction.java (excerpt)" }
--8<-- "environment/build-logic/src/main/java/com/example/greeting/GreetingReaction.java"
```

Run the two `greet` tasks with the Gradle property:

```bash title="Terminal"
./gradlew -q -Pgreeting.word=Hi :app:greet :greeter:greet
```

The task of `app` prints the word of the property, and the task of `greeter` prints the word of its project file:

``` { .text .xdl-output title="Output" }
--8<-- "environment/output/run.txt"
```
