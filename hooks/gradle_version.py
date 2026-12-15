"""Gives the templates and the pages the Gradle version that the site documents.

The publish step writes the files of snippets/gradle/, and the pages include them with
--8<--. Templates cannot include these files, so this hook reads snippets/gradle/version.txt
into config.extra.gradle_version. overrides/main.html and overrides/playground.html show it
in a pill above the title of each page. A page that needs the version inside a line, such as
in the label of a button, writes the token `{{ gradle_version }}`, which this hook replaces
before Markdown reads the page. So the version stays in snippets/gradle/ only.
"""

import html
from pathlib import Path

TOKEN = "{{ gradle_version }}"


def on_config(config):
    path = Path(config.config_file_path).parent / "snippets" / "gradle" / "version.txt"
    version = path.read_text(encoding="utf-8").strip()
    if not version:
        raise ValueError(f"{path} gives no Gradle version")
    config.extra["gradle_version"] = version
    return config


def on_page_markdown(markdown, page, config, files):
    # Escaped, so that the placeholder `<version>` of the snippets shows as text, not as a tag.
    return markdown.replace(TOKEN, html.escape(config.extra["gradle_version"]))
