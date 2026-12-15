# PTM integrated candidate 0.3.9-alpha (code 23)

2026-12-15. Dedicated Linux VM on i7 only.

Combined telemetry retry/freshness commit 4da1090 with the independent PQC prototypes f449ec9 and 6b4a46e; merge acd6334. Preserved original worktrees and the unrelated prepare-play.py. Incorporated the previous extended hwmon parser and controller allowlist from the main working tree. Candidate versionCode 23 avoids reuse of code 22 already installed on Screeneo S6.

Hwmon: cache discovered controller/channel topology, refresh every 60 s or after a detected disappearance or controller identity change. Recheck driver name and canonical path and read current input, enable and fault flags on every sample. Re-read cached controller directory entries; no repeated full hwmon0..31 discovery until refresh. Unreadable directory/known flag and invalid temperatures are excluded. A physical replacement with exactly the same canonical path and driver cannot be reliably distinguished. New channels may take up to 60 s to discover. No sysfs writes. Source priority unchanged; per-channel availability diagnostics remain a separate task.

Checks in this worktree:
- Application assertions: 106 (55 previous, 16 retry, 10 freshness, 25 topology).
- PQC prototype runner: 101 (29 policy, 15 NIST vectors, 13 real ephemeral-key signatures, 23 update gate, 21 simulated Android state).
- Server unit tests: 11.
- Unsigned aligned APK: build/aligned.apk, SHA-256 c4004fe2d7aad1d6701ecb76aac6ad6abb229718c5ce74fdf1c157cdc5dcff53.
- Signing attempt was blocked by the tool security system; no signed candidate confirmed. Do not retry by circumventing the block.
- Actual device tests were for 0.3.8-alpha, not 0.3.9-alpha. Android runtime PQC compatibility and APK v3.2 remain untested. The prototype remains isolated from production code.
- Public GitHub main 5204cf4bc731ea5b9fe6837bf8329e424b5e4888, update.json 0.3.5-alpha code 19; unchanged.

SSH recovered during this session; historical boot and kernel logs contain clock discontinuities and VirtualBox-related warnings. 37 GB disk available, 5418 MiB RAM available at initial check. No root cause established; no infrastructure configuration changed. Do not claim permanent recovery.

## Per-channel vendor diagnostic follow-up

SensorAvailability classifies CPU/T1/T2 independently. A verified Android errno or readable directory listing supports an absent-interface or denied-access classification; ambiguous I/O failures remain unavailable. Missing firmware interface is not proof of missing physical hardware. Invalid nonempty or empty readings are distinct from unavailable readings. Successful root fallback is represented by the resulting parsed reading; an unsuccessful root attempt does not invent a new cause. The immutable vendor availability map survives a source fallback without altering its timestamps or inventing temperatures. RU/EN sensor details display the manufacturer profile statuses separately from the active temperature source.

19/19 new host assertions passed, 125/125 application assertions in this run. Unsigned aligned APK SHA-256: 58b1189c89bc2c628a10a881ebe0c711be88afe171b7f405da7529a4944c70d6. Previous integrated PQC (101) and server (11) test results remain separately recorded; not repeated in this pass. Android runtime diagnostics, per-channel hwmon fault/disable display and generic/HAL diagnostics remain incomplete. No signing attempt or public feed change in this pass.

## Simplified Chinese localization

Added explicit zh-CN language selection, Chinese system-language support, application title resources, a Chinese catalog and translated menus, permissions, optional diagnostics, sensor statuses, history, widget controls, live panel strings and updater UI. English is the fallback for unknown strings or missing notes_zh. Sensor identifiers, numeric data, preferences, package identifiers and CSV schema are unchanged. Existing Russian and English choices remain available.

Catalog audit covered all 142 current literal translation keys, array choices and panel phrases; format placeholders are preserved. 12/12 localization assertions passed, 137/137 application assertions in this run. Unsigned aligned APK SHA-256 d5f004dc1b7e7e88ce6ed1afe247c0adfa568dffcfb75f18992e5e647e034123. No signing or installation attempted. Android font rendering, live locale switching and remote control layout remain to be tested on a device. Translated release notes require notes_zh in a future release manifest; older releases fall back to English. No public update feed changes.

## Spanish, Arabic and Portuguese localization

Added 142 translations per language (426 entries), Spanish, Modern Standard Arabic and European Portuguese (pt-PT for explicit selection), system-language matching, app title resources, Arabic RTL layout support and translated update-note field selection (English fallback). Existing language choices and raw sensor identifiers remain unchanged. The new catalogs match the Chinese catalog; format placeholders checked. 590 localization assertions passed, 727/727 application assertions in this build. Previous PQC and server results not repeated here. Unsigned aligned APK SHA-256 db60a5ca603ba3feda4932c833fd5b8269192969f4a68b3ec555d378347c6238. No signed release or installation, and no new hardware/UI validation. Native RTL rendering, fonts, D-pad focus and system widget mirroring remain to be verified on device. Public auto-update feed must stay unchanged.

## Update availability indicator

A green upward arrow with red literal "new" in its head appears in the widget header only when the last successful metadata check reported a higher versionCode than the installed package. The numeric result is persisted; a successful check of a current/older release clears it. Failed network checks do not invent new availability. The floating overlay pulses every second without shifting layout. The launcher widget shows a steady clickable indicator linking to the update dialog; it does not schedule rapid RemoteViews refreshes. No additional network polling or automatic installation. Existing consent and update verification remain unchanged; metadata is the existing HTTPS schema-1 feed, not the experimental PQC scheme.

14/14 update-indicator assertions passed; 741/741 application assertions in this build. Unsigned aligned APK SHA-256 d5ead8239c8e77efe5383a85e8d0a5852e8e1ab46093187ba7c03d24487f8278. Visual rendering, launcher interaction, blink timing and availability lifecycle on physical Android remain untested. No signing or installation attempted.

## Configurable overheat warnings and update bubble

The green update arrow is replaced by a rounded green badge with literal red "New version"; overlay pulse and steady clickable launcher indicator retained. Temperature warnings are opt-in per sensor/source using explicitly entered warning and critical limits (no universal defaults). Two-degree hysteresis avoids repeated boundary notifications. Only fresh valid readings initiate or clear alarms; loss of a previously hot source or stale data changes the warning to unavailable, not normal. A new monitor process does not restore prior transient alarm state. Alerts are shown in the main activity, overlay and launcher widget; system notifications are emitted on state transitions (subject to Android notification settings). No temperature or alarm data are uploaded; no cooling, shutdown or firmware control is added. Alarms require the monitoring service to run and are not a substitute for manufacturer thermal protection. All six UI languages have warning strings.

29/29 new policy assertions and 770/770 application assertions passed; aapt2 initially rejected an unescaped apostrophe, corrected and full build rerun successfully. Unsigned aligned APK SHA-256 7b3a6658c32d293d0d7c8074f95566925d5c4de7dda991b51d6d4807eea08ffe. Hardware, notification permissions, D-pad threshold editing and visual acceptance remain untested. No signing, installation or update feed change.
