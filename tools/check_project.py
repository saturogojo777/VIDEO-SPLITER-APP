#!/usr/bin/env python3
"""Static M0 guardrails that do not require an Android SDK."""

from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
manifest = (ROOT / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
app_gradle = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")

failures = []
if "android.permission.INTERNET" in manifest:
    failures.append("The Android manifest must not request INTERNET.")
if not re.search(r"\bminSdk\s*=\s*26\b", app_gradle):
    failures.append("app/build.gradle.kts must keep minSdk = 26.")
if not re.search(r"\btargetSdk\s*=\s*36\b", app_gradle):
    failures.append("app/build.gradle.kts must keep targetSdk = 36.")

for path in ROOT.rglob("*"):
    if not path.is_file() or ".git" in path.parts or "build" in path.parts:
        continue
    if path.suffix.lower() in {".jks", ".keystore", ".p12"}:
        failures.append(f"Signing material must stay outside the repository: {path.relative_to(ROOT)}")

if failures:
    print("M0 project guardrails failed:")
    for failure in failures:
        print(f"- {failure}")
    sys.exit(1)

print("M0 project guardrails passed: no INTERNET permission, minSdk 26, targetSdk 36, no signing files.")
