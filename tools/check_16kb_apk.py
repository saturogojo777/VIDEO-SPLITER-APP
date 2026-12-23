#!/usr/bin/env python3
"""Check the APK's native libraries for the basic 16 KB packaging constraints.

M0 intentionally has no native libraries. If a future dependency adds one, this
check requires an uncompressed, 16 KiB-aligned ZIP entry and checks ELF LOAD
alignment when readelf is available on the runner.
"""

from pathlib import Path
import shutil
import subprocess
import sys
import zipfile

PAGE = 16 * 1024
apk = Path(sys.argv[1]) if len(sys.argv) == 2 else Path("app/build/outputs/apk/debug/app-debug.apk")
if not apk.is_file():
    print(f"APK not found: {apk}", file=sys.stderr)
    sys.exit(2)

failures = []
with zipfile.ZipFile(apk) as archive:
    native = [info for info in archive.infolist() if info.filename.endswith(".so")]
    if not native:
        print("16 KB check passed: APK contains no native .so libraries.")
        sys.exit(0)

    for info in native:
        data_offset = info.header_offset + 30 + len(info.filename.encode()) + len(info.extra)
        if info.compress_type != zipfile.ZIP_STORED:
            failures.append(f"{info.filename}: native library is compressed")
        if data_offset % PAGE != 0:
            failures.append(f"{info.filename}: ZIP data offset {data_offset} is not 16 KiB aligned")

        readelf = shutil.which("readelf")
        if readelf:
            data = archive.read(info)
            temp = apk.parent / f".{apk.name}.{Path(info.filename).name}.tmp"
            try:
                temp.write_bytes(data)
                result = subprocess.run(
                    [readelf, "-lW", str(temp)],
                    check=False,
                    capture_output=True,
                    text=True,
                )
                for line in result.stdout.splitlines():
                    fields = line.split()
                    if fields and fields[0] == "LOAD" and len(fields) >= 8:
                        align = fields[-1]
                        if align.lower() not in {"0x4000", "0x8000", "0x10000"}:
                            failures.append(f"{info.filename}: ELF LOAD alignment is {align}, not at least 16 KiB")
            finally:
                temp.unlink(missing_ok=True)

if failures:
    print("16 KB native-library check failed:")
    for failure in failures:
        print(f"- {failure}")
    sys.exit(1)

print(f"16 KB check passed for {len(native)} native library/libraries.")
