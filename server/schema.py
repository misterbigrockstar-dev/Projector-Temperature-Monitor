import json
import re
import sqlite3
import time

EVENTS = {"service_start", "uncaught", "panel", "sampling", "widget", "boot", "icon", "missing_sensor"}
KEYS = {"schema", "version", "manufacturer", "model", "api", "profile", "overlay_permission", "usage_permission", "errors"}
PROFILES = {"JMGO X3 / Screeneo S6", "Generic Linux thermal"}
RETENTION = 30 * 86400
MAX_REPORTS = 10000

def validate(r):
    if not isinstance(r, dict) or set(r) not in (KEYS, KEYS | {"missing_language"}):
        raise ValueError("fields")
    if type(r["schema"]) is not int or r["schema"] != 1:
        raise ValueError("schema")
    if not isinstance(r["version"], str) or len(r["version"]) > 40 or not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9.-]+)?", r["version"]):
        raise ValueError("version")
    for k in ("manufacturer", "model"):
        if not isinstance(r[k], str) or not 1 <= len(r[k]) <= 100 or not r[k].isprintable():
            raise ValueError("device")
    if type(r["api"]) is not int or not 23 <= r["api"] <= 100:
        raise ValueError("api")
    if not isinstance(r["profile"], str) or r["profile"] not in PROFILES:
        raise ValueError("profile")
    if any(type(r[k]) is not bool for k in ("overlay_permission", "usage_permission")):
        raise ValueError("permission")
    if not isinstance(r["errors"], dict) or set(r["errors"]) != EVENTS:
        raise ValueError("events")
    for e in r["errors"].values():
        if not isinstance(e, dict) or set(e) != {"count", "type"}:
            raise ValueError("event")
        if type(e["count"]) is not int or not 0 <= e["count"] <= 2147483647:
            raise ValueError("count")
        if not isinstance(e["type"], str) or not re.fullmatch(r"[A-Za-z0-9_.$]{0,160}", e["type"]):
            raise ValueError("exception class")
    if "missing_language" in r:
        lang = r["missing_language"]
        if not isinstance(lang, str) or not re.fullmatch(r"(?:[a-z]{2,3}|zh-Hant)", lang) or lang in {"und", "ru", "en", "zh", "es", "ar", "pt", "uk", "be", "kk", "tt", "de", "fr", "ja"}:
            raise ValueError("language")
    return r

def initialize(db):
    with db:
        db.execute("CREATE TABLE IF NOT EXISTS reports (id INTEGER PRIMARY KEY, received INTEGER NOT NULL, payload TEXT NOT NULL)")
        db.execute("CREATE INDEX IF NOT EXISTS by_date ON reports(received)")

def prune(db, now):
    db.execute("DELETE FROM reports WHERE received < ?", (now - RETENTION,))
    db.execute("DELETE FROM reports WHERE id IN (SELECT id FROM reports ORDER BY id DESC LIMIT -1 OFFSET ?)", (MAX_REPORTS,))

def store(db, report, now=None):
    now = int(time.time()) if now is None else now
    payload = json.dumps(validate(report), ensure_ascii=True, separators=(",", ":"), sort_keys=True)
    with db:
        db.execute("INSERT INTO reports(received,payload) VALUES(?,?)", (now, payload))
        prune(db, now)

def summary(db):
    with db:
        prune(db, int(time.time()))
    result = {}
    for (payload,) in db.execute("SELECT payload FROM reports"):
        r = json.loads(payload)
        key = (r["manufacturer"], r["model"], r["api"], r["version"], r["profile"])
        row = result.setdefault(key, {"reports": 0, "reports_with_errors": 0, "error_reports": {}})
        row["reports"] += 1
        errors = [k for k, v in r["errors"].items() if k != "service_start" and v["count"]]
        row["reports_with_errors"] += bool(errors)
        for k in errors:
            row["error_reports"][k] = row["error_reports"].get(k, 0) + 1
    return [{"manufacturer": k[0], "model": k[1], "api": k[2], "version": k[3], "profile": k[4], **v} for k, v in sorted(result.items())]
