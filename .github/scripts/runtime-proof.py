#!/usr/bin/env python3
"""Collect the suite's actual rendered frames from one installation, restarting between cases."""

import argparse
import gzip
import json
import os
import shutil
import subprocess
import sys
import time
import zlib
from pathlib import Path

from runtime_catalog import PLATFORMS, ROOT, case_ids

APP = "com.github.xpenatan.gdx.teavm.examples.suite.android"
BUNDLE = "com.github.xpenatan.gdxteavm.suite.ios"
DESKTOP = ROOT / "examples/suite/platforms/desktop/lwjgl3/build/local"
NATIVE = ROOT / "examples/suite/build/dist/glfw/local/c/release"
FILES = ("request.txt", "result.txt", "fps.log", "frames.rgba")
TIMEOUT = 120


def run(*args, **kwargs):
    return subprocess.run(args, check=True, timeout=TIMEOUT, **kwargs)


def exit_code(code):
    return f"0x{code & 0xFFFFFFFF:08X}" if sys.platform == "win32" else str(code)


def fetch_result(file, process=None):
    deadline = time.monotonic() + TIMEOUT
    while time.monotonic() < deadline:
        code = process.poll() if process is not None else None
        if file.is_file():
            text = file.read_text(encoding="utf-8").strip()
            if text.startswith(("PASS ", "FAIL ")):
                return text
        if code is not None:
            raise RuntimeError(f"process exited ({exit_code(code)}) before writing a result")
        time.sleep(0.15)
    raise TimeoutError("no result from the example within 120 seconds")


def copy_capture(source, dest):
    for name in FILES[1:]:
        if (source / name).is_file():
            shutil.copyfile(source / name, dest / name)


def request(directory, case):
    directory.mkdir(parents=True, exist_ok=True)
    for name in FILES[1:]:
        (directory / name).unlink(missing_ok=True)
    (directory / "request.txt").write_text(case + "\n", encoding="utf-8")


def desktop_case(platform, case, dest):
    if platform == "jvm":
        cwd = DESKTOP / "desktop-assets"
        java = Path(os.environ["JAVA_HOME"]) / "bin/java" if "JAVA_HOME" in os.environ else "java"
        command = [
            str(java),
            "-cp",
            str(DESKTOP / "install/lwjgl3/lib/*"),
            "com.github.xpenatan.gdx.teavm.examples.suite.DesktopSuiteLauncher",
        ]
        if sys.platform == "darwin":
            command.insert(1, "-XstartOnFirstThread")
    else:
        cwd = NATIVE
        command = [str(cwd / ("app_debug.exe" if platform == "windows" else "app_debug"))]
    source = cwd / "suite-proof"
    request(source, case)
    try:
        with (
            (dest / "app.log").open("wb") as log,
            subprocess.Popen(command, cwd=cwd, stdout=log, stderr=subprocess.STDOUT) as proc,
        ):
            try:
                result = fetch_result(source / "result.txt", proc)
                code = proc.wait(timeout=15)
                if code:
                    raise RuntimeError(f"process reported {result} then exited with {exit_code(code)}")
                return result
            finally:
                if proc.poll() is None:
                    proc.terminate()
                proc.wait(timeout=15)
    finally:
        copy_capture(source, dest)
        for name in FILES:
            (source / name).unlink(missing_ok=True)


def android_command(*args, **kwargs):
    return run("adb", "exec-out", "run-as", APP, *args, **kwargs)


def pull_android_file(path, dest):
    for attempt in range(3):
        try:
            size = int(android_command("wc", "-c", path, capture_output=True).stdout.split()[0])
            if dest.name == "frames.rgba":
                data = gzip.decompress(android_command("gzip", "-c", path, capture_output=True).stdout)
            else:
                data = android_command("cat", path, capture_output=True).stdout
            if len(data) != size:
                raise OSError(f"expected {size} bytes, received {len(data)}")
            dest.write_bytes(data)
            return
        except (OSError, EOFError, ValueError, IndexError, zlib.error, subprocess.SubprocessError) as error:
            if attempt == 2:
                raise OSError(f"ADB transfer of {path} failed: {error}") from error
            time.sleep(2**attempt)


def android_case(case, dest):
    folder = "files/suite-proof/"
    run("adb", "shell", "am", "force-stop", APP)
    android_command("mkdir", "-p", folder)
    android_command("rm", "-f", *(folder + name for name in FILES[1:]))
    run(
        "adb",
        "shell",
        "-T",
        "run-as",
        APP,
        "tee",
        folder + "request.txt",
        input=(case + "\n").encode(),
        stdout=subprocess.DEVNULL,
    )
    run("adb", "logcat", "-c")
    pid = ""
    try:
        run("adb", "shell", "am", "start", "-W", "-n", APP + "/" + APP + ".MainActivity", stdout=subprocess.DEVNULL)
        pid = subprocess.run(
            ["adb", "shell", "pidof", APP], check=False, capture_output=True, text=True, timeout=15
        ).stdout.strip()
        deadline = time.monotonic() + TIMEOUT
        while time.monotonic() < deadline:
            status = (
                subprocess.run(
                    ["adb", "exec-out", "run-as", APP, "cat", folder + "result.txt"],
                    check=False,
                    capture_output=True,
                    timeout=15,
                )
                .stdout.decode(errors="replace")
                .strip()
            )
            if status.startswith(("PASS ", "FAIL ")):
                break
            if (
                pid
                and subprocess.run(
                    ["adb", "shell", "pidof", APP], check=False, capture_output=True, timeout=15
                ).returncode
            ):
                raise RuntimeError("Android app exited before writing a result")
            time.sleep(0.5)
        else:
            raise TimeoutError("no result from the Android app within 120 seconds")
        for name in ("frames.rgba", "fps.log"):
            if (
                status.startswith("FAIL ")
                and subprocess.run(
                    ["adb", "shell", "run-as", APP, "test", "-f", folder + name], check=False, timeout=15
                ).returncode
            ):
                continue
            pull_android_file(folder + name, dest / name)
        return status
    finally:
        with (dest / "app.log").open("wb") as log:
            commands = []
            if pid:
                commands.append(["logcat", "-d", "--pid=" + pid])
            commands.extend(
                [
                    ["logcat", "-b", "crash", "-d"],
                    ["shell", "am", "force-stop", APP],
                    ["shell", "run-as", APP, "rm", "-f", folder + "request.txt"],
                ]
            )
            for command in commands:
                try:
                    subprocess.run(["adb", *command], check=True, stdout=log, stderr=log, timeout=10)
                except (OSError, subprocess.SubprocessError) as error:
                    log.write(f"\nADB cleanup: {error}\n".encode())
                    break


def ios_device(app, model):
    devices = json.loads(run("xcrun", "simctl", "list", "devices", "available", "-j", capture_output=True).stdout)[
        "devices"
    ]
    choices = [
        (tuple(int(n) for n in runtime.split("iOS-")[-1].split("-")), device["name"], device["udid"])
        for runtime, entries in devices.items()
        if "iOS-" in runtime
        for device in entries
        if device["isAvailable"] and "iPhone" in device["name"] and (not model or device["name"] == model)
    ]
    if not choices:
        raise RuntimeError(f"No available iOS simulator matching {model or 'iPhone'}")
    _, name, device = max(choices)
    print(f"Booting {name} ({device})", flush=True)
    subprocess.run(["xcrun", "simctl", "bootstatus", device, "-b"], check=True, timeout=240)
    run("open", "-a", "Simulator", "--args", "-CurrentDeviceUDID", device)
    subprocess.run(["xcrun", "simctl", "install", device, str(app.resolve())], check=True, timeout=300)
    data = run(
        "xcrun", "simctl", "get_app_container", device, BUNDLE, "data", capture_output=True, text=True
    ).stdout.strip()
    return device, Path(data) / "Documents/suite-proof"


def ios_case(device, source, case, dest):
    request(source, case)
    try:
        with (
            (dest / "app.log").open("wb") as log,
            subprocess.Popen(
                ["xcrun", "simctl", "launch", "--terminate-running-process", "--console-pty", device, BUNDLE],
                stdout=log, stderr=subprocess.STDOUT,
            ) as proc,
        ):
            try:
                return fetch_result(source / "result.txt", proc)
            finally:
                if proc.poll() is None:
                    # Console-mode simctl forwards the signal to the application it launched.
                    proc.terminate()
                    try:
                        proc.wait(timeout=5)
                    except subprocess.TimeoutExpired:
                        proc.kill()
    finally:
        copy_capture(source, dest)
        (source / "request.txt").unlink(missing_ok=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("platform", choices=[*PLATFORMS, "jvm"])
    parser.add_argument("output", type=Path)
    parser.add_argument("--app", type=Path, help="built APK or simulator .app")
    parser.add_argument("--ios-model", help="installed iPhone Simulator model")
    parser.add_argument("--case", choices=case_ids("jvm"), help="run one catalog case locally")
    args = parser.parse_args()
    platform = args.platform
    if platform == "android":
        run("adb", "install", "-r", str(args.app))
    elif platform == "ios":
        device, source = ios_device(args.app, args.ios_model)
    cases = [args.case] if args.case else case_ids(platform)
    failures = 0
    for case in cases:
        dest = args.output.resolve() / platform / case
        dest.mkdir(parents=True, exist_ok=True)
        for name in ("result.txt", "fps.log", "frames.rgba", "frames.rgba.gz", "app.log"):
            (dest / name).unlink(missing_ok=True)
        try:
            if platform == "android":
                status = android_case(case, dest)
            elif platform == "ios":
                status = ios_case(device, source, case, dest)
            else:
                status = desktop_case(platform, case, dest)
            if status != "PASS " + case:
                failures += 1
            elif (dest / "frames.rgba").stat().st_size != 640 * 360 * 4 * 16 or not (dest / "fps.log").stat().st_size:
                raise RuntimeError("incomplete framebuffer capture or FPS log")
        except (OSError, RuntimeError, ValueError, IndexError, subprocess.SubprocessError) as error:
            status = f"FAIL {case} {error}"
            failures += 1
        raw = dest / "frames.rgba"
        if raw.is_file():
            with raw.open("rb") as inp, gzip.open(dest / "frames.rgba.gz", "wb", compresslevel=1) as out:
                shutil.copyfileobj(inp, out)
            raw.unlink()
        (dest / "result.txt").write_text(status + "\n", encoding="utf-8")
        print(f"{platform} {status}", flush=True)
    return int(failures != 0)


if __name__ == "__main__":
    sys.exit(main())
