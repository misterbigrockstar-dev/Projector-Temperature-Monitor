# Privacy / Diagnostics
PTM monitors projector sensors locally. It does not collect identifiers, serial numbers, Wi-Fi names, installed apps, viewing history or account data. Usage access is used locally to identify the home screen and hide the overlay.

The diagnostics preview includes application version, device manufacturer/model, Android API level, selected profile, permission state and aggregate app error counters and monitoring-service start counts with exception class names. It excludes exception messages, stack traces and sensor history. Users can inspect and clear these counters. Reports are shared only by an explicit action; recipients and transport are selected by the user. Automatic HTTPS reporting is OFF by default. A user can explicitly enable it and enter a receiver URL. Changed reports are sent at most once per 15 minutes while monitoring runs (first check after 30 seconds). The receiver can see the connection IP address. No central receiver is configured or operated yet. Disable reporting at any time in settings. Server retention and access rules must be defined before a public receiver is deployed. GitHub issues are public: do not post personal data.

PTM does not control cooling hardware. Actual fan RPM is not confirmed for the initial device.

The development receiver stores only validated report bodies and receipt times, not network addresses. Proposed retention: 30 days or 10,000 reports. There is no public receiver yet. Reports cannot measure unique installations.

PTM checks GitHub update metadata over HTTPS at startup and once per day while monitoring runs, unless disabled in settings. The default diagnostics receiver is https://cybernetic.pro/ptm-diagnostics/v1/report. Diagnostic upload remains off until explicitly enabled. The last delivery status is shown in settings.

Temperature history is stored locally in the app-private SQLite database. It records valid temperatures with timestamps, not usage history or video content. It can be disabled, cleared, or explicitly exported by the user. It is not uploaded as diagnostics. Old rows are pruned on recording.
