#!/usr/bin/env python3
"""Build the offline single-file mirror of preview/index.html.

Inlines styles.css, app.js and the two local thumbnails as data URIs so
VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html works with no server or network.
"""
from __future__ import annotations

import base64
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PREVIEW = ROOT / "preview"


def data_uri(path: Path) -> str:
    mime = "image/jpeg" if path.suffix.lower() in {".jpg", ".jpeg"} else "image/png"
    encoded = base64.b64encode(path.read_bytes()).decode("ascii")
    return f"data:{mime};base64,{encoded}"


def main() -> None:
    html = (PREVIEW / "index.html").read_text(encoding="utf-8")
    css = (PREVIEW / "styles.css").read_text(encoding="utf-8")
    js = (PREVIEW / "app.js").read_text(encoding="utf-8")

    html = html.replace(
        '<link rel="stylesheet" href="styles.css">',
        f"<style>\n{css}\n</style>",
    )
    html = html.replace(
        '<script src="app.js"></script>',
        f"<script>\n{js}\n</script>",
    )
    for asset in ("scene-mountain-lake.jpg", "scene-sunset.jpg"):
        html = html.replace(f"assets/{asset}", data_uri(PREVIEW / "assets" / asset))

    out = PREVIEW / "VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html"
    out.write_text(html, encoding="utf-8")
    print(f"Wrote {out.relative_to(ROOT)} ({out.stat().st_size:,} bytes)")


if __name__ == "__main__":
    main()
