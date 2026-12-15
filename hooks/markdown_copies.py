"""Writes a Markdown copy of each page, /llms.txt and /llms-full.txt, for coding agents.

The copy of a page is `index.md`, next to its `index.html`. This hook converts the HTML of each
page with markdownify, so the copy has the snippets, the tokens and the tab sets of the page. It
writes the markup of Material for MkDocs in plain Markdown:

- each tab starts with its label in bold, as `**Tab: Claude Code**`;
- an admonition becomes a quote that starts with its kind and its title in bold;
- the fence of a code block holds its title, and its highlighted lines as `hl_lines`;
- a heading or a glossary term with an id ends with `{ #id }`;
- a diagram becomes an SVG file next to the copy, with the colors of the light scheme, and the
  text of its description;
- the copy of "Performance" has the table of its chart, and not the chart.

The hook rewrites each link to a page with a copy into a link to the copy, and keeps every link
of the site relative. It drops the link that mkdocs-glightbox puts around each image, and keeps
the image. The home page and the playground have no copy.

/llms.txt holds the list of the pages of the nav, in the format of llmstxt.org, each with the
`description` of its front matter. For a page of /llms.txt with no description, the hook logs a
warning, and `mkdocs build --strict` then stops. `extra.llms` in mkdocs.yml holds the summary of
/llms.txt, the pages of its section "Optional", and its line "Base URL:". /llms-full.txt holds the
copies of the pages of /llms.txt, in the same order, without the section "Optional".
"""

import logging
import posixpath
import re
from pathlib import Path
from urllib.parse import urljoin, urlsplit

from bs4 import BeautifulSoup
from markdownify import MarkdownConverter
from mkdocs.structure.nav import Section

log = logging.getLogger("mkdocs.hooks.markdown_copies")

NO_COPY = {"index.md", "playground.md"}
OPTIONAL = "Optional"
TOKEN = "{{ gradle_version }}"
DIAGRAM = re.compile(r'<svg class="xdl-diagram".*?</svg>', re.S)
LINK = re.compile(r"XDLLINK(\d+)X")

_sections = []  # the sections of /llms.txt: (title, pages)
_copies = {}  # the URL of a page: (its copy with link markers, the targets of the markers)
_svgs = {}  # the path of an SVG file under site_dir: its text


class _Converter(MarkdownConverter):
    def escape(self, text, parent_tags):
        # Outside code, a renderer takes a placeholder such as <name> for an HTML tag.
        return super().escape(text, parent_tags).replace("<", "\\<")


def _listed():
    return {page.file.src_uri for _, pages in _sections for page in pages}


def _copied():
    return {page.url for _, pages in _sections for page in pages if page.file.src_uri not in NO_COPY}


def on_config(config):
    _sections.clear()
    _copies.clear()
    _svgs.clear()
    return config


def on_nav(nav, config, files):
    optional = set(config.extra.get("llms", {}).get("optional", []))
    sections, skippable = [], []

    def add(title, page):
        if page.file.src_uri in optional:
            skippable.append(page)
            return
        if not sections or sections[-1][0] != title:
            sections.append((title, []))
        sections[-1][1].append(page)

    def pages(item):
        if isinstance(item, Section):
            for child in item.children:
                yield from pages(child)
        elif item.is_page:
            yield item

    for item in nav.items:
        if isinstance(item, Section) and item.children and isinstance(item.children[0], Section):
            # For a section that starts with sections, such as Documentation, write one for each.
            title = item.title
            for child in item.children:
                if isinstance(child, Section):
                    title = child.title
                for page in pages(child):
                    add(title, page)
        elif isinstance(item, Section):
            for page in pages(item):
                add(item.title, page)
        elif item.is_page and item.file.src_uri != "index.md":
            add(item.title, item)
    _sections.extend(sections)
    if skippable:
        _sections.append((OPTIONAL, skippable))
    return nav


def on_page_markdown(markdown, page, config, files):
    if page.file.src_uri in _listed() and not page.meta.get("description"):
        log.warning(
            "%s: the page has no description. Give it one in its front matter, as \"Markdown "
            "copies for coding agents\" in CONTRIBUTING.md says.",
            page.file.src_uri,
        )
    if page.url in _copied():
        page.meta["markdown_copy"] = True
    return markdown


def on_page_content(html, page, config, files):
    copied = _copied()
    if page.url not in copied:
        return html
    sources = DIAGRAM.findall(html)
    soup = BeautifulSoup(html, "html.parser")
    blocks, ids, links = [], [], []

    for link in soup.select("a.headerlink"):
        link.decompose()
    for link in soup.select("a.glightbox"):
        link.unwrap()
    for tag in soup.select("h2[id], h3[id], h4[id], h5[id], h6[id], dt[id]"):
        ids.append(tag["id"])
        tag.append(f" XDLID{len(ids) - 1}X")
    for figure in soup.select("figure.xdl-perf"):
        figure.replace_with(figure.find("table"))
    for svg, source in zip(soup.select("svg.xdl-diagram"), sources):
        name = svg.find("title")["id"].removesuffix("-title") + ".svg"
        _svgs[page.url + name] = _standalone(source, config)
        image = soup.new_tag("p")
        image.append(soup.new_tag("img", alt=svg.find("title").get_text(" ", strip=True), src=name))
        description = soup.new_tag("p")
        description.string = svg.find("desc").get_text(" ", strip=True)
        svg.replace_with(image)
        image.insert_after(description)
    for div in soup.select("div.highlight"):
        blocks.append(_fenced(div))
        div.replace_with(_paragraph(soup, f"XDLBLOCK{len(blocks) - 1}X"))
    for tabs in reversed(soup.select("div.tabbed-set")):
        labels = tabs.select(":scope > .tabbed-labels > label")
        contents = tabs.select(":scope > .tabbed-content > .tabbed-block")
        box = soup.new_tag("div")
        for label, content in zip(labels, contents):
            box.append(_paragraph(soup, "Tab: " + label.get_text(" ", strip=True), bold=True))
            box.append(content)
        tabs.replace_with(box)
    for box in reversed(soup.select("div.admonition, details")):
        kind = next((c for c in box.get("class", []) if c != "admonition"), box.name)
        label = kind.capitalize()
        title = box.find(class_="admonition-title", recursive=False) or box.find("summary", recursive=False)
        if title:
            text = title.get_text(" ", strip=True)
            if text.lower() != kind.lower():
                label += ": " + text
            title.decompose()
        head = _paragraph(soup, label, bold=True)
        wrapper = box.parent
        if wrapper.name == "div" and wrapper.get("id") and wrapper.find(True) is box:
            # A link can name the id of a <div> around an admonition, such as a tip.
            ids.append(wrapper["id"])
            head.append(f" XDLID{len(ids) - 1}X")
        quote = soup.new_tag("blockquote")
        quote.append(head)
        for child in list(box.children):
            quote.append(child)
        box.replace_with(quote)
    for tag, attribute in [(a, "href") for a in soup.find_all("a", href=True)] + [
        (img, "src") for img in soup.find_all("img", src=True)
    ]:
        target = _target(tag[attribute], page.url, copied)
        if target:
            links.append(target)
            tag[attribute] = f"XDLLINK{len(links) - 1}X"

    text = _Converter(heading_style="ATX", bullets="-").convert_soup(soup)
    text = re.sub(r"\n{3,}", "\n\n", text).strip() + "\n"
    text = re.sub(r"XDLID(\d+)X", lambda m: "{ #" + ids[int(m.group(1))] + " }", text)
    text = re.sub(
        r"^([ \t>]*)XDLBLOCK(\d+)X[ \t]*$",
        lambda m: _indent(blocks[int(m.group(2))], m.group(1)),
        text,
        flags=re.M,
    )
    _copies[page.url] = (text, links)
    return html


def on_post_build(config):
    site = Path(config.site_dir)
    llms = config.extra.get("llms", {})
    copied = _copied()

    for url, (text, links) in _copies.items():
        folder, own = "/" + url, "/" + url + "index.md"

        def relative(match):
            path, fragment = links[int(match.group(1))]
            if path == own and fragment:
                return "#" + fragment
            return _relative(path, fragment, folder)

        (site / url / "index.md").write_text(LINK.sub(relative, text), encoding="utf-8")
    for path, svg in _svgs.items():
        (site / path).write_text(svg, encoding="utf-8")

    lines = [f"# {config.site_name}", "", f"> {config.site_description}", ""]
    if llms.get("base_url"):
        lines += [f"Base URL: {llms['base_url']}", ""]
    lines += [llms.get("summary", "").strip().replace(TOKEN, config.extra["gradle_version"]), ""]
    for title, pages in _sections:
        lines += [f"## {title}", ""]
        for page in pages:
            href, name = page.url, page.title
            if page.url in copied:
                href += "index.md"
                name = _copies[page.url][0].partition("\n")[0].removeprefix("# ")
            note = page.meta.get("description")
            lines.append(f"- [{name}]({href})" + (f": {note}" if note else ""))
        lines.append("")
    (site / "llms.txt").write_text("\n".join(lines), encoding="utf-8")

    parts = []
    for title, pages in _sections:
        if title == OPTIONAL:
            continue
        for page in pages:
            if page.url not in _copies:
                continue
            text, links = _copies[page.url]
            heading, _, body = text.partition("\n")
            body = LINK.sub(lambda m: _relative(*links[int(m.group(1))], "/"), body)
            parts.append(f"{heading}\nSource: {page.url}index.md\n{body}")
    (site / "llms-full.txt").write_text("\n".join(parts), encoding="utf-8")


def _paragraph(soup, text, bold=False):
    paragraph = soup.new_tag("p")
    if bold:
        strong = soup.new_tag("strong")
        strong.string = text
        paragraph.append(strong)
    else:
        paragraph.string = text
    return paragraph


def _fenced(div):
    """A fenced code block with the language, the title and the highlighted lines of `div`."""
    code = div.find("code")
    language = next((c[len("language-"):] for c in div.get("class", []) if c.startswith("language-")), "text")
    title = div.find("span", class_="filename")
    info = language + (f' title="{title.get_text(strip=True)}"' if title else "")
    highlighted = _highlighted(code)
    if highlighted:
        info += f' hl_lines="{highlighted}"'
    body = code.get_text().rstrip("\n")
    fence = "`" * max(3, 1 + max((len(run) for run in re.findall(r"`+", body)), default=0))
    return f"{fence}{info}\n{body}\n{fence}"


def _highlighted(code):
    """The highlighted lines of a code block, in the form of `hl_lines`, such as "3-6 9"."""
    marked, line = [], 1
    for string in code.find_all(string=True):
        lit = string.find_parent("span", class_="hll") is not None
        for index, part in enumerate(string.split("\n")):
            if index:
                line += 1
            if lit and (part or index == 0) and line not in marked[-1:]:
                marked.append(line)
    ranges = []
    for number in marked:
        if ranges and ranges[-1][1] == number - 1:
            ranges[-1][1] = number
        else:
            ranges.append([number, number])
    return " ".join(str(a) if a == b else f"{a}-{b}" for a, b in ranges)


def _indent(block, prefix):
    return "\n".join(prefix + line if line else prefix.rstrip() for line in block.split("\n"))


def _target(href, page_url, copied):
    """The path from the root of the site and the fragment of a link of the site, or None."""
    parts = urlsplit(href)
    if parts.scheme or parts.netloc:
        return None
    url = urlsplit(urljoin("http://site/" + page_url, href))
    path = url.path
    if path.endswith("/") and path[1:] in copied:
        path += "index.md"
    return path, url.fragment


def _relative(path, fragment, folder):
    """The link to `path` from `folder`, both from the root of the site."""
    link = posixpath.relpath(path, folder)
    if path.endswith("/"):
        link = "./" if link == "." else link + "/"
    return link + ("#" + fragment if fragment else "")


def _standalone(svg, config):
    """An inline diagram as an SVG file, with its rules of xdl.css and the light scheme."""
    css = (Path(config.docs_dir) / "assets" / "css" / "xdl.css").read_text(encoding="utf-8")
    css = re.sub(r"/\*.*?\*/", "", css, flags=re.S)
    variables = "".join(
        re.search(re.escape(selector) + r"\s*\{(.*?)\}", css, re.S).group(1)
        for selector in (":root", '[data-md-color-scheme="default"]')
    )
    rules = "\n".join(line for line in css.splitlines() if line.startswith(".xdl-diagram"))
    font = config.theme["font"]["text"]
    style = f"<style>\n.xdl-diagram {{{variables}  --md-text-font-family: {font}, sans-serif;\n}}\n{rules}\n</style>"
    svg = svg.replace("<svg ", '<svg xmlns="http://www.w3.org/2000/svg" ', 1)
    end = svg.index(">") + 1
    return svg[:end] + style + svg[end:] + "\n"
