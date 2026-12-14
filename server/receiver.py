"""Loopback-only development receiver. Deploy behind a verified HTTPS reverse proxy."""
import argparse
import json
import os
import sqlite3
from pathlib import Path
from http.server import BaseHTTPRequestHandler, HTTPServer
from schema import initialize, store, summary

class Handler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):
        pass
    def reply(self, status):
        self.send_response(status)
        self.send_header("Content-Length", "0")
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
    def do_GET(self):
        self.reply(404)
    def do_POST(self):
        if self.path != "/v1/report":
            self.reply(404)
            return
        if self.headers.get("Transfer-Encoding") or self.headers.get_content_type() != "application/json":
            self.reply(415)
            return
        try:
            n = int(self.headers.get("Content-Length", "0"))
        except ValueError:
            self.reply(400)
            return
        if not 0 < n <= 8192:
            self.reply(413)
            return
        try:
            self.connection.settimeout(5)
            raw = self.rfile.read(n)
            if len(raw) != n:
                raise ValueError("incomplete")
            store(self.server.db, json.loads(raw))
        except (ValueError, TypeError, OSError):
            self.reply(400)
            return
        except sqlite3.Error:
            self.reply(503)
            return
        self.reply(204)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--db", required=True, type=Path)
    parser.add_argument("--port", type=int, default=8765)
    parser.add_argument("--summary", action="store_true")
    args = parser.parse_args()
    os.umask(0o077)
    args.db.parent.mkdir(parents=True, exist_ok=True)
    with sqlite3.connect(args.db) as db:
        initialize(db)
        if args.summary:
            print(json.dumps(summary(db), ensure_ascii=False, indent=2))
            return
        with HTTPServer(("127.0.0.1", args.port), Handler) as server:
            server.db = db
            server.serve_forever()

if __name__ == "__main__":
    main()
