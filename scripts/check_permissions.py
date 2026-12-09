#!/usr/bin/env python3
"""Fail the build if the app asks for INTERNET, and print what it does ask for.

Two independent sources are checked because either alone can lie:

  * the merged manifest, which is what AGP actually compiled into the APK (plain XML, so it can be
    read without the SDK);
  * the APK itself via aapt2, when the Android SDK is present, which is what a device will see.

The app is a local click generator: it has no business on the network, and this check is the
enforcement of that sentence.
"""
from __future__ import annotations

import glob
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID_NS = "http://schemas.android.com/apk/res/android"
FORBIDDEN = {"android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE"}


def from_merged_manifest() -> tuple[list[str], Path | None]:
    candidates = sorted(
        glob.glob("app/build/intermediates/**/AndroidManifest.xml", recursive=True),
        key=lambda p: Path(p).stat().st_mtime,
        reverse=True,
    )
    for path in candidates:
        if "merged_manifest" not in path and "merged_manifests" not in path:
            continue
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            continue
        perms = sorted(
            {el.get(f"{{{ANDROID_NS}}}name", "") for el in root.findall("uses-permission")}
            | {el.get(f"{{{ANDROID_NS}}}name", "") for el in root.findall("uses-permission-sdk-23")}
        )
        return [p for p in perms if p], Path(path)
    return [], None


def from_apk() -> tuple[list[str], str | None]:
    apk = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("app/build/outputs/apk/debug/app-debug.apk")
    if not apk.exists():
        return [], None
    aapt2 = shutil.which("aapt2")
    if aapt2 is None:
        sdk = (
            shutil.os.environ.get("ANDROID_HOME")
            or shutil.os.environ.get("ANDROID_SDK_ROOT")
            or ""
        )
        found = sorted(glob.glob(f"{sdk}/build-tools/*/aapt2"), reverse=True) if sdk else []
        aapt2 = found[0] if found else None
    if aapt2 is None:
        return [], None
    out = subprocess.run(
        [aapt2, "dump", "permissions", str(apk)],
        capture_output=True,
        text=True,
        check=False,
    )
    perms = sorted(
        {
            line.split("permission.")[-1].strip()
            for line in out.stdout.splitlines()
            if "permission." in line
        }
    )
    return [f"android.permission.{p}" if not p.startswith("android.") else p for p in perms], aapt2


def main() -> int:
    merged, merged_path = from_merged_manifest()
    apk_perms, aapt2 = from_apk()

    if merged_path:
        print(f"merged manifest: {merged_path}")
    else:
        print("merged manifest: NOT FOUND (expected after assembleDebug)")
    print(f"permissions ({len(merged)}):")
    for perm in merged:
        print(f"  {perm}")

    if aapt2:
        print(f"APK permissions as reported by {aapt2} ({len(apk_perms)}):")
        for perm in apk_perms:
            print(f"  {perm}")
    else:
        print("APK permissions: aapt2 not available, skipped (merged manifest is authoritative)")

    offending = sorted(FORBIDDEN.intersection(merged) | FORBIDDEN.intersection(apk_perms))
    if offending:
        print(f"\nFAIL: forbidden permission(s) present: {', '.join(offending)}")
        return 1
    if not merged:
        print("\nFAIL: could not read any permission list — the check cannot pass on a guess.")
        return 1
    print("\nOK: no network permission requested.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
