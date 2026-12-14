# Projector Temperature Monitor (PTM)

**Мониторинг температуры проекторов** — приложение Cybernetic Pro для Android, Android TV и Google TV.

PTM помогает контролировать нагрев проектора и диагностировать работу системы охлаждения. Приложение не изменяет настройки вентиляторов, прошивку или системные параметры.

## Возможности

- Компактная панель с температурой процессора и доступных датчиков.
- Показания двух вентиляторов на поддерживаемом оборудовании.
- Стандартный Android-виджет для совместимых лаунчеров.
- Автоматический выбор профиля оборудования, фоновый мониторинг и автозапуск.
- Четыре темы иконки.
- Просмотр диагностики и добровольная отправка отчётов по HTTPS (по умолчанию выключена).

## Совместимость

Android 6.0 и новее (API 23+). Первые испытания проводились на JMGO X3 / Philips Screeneo S6. Для других устройств предусмотрен универсальный профиль Linux thermal; доступность датчиков зависит от прошивки. Совместимость с Google TV пока не подтверждена на реальном устройстве.

Значение Speed вентилятора — исходное показание контроллера с неподтверждёнными единицами. PWM — коэффициент заполнения управляющего сигнала, а не реальные обороты.

## Установка

Текущая версия разработки: **0.2.1-alpha**. Это экспериментальная сборка для добровольного тестирования. Скачайте [подписанный APK версии 0.2.1-alpha](downloads/PTM-0.2.1-alpha.apk?raw=true) ([SHA-256](downloads/PTM-0.2.1-alpha.apk.sha256)). Установите APK, разрешите показ поверх других приложений и доступ к статистике использования, если необходима панель на рабочем столе. Root не обязателен.

## Обратная связь

Сообщайте об ошибках и новых моделях в [Issues](https://github.com/misterbigrockstar-dev/Projector-Temperature-Monitor/issues). Укажите производителя, модель, версию Android, версию PTM и шаги воспроизведения. Перед отправкой диагностического отчёта проверьте его содержимое. Не публикуйте личные данные.

## English

PTM is a read-only temperature and fan-controller monitor for Android projectors and Android TV / Google TV (API 23+). It provides a compact overlay, a standard launcher widget, device profiles and opt-in diagnostics. Early alpha, initially tested on JMGO X3 / Philips Screeneo S6; other hardware requires validation. Actual fan RPM is not yet confirmed. No cooling control or firmware modifications.

Developer: **Cybernetic Pro**.
