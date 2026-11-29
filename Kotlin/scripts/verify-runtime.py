#!/usr/bin/env python3
"""Exercise the Kotlin example on the module path and through both packaged launchers."""
import argparse
import datetime
import json
import os
from pathlib import Path
import shutil
import subprocess

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--dependencies", type=Path, default=root / "Coroutines/target/libs/2.7.0-SNAPSHOT")
parser.add_argument("--moditect-image", type=Path, default=root / "Coroutines/target/jlink-image")
parser.add_argument("--jlink-image", type=Path, default=root / "Coroutines/JLink/target/maven-jlink/default")
args = parser.parse_args()
artifact = root / "Coroutines/target/kotlin-basic-example-2.7.0-SNAPSHOT.jar"
java = shutil.which("java")
if not java or not artifact.is_file() or not args.dependencies.is_dir():
    raise SystemExit("Use JDK 25+ and build first from the examples root: ./mvnw -B -ntp -pl Kotlin/Coroutines,Kotlin/Coroutines/JLink -am verify")
stamp = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%d-%H%M%S-%f")
output = root / "target" / ("runtime-verification-" + stamp)
output.mkdir(parents=True)
results = []


def run(name, command, marker=None):
    print(name, flush=True)
    try:
        result = subprocess.run(command, cwd=root, capture_output=True, text=True, errors="replace", timeout=120)
        log = result.stdout + result.stderr
        passed = result.returncode == 0 and (marker is None or marker in log)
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


module_path = os.pathsep.join((str(artifact), str(args.dependencies.resolve())))
entry = "com.guicedee.examples.kotlin.basic/com.guicedee.examples.kotlin.basic.KotlinExample"
run("validate-module-path", [java, "--module-path", module_path, "--validate-modules"])
run("module-path-smoke", [java, "--module-path", module_path, "-m", entry, "--verify"], "KOTLIN_SMOKE_OK")
for name, image, launcher_name in (
    ("moditect", args.moditect_image, "kotlin-basic-example"),
    ("maven-jlink", args.jlink_image, "example"),
):
    image = image.resolve()
    image_java = image / "bin" / ("java.exe" if os.name == "nt" else "java")
    launcher = image / "bin" / (launcher_name + (".bat" if os.name == "nt" else ""))
    run(name + "-validate-modules", [str(image_java), "--validate-modules"])
    run(name + "-launcher-smoke", [str(launcher), "--verify"], "KOTLIN_SMOKE_OK")
print(f"All runtime checks passed: {output}")
