"""Fails the strict build when a code block of a page has no title.

Every code block has a title bar, and its title says what the block shows ("Code examples" in
CONTRIBUTING.md). This hook reads the Markdown of each page, finds the opening line of each fenced
code block, and logs a warning for each one without a `title="…"` attribute. `mkdocs build
--strict` then stops, and the warning gives the file and the line of the block.
"""

import logging
import re

log = logging.getLogger("mkdocs.hooks.code_titles")

FENCE = re.compile(r"^(?P<indent>[ \t]*)(?P<fence>`{3,}|~{3,})(?P<info>.*)$")


def on_page_markdown(markdown, page, config, files):
    # MkDocs removes the front matter of a page before this hook, so count its lines back in.
    source = page.file.content_string
    start = source.find(markdown)
    offset = source[:start].count("\n") if start > 0 else 0
    opened = None  # the fence characters of the open block
    for number, line in enumerate(markdown.splitlines(), start=1 + offset):
        match = FENCE.match(line)
        if not match:
            continue
        fence, info = match.group("fence"), match.group("info").strip()
        if opened:
            # A closing fence has the character of the opening one, at least as many, and no info.
            if fence[0] == opened[0] and len(fence) >= len(opened) and not info:
                opened = None
            continue
        opened = fence
        if "title=" not in info:
            log.warning(
                "%s:%d: a code block has no title. Give it one, as \"Code examples\" in "
                "CONTRIBUTING.md says.",
                page.file.src_uri, number,
            )
    return markdown
