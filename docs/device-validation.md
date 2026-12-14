# 2026-12-14 initial ADB check
API 23, FOXSTAR Screeneo S6, hardware maxim, ARM64/ARMv7.
Root shell uid 0, CPU proc node currently Permission denied even via su. No permission or SELinux changes attempted; SELinux already reported Disabled.
T1 raw 726 = 45.375 C; T2 raw 595 = 37.1875 C.
Both fans raw speed 100, duty 196, period 500, PWM 39.2%.
Aerial Views in foreground; com.simpletvlauncher installed.

2026-12-14 fan recheck: both speed=100, duty=196, period=500. No hwmon, thermal or pwm class on this firmware; only speed, duty, period, enable under fan1/fan2. Actual tachometer RPM not verified. Do not display speed raw as physical speed. No writes performed.
