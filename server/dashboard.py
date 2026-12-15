"""Read-only local dashboard. Access through an authenticated SSH tunnel."""
import argparse
import html
import os
import socketserver
import stat
import sqlite3
from pathlib import Path
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import urlsplit, parse_qs
from analysis_view import analyze, FAULTS
from schema import EVENTS

ERROR_NAMES={"uncaught":"Аварийное завершение","panel":"Панель мониторинга","sampling":"Чтение датчиков","widget":"Виджет","boot":"Автозапуск","icon":"Иконка","missing_sensor":"Недоступные датчики"}

def esc(v):
    return html.escape(str(v), quote=True)

def table(headers, rows):
    head = "".join("<th>"+esc(v)+"</th>" for v in headers)
    body = "".join("<tr>"+"".join("<td>"+esc(v)+"</td>" for v in r)+"</tr>" for r in rows)
    return "<table><thead><tr>"+head+"</tr></thead><tbody>"+body+"</tbody></table>"

def render(data, days=30, model="", version="", error=""):
    opts = "".join('<option value="'+str(n)+'"'+(" selected" if days==n else "")+'>'+str(n)+' дн.</option>' for n in (1,7,30))
    errors = "".join('<option value="'+esc(k)+'"'+(" selected" if error==k else "")+'>'+esc(ERROR_NAMES.get(k,"Все ошибки"))+'</option>' for k in [""]+sorted(FAULTS))
    rows = []
    for r in data["recent"]:
        details = "; ".join(ERROR_NAMES.get(k,k)+": "+str(v["count"])+((" ("+v["type"]+")") if v["type"] else "") for k,v in sorted(r["problems"].items()))
        rows.append((r["date"],r["manufacturer"],r["model"],r["api"],r["version"],details or "Не зарегистрированы", "Ограничение доступа (старый отчёт)" if r["compatibility"] else "—"))
    return """<!doctype html><html lang="ru"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>PTM — Диагностика</title>
<style>body{font:15px system-ui,sans-serif;background:#f4f6f9;color:#17233a;margin:24px}main{max-width:1400px;margin:auto}h1{font-size:26px}h2{font-size:18px;margin-top:28px}.metrics{display:flex;flex-wrap:wrap;gap:14px}.metric{background:white;border:1px solid #dce1ea;padding:16px;min-width:160px;border-radius:8px}.metric strong{display:block;font-size:28px}form{display:flex;gap:12px;flex-wrap:wrap;align-items:end;margin:20px 0}label{display:grid;gap:6px}input,select,button{font:inherit;padding:8px}table{width:100%;border-collapse:collapse;background:white}td,th{text-align:left;padding:9px;border-bottom:1px solid #dce1ea;overflow-wrap:anywhere}th{background:#e8edf5}.scroll{overflow:auto}p{max-width:1000px}</style>
<main><h1>PTM — Диагностика</h1><p>Закрытая диагностика. Отчёты не равны числу установок. Счётчики накопительные. Частота отчётов не равна числу сбоев. Совпадающие отчёты отмечены отдельно; без идентификаторов нельзя установить, принадлежат ли они одному устройству. Ограничения датчиков не считаются сбоями.</p>
<form method="get" action=""><label>Период<select name="days">"""+opts+"""</select></label><label>Модель / производитель<input name="model" maxlength="100" value="""+chr(34)+esc(model)+chr(34)+"""></label><label>Версия приложения<input name="version" maxlength="40" value="""+chr(34)+esc(version)+chr(34)+"""></label><label>Ошибка<select name="error">"""+errors+"""</select></label><button>Применить</button><a href="?">Сбросить</a></form><div class="metrics">"""+ "".join('<div class="metric">'+esc(label)+'<strong>'+esc(data[key])+'</strong></div>' for label,key in [("Отчёты","reports"),("Отчётов со сбоями","with_errors"),("Ограничения датчиков","compatibility_reports"),("Совпадающие отчёты","duplicate_reports"),("Моделей устройств","models")])+"""</div><h2>Устройства и версии</h2><div class="scroll">"""+table(("Производитель","Модель","Android API","Версия PTM","Профиль","Отчёты","С ошибками"),data["groups"])+"""</div><h2>Ошибки по частоте упоминания</h2>"""+table(("Ошибка","Отчётов с этой ошибкой"),[(ERROR_NAMES.get(k,k),n) for k,n in data["errors"]])+"""<h2>Запрошенные языки</h2>"""+table(("Код языка","Отчётов"),data["missing_languages"])+"""<h2>Последние 100 отчётов (UTC)</h2><div class="scroll">"""+table(("Получен","Производитель","Модель","API","Версия","Накопленные сбои устройства","Совместимость"),rows)+"""</div></main></html>"""

class Handler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):
        pass
    def do_GET(self):
        try:
            u = urlsplit(self.path)
            if u.path != "/":
                self.send_error(404)
                return
            q = parse_qs(u.query, max_num_fields=4)
            if set(q)-{"days","model","version","error"} or any(len(v)!=1 for v in q.values()):
                raise ValueError("Invalid filters")
            days = int(q.get("days",["30"])[0])
            model = q.get("model",[""])[0]
            version = q.get("version",[""])[0]
            error = q.get("error",[""])[0]
            if len(model)>100 or len(version)>40:
                raise ValueError("Filter too long")
            with sqlite3.connect(self.server.db_uri, uri=True) as db:
                data = analyze(db,days,model,version,error)
            content = render(data,days,model,version,error).encode("utf-8")
        except ValueError:
            self.send_error(400)
            return
        except sqlite3.Error:
            self.send_error(503)
            return
        self.send_response(200)
        self.send_header("Content-Type","text/html; charset=utf-8")
        self.send_header("Content-Length",str(len(content)))
        self.send_header("Cache-Control","no-store")
        self.send_header("Content-Security-Policy","default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'")
        self.send_header("X-Content-Type-Options","nosniff")
        self.end_headers()
        self.wfile.write(content)

class UnixDashboardServer(socketserver.UnixStreamServer):
    def get_request(self):
        conn, address = super().get_request()
        conn.settimeout(4)
        return conn, address

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--db",required=True,type=Path)
    p.add_argument("--port",default=8766,type=int)
    p.add_argument("--socket",type=Path)
    args=p.parse_args()
    if args.socket is None:
        with HTTPServer(("127.0.0.1",args.port),Handler) as server:
            server.db_uri=args.db.resolve().as_uri()+"?mode=ro"
            server.serve_forever()
        return
    path = args.socket
    if path.exists() or path.is_symlink():
        mode = path.lstat().st_mode
        if not stat.S_ISSOCK(mode) or path.lstat().st_uid != os.getuid():
            raise RuntimeError("Unsafe existing socket")
        path.unlink()
    old = os.umask(0o117)
    try:
        with UnixDashboardServer(str(path),Handler) as server:
            os.chmod(path,0o660)
            server.db_uri=args.db.resolve().as_uri()+"?mode=ro"
            server.serve_forever()
    finally:
        os.umask(old)
        if path.exists() and stat.S_ISSOCK(path.lstat().st_mode):
            path.unlink()

if __name__=="__main__":
    main()
