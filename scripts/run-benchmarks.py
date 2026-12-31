#!/usr/bin/env python3
"""Run Animatables Phase 4 performance stress harnesses and collect structured diagnostics.

Writes JSON and Markdown reports into build/ or .local/ (never tracked source).
Clearly distinguishes headless JVM/Skia and Android debug instrumentation checks
from physical-device R8 release frame-timing measurements.
"""
from __future__ import annotations

import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import time

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_OUTPUT_DIR = ROOT / "animatables" / "build" / "reports" / "benchmarks"
LOCAL_OUTPUT_DIR = ROOT / ".local" / "benchmarks"

JVM_TEST_CLASS = "com.singleoriginapps.animatables.PerformanceStressJvmTest"
ANDROID_TEST_CLASS = "com.singleoriginapps.animatables.PerformanceStressTest"

SCENARIO_METHODS = {
    "long_streams": "longStreams_streamingTextAndReasoningStream",
    "simultaneous_transitions": "simultaneousTransitions_rapidRetargeting",
    "soft_focus_blur": "softFocusBlur_repeatedReplaysAndSharpRest",
    "high_frequency_audio": "highFrequencyAudio_32msCadenceAndRapidSeeks",
}


def find_sdk_dir() -> Path | None:
    for env_key in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        val = os.environ.get(env_key)
        if val and Path(val).is_dir():
            return Path(val)
    local_props = ROOT / "local.properties"
    if local_props.is_file():
        for line in local_props.read_text().splitlines():
            line = line.strip()
            if line.startswith("sdk.dir="):
                raw = line.split("=", 1)[1].replace("\\:", ":").replace("\\\\", "\\")
                candidate = Path(raw)
                if candidate.is_dir():
                    return candidate
    return None


def find_adb() -> str | None:
    found = shutil.which("adb")
    if found:
        return found
    sdk = find_sdk_dir()
    if sdk:
        candidate = sdk / "platform-tools" / ("adb.exe" if os.name == "nt" else "adb")
        if candidate.is_file():
            return str(candidate)
    return None


def connected_android_devices(adb_path: str) -> list[tuple[str, str]]:
    result = subprocess.run(
        [adb_path, "devices", "-l"],
        capture_output=True,
        text=True,
        check=False,
    )
    if result.returncode != 0:
        return []
    devices = []
    for line in result.stdout.splitlines()[1:]:
        line = line.strip()
        if not line:
            continue
        parts = line.split()
        if len(parts) >= 2 and parts[1] == "device":
            devices.append((parts[0], " ".join(parts[2:])))
    return devices


def validate_output_dir(output_dir: Path, allow_any: bool) -> Path:
    resolved = output_dir.resolve()
    if not allow_any:
        rel = None
        try:
            rel = resolved.relative_to(ROOT.resolve())
        except ValueError:
            rel = None
        if rel is not None:
            parts = rel.parts
            safe = ("build" in parts) or (len(parts) > 0 and parts[0] == ".local")
            if not safe:
                raise SystemExit(
                    f"Refusing to write benchmark output into tracked source tree: {resolved}\n"
                    "Use a directory under build/ or .local/ (or pass --allow-outside-build)."
                )
    resolved.mkdir(parents=True, exist_ok=True)
    return resolved


def gradle_env() -> dict[str, str]:
    env = os.environ.copy()
    sdk = find_sdk_dir()
    if sdk and "ANDROID_HOME" not in env:
        env["ANDROID_HOME"] = str(sdk)
    return env


def run_jvm(output_dir: Path, scenario: str) -> Path:
    test_filter = JVM_TEST_CLASS
    if scenario != "all":
        test_filter = f"{JVM_TEST_CLASS}.{SCENARIO_METHODS[scenario]}"

    cmd = [
        str(ROOT / "gradlew"),
        ":animatables:jvmTest",
        "--tests",
        test_filter,
        "--rerun-tasks",
        "--console=plain",
        f"-Danimatables.benchmark.outputDir={output_dir}",
    ]
    print(f"[jvm] Running: {' '.join(cmd)}")
    subprocess.run(cmd, cwd=ROOT, env=gradle_env(), check=True)
    report_path = output_dir / "jvm-stress-report.json"
    if report_path.is_file():
        print_summary(report_path)
    else:
        print(f"[jvm] Warning: expected report not found at {report_path}")
    return report_path


def collect_agp_android_reports(output_dir: Path, since_epoch: float) -> Path | None:
    agp_roots = (
        ROOT
        / "animatables"
        / "build"
        / "outputs"
        / "connected_android_test_additional_output"
        / "androidDeviceTest"
        / "connected",
        ROOT
        / "animatables"
        / "build"
        / "outputs"
        / "connected_android_test_additional_output"
        / "debugAndroidTest"
        / "connected",
    )
    candidates: list[Path] = []
    for base in agp_roots:
        if base.is_dir():
            candidates.extend(base.glob("*/animatables-benchmarks/android-stress-report.json"))
    if not candidates:
        return None

    fresh = [p for p in candidates if p.stat().st_mtime >= since_epoch - 2.0]
    chosen = max(fresh or candidates, key=lambda p: p.stat().st_mtime)
    local_json = output_dir / "android-stress-report.json"
    local_md = output_dir / "android-stress-report.md"
    if chosen.resolve() != local_json.resolve():
        shutil.copy2(chosen, local_json)
    src_md = chosen.with_name("android-stress-report.md")
    if src_md.is_file() and src_md.resolve() != local_md.resolve():
        shutil.copy2(src_md, local_md)
    print(f"[android] Collected AGP additional test output from {chosen.parent} into {output_dir}")
    return local_json


def pull_android_reports(
    adb_path: str,
    serial: str | None,
    output_dir: Path,
    since_epoch: float,
) -> Path | None:
    agp_report = collect_agp_android_reports(output_dir, since_epoch)
    if agp_report is not None:
        return agp_report

    adb_cmd = [adb_path] + (["-s", serial] if serial else [])
    logcat = subprocess.run(
        adb_cmd + ["logcat", "-d", "-s", "AnimatablesBench:I"],
        capture_output=True,
        text=True,
        check=False,
    )
    remote_json = None
    remote_md = None
    for line in logcat.stdout.splitlines():
        m_json = re.search(r"REPORT_JSON=(\S+)", line)
        if m_json:
            remote_json = m_json.group(1)
        m_md = re.search(r"REPORT_MD=(\S+)", line)
        if m_md:
            remote_md = m_md.group(1)

    fallback_dir = "/sdcard/Android/data/com.singleoriginapps.animatables.test/files/animatables-benchmarks"
    remote_json = remote_json or f"{fallback_dir}/android-stress-report.json"
    remote_md = remote_md or f"{fallback_dir}/android-stress-report.md"

    local_json = output_dir / "android-stress-report.json"
    local_md = output_dir / "android-stress-report.md"

    pulled_json = subprocess.run(
        adb_cmd + ["pull", remote_json, str(local_json)],
        capture_output=True,
        text=True,
        check=False,
    )
    subprocess.run(
        adb_cmd + ["pull", remote_md, str(local_md)],
        capture_output=True,
        text=True,
        check=False,
    )
    if pulled_json.returncode == 0 and local_json.is_file():
        print(f"[android] Pulled reports into {output_dir}")
        return local_json
    print(f"[android] Could not pull {remote_json}: {pulled_json.stderr.strip() or pulled_json.stdout.strip()}")
    return None


def run_android(output_dir: Path, scenario: str, serial: str | None, required: bool) -> Path | None:
    adb_path = find_adb()
    if not adb_path:
        msg = "[android] adb not found on PATH or Android SDK; skipping Android device run."
        if required:
            raise SystemExit(msg)
        print(msg)
        return None

    devices = connected_android_devices(adb_path)
    if not devices:
        msg = (
            "[android] No connected Android device or emulator detected (`adb devices` is empty).\n"
            "          Connect a physical device or start an emulator, then run:\n"
            f"          ./gradlew :animatables:connectedAndroidDeviceTest "
            f"-Pandroid.testInstrumentationRunnerArguments.class={ANDROID_TEST_CLASS}"
        )
        if required:
            raise SystemExit(msg)
        print(msg)
        return None

    target_serial = serial or devices[0][0]
    print(f"[android] Target device: {target_serial} ({dict(devices).get(target_serial, '')})")

    adb_prefix = [adb_path, "-s", target_serial]
    subprocess.run(adb_prefix + ["logcat", "-c"], check=False)

    runner_class = ANDROID_TEST_CLASS
    if scenario != "all":
        runner_class = f"{ANDROID_TEST_CLASS}#{SCENARIO_METHODS[scenario]}"

    env = gradle_env()
    env["ANDROID_SERIAL"] = target_serial

    cmd = [
        str(ROOT / "gradlew"),
        ":animatables:connectedAndroidDeviceTest",
        f"-Pandroid.testInstrumentationRunnerArguments.class={runner_class}",
        "--rerun-tasks",
        "--console=plain",
    ]
    print(f"[android] Running: {' '.join(cmd)}")
    started_at = time.time()
    subprocess.run(cmd, cwd=ROOT, env=env, check=True)
    report_path = pull_android_reports(adb_path, target_serial, output_dir, started_at)
    if report_path:
        print_summary(report_path)
    return report_path


def print_summary(report_path: Path) -> None:
    data = json.loads(report_path.read_text())
    harness = data.get("harness", "unknown")
    classification = data.get("evidenceClassification") or data.get("evidenceScope", "stress_check")
    print()
    print(f"=== Benchmark Report: {report_path} ===")
    print(f"Harness: {harness} | Classification: {classification}")
    for scenario in data.get("scenarios", []):
        step = scenario.get("stepLatencyMs", {})
        fm = scenario.get("frameMetrics")
        fm_part = ""
        if fm:
            total = fm.get("totalDurationMs", {})
            fm_part = (
                f" | FrameMetrics: {fm.get('capturedFrames', 0)} frames, "
                f"p50={total.get('p50', 0):.2f}ms, p95={total.get('p95', 0):.2f}ms, "
                f"jank>{fm.get('frameBudgetMs', 16.67):.1f}ms={fm.get('jankFramesOverBudget', 0)}"
            )
        print(
            f"  - {scenario['id']}: elapsed={scenario['totalElapsedMs']:.1f}ms, "
            f"steps={scenario['stepCount']} (p50={step.get('p50', 0):.2f}ms, p95={step.get('p95', 0):.2f}ms, max={step.get('max', 0):.2f}ms), "
            f"recomp={scenario.get('recompositionCount', 0)}, draws={scenario.get('drawCount', 0)}, "
            f"heapDelta={scenario.get('heapDeltaKb', 0)}KB{fm_part}"
        )
    print(
        "Note: JVM and debug instrumentation timings are automated stress/regression checks.\n"
        "      Measure production frame timing on a physical device with an R8 release build (see BENCHMARKS.md)."
    )
    print()


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--mode",
        choices=("jvm", "android", "all"),
        default="jvm",
        help="Which stress harness(es) to execute (default: jvm).",
    )
    parser.add_argument(
        "--scenario",
        choices=("all", *SCENARIO_METHODS.keys()),
        default="all",
        help="Run all four Phase 4 scenarios or a single scenario.",
    )
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=None,
        help=f"Directory for JSON/Markdown reports (default: {DEFAULT_OUTPUT_DIR.relative_to(ROOT)}).",
    )
    parser.add_argument(
        "--local",
        action="store_true",
        help="Shortcut to write reports under .local/benchmarks/ instead of animatables/build/reports/benchmarks/.",
    )
    parser.add_argument(
        "--serial",
        default=None,
        help="Optional Android device serial (sets ANDROID_SERIAL).",
    )
    parser.add_argument(
        "--allow-outside-build",
        action="store_true",
        help="Allow --output-dir outside build/ or .local/ (never commit generated reports).",
    )
    args = parser.parse_args()

    target_dir = args.output_dir or (LOCAL_OUTPUT_DIR if args.local else DEFAULT_OUTPUT_DIR)
    output_dir = validate_output_dir(target_dir, allow_any=args.allow_outside_build)

    if args.mode in ("jvm", "all"):
        run_jvm(output_dir, args.scenario)
    if args.mode in ("android", "all"):
        run_android(output_dir, args.scenario, args.serial, required=(args.mode == "android"))


if __name__ == "__main__":
    main()
