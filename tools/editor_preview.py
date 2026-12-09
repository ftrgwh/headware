#!/usr/bin/env python3
"""Serves the Headware editor without launching Minecraft.

The in-game editor is a small HTTP server bundled with the mod. This script
serves the same files straight from the source tree, so the editor can be used
for design work while the game is closed.
"""

import argparse
import json
import threading
import webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

HERE = Path(__file__).resolve().parent


def find_project_root():
    """Locate the mod build root: the checkout with settings.gradle and common/."""
    candidates = [HERE.parent]
    candidates.extend(sorted(entry for entry in HERE.parent.iterdir() if entry.is_dir()))
    for candidate in candidates:
        if (candidate / "settings.gradle").is_file() and (candidate / "common").is_dir():
            return candidate
    return HERE.parent


ROOT = find_project_root()
WEB_DIRECTORY = ROOT / "common/src/main/resources/assets/headware/web"
DEFAULT_MODEL = ROOT / "common/src/main/resources/assets/headware/ears/plain.json"
GAME_CONFIG_DIRECTORIES = [
    ROOT / "v26.3-26.4/run/config/headware",
    ROOT / "v26.3-26.4/run-26.3/config/headware",
    ROOT / "v26.1-26.2/run/config/headware",
]


def first_existing_file(name):
    for directory in GAME_CONFIG_DIRECTORIES:
        candidate = directory / name
        if candidate.is_file():
            return candidate
    return None


def default_model_path():
    return first_existing_file("ears.json") or DEFAULT_MODEL

CONTENT_TYPES = {
    ".html": "text/html; charset=utf-8",
    ".js": "text/javascript; charset=utf-8",
    ".css": "text/css; charset=utf-8",
}

DEFAULT_SETTINGS = {
    "enabled": True,
    "selfOnly": False,
    "distance": 64.0,
}


class PreviewServer(ThreadingHTTPServer):
    allow_reuse_address = True

    def __init__(self, address, model_path, model_source, settings, offline):
        super().__init__(address, PreviewHandler)
        self.model_path = model_path
        self.model_source = model_source
        self.settings = settings
        self.offline = offline


class PreviewHandler(BaseHTTPRequestHandler):
    server_version = "EarEditorPreview"

    def do_GET(self):  # noqa: N802 - name required by BaseHTTPRequestHandler
        path = self.path.split("?", 1)[0]
        if path == "/api/model":
            self.send_body(200, "application/json", self.model_text().encode("utf-8"))
        elif path == "/api/config":
            self.send_json(200, self.server.settings)
        elif path.startswith("/api/"):
            self.send_json(404, {"error": "not found"})
        else:
            self.send_file(path)

    def do_PUT(self):  # noqa: N802 - name required by BaseHTTPRequestHandler
        path = self.path.split("?", 1)[0]
        if path == "/api/model":
            if self.server.offline:
                self.send_json(403, {"error": "offline editor is read-only"})
                return
            self.save_model()
        elif path == "/api/config":
            self.save_settings()
        else:
            self.send_json(404, {"error": "not found"})

    def model_text(self):
        if self.server.model_source.is_file():
            return self.server.model_source.read_text(encoding="utf-8")
        return DEFAULT_MODEL.read_text(encoding="utf-8")

    def save_model(self):
        try:
            payload = self.read_json()
            self.validate_model(payload)
        except ValueError as failure:
            self.send_json(400, {"error": str(failure)})
            return
        text = json.dumps(payload, indent=2) + "\n"
        destination = self.server.model_path
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_text(text, encoding="utf-8")
        self.server.model_source = destination
        print(f"Saved model to {display(destination)}", flush=True)
        self.send_json(200, {"saved": True})

    def save_settings(self):
        try:
            payload = self.read_json()
        except ValueError as failure:
            self.send_json(400, {"error": str(failure)})
            return
        if not isinstance(payload, dict):
            self.send_json(400, {"error": "expected an object"})
            return
        for key in DEFAULT_SETTINGS:
            if key in payload:
                self.server.settings[key] = payload[key]
        self.send_json(200, self.server.settings)

    @staticmethod
    def validate_model(payload):
        if not isinstance(payload, dict):
            raise ValueError("expected an object")
        resolution = payload.get("resolution")
        if not isinstance(resolution, int) or not 4 <= resolution <= 64:
            raise ValueError("resolution must be between 4 and 64")
        palette = payload.get("palette")
        if not isinstance(palette, list) or not palette:
            raise ValueError("palette must not be empty")
        voxels = payload.get("voxels")
        if not isinstance(voxels, list):
            raise ValueError("voxels must be a list")
        for voxel in voxels:
            if not isinstance(voxel, list) or len(voxel) != 4:
                raise ValueError("each voxel must be [x, y, z, index]")
            if not all(isinstance(value, int) for value in voxel):
                raise ValueError("voxel coordinates must be integers")

    def send_file(self, path):
        name = "index.html" if path == "/" else path.lstrip("/")
        if ".." in name or "\\" in name:
            self.send_body(404, "text/plain; charset=utf-8", b"Not found")
            return
        file = (WEB_DIRECTORY / name).resolve()
        if WEB_DIRECTORY.resolve() not in file.parents or not file.is_file():
            self.send_body(404, "text/plain; charset=utf-8", b"Not found")
            return
        content_type = CONTENT_TYPES.get(file.suffix, "application/octet-stream")
        self.send_body(200, content_type, file.read_bytes())

    def read_json(self):
        length = int(self.headers.get("Content-Length", "0"))
        if length <= 0 or length > 2 * 1024 * 1024:
            raise ValueError("missing or oversized body")
        body = self.rfile.read(length)
        try:
            return json.loads(body.decode("utf-8"))
        except (UnicodeDecodeError, json.JSONDecodeError) as failure:
            raise ValueError(f"invalid JSON: {failure}") from failure

    def send_json(self, status, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_body(status, "application/json", body)

    def send_body(self, status, content_type, body):
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, format, *args):  # noqa: A002 - signature is fixed
        print(f"{self.address_string()} {format % args}")


def display(path):
    try:
        return str(path.relative_to(ROOT))
    except ValueError:
        return str(path)


def load_settings():
    settings = dict(DEFAULT_SETTINGS)
    path = first_existing_file("config.json")
    if path is not None:
        try:
            stored = json.loads(path.read_text(encoding="utf-8"))
            for key in DEFAULT_SETTINGS:
                if key in stored:
                    settings[key] = stored[key]
        except (OSError, ValueError):
            pass
    return settings


def serve(port, model_path, no_open, offline, lang):
    source = model_path if model_path.is_file() else DEFAULT_MODEL
    try:
        server = PreviewServer(("127.0.0.1", port), model_path, source,
                               load_settings(), offline)
    except OSError:
        server = PreviewServer(("127.0.0.1", 0), model_path, source,
                               load_settings(), offline)
    query = []
    if offline:
        query.append("offline=1")
    if lang:
        query.append("lang=" + lang)
    suffix = "?" + "&".join(query) if query else ""
    url = f"http://127.0.0.1:{server.server_port}/{suffix}"
    print(f"Editor: {url}", flush=True)
    print(f"Model: {display(server.model_source)}", flush=True)
    if offline:
        print("Offline mode: Save to game is disabled.", flush=True)
    else:
        print(f"Saves go to: {display(model_path)}", flush=True)
    print("Press Ctrl+C to stop.", flush=True)
    if not no_open:
        threading.Timer(0.4, webbrowser.open, args=(url,)).start()
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nStopped.")
    finally:
        server.server_close()


def main():
    parser = argparse.ArgumentParser(
        description="Serves the Headware editor locally, without launching Minecraft.")
    parser.add_argument("--port", type=int, default=8931,
                        help="port to listen on (a free one is chosen if it is taken)")
    parser.add_argument("--model", type=Path, default=None,
                        help="model file to load (default: newest game model or built-in)")
    parser.add_argument("--no-open", action="store_true", help="do not open the browser")
    parser.add_argument("--offline", action="store_true",
                        help="disable Save to game; the editor becomes read-only")
    parser.add_argument("--lang", choices=["zh", "en"], default="zh",
                        help="initial editor language (default: zh)")
    arguments = parser.parse_args()
    model_path = arguments.model or default_model_path()
    if not model_path.is_absolute():
        model_path = (ROOT / model_path).resolve()
    serve(arguments.port, model_path, arguments.no_open, arguments.offline, arguments.lang)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
