# PTM diagnostic receiver

Development only; listens on loopback. Run tests: cd server && python3 -m unittest -v test_receiver.py
Start: python3 receiver.py --db ./private/reports.sqlite3
Local aggregate summary: python3 receiver.py --db ./private/reports.sqlite3 --summary

Production deployment requires a verified HTTPS reverse proxy, request size and rate limits, private database access, disabled IP/body logging, scheduled retention cleanup, and resource isolation. Do not expose the database or summary publicly. Configure the Android receiver URL only after HTTPS validation. Retention: 30 days or 10,000 reports; cleanup occurs when inserting reports or generating summaries. Reports are not counts of unique users. Do not sum cumulative device error counters.
