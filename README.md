# Declarative Gradle with XDL

This repository contains the source of [declarative.gradle.org](https://declarative.gradle.org/), the website of XDL, the eXtensible Data Language.

With XDL, build authors write only data, such as versions and dependencies, in the configuration language (`.xdl` files).
Plugin authors declare the types of this data in the schema language (`.xdls` files).
Your editor and Gradle validate every value, as you type and when you build.
The source of the languages and their tools is in [gradle/xdl](https://github.com/gradle/xdl).

The site is built with [Material for MkDocs](https://squidfunk.github.io/mkdocs-material/).

## Contents of this repository

| Path               | Content                                                                    |
|--------------------|----------------------------------------------------------------------------|
| `docs/`            | The pages, in Markdown, and their assets: CSS, brand images, playground.   |
| `overrides/`       | The Material for MkDocs templates for the home page and the playground.    |
| `pygments-xdl/`    | The Pygments lexers that highlight `xdl` and `xdls` code blocks.           |
| `tools/`           | Scripts that maintain the site.                                            |
| `mkdocs.yml`       | The site configuration and the navigation.                                 |
| `requirements.txt` | The Python packages that you install to build the site, with their pinned versions. |

`./gradlew updateSnippets` writes `docs/assets/playground/xdl-playground-app.js`, the bundle of the playground, from gradle/xdl.
Do not edit it by hand.

## Preview the site on your computer

You need Python 3.11 or later.
The CI workflows use Python 3.12.

1. In the root of this repository, create a virtual environment and activate it:

    ```bash
    python3 -m venv .venv
    source .venv/bin/activate
    ```

2. Install the packages.
   `pip` also installs the XDL lexers from `pygments-xdl/`.

    ```bash
    pip install -r requirements.txt
    ```

3. Start the preview server:

    ```bash
    mkdocs serve
    ```

4. Open <http://127.0.0.1:8000/>.
   When you save a change, the server builds the site again and reloads the page.

The `.devcontainer/` folder contains the definition of a development container with Python 3.12, and the Java 25 that `./gradlew` requires.
When it creates the container, your editor runs `pip3 install -r requirements.txt` in it.

## Change the site

To change the site, read [CONTRIBUTING.md](CONTRIBUTING.md).
In it, you find how to make a change, and how the `cd.yml` workflow deploys the site.
It also has the rules for the content and for the writing style.

## Report a problem or give feedback

- For the two languages of XDL, the tools, and the editor support, open an issue in [gradle/xdl](https://github.com/gradle/xdl/issues).
- For the Gradle integration, open an issue in [gradle/gradle](https://github.com/gradle/gradle/issues).
- For this website, open an issue in this repository.
- To talk with the team and other users, join `#declarative-gradle` on the [Gradle community Slack](https://gradle.org/slack-invite).

## License

This repository is licensed under the [Apache License 2.0](LICENSE).
