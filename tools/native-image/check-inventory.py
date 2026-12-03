#!/usr/bin/env python3
"""Reconcile the coverage ledger with the Maven reactor and source launchers."""

from collections import Counter
from pathlib import Path
import re

from build import EXAMPLES, example_launchers, pom


LEDGER = Path(__file__).with_name("COVERAGE.md")
LINK = re.compile(r"\[([^\]]+)\]\(([^)]+)\)")
MAIN = {
    "java": re.compile(r"\bstatic\s+void\s+main\s*\("),
    "kt": re.compile(r"\bfun\s+main\s*\("),
}


def reactor_projects():
    projects = {}
    pending = [EXAMPLES]
    while pending:
        directory = pending.pop()
        if directory in projects:
            continue
        descriptor = pom(directory / "pom.xml")
        projects[directory] = descriptor
        modules = (descriptor.findall("modules/module") + descriptor.findall("subprojects/subproject")
                   + descriptor.findall("profiles/profile/modules/module"))
        for element in modules:
            pending.append((directory / element.text).resolve())
    return projects


def coverage_rows():
    ledger = LEDGER.read_text(encoding="utf-8").split("## Runnable examples\n", 1)[1]
    table = ledger.split("\n## ", 1)[0]
    rows = {}
    for line in table.splitlines():
        if not line.startswith("| ["):
            continue
        target_link, entry_link, use_case, fixture, expected, native, jlink = (
            cell.strip() for cell in line.strip("|").split("|")
        )
        target, readme = LINK.match(target_link).groups()
        main, source = LINK.match(entry_link).groups()
        if target in rows or not all((use_case, fixture, expected)):
            raise ValueError(f"Duplicate or incomplete ledger row for {target}")
        rows[target] = (readme, main, source, entry_link.split("`")[1], native, jlink)
    return rows


def main():
    launchers = example_launchers()
    projects = reactor_projects()
    rows = coverage_rows()
    applications = set()
    for directory in projects:
        source_root = directory / "src/main"
        for suffix, pattern in MAIN.items():
            if any(pattern.search(source.read_text(encoding="utf-8"))
                   for source in source_root.rglob(f"*.{suffix}")):
                applications.add(directory.relative_to(EXAMPLES).as_posix())

    for label, paths in (("ledger rows", rows.keys()), ("Maven runnable projects", applications)):
        missing = launchers.keys() - paths
        extra = paths - launchers.keys()
        if missing or extra:
            raise ValueError(f"{label}: missing {sorted(missing)}, extra {sorted(extra)}")

    modes = Counter()
    for target, launcher in launchers.items():
        directory = EXAMPLES / target
        module, main_class = launcher.split("/")
        readme, main_name, source, artifact, native, jlink_mode = rows[target]
        module_file = directory / "src/main/java/module-info.java"
        source_file = (LEDGER.parent / source).resolve()
        main_path = Path(*main_class.split("."))
        expected_sources = (
            directory / "src/main/java" / main_path.with_suffix(".java"),
            directory / "src/main/kotlin" / main_path.with_suffix(".kt"),
        )
        if main_name != main_path.name or source_file not in expected_sources:
            raise ValueError(f"{target}: ledger source does not match {launcher}")
        if not MAIN[source_file.suffix[1:]].search(source_file.read_text(encoding="utf-8")):
            raise ValueError(f"{target}: main() was not found in {source_file}")
        if not re.search(rf"\bmodule\s+{re.escape(module)}\s*\{{", module_file.read_text(encoding="utf-8")):
            raise ValueError(f"{target}: JPMS descriptor does not declare {module}")
        if not (LEDGER.parent / readme).is_file():
            raise ValueError(f"{target}: missing README {readme}")

        application = projects[directory]
        jlink = projects[directory / "JLink"]
        if artifact != application.findtext("artifactId") or artifact not in {
            node.text for node in jlink.findall("dependencies/dependency/artifactId")
        }:
            raise ValueError(f"{target}: application artifact does not match ledger and jlink POM")
        expected_native = "Shared"
        if any(profile.findtext("id") == "native" for profile in application.findall("profiles/profile")):
            expected_native += " + Maven profile"
        if native != expected_native:
            raise ValueError(f"{target}: ledger native build differs from POM")
        if jlink.findtext("packaging") == "jlink":
            expected_jlink = "Application"
        elif jlink.findtext("properties/examples.jlink.launcher"):
            expected_jlink = "External"
        else:
            raise ValueError(f"{target}: unknown jlink packaging")
        modes[expected_jlink] += 1
        if any(plugin.text == "moditect-maven-plugin" for plugin in application.findall(
            "build/plugins/plugin/artifactId"
        )):
            expected_jlink += " + Moditect"
            modes["Moditect"] += 1
        if jlink_mode != expected_jlink:
            raise ValueError(f"{target}: ledger jlink packaging differs from POM")

    print(f"Reconciled {len(launchers)} targets, runnable POMs, main classes, READMEs and jlink siblings.")
    print(f"Maven reactor: {len(projects)} projects.")
    print(f"jlink: {modes['Application']} application-linked, {modes['External']} external-module, "
          f"{modes['Moditect']} additional Moditect builds.")


if __name__ == "__main__":
    main()
