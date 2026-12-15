# PTM for VIDAA — 0.1.0-alpha (capability prototype)

Separate from the Android PTM code and signing channel. Plain HTML/CSS/ES5 JavaScript, no native SDK assumed. No Android APK.

Run from this directory: python3 -m http.server 8768 --bind 127.0.0.1
Open http://127.0.0.1:8768/ on a development browser.
Run tests: node test.js

Implemented: foreground monitoring scheduler; explicit sensor-provider contract; validation and explicit units; unavailable state; local seven-day temperature history (up to 10,080 samples, one per minute), chart, threshold warnings, CSV export when browser supports downloads; directional-key navigation; automatic Russian/English selection with English fallback. No simulated sensor readings in runtime. Storage/export capabilities vary by web engine.

Not implemented/verified: real VIDAA thermal or fan API, native background monitoring, overlay, boot startup, store packaging, all 13 languages, diagnostic delivery and update service. No network telemetry is sent. No firmware changes, root access, private APIs, or device IDs.

Next acceptance gate: identify actual VIDAA projector model and firmware; obtain authorized SDK/API documentation or manufacturer confirmation of read-only thermal/fan interface. Connect a model-specific provider ONLY when interface and units are verified. Test on hardware with remote control, visibility, storage and temperature reference. If access is unavailable, do not claim a working thermal monitor. A network control API alone is not evidence of sensor access. Keep Android releases independent.
