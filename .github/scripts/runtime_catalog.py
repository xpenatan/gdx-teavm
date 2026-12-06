"""First-party cases used by the runtime workflow and its reports."""

import json
from functools import cache
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CATALOG = ROOT / "examples/suite/catalog.json"
PLATFORMS = {
    "linux": "Linux (GLFW)",
    "macos": "macOS (GLFW)",
    "windows": "Windows (GLFW)",
    "android": "Android emulator",
    "ios": "iOS Simulator",
}


@cache
def case_ids(platform):
    family = {"jvm": "desktop", "linux": "glfw", "macos": "glfw", "windows": "glfw"}.get(platform, platform)
    catalog = json.loads(CATALOG.read_text(encoding="utf-8"))
    return [
        f"{group['id']}/{case['id']}"
        for group in catalog["groups"]
        for case in group["examples"]
        if family in case.get("platforms", catalog["defaults"]["platforms"])
    ]
