#!/usr/bin/env python3
"""Run both integrations on the full module path and packaged images against local fixtures."""
import argparse
import datetime
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import struct
import subprocess
import time
from zipfile import ZipFile

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--moditect-directory", default="jlink-image")
parser.add_argument("--postgres-image", default="postgres:17")
parser.add_argument("--examples", nargs="+", choices=("restclient", "persistence"), default=["restclient", "persistence"])
parser.add_argument("--check-shutdown-regression", action="store_true",
                    help="Also prove the persistence scenario rejects a copy of the runtime with the old shutdown order")
args = parser.parse_args()
java = shutil.which("java")
docker = shutil.which("docker")
if not java or not docker:
    raise SystemExit("JDK 25+ and Docker are required; build first with ./mvnw -B -ntp verify")
stamp = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%d-%H%M%S-%f")
output = root / "target" / ("integration-verification-" + stamp)
output.mkdir(parents=True)
results = []
env = os.environ.copy()


def run(name, command, marker=None, expected_failure=False, timeout=120, expected_output=None):
    print(name, flush=True)
    try:
        result = subprocess.run(command, cwd=root, env=env, capture_output=True, text=True, errors="replace", timeout=timeout)
        log = result.stdout + result.stderr
        passed = (result.returncode != 0 if expected_failure else result.returncode == 0) and (marker is None or marker in log)
        passed = passed and (expected_output is None or result.stdout.strip() == expected_output)
        record = {"check": name, "passed": passed, "exit_code": result.returncode, "expected_failure": expected_failure}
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
    return log


def check_database(name, log):
    prefix = re.search(r"prefix=([0-9a-f-]{36})", log).group(1)
    # This UUID comes from the application marker, never from an arbitrary SQL argument.
    query = f"select count(*) from kotlin_notes where body like '{prefix}%'"
    run(name + "-committed-rows", [docker, "exec", container, "psql", "-U", "postgres", "-d", "kotlin_example", "-Atc", query], expected_output="2")


container = None
try:
    password = secrets.token_hex(16)
    created = subprocess.run([docker, "run", "--rm", "-d", "-e", "POSTGRES_DB=kotlin_example",
                              "-e", "POSTGRES_PASSWORD=" + password, "-p", "127.0.0.1::5432", args.postgres_image],
                             capture_output=True, text=True, check=True, timeout=120)
    container = created.stdout.strip()
    deadline = time.monotonic() + 60
    while subprocess.run([docker, "exec", container, "pg_isready", "-h", "127.0.0.1", "-U", "postgres", "-d", "kotlin_example"],
                         capture_output=True, timeout=10).returncode:
        if time.monotonic() >= deadline:
            raise SystemExit("PostgreSQL did not become ready")
        time.sleep(1)
    port = subprocess.check_output([docker, "port", container, "5432/tcp"], text=True).strip().rsplit(":", 1)[1]
    env.update(KOTLIN_DB_URL=f"jdbc:postgresql://127.0.0.1:{port}/kotlin_example",
               KOTLIN_DB_USER="postgres", KOTLIN_DB_PASSWORD=password)
    for folder, suffix, main, marker in (
        ("RestClient", "restclient", "RestClientExample", "KOTLIN_RESTCLIENT_OK"),
        ("Persistence", "persistence", "PersistenceExample", "KOTLIN_PERSISTENCE_OK"),
    ):
        if suffix not in args.examples:
            continue
        application = root.parent / folder / "Kotlin"
        artifact = application / "target" / f"kotlin-{suffix}-example-2.7.0-SNAPSHOT.jar"
        dependencies = application / "target/libs/2.7.0-SNAPSHOT"
        if not artifact.is_file() or not dependencies.is_dir():
            raise SystemExit("Build first: ./mvnw -B -ntp verify")
        module_path = os.pathsep.join((str(artifact), str(dependencies)))
        entry = f"com.guicedee.examples.kotlin.{suffix}/com.guicedee.examples.kotlin.{suffix}.{main}"
        run(suffix + "-validate-modules", [java, "--module-path", module_path, "--validate-modules"])
        log = run(suffix + "-module-path", [java, "--module-path", module_path, "-m", entry, "--verify"], marker)
        if suffix == "persistence":
            check_database(suffix + "-module-path", log)
        for kind, image, launcher_name in (
            ("moditect", application / "target" / args.moditect_directory, f"kotlin-{suffix}-example"),
            ("maven-jlink", application / "JLink/target/maven-jlink/default", "example"),
        ):
            image_java = image / "bin" / ("java.exe" if os.name == "nt" else "java")
            launcher = image / "bin" / (launcher_name + (".bat" if os.name == "nt" else ""))
            run(suffix + "-" + kind + "-validate", [str(image_java), "--validate-modules"])
            log = run(suffix + "-" + kind, [str(launcher), "--verify"], marker)
            if suffix == "persistence":
                check_database(suffix + "-" + kind, log)
        if suffix == "persistence" and args.check_shutdown_regression:
            # Change only the shutdown priority constant in a temporary runtime copy.
            # The installed artifact, source checkout and normal module directory remain untouched.
            runtime = dependencies / "kotlin-2.6.0.jar"
            broken = output / "kotlin-old-shutdown-order.jar"
            class_name = "com/guicedee/kotlin/lifecycle/KotlinShutdown.class"
            before = b"\x03" + struct.pack(">i", 2**31 - 1 - 2000)
            after = b"\x03" + struct.pack(">i", 2**31 - 1 - 300)
            with ZipFile(runtime) as source, ZipFile(broken, "w") as target:
                for item in source.infolist():
                    data = source.read(item.filename)
                    if item.filename == class_name:
                        assert data.count(before) == 1, "Shutdown priority constant changed; update the regression fixture"
                        data = data.replace(before, after, 1)
                    target.writestr(item, data)
            negative_path = os.pathsep.join([str(artifact)] + [str(broken if path == runtime else path) for path in sorted(dependencies.glob("*.jar"))])
            run("persistence-rejects-old-shutdown-order", [java, "--module-path", negative_path, "-m", entry, "--verify"],
                "Shutdown closed persistence before coroutine cleanup", expected_failure=True)
finally:
    if container:
        subprocess.run([docker, "stop", "--time", "5", container], capture_output=True, check=True, timeout=30)
print(f"Integration verification passed: {output}")
