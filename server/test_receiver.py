import http.client
import json
import sqlite3
import threading
import time
import unittest
from schema import EVENTS, initialize, store, summary, validate
from receiver import Handler, HTTPServer

def report():
    return {"schema": 1, "version": "0.2.1-alpha", "manufacturer": "Test", "model": "Test TV", "api": 34,
            "profile": "Generic Linux thermal", "overlay_permission": True, "usage_permission": False,
            "errors": {k: {"count": 0, "type": ""} for k in EVENTS}}

class ReceiverTests(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:", check_same_thread=False)
        initialize(self.db)

    def tearDown(self):
        self.db.close()

    def test_valid(self):
        self.assertEqual(validate(report()), report())

    def test_private_extra_field(self):
        r = report()
        r["serial"] = "private"
        with self.assertRaises(ValueError):
            validate(r)

    def test_missing_language(self):
        for lang in ("nl", "ko", "vi", "zh-Hant", "fil"):
            r = report(); r["missing_language"] = lang
            self.assertEqual(validate(r)["missing_language"], lang)
        for lang in ("nl-NL", "en", "und", "", "private message", "<script>", None):
            r = report(); r["missing_language"] = lang
            with self.assertRaises(ValueError): validate(r)
        self.assertEqual(validate(report()), report())

    def test_invalid_counter(self):
        r = report()
        r["errors"]["panel"]["count"] = -1
        with self.assertRaises(ValueError):
            validate(r)

    def test_private_exception_text(self):
        r = report()
        r["errors"]["panel"]["type"] = "unexpected private message"
        with self.assertRaises(ValueError):
            validate(r)

    def test_retention_and_summary(self):
        now = int(time.time())
        store(self.db, report(), now - 31 * 86400)
        r = report()
        r["errors"]["panel"]["count"] = 2
        store(self.db, r, now)
        self.assertEqual(summary(self.db)[0]["reports"], 1)
        self.assertEqual(summary(self.db)[0]["error_reports"], {"panel": 1})

    def test_http(self):
        with HTTPServer(("127.0.0.1", 0), Handler) as server:
            server.db = self.db
            thread = threading.Thread(target=server.serve_forever, daemon=True)
            thread.start()
            conn = http.client.HTTPConnection("127.0.0.1", server.server_port, timeout=3)
            try:
                for method, path, body, expected in [
                    ("POST", "/v1/report", json.dumps(report()), 204),
                    ("POST", "/v1/report", "{}", 400),
                    ("POST", "/v1/report", "x" * 8193, 413),
                    ("GET", "/v1/report", None, 404),
                ]:
                    conn.request(method, path, body, {"Content-Type": "application/json"})
                    response = conn.getresponse()
                    self.assertEqual(response.status, expected)
                    response.read()
                self.assertEqual(self.db.execute("SELECT COUNT(*) FROM reports").fetchone()[0], 1)
            finally:
                conn.close()
                server.shutdown()
                thread.join()

if __name__ == "__main__":
    unittest.main()
