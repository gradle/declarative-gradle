"""Convert one starter-kit guide (docs/*.html) to MkDocs Material Markdown.

Usage: python html2md.py <starter-kit page.html> <output page path under docs/>

A one-off import tool: it needs beautifulsoup4 and markdownify, which requirements.txt
leaves out.

Starter-kit components map to Material features:
  div.pane / figure.pane      -> fenced block, title="<file>", hl_lines from data-hl
  div.pair                    -> <div class="grid pair" markdown> with the two blocks
  aside.callout(.warn)        -> !!! note / !!! warning "<title>"
  h2[id]                      -> "## Heading { #id }" (anchors stay stable)
  nav.toc, eyebrow, cta-row, page-next -> dropped (Material provides TOC + footer)
"""
import os
import re
import sys

from bs4 import BeautifulSoup
from markdownify import MarkdownConverter

# Starter-kit page -> page in the new site map (paths under docs/).
PAGES = {
    "index.html": "index.md",
    "getting-started.html": "get-started/first-build.md",
    "gradle-builds.html": "gradle/builds.md",
    "declarative-plugins.html": "gradle/plugins.md",
    "configuration-language.html": "language/configuration.md",
    "schema-language.html": "language/schema.md",
    "playground.html": "playground.md",
    "editor-setup.html": "get-started/editors/index.md",
    "gradle-sync.html": "gradle/sync.md",
    "downloads.html": "get-started/install.md",
}

# Relative links to anything that is not a converted page (the toolkit downloads) point back to
# the starter-kit site, which still serves those files.
STARTER_KIT_SITE = "https://gradle.github.io/xdcl-starter-kit/"


class Converter(MarkdownConverter):
    def convert_hN(self, n, el, text, parent_tags):
        md = super().convert_hN(n, el, text, parent_tags)
        anchor = el.get("id")
        if anchor and n > 1:
            md = md.rstrip("\n") + " { #%s }\n\n" % anchor
        return md


def md(html):
    return Converter(
        heading_style="ATX", bullets="-", escape_underscores=False,
        escape_asterisks=False, escape_misc=False,
    ).convert(html).strip()


def fence(pre, title=None):
    code = pre.find("code") or pre
    lang = "text"
    for cls in code.get("class", []):
        if cls.startswith("language-"):
            lang = cls[len("language-"):]
    attrs = [lang]
    if title:
        attrs.append('title="%s"' % title)
    hl = pre.get("data-hl")
    if hl:
        attrs.append('hl_lines="%s"' % hl.replace(",", " "))
    body = code.get_text().rstrip("\n")
    ticks = "````" if "```" in body else "```"
    return "%s%s\n%s\n%s" % (ticks, " ".join(attrs), body, ticks)


def main(src, out):
    soup = BeautifulSoup(open(src, encoding="utf-8").read(), "html.parser")
    article = soup.select_one("article.doc-col") or soup.select_one("main")
    for sel in ["nav.toc", ".section-eyebrow", "nav.cta-row", "a.page-next", "svg"]:
        for el in article.select(sel):
            el.decompose()

    out_dir = os.path.dirname(out)
    for a in article.find_all("a", href=True):
        page, _, frag = a["href"].partition("#")
        if page in PAGES:
            rel = os.path.relpath(PAGES[page], out_dir or ".")
            a["href"] = rel + ("#" + frag if frag else "")
        elif page and not re.match(r"^[a-z][a-z0-9+.-]*:", page):
            a["href"] = STARTER_KIT_SITE + a["href"]

    blocks = {}
    counter = iter(range(10**6))

    def stash(el, text):
        key = "XDLBLOCK%d" % next(counter)
        blocks[key] = text
        p = soup.new_tag("p")
        p.string = key
        el.replace_with(p)

    for pane in article.select(".pane"):
        name = pane.select_one(".pane-file")
        pre = pane.find("pre")
        if pre is None:
            continue
        stash(pane, fence(pre, name.get_text(strip=True) if name else None))
    for pair in article.select("div.pair"):
        keys = [p.get_text(strip=True) for p in pair.find_all("p")]
        inner = "\n\n".join(blocks[k] for k in keys)
        stash(pair, '<div class="grid pair" markdown>\n\n%s\n\n</div>' % inner)
    for pre in article.find_all("pre"):
        stash(pre, fence(pre))
    for aside in article.select("aside.callout"):
        title_el = aside.select_one(".callout-title")
        title = title_el.get_text(strip=True) if title_el else ""
        if title_el:
            title_el.decompose()
        kind = "warning" if "warn" in aside.get("class", []) else "note"
        body = md(str(aside.find("div") or aside))
        indented = "\n".join(("    " + line) if line else "" for line in body.split("\n"))
        stash(aside, '!!! %s "%s"\n\n%s' % (kind, title.replace('"', "'"), indented))

    text = md(str(article))
    # Callouts were stashed last, but may contain blocks stashed earlier: expand until stable.
    for _ in range(3):
        text = re.sub(r"^XDLBLOCK\d+$", lambda m: blocks[m.group(0)], text, flags=re.M)
        # [ \t]+, not \s+: \s would also take the line break before the token, and prefix it to
        # every line of the block.
        text = re.sub(r"^([ \t]+)XDLBLOCK\d+$",
                      lambda m: "\n".join(m.group(1) + l if l else "" for l in blocks[m.group(0).strip()].split("\n")),
                      text, flags=re.M)
    # A list item right after the indented content of the previous one reads as a continuation
    # in Python-Markdown (the "2." of a step list would merge into step 1): separate them.
    text = re.sub(r"(?m)^([ \t]+\S.*)\n(?=(?:\d+\.|-) )", r"\1\n\n", text)
    text = re.sub(r"\n{3,}", "\n\n", text)
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs", out)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text + "\n")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
