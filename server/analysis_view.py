"""Private PTM report analysis; no public HTTP access."""
import json
import time
from collections import Counter
from datetime import datetime, timezone
from schema import EVENTS, RETENTION
FAULTS = EVENTS - {"service_start", "missing_sensor"}

def analyze(db, days=30, model="", version="", error="", now=None):
    if days not in (1, 7, 30) or error not in FAULTS | {""}:
        raise ValueError("Invalid filter")
    now = int(time.time()) if now is None else now
    cutoff = now - min(days * 86400, RETENTION)
    items = []
    seen = set()
    duplicate_reports = 0
    for rid, received, payload in db.execute(
        "SELECT id, received, payload FROM reports WHERE received >= ? AND received <= ? ORDER BY received DESC, id DESC",
        (cutoff, now)):
        r = json.loads(payload)
        if model and model.casefold() not in (r["manufacturer"]+" "+r["model"]).casefold():
            continue
        if version and r["version"] != version:
            continue
        if error and not (r["errors"][error]["count"] and r["errors"][error]["type"]):
            continue
        canonical = json.dumps(r,sort_keys=True,separators=(",",":"))
        if canonical in seen:
            duplicate_reports += 1
        seen.add(canonical)
        problems = {k:v for k,v in r["errors"].items() if k in FAULTS and v["count"] and v["type"]}
        compatibility = r["errors"]["missing_sensor"]["count"]
        items.append({"id":rid,"date":datetime.fromtimestamp(received,timezone.utc).strftime("%Y-%m-%d %H:%M UTC"),
                      "manufacturer":r["manufacturer"],"model":r["model"],"api":r["api"],"version":r["version"],
                      "profile":r["profile"],"problems":problems,"compatibility":compatibility,"missing_language":r.get("missing_language","")})
    groups = {}
    counts = Counter()
    for r in items:
        key = (r["manufacturer"],r["model"],r["api"],r["version"],r["profile"])
        g = groups.setdefault(key,[0,0])
        g[0] += 1
        g[1] += bool(r["problems"])
        counts.update(r["problems"].keys())
    return {"reports":len(items),"duplicate_reports":duplicate_reports,"compatibility_reports":sum(bool(r["compatibility"]) for r in items),"with_errors":sum(bool(r["problems"]) for r in items),
            "models":len({(r["manufacturer"],r["model"]) for r in items}),
            "groups":[(*k,*v) for k,v in sorted(groups.items())],
            "errors":counts.most_common(),"missing_languages":Counter(r["missing_language"] for r in items if r["missing_language"]).most_common(),"recent":items[:100]}
