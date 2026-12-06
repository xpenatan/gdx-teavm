#!/usr/bin/env python3

from __future__ import annotations

import argparse
import json
import re
from pathlib import Path

from runtime_catalog import PLATFORMS, case_ids

FPS_PATTERN = re.compile(r"FPSLogger[^\r\n]*?\bfps\s*:\s*(\d+(?:\.\d+)?)", re.IGNORECASE)


def extract_fps(text: str) -> list[float]:
    return [float(match.group(1)) for match in FPS_PATTERN.finditer(text)]


def collect_fps(proof_dir: Path) -> list[float]:
    fps_log = proof_dir / "fps.log"
    if fps_log.is_file():
        return extract_fps(fps_log.read_text(encoding="utf-8", errors="replace"))
    return []


def format_fps(value: float) -> str:
    return f"{value:.1f}"


def build_summary(root: Path, platforms) -> tuple[str, list[str]]:
    lines = [
        "# Runtime example FPS summary (TeaVM C)",
        "",
        "FPS comes from each backend's frame counter after capture. Open `index.html` in the proof artifact for the JVM reference, screenshots, videos and comparison details.",
        "",
        "| TeaVM C platform | Example | Runtime | Frames vs JVM | Samples | Average FPS | Min FPS | Max FPS | Latest FPS |",
        "| --- | --- | --- | --- | ---: | ---: | ---: | ---: | ---: |",
    ]
    missing: list[str] = []

    for platform in platforms:
        platform_label = PLATFORMS[platform]
        for example in case_ids(platform):
            folder = root / platform / example
            values = collect_fps(folder)
            comparison = folder / "comparison.json"
            report = json.loads(comparison.read_text(encoding="utf-8")) if comparison.is_file() else {}
            runtime = report.get("runtime", "UNVERIFIED")
            visual = report.get("visual", "UNVERIFIED")
            row = f"| {platform_label} | {example} | {runtime} | {visual}"
            if not values:
                missing.append(f"{platform}/{example}")
                lines.append(f"{row} | 0 | — | — | — | — |")
                continue

            average = sum(values) / len(values)
            lines.append(
                f"{row} | {len(values)} | {format_fps(average)} | "
                f"{format_fps(min(values))} | {format_fps(max(values))} | {format_fps(values[-1])} |"
            )

    if missing:
        lines.extend(
            [
                "",
                "## Missing samples",
                "",
                *[f"- `{proof}`" for proof in missing],
            ]
        )

    return "\n".join(lines) + "\n", missing


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("root", type=Path, help="runtime proof directory")
    parser.add_argument("--platform", choices=PLATFORMS, action="append")
    parser.add_argument(
        "--require-complete",
        action="store_true",
        help="fail when any platform/example proof has no FPS samples",
    )
    args = parser.parse_args()

    root = args.root
    platforms = args.platform or list(PLATFORMS)
    summary, missing = build_summary(root, platforms)
    output = root / "fps-summary.md"
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(summary, encoding="utf-8")

    annotation = "error" if args.require_complete else "warning"
    for proof in missing:
        print(f"::{annotation} title=Missing FPS samples::{proof} did not contain FPSLogger output")
    total = sum(len(case_ids(platform)) for platform in platforms)
    print(f"Wrote {output} with {total - len(missing)} of {total} FPS results.")
    return 1 if args.require_complete and missing else 0


if __name__ == "__main__":
    raise SystemExit(main())
