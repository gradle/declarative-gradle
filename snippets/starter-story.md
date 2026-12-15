<div class="xdl-picture xdl-story xdl-playground" markdown>

<div class="xdl-story__step" markdown>

<div class="xdl-story__text" markdown>

### The settings file

Gradle first reads the settings file.
Then Gradle applies the plugin `com.example.greeting`, from the included build `build-logic`, and includes the project `app`.

</div>

``` { .xdl .xdl-settings title="settings.gradle.xdl (excerpt)" }
--8<-- "init/starter/settings.gradle.xdl"
```

</div>

<div class="xdl-story__step" markdown>

<div class="xdl-story__text" markdown>

### The project file

Next, Gradle reads the project file of `app`, a configuration in the [configuration language](/language/basics.md#two-languages).
It holds only data, in the concepts of the domain: a greeting app, and who it greets.

</div>

``` { .xdl .xdl-project title="app/build.gradle.xdl (excerpt)" }
--8<-- "init/starter/app/build.gradle.xdl"
```

</div>

<div class="xdl-story__step" markdown>

<div class="xdl-story__text" markdown>

### The schema

The plugin declares these concepts in its schema: `greetingApp`, its properties and their types.
Gradle and your editor validate the project file against the schema.
`greeting` has a default, so you can leave it out of the project file.

</div>

```xdls title="demo-plugin.xdls (excerpt)"
--8<-- "init/starter/build-logic/src/main/xdl/demo-plugin.xdls"
```

</div>

<div class="xdl-story__step" markdown>

<div class="xdl-story__text" markdown>

### The plugin descriptor

The plugin descriptor holds the name and the description of the plugin, and lists its reaction.

</div>

``` { .xdl .xdl-descriptor title="com.example.greeting.xdl (excerpt)" }
--8<-- "init/starter/build-logic/src/main/xdl/com.example.greeting.xdl"
```

</div>

<div class="xdl-story__step" markdown>

<div class="xdl-story__text" markdown>

### The effective definition

Gradle merges the project file with the defaults into its [effective definition](/glossary.md#effective-definition).
It holds the value of each property and, in parentheses, its [provenance](/glossary.md#provenance), where the value comes from.

</div>

``` { .text .xdl-effective title="Effective definition of app/build.gradle.xdl" }
--8<-- "playground/starter-app.effective.txt"
```

</div>

<div class="xdl-story__step" markdown>

<div class="xdl-story__text" markdown>

### The reaction

Gradle runs the reaction with this effective definition.
The reaction reads it through the [facade](/glossary.md#facade) `GreetingApp`, a Java interface that Gradle generates from the schema.
It registers the task `greet`, and binds the immutable data of the effective definition to the task.

</div>

``` { .java .xdl-reaction title="GreetingReaction.java (excerpt)" }
--8<-- "init/starter/build-logic/src/main/java/com/example/greeting/GreetingReaction.java"
```

</div>

<div class="xdl-story__step" markdown>

<div class="xdl-story__text" markdown>

### The run

When you run `greet`, it prints the greeting.
`Hello` comes from the schema default, and `world` from the project file.

</div>

```console title="Terminal"
$ ./gradlew -q :app:greet
--8<-- "init/output/greet.txt"
```

</div>

</div>

<p class="xdl-caption" markdown="span">These are excerpts of the files that [`gradle init --type basic --dsl xdl`](/get-started/new-builds.md) writes.</p>
