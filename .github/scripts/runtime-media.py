#!/usr/bin/env python3
"""Encode actual suite framebuffer captures and compare every frame against the JVM."""

import argparse
import gzip
import html
import json
import subprocess
import sys
from pathlib import Path
from tempfile import TemporaryDirectory

from runtime_catalog import PLATFORMS, case_ids

WIDTH, HEIGHT, FRAMES, RATE = 640, 360, 16, 8
FRAME_BYTES = WIDTH * HEIGHT * 4
SMALL_W, SMALL_H = 160, 90
# Four area-averaged samples per side cover 16x16 source pixels, about one glyph.
TILE_SIZE = 4
MAX_MEAN = 3.0
MAX_TILE_MEAN = 24.0


def ffmpeg(*args, data=None):
    result = subprocess.run(
        ["ffmpeg", "-nostdin", "-hide_banner", "-v", "error", "-xerror", "-y", *args],
        check=False,
        input=data,
        capture_output=True,
        timeout=90,
    )
    if result.returncode:
        raise ValueError("FFmpeg: " + result.stderr.decode(errors="replace").strip()[-1200:])
    return result.stdout


def capture(folder):
    if not (folder / "frames.rgba.gz").is_file():
        raise ValueError("No frames were captured.")
    with gzip.open(folder / "frames.rgba.gz", "rb") as source:
        pixels = source.read(FRAME_BYTES * FRAMES + 1)
    count = len(pixels) // FRAME_BYTES
    if not count or len(pixels) > FRAME_BYTES * FRAMES:
        raise ValueError("Invalid framebuffer sequence.")
    pixels = pixels[: count * FRAME_BYTES]
    raw = [
        "-f",
        "rawvideo",
        "-pixel_format",
        "rgba",
        "-video_size",
        f"{WIDTH}x{HEIGHT}",
        "-framerate",
        str(RATE),
        "-i",
        "pipe:0",
    ]
    with TemporaryDirectory(dir=folder) as work:
        video = Path(work) / "video.mp4"
        screenshot = Path(work) / "screenshot.png"
        ffmpeg(
            *raw,
            "-vf",
            "vflip",
            "-c:v",
            "h264",
            "-b:v",
            "2M",
            "-pix_fmt",
            "yuv420p",
            "-movflags",
            "+faststart",
            "-threads",
            "2",
            str(video),
            "-vf",
            "vflip",
            "-frames:v",
            "1",
            str(screenshot),
            data=pixels,
        )
        validate_video(video, count)
        video.replace(folder / video.name)
        screenshot.replace(folder / screenshot.name)
    samples = ffmpeg(
        *raw,
        "-vf",
        f"scale={SMALL_W}:{SMALL_H}:flags=area",
        "-f",
        "rawvideo",
        "-pix_fmt",
        "rgb24",
        "pipe:1",
        data=pixels,
    )
    if len(samples) != SMALL_W * SMALL_H * 3 * count:
        raise ValueError("incomplete frames for JVM comparison")
    return samples, count


def validate_video(video, frames=FRAMES):
    info = subprocess.run(
        [
            "ffprobe",
            "-v",
            "error",
            "-count_frames",
            "-select_streams",
            "v:0",
            "-show_entries",
            "stream=codec_name,width,height,pix_fmt,nb_read_frames,duration",
            "-of",
            "json",
            str(video),
        ],
        check=True,
        capture_output=True,
        timeout=30,
    )
    streams = json.loads(info.stdout).get("streams", [])
    if len(streams) != 1:
        raise ValueError("MP4 has no decodable video stream")
    stream = streams[0]
    if (
        stream["codec_name"],
        stream["pix_fmt"],
        stream["width"],
        stream["height"],
        int(stream["nb_read_frames"]),
    ) != ("h264", "yuv420p", WIDTH, HEIGHT, frames) or abs(float(stream["duration"]) - frames / RATE) > 0.1:
        raise ValueError("unexpected video format, duration or frame count")
    ffmpeg("-err_detect", "explode", "-i", str(video), "-f", "null", "-")


def compare(reference, actual):
    if reference == actual:
        return 0.0, 0.0, 0
    worst_mean, worst_tile = 0.0, 0.0
    worst_frame, worst_score = 0, 0.0
    stride = SMALL_W * SMALL_H * 3
    for start in range(0, len(actual), stride):
        ref = reference[start : start + stride]
        sample = actual[start : start + stride]
        if ref == sample:
            continue
        changes = [
            max(abs(ref[i] - sample[i]), abs(ref[i + 1] - sample[i + 1]), abs(ref[i + 2] - sample[i + 2]))
            for i in range(0, stride, 3)
        ]
        mean = sum(changes) / len(changes)
        tile = 0.0
        for y in range(0, SMALL_H, TILE_SIZE):
            height = min(TILE_SIZE, SMALL_H - y)
            for x in range(0, SMALL_W, TILE_SIZE):
                width = min(TILE_SIZE, SMALL_W - x)
                total = sum(sum(changes[row * SMALL_W + x : row * SMALL_W + x + width]) for row in range(y, y + height))
                tile = max(tile, total / (width * height))
        score = max(mean / MAX_MEAN, tile / MAX_TILE_MEAN)
        if score > worst_score:
            worst_score, worst_frame = score, start // stride
        worst_mean, worst_tile = max(worst_mean, mean), max(worst_tile, tile)
    return worst_mean, worst_tile, worst_frame


def write_difference(reference, folder, frame):
    def read_frame(directory):
        with gzip.open(directory / "frames.rgba.gz", "rb") as frames:
            frames.seek(frame * FRAME_BYTES)
            return frames.read(FRAME_BYTES)

    expected, actual = read_frame(reference), read_frame(folder)
    difference = bytes(min(255, 3 * abs(a - b)) for a, b in zip(expected, actual))
    ffmpeg(
        "-f",
        "rawvideo",
        "-pixel_format",
        "rgba",
        "-video_size",
        f"{WIDTH}x{HEIGHT}",
        "-i",
        "pipe:0",
        "-vf",
        "vflip,format=rgb24",
        "-frames:v",
        "1",
        str(folder / "difference.png"),
        data=difference,
    )


def media_links(root, platform, case, report):
    folder = root / platform / case
    rel = f"{platform}/{case}/"
    links = []
    for name, label in [
        ("video.mp4", "Video"),
        ("result.txt", "Runtime result"),
        ("app.log", "Log"),
        ("fps.log", "FPS"),
        ("difference.png", "Difference"),
    ]:
        if (folder / name).is_file():
            links.append(f'<a href="{rel}{name}">{label}</a>')
    thumbnail = ""
    if (folder / "screenshot.png").is_file():
        thumbnail = f'<a href="{rel}screenshot.png"><img loading="lazy" width="160" height="90" src="{rel}screenshot.png" alt="{platform} {case}"></a>'
    visual = report["visual"] if platform == "jvm" else "JVM frames " + report["visual"]
    return f"<td>{thumbnail}<strong>Runtime {report['runtime']}</strong><div>{visual}</div>{html.escape(report['detail'])}<div>{' · '.join(links)}</div></td>"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("root", type=Path)
    parser.add_argument("--platform", choices=PLATFORMS, action="append", help="compare only these platforms locally")
    args = parser.parse_args()
    root = args.root
    root.mkdir(parents=True, exist_ok=True)
    platforms = args.platform or list(PLATFORMS)
    reports = {}
    failed = 0
    for case in dict.fromkeys(c for platform in ["jvm", *platforms] for c in case_ids(platform)):
        reference = None
        for platform in ["jvm", *platforms]:
            if case not in case_ids(platform):
                continue
            folder = root / platform / case
            folder.mkdir(parents=True, exist_ok=True)
            for name in ("video.mp4", "screenshot.png", "difference.png", "comparison.json"):
                (folder / name).unlink(missing_ok=True)
            result_file = folder / "result.txt"
            result = result_file.read_text(encoding="utf-8").strip() if result_file.is_file() else ""
            runtime = "PASS" if result == "PASS " + case else ("FAIL" if result else "MISSING")
            visual = "UNAVAILABLE"
            problems = []
            if runtime != "PASS":
                problems.append(
                    result.removeprefix("FAIL " + case + " ") or "The capture job did not return a runtime result."
                )
            detail, frames = "", 0
            try:
                actual, frames = capture(folder)
                if frames != FRAMES:
                    problems.append(f"Captured {frames} of {FRAMES} frames.")
                if platform == "jvm":
                    if not problems:
                        reference = actual
                        visual = "REFERENCE"
                elif reference is None:
                    visual = "NO REFERENCE"
                    problems.append("JVM reference failed or is missing.")
                else:
                    mean, tile, frame = compare(reference, actual)
                    detail = f"Mean {mean:.2f}, worst tile {tile:.2f}."
                    if mean > MAX_MEAN or tile > MAX_TILE_MEAN:
                        visual = "DIFFER"
                        write_difference(root / "jvm" / case, folder, frame)
                        problems.append(f"JVM image mismatch at {frame / RATE:.3f}s.")
                    else:
                        visual = "MATCH" if frames == FRAMES else "PARTIAL MATCH"
            except (OSError, ValueError, IndexError, KeyError, EOFError, subprocess.SubprocessError) as error:
                problems.append(str(error))
            status = "FAIL" if runtime == "PASS" and problems else runtime
            failed += bool(problems)
            detail = " ".join([*problems, detail]).strip()
            entry = {"status": status, "runtime": runtime, "visual": visual, "detail": detail, "frames": frames}
            reports[case, platform] = entry
            (folder / "comparison.json").write_text(json.dumps(entry) + "\n", encoding="utf-8")
            print(platform, case, status, detail, flush=True)
    page = [
        '<!doctype html><html lang="en"><meta charset="utf-8"><title>Runtime Examples</title>',
        "<style>body{font:15px system-ui;margin:2rem;color:#202428}table{border-collapse:collapse}td,th{padding:.65rem;border:1px solid #ccc;vertical-align:top;text-align:left}td{max-width:225px}img,strong{display:block;margin-bottom:.35rem}</style>",
        '<h1>Runtime Examples</h1><p><a href="fps-summary.md">TeaVM C FPS summary</a></p><table><thead><tr><th>Suite example</th><th>JVM (LWJGL3)</th>',
    ]
    page.extend(f"<th>TeaVM C · {PLATFORMS[p]}</th>" for p in platforms)
    page.append("</tr></thead><tbody>")
    for case in dict.fromkeys(c for c, p in reports):
        cells = [
            media_links(root, p, case, reports[case, p]) if (case, p) in reports else "<td>Unsupported</td>"
            for p in ["jvm", *platforms]
        ]
        page.append(f"<tr><th>{html.escape(case)}</th>" + "".join(cells) + "</tr>")
    page.append("</tbody></table></html>")
    (root / "index.html").write_text("\n".join(page), encoding="utf-8")
    return int(failed != 0)


if __name__ == "__main__":
    sys.exit(main())
