"""Execute the actual Java SQL constants against an on-disk fixture database."""
import sqlite3, subprocess, tempfile
from pathlib import Path
import unittest

class Retention(unittest.TestCase):
    def test_retention_and_reopen(self):
        old, excess, recent = subprocess.check_output(
            ["java","-cp","build/tests","pro.cybernetic.projectortemperaturemonitor.HistoryRetentionTest","sql"],
            text=True).splitlines()
        now = 1800000000000
        cutoff = now - 7*86400000
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory)/"history.db"
            with sqlite3.connect(path) as db:
                db.execute("CREATE TABLE samples (time INTEGER PRIMARY KEY, data TEXT NOT NULL)")
                db.executemany("INSERT INTO samples VALUES (?, ?)", [(cutoff-1,"old"),(cutoff,"boundary"),(now,"current")])
                db.execute(old,(cutoff,))
                db.execute(excess)
                self.assertEqual(db.execute("SELECT data FROM samples ORDER BY time").fetchall(),[("boundary",),("current",)])
            with sqlite3.connect(path) as db:
                self.assertEqual(db.execute("SELECT COUNT(*) FROM samples").fetchone()[0],2)
                db.executemany("INSERT INTO samples VALUES (?, ?)", [(cutoff+i,"reading") for i in range(1,11001)])
                db.execute(old,(cutoff,))
                db.execute(excess)
                self.assertEqual(db.execute("SELECT COUNT(*) FROM samples").fetchone()[0],10080)
                self.assertEqual(db.execute("SELECT MAX(time) FROM samples").fetchone()[0],now)
                db.execute(old,(now+1,))
                db.execute(excess)
                self.assertEqual(db.execute("SELECT COUNT(*) FROM samples").fetchone()[0],0)
    def test_spacing_survives_database_reopen(self):
        _, _, recent = subprocess.check_output(
            ["java","-cp","build/tests","pro.cybernetic.projectortemperaturemonitor.HistoryRetentionTest","sql"],
            text=True).splitlines()
        now = 1800000000000
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory)/"history.db"
            with sqlite3.connect(path) as db:
                db.execute("CREATE TABLE samples (time INTEGER PRIMARY KEY, data TEXT NOT NULL)")
                db.execute("INSERT INTO samples VALUES (?, ?)", (now,"sample"))
            with sqlite3.connect(path) as db:
                self.assertIsNotNone(db.execute(recent,(now-60000,now)).fetchone())
                self.assertIsNotNone(db.execute(recent,(now-1,now+59999)).fetchone())
                self.assertIsNone(db.execute(recent,(now,now+60000)).fetchone())
                self.assertIsNone(db.execute(recent,(now-60001,now-1)).fetchone())
if __name__=="__main__":
    unittest.main()
