# Version history / История версий

## 0.4.3-alpha — signed public alpha (30)

- Offer available updates at app launch; show installed and target versions and scrollable release notes, focus Update, cancel or suppress reminders for this version only. Manual checking remains available.
- Localized dialog in 13 languages; existing verified Android installer workflow retained.
- Source: c0bf7ffd79dc342d285209e47b1c5cdbc8fd1fe7. Automated tests passed; physical TV focus and reminder acceptance pending.

## 0.4.2-alpha — signed public alpha (29)

- Automatically follow Android system language, fall back to English, remove manual language selection.
- Optional missing-language diagnostics with consent, local deduplication and private server aggregation; backward-compatible receiver.
- Source: eea741954ec6531b57c3f78e9424a85c9308310a. 55 additional language assertions and 13 server tests passed. Hardware acceptance of the new language reporting route is pending. User confirmed the previous in-app update 0.4.0 -> 0.4.1 on JMGO X3.

## 0.4.1-alpha — signed public alpha (28)

- Reset stale update status after installation, preserve one-minute history spacing across service restarts, throttle automatic retry requests and bound metadata transfer time.
- Source: 4dd0038290cbb4e382af3da1bbfd46cf3515500c. Automated checks passed; end-to-end upgrade from 0.4.0-alpha pending.

## 0.4.0-alpha — signed public alpha (27)

- Android 6 JMGO legacy installer compatibility; standard installer retained elsewhere. Verified APK hash, package, version and certificate.
- Download progress, duplicate-request guards, ADB status, monitoring lifecycle and improved thermal topology discovery. 13 languages.
- Signed in-place ADB upgrade from 0.3.12-alpha to 0.4.0-alpha verified on Screeneo S6; UID, data files, permissions and foreground monitoring preserved. In-app legacy installer and 72-hour hardware acceptance pending.
- Source: 21e464288637402918b8a2bc12d72f331eb7b733. See docs/acceptance-0.4.0.md.

## 0.3.12-alpha — signed public alpha (26)

- Focus Check now when opening the update dialog; pressing OK on a TV remote starts a manual check. Daily-check setting unchanged.
- Existing public signing certificate, Android 6.0+, 13 languages. Build and automated tests passed on Linux CI; device update and focus acceptance pending.
- Source: 4a952468750ba1d987c28deaafe1e6f635237870.

## 0.3.11-alpha — public manual-test candidate (25)

- Adaptive monitoring; one TV-friendly switch; local history up to seven days, selectable chart ranges; 13 languages; nine-position D-pad grid with immediate selection.
- Menu confirmed by the JMGO X3 / Screeneo S6 tester. Public APK certificate matches 0.3.5-alpha; unsigned APK contents match the tested local build. Public in-app upgrade remains pending.
- Build source: 520514c5545a09037b8d9434bde1a59b0ae7cc0b.


Public update feed: **0.4.1-alpha**. Public signed test APK: **0.4.1-alpha**. Source: **0.4.1-alpha (code 28)**.

## 0.3.9-alpha — 15 декабря 2026 года (тестовый исходный код)

- Добавлены 简体中文, Español, العربية (RTL), Português (европейский вариант). Русский и английский сохранены; поддерживается системный язык.
- Адаптивный поиск датчиков, контроль актуальности измерений, кэширование топологии hwmon и отдельные статусы CPU/T1/T2 для JMGO.
- Экспериментальная защита манифеста RSA-3072 + ML-DSA-87 в experimental/pqc; в штатный обновлятор не включена.
- 727/727 проверок приложения, включая 590 проверок многоязычности. В предыдущем интеграционном прогоне — 101 проверка криптографического прототипа и 11 серверных тестов.
- APK собран без подписи. Новый APK не опубликован. Отображение новых языков, RTL и навигация пультом ещё не проверены на устройстве. Автообновление остаётся 0.3.5-alpha.

### Update indicator and overheat warnings (0.3.9-alpha candidate)
A pulsing rounded green badge with red "New version" marks a newer available version in the floating overlay. The standard launcher widget uses a steady clickable badge. Per-sensor, per-source warning and critical temperature limits can be explicitly configured. No universal safe temperatures are assumed. Warnings appear in the widget, app and Android notifications (subject to system settings); missing or stale data from a previously hot sensor does not imply cooling. Monitoring does not control cooling or replace hardware protection. All six languages supported. 770 application assertions passed; unsigned source candidate; hardware validation pending.

## 0.3.8-alpha (локальный тестовый кандидат)

Расширен список hwmon-контроллеров, исправлена обработка нулевых и отрицательных температур, добавлена проверка enable/fault. На Screeneo S6 с Android 6.0 проверено обновление с 0.2.2-alpha без очистки данных, три температуры, два вентилятора, история и плавающая панель. RPM не подтверждены. Отдельный публичный APK не выпускался.

## 0.3.7-alpha (локальный тестовый кандидат)

Отображение источника температур и количества доступных датчиков, улучшенная фильтрация диагностических ошибок.

### English: 0.3.7–0.3.9-alpha
0.3.7: sensor provenance and fault fingerprint validation. 0.3.8: expanded hwmon driver support, correct zero/negative temperatures and enable/fault filtering; signed local build tested on Android 6. 0.3.9: adaptive retries, measurement freshness, cached hwmon topology, per-channel JMGO statuses, Simplified Chinese, Spanish, Modern Standard Arabic with RTL support and European Portuguese. 727 application assertions passed; unsigned build only. Experimental dual-signature update metadata is not enabled. Public auto-update remains 0.3.5-alpha.

## 0.3.6-alpha
Hwmon, ordered fallbacks, fault-only diagnostics, public manual-test APK.

## 0.3.5-alpha
Installed version display; public update feed.

## 0.3.4-alpha
Unified APK, RU/EN, voluntary consent, optional HAL, Google TV Android 14 test.

## 0.3.0-alpha
History, charts, CSV and configurable overlay.

## 0.2.2-alpha
PNG icons, TV banner, panel positions, optional diagnostics, APK update verification.
