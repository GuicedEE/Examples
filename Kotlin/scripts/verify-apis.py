#!/usr/bin/env python3
"""Verify JWT/OpenAPI, Fault Tolerance and GraphQL on full module paths and both jlink images."""
import argparse
import datetime
import json
import os
from pathlib import Path
import re
import shutil
import subprocess

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--moditect-directory", default="jlink-image")
parser.add_argument("--dependency-directory", default="libs/2.7.0-SNAPSHOT", help="Dependency directory relative to each module's target/")
parser.add_argument("--examples", nargs="+", choices=("JWT", "FaultTolerance", "GraphQL"),
                    default=("JWT", "FaultTolerance", "GraphQL"))
args = parser.parse_args()
java = shutil.which("java")
if not java:
    raise SystemExit("JDK 25+ is required")
stamp = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%d-%H%M%S-%f")
output = root / "target" / ("api-verification-" + stamp)
output.mkdir(parents=True)
results = []


def run(name, command, marker=None):
    print(name, flush=True)
    try:
        result = subprocess.run(command, cwd=root, capture_output=True, text=True, errors="replace", timeout=120)
        log = result.stdout + result.stderr
        passed = (result.returncode == 0 and (marker is None or marker in log)
                  and not re.search(r"Pre-destroy[^\r\n]*Failed: [1-9]|RejectedExecutionException|NoClassDefFoundError|IllegalAccessError", log))
        record = {"check": name, "passed": passed, "exit_code": result.returncode}
    except (OSError, subprocess.TimeoutExpired) as error:
        log = str(error)
        passed = False
        record = {"check": name, "passed": False, "error": log}
    (output / (name + ".log")).write_text(log, encoding="utf-8")
    results.append(record)
    (output / "results.json").write_text(json.dumps(results, indent=2), encoding="utf-8")
    if not passed:
        print("\n".join(log.splitlines()[-60:]))
        raise SystemExit(f"{name} failed; see {output}")


for example in args.examples:
    short = example.lower()
    application = root.parent / example / "Kotlin"
    artifact = application / f"target/kotlin-{short}-example-2.7.0-SNAPSHOT.jar"
    dependencies = application / "target" / args.dependency_directory
    if not artifact.is_file() or not dependencies.is_dir():
        raise SystemExit("Build first from the examples root: ./mvnw -B -ntp verify")
    module_path = os.pathsep.join((str(artifact), str(dependencies)))
    entry = f"com.guicedee.examples.kotlin.{short}/com.guicedee.examples.kotlin.{short}.{example}Example"
    marker = f"KOTLIN_{example.upper()}_OK"
    run(short + "-validate-module-path", [java, "--module-path", module_path, "--validate-modules"])
    run(short + "-module-path", [java, "--module-path", module_path, "-m", entry, "--verify"], marker)
    for kind, image, launcher_name in (
        ("moditect", application / "target" / args.moditect_directory, f"kotlin-{short}-example"),
        ("maven-jlink", application / "JLink/target/maven-jlink/default", "example"),
    ):
        image_java = image / "bin" / ("java.exe" if os.name == "nt" else "java")
        launcher = image / "bin" / (launcher_name + (".bat" if os.name == "nt" else ""))
        run(f"{short}-{kind}-validate-modules", [str(image_java), "--validate-modules"])
        run(f"{short}-{kind}-launcher", [str(launcher), "--verify"], marker)
print(f"All {len(results)} API runtime checks passed: {output}")
