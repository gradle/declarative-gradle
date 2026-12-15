"""Draws the performance charts and fills in the performance numbers.

The numbers are the medians of a report of perf/gradle-configuration/measure.py in gradle/xdl.
`./gradlew updateSnippets` copies the report into snippets/performance/report.json, and no person
edits that copy. snippets/performance.json holds what the report does not: the names that the site
gives the languages and the scenarios, the charts, and the size of the test build. Each of its
scenarios names, in `report`, the scenario of the report that gives its medians, or one scenario of
the report for each language. This hook joins the two files. The pages never copy a number: they write a token, which this hook replaces with a
value, before Markdown reads the page.

- `<!-- performance-chart -->` becomes the chart of the scenarios with no `chart` key: a bar for
  each language in each scenario, with its value after its end, a legend, an axis, and a table with
  every value. `<!-- performance-chart <name> -->` becomes the chart of the scenarios whose `chart`
  key is `<name>`. A scenario can lack a language other than XDL: it has no bar for that language,
  and its row of the table has "Not measured". A language that every scenario of a chart lacks is
  not in the legend or in the table of that chart. A scenario whose `chart` key is `false` is in no
  chart.
- `{{ perf.<scenario>.<language> }}` becomes a time, such as `33 s`, `25.6 s` or `9 min 3 s`. A time
  under a minute has at most one decimal, and a longer time is rounded to the second.
- `{{ perf.<scenario>.vs-<language> }}` becomes how many times faster XDL is than that language,
  such as `16`. From 10 up, the multiple is rounded down, so the site never says more than the
  measurement. Below 10, it has one decimal, and two below 1.2.
- `{{ perf.build.<key> }}` becomes a value of the object `build` of snippets/performance.json, with
  thousands separators. `{{ perf.benchmarks }}` becomes the URL of the benchmark.
- `{{ perf.method.<key> }}` becomes a value of the method of the report: `command`, `workers`,
  `heap`, and `minRuns` and `maxRuns`, the fewest and the most runs of a median that the site shows.
- `{{ perf.profile.<key> }}` becomes a CPU share of the report, with two significant digits: `xdlShare` or `parsingShare`.
- `{{ perf.xdlGradleSync.<key> }}` becomes the median for XDL of the scenario of the report that
  the object `xdlGradleSync` names for the key, in the format of the times above.

An unknown token, a report in another format, or a file that lacks a value, fails the build.
"""

import html
import json
import math
import re
from decimal import ROUND_HALF_UP, Decimal
from pathlib import Path

from mkdocs.exceptions import PluginError

DATA = None
TOKEN = re.compile(r"\{\{\s*perf\.([A-Za-z0-9.-]+)\s*\}\}")
CHART = re.compile(r"<!-- performance-chart(?: ([a-z0-9-]+))? -->")
SUBJECT = "xdl"  # the language that the multiples compare with the others
REPORT_FORMAT = 3  # the value of `format` in the reports that this hook reads
LABELED = ("kotlin", "groovy", "xdl")  # the bars that show their value after their end


def on_config(config):
    global DATA
    snippets = Path(config.config_file_path).parent / "snippets"
    path = snippets / "performance.json"
    report_path = snippets / "performance" / "report.json"
    data = json.loads(path.read_text(encoding="utf-8"))
    ids = [d["id"] for d in data["dsls"]]
    if SUBJECT not in ids:
        raise PluginError(f"{path}: no language with the id '{SUBJECT}'")
    report = json.loads(report_path.read_text(encoding="utf-8"))
    if report.get("format") != REPORT_FORMAT:
        raise PluginError(
            f"{report_path}: the report has the format {report.get('format')}, "
            f"and hooks/performance.py reads the format {REPORT_FORMAT}"
        )
    try:
        measure(data, report, path, report_path)
    except (KeyError, TypeError) as error:
        raise PluginError(f"{report_path}: the report lacks a value that the site shows: {error!r}")
    for scenario in data["scenarios"]:
        if SUBJECT not in scenario["seconds"]:
            raise PluginError(f"{path}: scenario '{scenario['id']}' has no time for '{SUBJECT}' in {report_path}")
    DATA = data
    return config


def measure(data, report, path, report_path):
    """Gives `data`, the content of snippets/performance.json, the numbers of the report.

    After the call, each scenario has `seconds`, its median for each language, and `data` has the
    objects `method`, `profile` and `xdlGradleSync` of the tokens.
    """
    rows = {row["scenario"]: row for row in report["comparison"]}
    labels = {d["id"]: d["report"] for d in data["dsls"]}
    languages = {label: i for i, label in labels.items()}
    shown = []  # each result of the report that gives a number of the site, with the heap of its scenario

    def measured(name, where):
        """The languages that the scenario `name` of the report measured."""
        if name not in rows:
            raise PluginError(f"{path}: {where} names '{name}', which is not a scenario of {report_path}")
        unknown = [label for label in rows[name]["results"] if label not in languages]
        if unknown:
            raise PluginError(f"{report_path}: scenario '{name}' has times for {unknown}, which {path} does not list")
        return [languages[label] for label in rows[name]["results"]]

    def median(name, language, where):
        if language not in labels:
            raise PluginError(f"{path}: {where} names the unknown language '{language}'")
        if language not in measured(name, where):
            raise PluginError(f"{path}: {where} names '{name}' for '{language}', which {report_path} did not measure")
        result = rows[name]["results"][labels[language]]
        shown.append((result, rows[name]["heap"]))
        return result["medianSeconds"]

    for scenario in data["scenarios"]:
        where = f"scenario '{scenario['id']}'"
        source = scenario["report"]
        if isinstance(source, str):
            source = {language: source for language in measured(source, where)}
        scenario["seconds"] = {language: median(name, language, where) for language, name in source.items()}

    data["xdlGradleSync"] = {
        key: median(name, SUBJECT, f"'xdlGradleSync.{key}'") for key, name in data["xdlGradleSync"].items()
    }

    heaps = sorted({heap for _, heap in shown})
    if len(heaps) != 1:
        raise PluginError(f"{report_path}: the scenarios that the site shows have several heap sizes, {heaps}")
    runs = [result["builds"] for result, _ in shown]
    data["method"] = {
        "command": report["method"]["tasks"],
        "heap": heaps[0],
        "workers": report["method"]["workers"],
        "minRuns": min(runs),
        "maxRuns": max(runs),
    }
    shares = report["cpuShares"]["median"]
    data["profile"] = {"xdlShare": share(shares["xdlPercent"]), "parsingShare": share(shares["xdlParsePercent"])}


def on_page_markdown(markdown, page, config, files):
    markdown = CHART.sub(lambda match: chart(DATA, match.group(1), page), markdown)
    return TOKEN.sub(lambda match: token(match.group(1), page), markdown)


def token(name, page):
    parts = name.split(".")
    if parts == ["benchmarks"]:
        return DATA["benchmarks"]
    if len(parts) == 2 and parts[0] == "xdlGradleSync":
        value = DATA["xdlGradleSync"].get(parts[1])
        if isinstance(value, (int, float)):
            return duration(value)
    if len(parts) == 2 and parts[0] in ("build", "method", "profile"):
        value = DATA[parts[0]].get(parts[1])
        if value is not None:
            return f"{value:,}" if isinstance(value, int) else str(value)
    if len(parts) == 2:
        scenario = next((s for s in DATA["scenarios"] if s["id"] == parts[0]), None)
        if scenario:
            if parts[1].startswith("vs-") and parts[1][3:] in scenario["seconds"]:
                return multiple(scenario["seconds"][parts[1][3:]] / scenario["seconds"][SUBJECT])
            if parts[1] in scenario["seconds"]:
                return duration(scenario["seconds"][parts[1]])
    raise PluginError(f"{page.file.src_uri}: unknown performance token 'perf.{name}'")


def multiple(ratio):
    if ratio >= 10:
        return str(math.floor(ratio))
    places = Decimal("0.01") if ratio < 1.2 else Decimal("0.1")
    return str(Decimal(str(ratio)).quantize(places, rounding=ROUND_HALF_UP))


def share(percent):
    # Two significant digits, as the multiples below 10, and no decimal from 10 up.
    value = Decimal(str(percent))
    places = Decimal(1).scaleb(min(0, value.adjusted() - 1))
    return f"{value.quantize(places, rounding=ROUND_HALF_UP):f}"


def duration(seconds):
    # One decimal under a minute, and the seconds over a minute, also when they are 0, so that every
    # label of the chart has the same precision as its neighbors.
    if round(seconds, 1) < 60:
        return f"{seconds:.1f} s"
    minutes, rest = divmod(round(seconds), 60)
    return f"{minutes} min {rest} s"


def chart(data, name, page):
    scenarios = [s for s in data["scenarios"] if s.get("chart") == name]
    if not scenarios:
        raise PluginError(f"{page.file.src_uri}: no scenario for the performance chart '{name}'")
    names = {d["id"]: d["name"] for d in data["dsls"]}
    # A language with no time in a scenario of the chart has no bar, no legend entry and no column.
    ids = [i for i in names if any(i in s["seconds"] for s in scenarios)]
    e = html.escape

    longest = max(seconds for s in scenarios for seconds in s["seconds"].values())
    step = 120 if longest > 360 else 60 if longest > 120 else 10
    top = step * math.ceil(longest / step)
    ticks = range(0, top + 1, step)

    legend = "".join(
        f'<li><span class="xdl-perf__key xdl-perf--{i}"></span>{e(names[i])}</li>' for i in ids
    )
    groups = []
    for scenario in scenarios:
        rows = []
        for i in ids:
            if i not in scenario["seconds"]:
                continue
            seconds = scenario["seconds"][i]
            text = f"{names[i]}: {duration(seconds)}"
            label = f'<span class="xdl-perf__value">{e(duration(seconds))}</span>' if i in LABELED else ""
            rows.append(
                f'<div class="xdl-perf__row" style="--f: {seconds / top:.4f}">'
                f'<span class="xdl-perf__bar xdl-perf--{i}" '
                f'tabindex="0" role="img" aria-label="{e(text)}" data-tip="{e(text)}"></span>'
                f"{label}</div>"
            )
        groups.append(
            f'<div class="xdl-perf__group" role="group" aria-label="{e(scenario["name"])}">'
            f'<p class="xdl-perf__label"><strong>{e(scenario["name"])}</strong> '
            f'<span>{e(scenario["detail"])}</span></p>{"".join(rows)}</div>'
        )
    axis = "".join(
        f'<span style="left: {100 * t / top:.4f}%">{e(axis_label(t))}</span>' for t in ticks
    )
    head = "".join(f'<th scope="col">{e(names[i])}</th>' for i in ids)
    body = "".join(
        f'<tr><th scope="row">{e(s["name"])}</th>'
        + "".join(f"<td>{e(duration(s['seconds'][i]) if i in s['seconds'] else 'Not measured')}</td>" for i in ids)
        + "</tr>"
        for s in scenarios
    )
    return (
        '<figure class="xdl-perf">\n'
        f'<ul class="xdl-perf__legend">{legend}</ul>'
        f'<div class="xdl-perf__plot" style="--ticks: {len(ticks) - 1}">{"".join(groups)}'
        f'<div class="xdl-perf__axis" aria-hidden="true">{axis}</div></div>'
        '<details class="xdl-perf__table"><summary>Show the numbers as a table</summary>'
        f'<table><thead><tr><th scope="col">Scenario</th>{head}</tr></thead>'
        f"<tbody>{body}</tbody></table></details>\n"
        "</figure>"
    )


def axis_label(seconds):
    if seconds == 0:
        return "0"
    return f"{seconds // 60} min" if seconds % 60 == 0 else f"{seconds} s"
