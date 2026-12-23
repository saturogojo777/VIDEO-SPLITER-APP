#!/usr/bin/env python3
"""Check an APK's 16 KB native-library packaging constraints.

Android's 16 KB page-size requirement applies to 64-bit ABIs (arm64-v8a and
x86_64). 32-bit libraries may still use 4 KiB ELF alignment, so they are
reported as skipped rather than incorrectly failing the check.
"""

from pathlib import Path
import shutil
import struct
import subprocess
import sys
import zipfile

PAGE = 16 * 1024
STRICT_ABIS = {"arm64-v8a", "x86_64"}
apk = Path(sys.argv[1]) if len(sys.argv) == 2 else Path("app/build/outputs/apk/debug/app-debug.apk")
if not apk.is_file():
    print(f"APK not found: {apk}", file=sys.stderr)
    sys.exit(2)

print(f"APK size: {apk.stat().st_size} bytes")
failures = []
skipped = []
with zipfile.ZipFile(apk) as archive:
    native = [info for info in archive.infolist() if info.filename.endswith(".so")]
    if not native:
        print("16 KB check passed: APK contains no native .so libraries.")
        sys.exit(0)

    strict_native = []
    for info in native:
        path_parts = Path(info.filename).parts
        abi = path_parts[1] if len(path_parts) >= 3 and path_parts[0] == "lib" else None
        if abi not in STRICT_ABIS:
            if abi is None:
                failures.append(f"{info.filename}: native library is not under lib/<abi>/")
            else:
                skipped.append(f"{info.filename}: non-64-bit ABI {abi}")
            continue
        strict_native.append(info)

        # AGP may put page-alignment padding in the local header only. ZipInfo.extra
        # comes from the central directory, so use the local header's actual extra
        # length when calculating the offset Android will map.
        archive.fp.seek(info.header_offset)
        local_header = archive.fp.read(30)
        if len(local_header) != 30 or local_header[:4] != b"PK\x03\x04":
            failures.append(f"{info.filename}: invalid ZIP local file header")
            continue
        name_length, extra_length = struct.unpack_from("<HH", local_header, 26)
        data_offset = info.header_offset + 30 + name_length + extra_length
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
                    if not fields or fields[0] != "LOAD" or len(fields) < 8:
                        continue
                    align = fields[-1]
                    try:
                        align_value = int(align, 0)
                    except ValueError:
                        failures.append(f"{info.filename}: could not parse ELF LOAD alignment {align}")
                        continue
                    if align_value < PAGE:
                        failures.append(
                            f"{info.filename}: ELF LOAD alignment is {align}, not at least 16 KiB",
                        )
            finally:
                temp.unlink(missing_ok=True)

if skipped:
    print("Skipped non-64-bit native libraries:")
    for item in skipped:
        print(f"- {item}")

if failures:
    print("16 KB native-library check failed:")
    for failure in failures:
        print(f"- {failure}")
        escaped = failure.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
        print(f"::error file=tools/check_16kb_apk.py,title=16 KB native-library check::{escaped}")
    sys.exit(1)

print(f"16 KB check passed for {len(strict_native)} 64-bit native library/libraries.")
