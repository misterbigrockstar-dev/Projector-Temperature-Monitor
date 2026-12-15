import http.client
import sqlite3
import tempfile
import threading
import time
import unittest
from pathlib import Path
from schema import initialize, store
from analysis_view import analyze
from dashboard import Handler, HTTPServer, render
from test_receiver import report

class DashboardTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.path = Path(self.tmp.name)/"test.sqlite3"
        self.db = sqlite3.connect(self.path)
        initialize(self.db)
        self.now = int(time.time())
        r = report()
        store(self.db,r,self.now)
        r["model"] = "<script>alert(1)</script>"
        r["version"] = "0.2.2-alpha"
        r["errors"]["panel"] = {"count":3,"type":"java.lang.IllegalStateException"}
        store(self.db,r,self.now-2*86400)
    def tearDown(self):
        self.db.close()
        self.tmp.cleanup()
    def test_analysis(self):
        result = analyze(self.db,now=self.now)
        self.assertEqual((result["reports"],result["with_errors"],result["models"]),(2,1,2))
        self.assertEqual(result["errors"],[("panel",1)])
    def test_compatibility_and_duplicates(self):
        r=report()
        r["errors"]["missing_sensor"]={"count":5,"type":""}
        r["errors"]["service_start"]={"count":11,"type":""}
        store(self.db,r,self.now)
        store(self.db,r,self.now)
        data=analyze(self.db,now=self.now)
        self.assertEqual(data["reports"],4)
        self.assertEqual(data["with_errors"],1)
        self.assertEqual(data["compatibility_reports"],2)
        self.assertEqual(data["duplicate_reports"],1)
        self.assertIn("Совпадающие отчёты",render(data))
    def test_language_requests(self):
        for lang in ("nl","nl","ko"):
            r=report();r["missing_language"]=lang;store(self.db,r,self.now)
        data=analyze(self.db,now=self.now)
        self.assertEqual(data["missing_languages"],[("nl",2),("ko",1)])
        self.assertEqual(data["with_errors"],1)
        self.assertIn("Запрошенные языки",render(data))
    def test_filters(self):
        self.assertEqual(analyze(self.db,days=1,now=self.now)["reports"],1)
        self.assertEqual(analyze(self.db,model="TEST TV",now=self.now)["reports"],1)
        self.assertEqual(analyze(self.db,version="0.2.2-alpha",error="panel",now=self.now)["reports"],1)
        self.assertEqual(analyze(self.db,error="boot",now=self.now)["reports"],0)
        with self.assertRaises(ValueError):
            analyze(self.db,days=999)
    def test_escape(self):
        page = render(analyze(self.db,now=self.now),model='"><script>')
        self.assertNotIn("<script>",page)
        self.assertIn("&lt;script&gt;",page)
        self.assertIn('value="&quot;&gt;&lt;script&gt;"',page)
    def test_http(self):
        with HTTPServer(("127.0.0.1",0),Handler) as server:
            server.db_uri = self.path.as_uri()+"?mode=ro"
            t = threading.Thread(target=server.serve_forever,daemon=True)
            t.start()
            c = http.client.HTTPConnection("127.0.0.1",server.server_port,timeout=3)
            try:
                for path, code in [("/",200),("/?days=1",200),("/?days=999",400),("/v1/report",404)]:
                    c.request("GET",path)
                    response = c.getresponse()
                    self.assertEqual(response.status,code)
                    if code==200:
                        self.assertEqual(response.getheader("Cache-Control"),"no-store")
                    response.read()
            finally:
                c.close()
                server.shutdown()
                t.join()
        self.assertEqual(self.db.execute("SELECT COUNT(*) FROM reports").fetchone()[0],2)

if __name__=="__main__":
    unittest.main()
