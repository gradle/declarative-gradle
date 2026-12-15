"""Adds a link under each marked pair or picture of a page, which opens a schema and a
configuration in the playground.

A pair is a `<div class="grid pair" markdown>` with a schema and a configuration. A picture is a
`<div class="xdl-picture" markdown>` with the files of a build, such as the starter build on the
home page. A pair or a picture that also has the class `xdl-playground` gets the link ("Code
examples" in CONTRIBUTING.md). This hook reads the HTML of each page, after the snippets are
included. For a pair, it takes the text of its two code blocks. For a picture, it takes its only
schema and its only project file, the block with the class `xdl-project`. It writes the link after
the pair or the picture, in the format that docs/assets/playground/playground-share.js reads:
`#p1.<pair>.<source>`, where `<source>` is the page and the section, for the banner of the
playground. A marked pair or picture without these two blocks logs a warning, and
`mkdocs build --strict` then stops.
"""

import base64
import html
import logging
import re
import struct
import zlib

from mkdocs.utils import get_relative_url

log = logging.getLogger("mkdocs.hooks.playground_links")

PLAYGROUND_URL = "playground/"
MARKER = "xdl-playground"

DIV_OPEN = re.compile(r'<div class="([^"]*)">')
DIV_TAG = re.compile(r"<(/?)div\b[^>]*>")
CODE_BLOCK = re.compile(
    r'<div class="language-(xdls|xdl)\b([^"]*)">.*?<code[^>]*>(.*?)</code>', re.S
)
TITLE = re.compile(r'<span class="filename">(.*?)</span>', re.S)
HEADING = re.compile(r'<h[2-6]\b[^>]*\bid="([^"]+)"')
TAG = re.compile(r"<[^>]+>")


def _base64url(data):
    return base64.urlsafe_b64encode(data).decode("ascii").rstrip("=")


def _deflate_raw(data):
    compressor = zlib.compressobj(9, zlib.DEFLATED, -15)
    return compressor.compress(data) + compressor.flush()


def encode(schema, config, source):
    """The fragment of a playground link, without its `#`."""
    s, c = schema.encode("utf-8"), config.encode("utf-8")
    pair = struct.pack(">I", len(s)) + s + c
    return "p1." + _base64url(_deflate_raw(pair)) + "." + _base64url(source.encode("utf-8"))


def _text(code_html):
    """The text of a highlighted code block, as the browser shows it."""
    return html.unescape(TAG.sub("", code_html))


def _end_of_div(text, start):
    """The index after the `</div>` that closes the `<div>` at `start`."""
    depth = 0
    for match in DIV_TAG.finditer(text, start):
        depth += -1 if match.group(1) else 1
        if depth == 0:
            return match.end()
    return -1


def marked(text):
    """Each marked pair or picture of a page: its span in the HTML, its kind, its blocks, and the
    titles of its blocks. A block is its language, its classes and its text."""
    for match in DIV_OPEN.finditer(text):
        classes = match.group(1).split()
        if MARKER not in classes or not ("pair" in classes or "xdl-picture" in classes):
            continue
        end = _end_of_div(text, match.start())
        body = text[match.start():end]
        blocks = [(lang, attrs.split(), _text(code)) for lang, attrs, code in CODE_BLOCK.findall(body)]
        titles = [html.unescape(TAG.sub("", t)).strip() for t in TITLE.findall(body)]
        yield match.start(), end, "pair" if "pair" in classes else "picture", blocks, titles


def schema_and_config(kind, blocks):
    """The schema and the configuration that the link opens, or None."""
    if kind == "pair":
        if [lang for lang, _, _ in blocks] != ["xdls", "xdl"]:
            return None
        return blocks[0][2], blocks[1][2]
    schemas = [code for lang, _, code in blocks if lang == "xdls"]
    projects = [code for lang, classes, code in blocks if lang == "xdl" and "xdl-project" in classes]
    if len(schemas) != 1 or len(projects) != 1:
        return None
    return schemas[0], projects[0]


def on_page_content(text, page, config, files):
    out, last = [], 0
    for start, end, kind, blocks, titles in marked(text):
        pair = schema_and_config(kind, blocks)
        if pair is None:
            expected = ("one schema and then one configuration" if kind == "pair"
                        else "one schema and one project file")
            log.warning(
                "%s: the %s %s has the class %s, but it does not hold %s. "
                "Remove the class, or see \"Code examples\" in CONTRIBUTING.md.",
                page.file.src_uri, kind, " / ".join(titles) or "with no titles", MARKER, expected,
            )
            continue
        headings = HEADING.findall(text, 0, start)
        source = page.url + ("#" + headings[-1] if headings else "")
        href = get_relative_url(PLAYGROUND_URL, page.url) + "#" + encode(pair[0], pair[1], source)
        out.append(text[last:end])
        # The classes of the small buttons of the playground (docs/assets/css/xdl.css).
        out.append(
            f'\n<p class="xdl-playground-link"><a class="btn btn-ghost btn-sm" href="{html.escape(href)}">'
            "Open in playground</a></p>"
        )
        last = end
    out.append(text[last:])
    return "".join(out)
