"""Builds the zip of each sample, for the "Download sample" buttons of the pages.

A zip holds a folder of samples/, without the variants and the build output, and the Gradle
wrapper of the documented version, which the snippet build writes to snippets/gradle/wrapper/.
Its name and its top folder are the name of the root project in the settings file of the sample,
else the name of the folder. The zips are files of the site, at samples/<name>.zip, so that
`mkdocs build --strict` accepts the links to them. Fixed timestamps give the same bytes for the
same files.

A variant that snippets/<sample>/variant-zips.txt lists has a zip too, <name>-<variant>.zip. The
snippet build writes its steps in snippets/<sample>/variants/<variant>/zip.txt: from the sample,
"remove <path>" deletes a file or a folder, and "add <variant>" copies the files of
samples/<sample>-variants/<variant>/ over the result.
"""

import io
import re
import zipfile
from pathlib import Path

from mkdocs.structure.files import File

WRAPPER = [
    "gradlew",
    "gradlew.bat",
    "gradle/wrapper/gradle-wrapper.jar",
    "gradle/wrapper/gradle-wrapper.properties",
]
ROOT_PROJECT = re.compile(r'rootProject\s*\{\s*name\s+"([^"]+)"')
SKIPPED = {"build", ".gradle"}


def _name(sample):
    settings = sample / "settings.gradle.xdl"
    match = ROOT_PROJECT.search(settings.read_text(encoding="utf-8")) if settings.is_file() else None
    return match.group(1) if match else sample.name


def _add(archive, path, data, executable=False):
    entry = zipfile.ZipInfo(path, date_time=(1980, 1, 1, 0, 0, 0))
    entry.create_system = 3
    entry.external_attr = (0o100755 if executable else 0o100644) << 16
    entry.compress_type = zipfile.ZIP_DEFLATED
    archive.writestr(entry, data)


def _files(folder):
    return {
        path.relative_to(folder).as_posix(): path
        for path in folder.rglob("*")
        if path.is_file()
        and not any(part in SKIPPED or part.startswith(".") for part in path.relative_to(folder).parts)
    }


def _variant_files(sample, steps):
    files = _files(sample)
    for step in steps.read_text(encoding="utf-8").splitlines():
        action, _, argument = step.partition(" ")
        if action == "remove":
            files = {relative: path for relative, path in files.items()
                     if relative != argument and not relative.startswith(argument + "/")}
        elif action == "add":
            files.update(_files(sample.parent / f"{sample.name}-variants" / argument))
        elif step:
            raise ValueError(f"{steps}: unknown step {step!r}")
    return files


def _zip(files, wrapper, name):
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w") as archive:
        for relative in sorted(files):
            _add(archive, f"{name}/{relative}", files[relative].read_bytes())
        for path in WRAPPER:
            _add(archive, f"{name}/{path}", (wrapper / path).read_bytes(), executable=path == "gradlew")
    return buffer.getvalue()


def on_files(files, config):
    root = Path(config.config_file_path).parent
    wrapper = root / "snippets" / "gradle" / "wrapper"
    for sample in sorted((root / "samples").iterdir()):
        if not sample.is_dir() or sample.name.endswith("-variants"):
            continue
        name = _name(sample)
        files.append(File.generated(config, f"samples/{name}.zip", content=_zip(_files(sample), wrapper, name)))
        variants = root / "snippets" / sample.name / "variant-zips.txt"
        for variant in variants.read_text(encoding="utf-8").split() if variants.is_file() else []:
            steps = root / "snippets" / sample.name / "variants" / variant / "zip.txt"
            zip_name = f"{name}-{variant}"
            content = _zip(_variant_files(sample, steps), wrapper, zip_name)
            files.append(File.generated(config, f"samples/{zip_name}.zip", content=content))
    return files
