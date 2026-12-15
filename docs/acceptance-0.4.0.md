# PTM 0.4.0-alpha acceptance matrix

Target: Android 6.0 (API 23) and later; public versionCode 27.
All monitoring is read-only. No automatic changes to ADB, root, cooling, or firmware.

| Area | Evidence | Remaining |
|---|---|---|
| JMGO X3 / Philips Screeneo S6, Android 6 | 0.3.12-alpha installed; native file URI opened OEM installer; service active, ~19,000 KiB PSS. | 0.4.0 signed installation and in-app legacy update cycle. |
| Skyworth 4K Google TV Stick, Android 14 | Prior test of 0.3.4: install, service, SoC, history, overlay. | Retest 0.4.0. |
| BYINTEK, VEVSHAO and other devices | Generic thermal zone/hwmon/HAL support; sparse topology fixture tests. | Physical device inventory; do not claim model-specific support. |
| Fan speed | JMGO raw speed and PWM, not confirmed RPM. | Obtain documented tachometer units or measure independently; do not infer RPM. |
| Startup/wake | Saved monitoring choice, boot/package-replaced receiver, restart when opening app, serialized wake sample. | Actual reboot and sleep/resume on each target firmware. |
| Diagnostics | Existing consent gate; unit/integration tests of receiver and dashboard. Delivery status shown locally. | Actual opted-in report delivery, without fabricating a production fault. |
| Languages | 13 resource sets and localization tests. | On-screen TV navigation and RTL visual check in each locale. |
| Longevity | Bounded polling, local history retention, progress and duplicate-request guards. | 72-hour hardware soak test: memory, CPU, service restarts, actual measurements and data retention. |
| Updates | APK hash, package ID, version and signer checked; legacy file fallback only on API 23 with OEM system installer. | Publish signed 0.4.0, then test 0.4.0 -> next higher signed alpha. Do not remove app data. |

Legacy path: normal content URI remains the default. On Android 6 only, the known system JMGO installer can receive the verified APK from the application's external files directory. Android 6 shared storage is not private from other apps with broad storage access; the system package installer still checks the signing certificate of installed packages. No silent install, no additional storage permission, no change to global unknown-sources policy. Always require user confirmation.

Record test dates, model/build/API, source paths, sensor units, and test results. A model becomes verified only after physical acceptance.

## 2026-12-15 18:32 UTC — initial hardware acceptance

- Signed 0.3.12 -> 0.4.0 in-place upgrade succeeded; original app UID and data preserved; monitoring restarted via package replacement. SmartTube playback remained foreground.
- Short measurement: PSS 10,751 KiB; CPU 0.1% over the reported interval; no PTM errors in the checked log window.
- Read-only consistent database snapshot: SQLite integrity OK; 88 samples, recent intervals about 60 seconds except one 3.7-second interval around service replacement. Latest T1 46.3125 C, T2 36.8125 C; CPU reading unavailable in that sample.
- Diagnostic consent enabled; no successful delivery recorded. GET on receiver returns 405 (not an upload test). No artificial fault sent.
- Stale APK verified status and short history interval addressed in 0.4.1 candidate. Full reboot, standby, in-app upgrade, visual locale review and 72-hour hardware soak still pending.
