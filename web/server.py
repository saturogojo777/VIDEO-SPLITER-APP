#!/usr/bin/env python3
"""Working local web backend for Video Splitter.

Serves the website in web/ and performs real Fast (stream copy) or Exact
(re-encode) video splitting using a local ffmpeg binary. Uploaded sources and
generated parts live only in a temporary job directory and are deleted on
request or after an idle timeout. No third-party service, account or database.

Run:
    pip install imageio-ffmpeg        # provides a static ffmpeg binary
    python3 web/server.py             # bind 0.0.0.0:4173 by default
"""
from __future__ import annotations

import json
import mimetypes
import os
import re
import shutil
import subprocess
import sys
import threading
import time
import uuid
import zipfile
from cgi import FieldStorage
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import quote, unquote, urlparse

ROOT = Path(__file__).resolve().parent
REPO = ROOT.parent
JOBS_DIR = Path(os.environ.get("VIDEO_SPLITTER_JOBS", "/tmp/vs-jobs"))
MAX_UPLOAD_BYTES = int(os.environ.get("VIDEO_SPLITTER_MAX_UPLOAD_MB", "500")) * 1024 * 1024
JOB_TTL_SEC = 1800  # 30 minutes idle
BOUND_TOLERANCE_SEC = 0.05


def resolve_ffmpeg() -> str:
    env = os.environ.get("FFMPEG_BIN")
    if env and Path(env).is_file():
        return env
    found = shutil.which("ffmpeg")
    if found:
        return found
    try:
        import imageio_ffmpeg
        return imageio_ffmpeg.get_ffmpeg_exe()
    except Exception as exc:
        raise RuntimeError(
            "ffmpeg not found. Install it or run: pip install imageio-ffmpeg"
        ) from exc


try:
    FFMPEG = resolve_ffmpeg()
    FFMPEG_VERSION = subprocess.check_output(
        [FFMPEG, "-version"], stderr=subprocess.DEVNULL, text=True
    ).splitlines()[0]
except Exception as exc:  # server still starts so /api/health can explain
    FFMPEG = ""
    FFMPEG_VERSION = f"unavailable: {exc}"


DURATION_RE = re.compile(r"Duration:\s*(\d+):(\d+):(\d+(?:\.\d+)?)")
VIDEO_STREAM_RE = re.compile(r"Stream #\d+:\d+.*?: Video:\s*([^\s,]+).*?,\s*(\d{2,5})x(\d{2,5})")
AUDIO_STREAM_RE = re.compile(r"Stream #\d+:\d+.*?: Audio:\s*([^\s,]+)")
ROTATE_RE = re.compile(r"rotate\s*:\s*(-?\d+)")
ROTATION_SIDE_RE = re.compile(r"rotation of (-?\d+) degrees")
PTS_TIME_RE = re.compile(r"pts_time:(\d+(?:\.\d+)?)")


def safe_name(name: str, fallback: str = "video") -> str:
    leaf = unquote(name).replace("\\", "/").split("/")[-1]
    stem = leaf.rsplit(".", 1)[0] if "." in leaf else leaf
    cleaned = re.sub(r"[^\w\-]+", "_", stem, flags=re.UNICODE).strip("._")
    return cleaned[:60] or fallback


def parse_hms(text: str) -> float:
    h, m, s = text.split(":")
    return int(h) * 3600 + int(m) * 60 + float(s)


def probe_media(path: Path) -> dict:
    """Inspect a media file using ffmpeg's banner output (no ffprobe needed)."""
    proc = subprocess.run(
        [FFMPEG, "-hide_banner", "-i", str(path)],
        stdout=subprocess.DEVNULL, stderr=subprocess.PIPE, text=True,
        errors="replace", timeout=90,
    )
    info = proc.stderr
    duration_match = DURATION_RE.search(info)
    video_match = VIDEO_STREAM_RE.search(info)
    audio_match = AUDIO_STREAM_RE.search(info)
    if not duration_match or not video_match:
        raise ValueError("The selected file has no readable video stream or duration.")
    rotation_match = ROTATE_RE.search(info) or ROTATION_SIDE_RE.search(info)
    rotation = (int(rotation_match.group(1)) % 360) if rotation_match else 0
    return {
        "durationSec": round(parse_hms(":".join(duration_match.groups())), 3),
        "width": int(video_match.group(2)),
        "height": int(video_match.group(3)),
        "videoCodec": video_match.group(1),
        "audioCodec": audio_match.group(1) if audio_match else None,
        "hasAudio": audio_match is not None,
        "rotation": rotation,
    }


def find_keyframes(path: Path, duration_sec: float) -> list[float]:
    """Collect video keyframe timestamps once per source (for honest Fast warnings)."""
    scan_limit = min(duration_sec, 900.0)
    try:
        proc = subprocess.run(
            [FFMPEG, "-hide_banner", "-loglevel", "info", "-t", f"{scan_limit:.3f}",
             "-i", str(path), "-vf", "select=eq(pict_type\\,I),showinfo",
             "-an", "-f", "null", "-"],
            stdout=subprocess.DEVNULL, stderr=subprocess.PIPE, text=True,
            errors="replace", timeout=180,
        )
    except subprocess.TimeoutExpired:
        return []
    frames = [float(value) for value in PTS_TIME_RE.findall(proc.stderr)]
    if 0.0 not in frames[:1]:
        frames.insert(0, 0.0)
    return sorted(set(round(v, 3) for v in frames))[:8000]


def previous_keyframe(keyframes: list[float], target: float) -> float:
    if not keyframes or target <= 0:
        return 0.0
    prev = 0.0
    for kf in keyframes:
        if kf <= target + 0.001:
            prev = kf
        else:
            break
    return prev


class Job:
    def __init__(self, job_id: str, source_name: str, upload_path: Path):
        self.id = job_id
        self.dir = JOBS_DIR / job_id
        self.dir.mkdir(parents=True, exist_ok=True)
        self.source = self.dir / ("source" + upload_path.suffix.lower() or ".mp4")
        shutil.move(str(upload_path), str(self.source))
        self.meta = probe_media(self.source)
        self.meta["fileName"] = source_name
        self.meta["sizeBytes"] = self.source.stat().st_size
        self.keyframes = find_keyframes(self.source, self.meta["durationSec"])
        self.cancel_event = threading.Event()
        self.proc: subprocess.Popen | None = None
        self.worker: threading.Thread | None = None
        self.last_access = time.time()
        self.status: dict = {
            "jobId": job_id,
            "phase": "ready",
            "progress": 0.0,
            "currentPart": 0,
            "totalParts": 0,
            "message": "Source ready",
            "parts": [],
            "error": None,
        }

    def snapshot(self) -> dict:
        self.last_access = time.time()
        return self.status

    def cleanup(self) -> None:
        self.cancel_event.set()
        if self.proc and self.proc.poll() is None:
            try:
                self.proc.terminate()
                self.proc.wait(timeout=3)
            except Exception:
                self.proc.kill()
        shutil.rmtree(self.dir, ignore_errors=True)


JOBS: dict[str, Job] = {}
JOBS_LOCK = threading.Lock()


def get_job(job_id: str) -> Job | None:
    if not re.fullmatch(r"[0-9a-f-]{36}", job_id):
        return None
    with JOBS_LOCK:
        job = JOBS.get(job_id)
        if job:
            job.last_access = time.time()
        return job


def reaper() -> None:
    while True:
        time.sleep(120)
        now = time.time()
        with JOBS_LOCK:
            expired = [jid for jid, job in JOBS.items() if now - job.last_access > JOB_TTL_SEC]
            for jid in expired:
                JOBS[jid].cleanup()
                del JOBS[jid]


threading.Thread(target=reaper, daemon=True).start()


def plan_parts(job: Job, payload: dict) -> tuple[list[dict], str | None]:
    duration = job.meta["durationSec"]
    plan = payload.get("plan", "duration")
    mode = "exact" if payload.get("mode") == "exact" else "fast"
    max_limit = payload.get("maxDurationSec")
    hard_limit = float(max_limit) if isinstance(max_limit, (int, float)) and float(max_limit) > 0 else None

    ranges: list[tuple[float, float]] = []
    if plan == "duration":
        sec = float(payload.get("seconds", 60))
        if not (1 <= sec <= max(1, duration)):
            raise ValueError("Choose a part duration between 1 second and the video length.")
        start = 0.0
        while start < duration - 0.01:
            end = min(start + sec, duration)
            ranges.append((start, end))
            start = end
        hard_limit = sec
    elif plan == "equal":
        count = int(payload.get("parts", 3))
        if not (2 <= count <= 20):
            raise ValueError("Equal parts must be between 2 and 20.")
        for i in range(count):
            ranges.append((duration * i / count, duration * (i + 1) / count))
    elif plan == "trim":
        start = float(payload.get("trimStart", 0))
        end = float(payload.get("trimEnd", duration))
        if not (0 <= start < end <= duration + 0.01):
            raise ValueError("Trim start and end must fit inside the video.")
        ranges.append((start, min(end, duration)))
    else:
        raise ValueError("Unknown split method.")

    only = payload.get("onlyIndexes")
    allowed = set(int(v) for v in only) if isinstance(only, list) and only else None

    base = safe_name(job.meta["fileName"])
    parts = []
    for idx, (start, end) in enumerate(ranges, 1):
        if allowed is not None and idx not in allowed:
            continue
        requested = end - start
        limit = requested if hard_limit is None else min(requested, hard_limit)
        warning = None
        effective_start = start
        effective_end = end
        if mode == "fast" and start > 0:
            kf = previous_keyframe(job.keyframes, start)
            if kf < start - 0.001:
                warning = f"Fast starts at keyframe {kf:.2f}s instead of {start:.2f}s; Exact can seek closer."
            effective_start = kf
            effective_end = min(end, effective_start + limit)
            if effective_end < end - 0.001:
                warning = (warning + " ") if warning else ""
                warning += f"Fast caps the end at {effective_end:.2f}s to keep the hard maximum."
            limit = min(limit, effective_end - effective_start)
        parts.append({
            "index": idx,
            "startSec": round(start, 3),
            "endSec": round(end, 3),
            "effectiveStartSec": round(effective_start, 3),
            "effectiveEndSec": round(effective_end, 3),
            "maxDurationSec": round(limit, 3),
            "fileName": f"{base}_trim.mp4" if plan == "trim" else f"{base}_part_{idx:02d}.mp4",
            "warning": warning,
        })
    return parts, mode


def run_ffmpeg_part(job: Job, cmd: list[str], expected_sec: float, progress_offset: float,
                    progress_span: float, total_parts: int, part_index: int,
                    output_path: Path) -> None:
    log_path = job.dir / f"part_{part_index:02d}.log"
    with log_path.open("wb") as log_file:
        proc = subprocess.Popen(
            cmd, stdout=subprocess.PIPE, stderr=log_file, text=True,
            errors="replace", bufsize=1,
        )
        job.proc = proc
        assert proc.stdout is not None
        for line in proc.stdout:
            if job.cancel_event.is_set():
                proc.terminate()
                break
            if line.startswith("out_time_us="):
                try:
                    out_sec = int(line.strip().split("=", 1)[1]) / 1_000_000
                    frac = min(0.98, out_sec / max(expected_sec, 0.1))
                    job.status["progress"] = round(
                        (progress_offset + frac * progress_span) / total_parts, 4
                    )
                except ValueError:
                    pass
        try:
            proc.wait(timeout=10)
        except subprocess.TimeoutExpired:
            proc.kill()
            proc.wait()
        finally:
            job.proc = None
    if job.cancel_event.is_set():
        raise InterruptedError("Export cancelled")
    if proc.returncode != 0:
        detail = log_path.read_text(errors="replace").strip().splitlines()[-3:]
        raise RuntimeError("ffmpeg failed: " + " | ".join(detail)[:400])


def run_split(job: Job, parts: list[dict], mode: str) -> None:
    status = job.status
    status["phase"] = "running"
    status["totalParts"] = len(parts)
    status["progress"] = 0.0
    status["message"] = "Preparing export…"
    status["error"] = None

    for idx, part in enumerate(parts):
        if job.cancel_event.is_set():
            status["phase"] = "cancelled"
            status["message"] = "Canceled safely"
            return
        status["currentPart"] = part["index"]
        status["message"] = f"{'Fast copy' if mode == 'fast' else 'Exact re-encode'} · Part {part['index']}"
        temp = job.dir / f"temp_part_{part['index']:02d}.mp4"
        final = job.dir / part["fileName"]
        if temp.exists():
            temp.unlink()
        part["status"] = "running"
        try:
            start = part["effectiveStartSec"]
            duration = max(0.1, part["effectiveEndSec"] - start)
            cmd = [FFMPEG, "-hide_banner", "-loglevel", "error", "-nostats", "-y"]
            if start > 0:
                cmd += ["-ss", f"{start:.3f}"]
            cmd += ["-i", str(job.source), "-t", f"{duration:.3f}"]
            if mode == "fast":
                cmd += ["-c", "copy", "-shortest", "-movflags", "+faststart"]
            else:
                # Small margin keeps AAC encoder frame padding inside the hard bound.
                cmd[cmd.index("-t") + 1] = f"{max(0.1, duration - 0.04):.3f}"
                cmd += [
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "20",
                    "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "128k",
                    "-movflags", "+faststart", "-avoid_negative_ts", "make_zero",
                ]
            cmd += ["-progress", "pipe:1", str(temp)]

            run_ffmpeg_part(
                job, cmd, duration, idx, 1.0, len(parts), part["index"], temp
            )
            if job.cancel_event.is_set():
                raise InterruptedError("Export cancelled")
            if not temp.is_file() or temp.stat().st_size == 0:
                raise RuntimeError("No output was produced for this part.")

            report = probe_media(temp)
            if report["durationSec"] > part["maxDurationSec"] + BOUND_TOLERANCE_SEC:
                raise ValueError(
                    f"Closed-file validation rejected Part {part['index']}: "
                    f"{report['durationSec']:.2f}s exceeds the {part['maxDurationSec']:.2f}s hard limit."
                    + (" Try Exact re-encode." if mode == "fast" else "")
                )
            temp.replace(final)
            part.update({
                "status": "done",
                "durationSec": report["durationSec"],
                "sizeBytes": final.stat().st_size,
                "downloadUrl": f"/api/download/{job.id}/{quote(part['fileName'])}",
                "previewUrl": f"/api/download/{job.id}/{quote(part['fileName'])}?inline=1",
                "error": None,
            })
        except InterruptedError:
            temp.unlink(missing_ok=True)
            part["status"] = "cancelled"
            status["phase"] = "cancelled"
            status["message"] = "Canceled safely · validated parts kept"
            for remaining in parts[idx:]:
                if remaining["status"] in {"pending", "running"}:
                    remaining["status"] = "cancelled"
            return
        except Exception as exc:
            temp.unlink(missing_ok=True)
            final.unlink(missing_ok=True)
            part["status"] = "failed"
            part["error"] = str(exc)[:500]
        status["progress"] = round((idx + 1) / len(parts), 4)

    status["phase"] = "completed"
    status["currentPart"] = 0
    failed = sum(1 for p in parts if p["status"] == "failed")
    done = sum(1 for p in parts if p["status"] == "done")
    status["message"] = (
        f"{done} part(s) validated and ready"
        + (f" · {failed} failed" if failed else "")
    )


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    server_version = "VideoSplitterWeb/1.0"

    def log_message(self, fmt: str, *args) -> None:
        if os.environ.get("VIDEO_SPLITTER_VERBOSE"):
            super().log_message(fmt, *args)

    # ---- helpers ----
    def send_bytes(self, body: bytes, status: int = 200, ctype: str = "application/octet-stream",
                   extra: dict[str, str] | None = None, cache: bool = False) -> None:
        self.send_response(status)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Cache-Control", "public, max-age=300" if cache else "no-store")
        for key, value in (extra or {}).items():
            self.send_header(key, value)
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(body)

    def send_json(self, obj: dict, status: int = 200) -> None:
        self.send_bytes(json.dumps(obj).encode("utf-8"), status, "application/json; charset=utf-8")

    def read_json(self) -> dict:
        length = int(self.headers.get("Content-Length", "0") or 0)
        if length > 1_000_000:
            raise ValueError("Request too large")
        return json.loads(self.rfile.read(length).decode("utf-8") or "{}")

    def serve_file(self, path: Path, download_name: str | None = None, cache: bool = False) -> None:
        if not path.is_file():
            self.send_json({"error": "Not found"}, 404)
            return
        total = path.stat().st_size
        ctype = mimetypes.guess_type(str(path))[0] or "application/octet-stream"
        headers = {"Accept-Ranges": "bytes"}
        if download_name:
            headers["Content-Disposition"] = f'attachment; filename="{download_name}"'
        range_header = self.headers.get("Range")
        if range_header:
            match = re.fullmatch(r"bytes=(\d*)-(\d*)", range_header.strip())
            if not match:
                self.send_json({"error": "Invalid range"}, 416)
                return
            start = int(match.group(1) or "0")
            end = int(match.group(2) or str(total - 1))
            if start >= total or end < start:
                self.send_bytes(b"", 416, ctype, {"Content-Range": f"bytes */{total}"})
                return
            end = min(end, total - 1)
            length = end - start + 1
            self.send_response(206)
            self.send_header("Content-Type", ctype)
            self.send_header("Content-Length", str(length))
            self.send_header("Content-Range", f"bytes {start}-{end}/{total}")
            self.send_header("Accept-Ranges", "bytes")
            self.send_header("Cache-Control", "no-store")
            for key, value in headers.items():
                if key != "Accept-Ranges":
                    self.send_header(key, value)
            self.end_headers()
            if self.command != "HEAD":
                with path.open("rb") as fh:
                    fh.seek(start)
                    remaining = length
                    while remaining > 0:
                        chunk = fh.read(min(65536, remaining))
                        if not chunk:
                            break
                        self.wfile.write(chunk)
                        remaining -= len(chunk)
            return
        self.send_response(200)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(total))
        self.send_header("Cache-Control", "public, max-age=300" if cache and not download_name else "no-store")
        for key, value in headers.items():
            self.send_header(key, value)
        self.end_headers()
        if self.command != "HEAD":
            with path.open("rb") as fh:
                shutil.copyfileobj(fh, self.wfile, 65536)

    # ---- routes ----
    def do_HEAD(self) -> None:
        self.do_GET()

    def do_GET(self) -> None:
        parsed = urlparse(self.path)
        route = unquote(parsed.path)
        try:
            if route == "/api/health":
                self.send_json({
                    "ok": bool(FFMPEG),
                    "ffmpeg": FFMPEG_VERSION,
                    "maxUploadMB": MAX_UPLOAD_BYTES // (1024 * 1024),
                    "privacy": "Local server only; jobs expire after 30 min idle.",
                })
                return
            if route.startswith("/api/status/"):
                job = get_job(route.rsplit("/", 1)[-1])
                if not job:
                    self.send_json({"error": "Job not found"}, 404)
                else:
                    self.send_json(job.snapshot())
                return
            if route.startswith("/api/download/"):
                rest = route[len("/api/download/"):].split("/", 1)
                if len(rest) != 2:
                    self.send_json({"error": "Invalid download path"}, 400)
                    return
                job = get_job(rest[0])
                filename = Path(rest[1]).name
                if not job or not re.fullmatch(r"[\w.\-]+\.mp4", filename):
                    self.send_json({"error": "Not found"}, 404)
                    return
                part_file = job.dir / filename
                if not part_file.is_file():
                    self.send_json({"error": "Part not ready"}, 404)
                    return
                inline = "inline=1" in parsed.query
                self.serve_file(part_file, None if inline else filename)
                return
            if route.startswith("/api/zip/"):
                job = get_job(route.rsplit("/", 1)[-1])
                if not job:
                    self.send_json({"error": "Job not found"}, 404)
                    return
                ready = [job.dir / p["fileName"] for p in job.status["parts"]
                         if p.get("status") == "done" and (job.dir / p["fileName"]).is_file()]
                if not ready:
                    self.send_json({"error": "No validated parts to download"}, 404)
                    return
                zip_path = job.dir / "parts.zip"
                with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_STORED) as archive:
                    for file in ready:
                        archive.write(file, arcname=file.name)
                self.serve_file(zip_path, f"{safe_name(job.meta['fileName'])}_parts.zip")
                return
            if route.startswith("/api/"):
                self.send_json({"error": "Unknown endpoint"}, 404)
                return

            rel = "index.html" if route in {"/", ""} else route.lstrip("/")
            if not rel.endswith((".html", ".css", ".js", ".jpg", ".jpeg", ".png", ".svg", ".json")):
                self.send_json({"error": "Not found"}, 404)
                return
            candidate = (ROOT / rel).resolve()
            if not str(candidate).startswith(str(ROOT.resolve())):
                self.send_json({"error": "Forbidden"}, 403)
                return
            # /showcase maps to the preserved design showcase in preview/
            if rel == "showcase.html":
                candidate = (REPO / "preview" / "VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html").resolve()
            self.serve_file(candidate, cache=True)
        except Exception as exc:
            self.send_json({"error": str(exc)[:400]}, 500)

    def do_POST(self) -> None:
        parsed = urlparse(self.path)
        route = unquote(parsed.path)
        try:
            if route == "/api/probe":
                if not FFMPEG:
                    self.send_json({"error": "ffmpeg is not installed on this server."}, 503)
                    return
                length = int(self.headers.get("Content-Length", "0") or 0)
                if length <= 0 or length > MAX_UPLOAD_BYTES + 2_000_000:
                    self.send_json({"error": "File is empty or too large."}, 413)
                    return
                form = FieldStorage(
                    fp=self.rfile, headers=self.headers,
                    environ={"REQUEST_METHOD": "POST",
                             "CONTENT_TYPE": self.headers.get("Content-Type", ""),
                             "CONTENT_LENGTH": str(length)},
                    keep_blank_values=True,
                )
                try:
                    upload = form["file"]
                except KeyError:
                    upload = None
                if upload is None or not hasattr(upload, "file") or not getattr(upload, "filename", None):
                    self.send_json({"error": "Choose a video file first."}, 400)
                    return
                original = Path(upload.filename).name
                ext = Path(original).suffix.lower()
                if ext not in {".mp4", ".mov", ".mkv", ".webm", ".m4v", ".avi", ".3gp"}:
                    self.send_json({"error": "Supported formats: MP4, MOV, MKV, WebM, M4V, AVI, 3GP."}, 400)
                    return
                job_id = str(uuid.uuid4())
                upload_path = JOBS_DIR / f"upload-{job_id}{ext}"
                JOBS_DIR.mkdir(parents=True, exist_ok=True)
                written = 0
                with upload_path.open("wb") as out:
                    while True:
                        chunk = upload.file.read(65536)
                        if not chunk:
                            break
                        written += len(chunk)
                        if written > MAX_UPLOAD_BYTES:
                            out.close()
                            upload_path.unlink(missing_ok=True)
                            self.send_json({"error": "File exceeds the upload limit."}, 413)
                            return
                        out.write(chunk)
                try:
                    job = Job(job_id, original, upload_path)
                except Exception as exc:
                    upload_path.unlink(missing_ok=True)
                    shutil.rmtree(JOBS_DIR / job_id, ignore_errors=True)
                    self.send_json({"error": f"Could not read this video: {exc}"}, 400)
                    return
                with JOBS_LOCK:
                    JOBS[job_id] = job
                self.send_json({
                    "jobId": job_id,
                    "metadata": job.meta,
                    "keyframes": job.keyframes[:8000],
                    "surveyUrl": "/api/status/" + job_id,
                })
                return

            if route == "/api/split":
                payload = self.read_json()
                job = get_job(str(payload.get("jobId", "")))
                if not job:
                    self.send_json({"error": "Job not found. Pick your video again."}, 404)
                    return
                if job.worker and job.worker.is_alive():
                    self.send_json({"error": "An export is already running for this video."}, 409)
                    return
                try:
                    parts, mode = plan_parts(job, payload)
                except Exception as exc:
                    self.send_json({"error": str(exc)}, 400)
                    return
                only = payload.get("onlyIndexes")
                selective = isinstance(only, list) and bool(only)
                job.cancel_event.clear()
                for temp_file in job.dir.glob("temp_part_*.mp4"):
                    temp_file.unlink(missing_ok=True)
                if selective:
                    previous = {p["index"]: p for p in job.status.get("parts", [])}
                    for p in parts:
                        (job.dir / p["fileName"]).unlink(missing_ok=True)
                        p["status"] = "pending"
                        p["durationSec"] = None
                        p["sizeBytes"] = None
                        p["downloadUrl"] = None
                        p["previewUrl"] = None
                        p["error"] = None
                        previous[p["index"]] = p
                    parts = [previous[i] for i in sorted(previous)]
                else:
                    for old in job.dir.glob("*_part_*.mp4"):
                        old.unlink(missing_ok=True)
                    for old in job.dir.glob("*_trim.mp4"):
                        old.unlink(missing_ok=True)
                    for part in parts:
                        part["status"] = "pending"
                        part["durationSec"] = None
                        part["sizeBytes"] = None
                        part["downloadUrl"] = None
                        part["previewUrl"] = None
                        part["error"] = None
                active = [p for p in parts if p.get("status") in {"pending", "running", "failed"}]
                if not active:
                    active = parts
                job.status.update({"parts": parts, "progress": 0.0,
                                   "currentPart": 0, "totalParts": len(active),
                                   "phase": "running", "message": "Queued…", "error": None})
                job.worker = threading.Thread(
                    target=run_split, args=(job, active, mode), daemon=True
                )
                job.worker.start()
                self.send_json(job.snapshot())
                return

            cancel_match = re.fullmatch(r"/api/cancel/([0-9a-f-]{36})", route)
            if cancel_match:
                job = get_job(cancel_match.group(1))
                if not job:
                    self.send_json({"error": "Job not found"}, 404)
                else:
                    job.cancel_event.set()
                    if job.proc and job.proc.poll() is None:
                        try:
                            job.proc.terminate()
                        except Exception:
                            pass
                    self.send_json({"ok": True})
                return

            delete_match = re.fullmatch(r"/api/jobs/([0-9a-f-]{36})", route)
            if delete_match:
                with JOBS_LOCK:
                    job = JOBS.pop(delete_match.group(1), None)
                if job:
                    job.cleanup()
                self.send_json({"ok": True})
                return

            self.send_json({"error": "Unknown endpoint"}, 404)
        except Exception as exc:
            self.send_json({"error": str(exc)[:400]}, 500)

    def do_DELETE(self) -> None:
        self.do_POST()


def main() -> None:
    port = int(os.environ.get("PORT", "4173"))
    host = os.environ.get("HOST", "0.0.0.0")
    JOBS_DIR.mkdir(parents=True, exist_ok=True)
    server = ThreadingHTTPServer((host, port), Handler)
    print(f"Video Splitter working website: http://{host}:{port}")
    print(f"ffmpeg: {FFMPEG_VERSION}")
    print(f"temporary jobs: {JOBS_DIR} (deleted after 30 min idle or via Delete)")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
