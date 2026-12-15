# Projector Temperature Monitor (PTM)

**Мониторинг температуры проекторов** — приложение Cybernetic Pro для Android, Android TV и Google TV.

PTM помогает контролировать нагрев проектора и диагностировать работу системы охлаждения. Приложение не изменяет настройки вентиляторов, прошивку или системные параметры.

## Возможности

- Компактная панель с температурой процессора и доступных датчиков.
- Показания двух вентиляторов на поддерживаемом оборудовании.
- Стандартный Android-виджет для совместимых лаунчеров.
- Автоматический выбор профиля оборудования, фоновый мониторинг и автозапуск.
- Четыре темы иконки, растровая иконка APK и телевизионный баннер.
- Девять позиций плавающей панели.
- Проверка обновлений из GitHub, проверка SHA-256 и сертификата подписи, установка с подтверждением и локальный журнал обновлений.
- Просмотр диагностики и добровольная отправка отчётов по HTTPS (по умолчанию выключена).

## 0.3.11-alpha / Manual test candidate

Signed with the existing public release certificate. [APK](downloads/PTM-0.3.11-alpha.apk?raw=true) ([SHA-256](downloads/PTM-0.3.11-alpha.apk.sha256)). Android 6.0+ (API 23). Tested on JMGO X3 / Philips Screeneo S6 with an isolated test signature; all unsigned APK entries match this candidate. 13 interface languages, nine-position D-pad grid, adaptive monitoring, seven-day local temperature history. End-to-end public in-app upgrade acceptance is pending. The 0.4.3-alpha update feed is current. The user confirmed the in-app upgrade from 0.4.0-alpha to 0.4.1-alpha on JMGO X3.

Тестовая версия для ручной установки. Проверены меню расположения виджета и работа мониторинга на JMGO X3. Пользователь подтвердил встроенное обновление 0.4.0-alpha → 0.4.1-alpha на JMGO X3. В канале обновлений доступна версия 0.4.3-alpha.

## Совместимость

Android 6.0 и новее (API 23+). Первые испытания проводились на JMGO X3 / Philips Screeneo S6. Для других устройств предусмотрен универсальный профиль Linux thermal; доступность датчиков зависит от прошивки. Проверены установка, запуск, история температур и плавающая панель на Skyworth 4K Google TV Stick с Android 14. Другие модели требуют проверки.

Значение Speed вентилятора — исходное показание контроллера с неподтверждёнными единицами. PWM — коэффициент заполнения управляющего сигнала, а не реальные обороты.

## Установка

Версия в канале автоматического обновления: **0.4.3-alpha**. [Скачать подписанный APK](downloads/PTM-0.4.3-alpha.apk?raw=true) ([SHA-256](downloads/PTM-0.4.3-alpha.apk.sha256)). [Версия 0.3.12-alpha](downloads/PTM-0.3.12-alpha.apk?raw=true). [Версия 0.3.11-alpha](downloads/PTM-0.3.11-alpha.apk?raw=true). [Предыдущая версия 0.3.4-alpha](downloads/PTM-0.3.4-alpha.apk?raw=true). Установите APK, разрешите показ поверх других приложений и доступ к статистике использования, если необходима панель на рабочем столе. Root не обязателен.

## Обратная связь

Сообщайте об ошибках и новых моделях в [Issues](https://github.com/misterbigrockstar-dev/Projector-Temperature-Monitor/issues). Укажите производителя, модель, версию Android, версию PTM и шаги воспроизведения. Перед отправкой диагностического отчёта проверьте его содержимое. Не публикуйте личные данные.

## English

PTM is a read-only temperature and fan-controller monitor for Android projectors and Android TV / Google TV (API 23+). It provides a compact overlay, a standard launcher widget, device profiles and opt-in diagnostics. Early alpha, initially tested on JMGO X3 / Philips Screeneo S6; other hardware requires validation. Actual fan RPM is not yet confirmed. No cooling control or firmware modifications.

Developer: **Cybernetic Pro**.

## Что нового в 0.2.2-alpha

Адрес диагностики Cybernetic Pro предустановлен; отправка отключена до согласия пользователя. При включённом мониторинге приложение повторяет попытку отправки изменённых отчётов примерно каждые 15 минут. В настройках отображается статус доставки. Проверка обновлений выполняется при открытии приложения и раз в сутки при активном мониторинге, её можно отключить. Установка новой версии требует подтверждения Android. Переход с 0.2.1-alpha на 0.2.2-alpha выполняется вручную. Сборка установлена на Screeneo S6, но полный цикл встроенного обновления и Google TV ещё требуют проверки.

## Что нового в 0.3.0-alpha

- Универсальный профиль: чтение до 64 стандартных температурных зон, список доступных датчиков; профиль JMGO X3 / Screeneo S6 сохранён.
- Локальная история: запись раз в минуту при активном мониторинге, ограничение до 7 дней и 10 080 записей при записи новых измерений, график за 24 часа, минимум, среднее, максимум, экспорт CSV. История не отправляется на сервер.
- Плавающая панель: выбор датчиков, размера шрифта, непрозрачности, цвета, отступов, отображения вентиляторов. Расширенный режим: до шести температур, ОЗУ и время работы.
- Встроенная проверка обновлений предлагает экспериментальную версию 0.3.0-alpha. Установка только после подтверждения пользователем. Новые функции, экспорт и полный цикл обновления пока не прошли испытания на физическом устройстве.

### English: 0.3.0-alpha

Experimental test build: discovery of up to 64 standard thermal zones for the generic profile, local temperature history with 24-hour chart, statistics and CSV export, configurable overlay with sensor selection, font, opacity, margins and extended RAM/uptime display. Compilation and 26 parser/snapshot assertions passed; physical-device acceptance is pending. Local history is not uploaded. The update feed offers this alpha with explicit installation confirmation.

## Что нового в 0.3.4-alpha

- Единый APK, русский и английский интерфейс, выбор языка.
- Добровольное согласие на отправку обезличенных диагностических данных разработчику при первом запуске; решение можно изменить в разделе конфиденциальности. История температур остаётся локальной.
- Официальный Android Thermal API показывает тепловой статус. Абсолютные температуры зависят от доступности датчиков.
- Дополнительный доступ к текущим температурам HAL через фиксированный запрос thermalservice требует отдельного явного предоставления широкого отладочного разрешения DUMP через ADB на доверенном устройстве. По умолчанию разрешение не выдано. Raw dumps не сохраняются и не отправляются. Root и отключение SELinux для HAL не требуются. Без DUMP используются доступные обычному приложению датчики и Thermal API.
- На Skyworth 4K Google TV Stick (Android 14) подтверждены установка подписанной сборки, фоновая служба, показ температуры SoC с ранее предоставленным DUMP, история и статистика, окно плавающей панели на домашнем экране. Полный цикл встроенного обновления и проверка Play Protect не подтверждены.

### English: 0.3.4-alpha
Unified APK, Russian/English language selection, first-launch optional diagnostic consent, Android thermal status and optional HAL temperatures with an explicit ADB DUMP permission grant. DUMP is a broad debugging permission, not required for normal operation. Tested installation, service, SoC readings, history and home overlay on Skyworth 4K Google TV Stick / Android 14. No Google Play certification or completed in-app update test is claimed.

## Что нового в 0.3.5-alpha

Установленная версия теперь автоматически читается из APK и явно отображается в основном окне и разделе обновлений. Исправлен устаревший номер версии в диалоге обновлений. Пройдена сборка и 31 проверка обработки показаний. На Skyworth 4K Google TV Stick Android Thermal HAL и конфигурация производителя предоставляют только один датчик soc_thermal. Другие физические датчики не считаются доступными без подтверждённого источника данных. Проверка полного цикла встроенного обновления ещё не завершена.

### English: 0.3.5-alpha
Installed version is read dynamically from the package and shown on the main screen and updates dialog. Build and 31 parser assertions passed. On the tested Skyworth device, the thermal HAL and vendor configuration expose only soc_thermal. Additional physical sensors require a verified data source. In-app update acceptance is pending.

## Тестовая сборка 0.3.6-alpha

[Скачать подписанный тестовый APK](downloads/PTM-0.3.6-alpha.apk?raw=true) ([SHA-256](downloads/PTM-0.3.6-alpha.apk.sha256)).

- Добавлено чтение `hwmon` для поддерживаемых драйверов с известным форматом температуры; недостоверные значения и каналы с признаком неисправности пропускаются.
- Последовательный выбор доступного источника: профиль устройства / Linux thermal, затем hwmon, затем опциональный HAL через DUMP. Android Thermal API независимо показывает тепловой статус. Источники не объединяются вслепую: наличие второго физического датчика не гарантирует его обнаружение.
- Штатный запуск, отсутствие доступа к датчикам и выбор резервного источника не формируют отчёт об ошибке. Неизменившиеся счётчики реальных сбоев повторно не отправляются; согласие остаётся добровольным.
- Панель диагностики отдельно показывает ограничения совместимости и совпадающие исторические отчёты без удаления исходных данных.
- Пройдены 35 проверок обработки показаний и 11 серверных тестов, подпись APK проверена. Испытание 0.3.6 на физическом проекторе не проведено: устройство больше недоступно. Автоматический канал оставлен на 0.3.5-alpha до проверки новой сборки.

### English: 0.3.6-alpha test candidate
Read-only hwmon discovery for recognized drivers; ordered fallbacks to standard thermal paths and optional HAL, with Android Thermal API status independently available. Reports are generated for actual exception counters, not normal starts or unavailable sensor paths. Unchanged fault fingerprints are not resent. Dashboard separates compatibility limitations from faults. All 35 parser/fixture assertions and 11 server tests passed. Signed APK is provided for manual testing only; the update feed remains at 0.3.5-alpha because physical-device validation of 0.3.6 is pending.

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

[CHANGELOG.md](CHANGELOG.md)

### Automatic language / Автоматический язык

PTM follows the Android system language, with English as fallback. Missing language codes may be submitted with optional diagnostic consent; see PRIVACY.md.

PTM автоматически использует язык Android, при отсутствии перевода — английский. Код отсутствующего языка передаётся только с согласия на соответствующую диагностику.

### VIDAA / HomeOS — separate prototype

[PTM for VIDAA 0.1.0-alpha](vidaa/README.md) is a separate web capability prototype. It is not a VIDAA Store release and has no verified hardware sensor access. Android APKs and their update channel are independent. Hardware API access and official SDK approval are pending.

[Прототип PTM для VIDAA](vidaa/README.md): отдельная веб-реализация. Доступ к аппаратным датчикам и SDK пока не подтверждён.
