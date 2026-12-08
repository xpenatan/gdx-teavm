"""Build and browser-check the web suite across TeaVM and Gradle configurations."""

import argparse
import itertools
import os
from pathlib import Path
import subprocess
import tempfile


SUITE = Path(__file__).resolve().parent
ROOT = SUITE.parents[1]
TARGETS = ("js", "wasm")
COMPILERS = ("in-process", "out-of-process")
CACHES = ("off", "on")
PROFILES = ("default", "strict", "release", "debug")


def check(target, compiler, cache, profile, args, reports):
    directory = reports / target / profile / compiler / f"cache-{cache}"
    directory.mkdir(parents=True)
    wrapper = [str(ROOT / "gradlew.bat")] if os.name == "nt" else ["sh", str(ROOT / "gradlew")]
    command = [
        *wrapper, f":examples:suite:examples_check_{target}", "--console=plain",
        f"-Pexample={args.example}", f"-PexampleWebProfile={profile}",
        f"-PexampleWebCompiler={compiler}", f"-PexampleReportDir={directory}",
    ]
    if args.offline:
        command.append("--offline")
    if cache == "on":
        command.extend(["--configuration-cache", "--configuration-cache-problems=fail"])
        markers = ("Configuration cache entry stored.", "Configuration cache entry reused.")
    else:
        command.append("--no-configuration-cache")
        markers = (None,)

    for attempt, marker in enumerate(markers, 1):
        log = directory / f"gradle-{attempt}.log"
        print(f"{target} / {profile} / {compiler} / cache {cache} ({attempt}/{len(markers)})", flush=True)
        with log.open("w", encoding="utf-8") as output:
            result = subprocess.run(command, cwd=ROOT, stdout=output, stderr=subprocess.STDOUT)
        lines = log.read_text(encoding="utf-8", errors="replace").splitlines()
        if result.returncode or (marker and marker not in lines):
            print("\n".join(lines[-35:]), flush=True)
            print(f"FAIL (exit {result.returncode}, expected {marker or 'success'}). See {log}", flush=True)
            return False
        if not any(line.startswith(f"PASS  {target}  {args.example}  ") for line in lines):
            print(f"FAIL (no browser pass for {args.example}). See {log}", flush=True)
            return False
    return True


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--target", choices=TARGETS)
    parser.add_argument("--compiler", choices=COMPILERS)
    parser.add_argument("--cache", choices=CACHES)
    parser.add_argument("--profile", choices=PROFILES)
    parser.add_argument("--example", default="basic/files", help="Catalog case to run in the browser")
    parser.add_argument("--offline", action="store_true", help="Use cached Gradle dependencies")
    args = parser.parse_args()
    root = SUITE / "build" / "reports" / "web-matrix"
    root.mkdir(parents=True, exist_ok=True)
    # Gradle tracks exampleReportDir as a configuration input. A fresh directory
    # makes each cache-enabled pair start cold, even when rerunning the matrix.
    reports = Path(tempfile.mkdtemp(prefix="run-", dir=root))
    print(f"Web matrix reports: {reports}", flush=True)
    combinations = itertools.product(
        (args.target,) if args.target else TARGETS,
        (args.compiler,) if args.compiler else COMPILERS,
        (args.cache,) if args.cache else CACHES,
        (args.profile,) if args.profile else PROFILES,
    )
    failures = []
    total = 0
    for combination in combinations:
        total += 1
        if not check(*combination, args, reports):
            failures.append(" / ".join(combination))
    print(f"{total - len(failures)}/{total} web configurations passed. Reports: {reports}")
    if failures:
        print("Failed combinations:\n" + "\n".join(failures))
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
