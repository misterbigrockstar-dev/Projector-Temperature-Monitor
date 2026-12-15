#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$HOME/android-sdk}"
TOOLS="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
test -f "$JAR"; test -x "$TOOLS/aapt2"
rm -rf build/classes build/tests build/dex build/generated
mkdir -p build/classes build/tests build/dex .local
chmod 700 .local
javac --release 8 -d build/tests src/pro/cybernetic/projectortemperaturemonitor/{ProjectorProfile,JmgoX3,GenericThermal,SensorSnapshot,ThermalDumpParser,Hwmon,SensorSources,FaultFingerprint,RetryBackoff,SensorAvailability,ChineseStrings,PanelText,LocaleStrings,UpdateIndicator,HeatAlarm,HistorySchedule,ExtendedStrings,LanguageCatalog,HistoryRetention,HistoryRange,HistoryPlot,MonitoringCadence,WidgetPosition,UpdateWorkflow}.java test/pro/cybernetic/projectortemperaturemonitor/{ParserTest,RetryBackoffTest,SnapshotFreshnessTest,HwmonTopologyTest,SensorAvailabilityTest,ChineseStringsTest,LocaleStringsTest,UpdateIndicatorTest,HeatAlarmTest,HistoryScheduleTest,ExtendedStringsTest,HistoryRetentionTest,HistoryPlotTest,MonitoringCadenceTest,WidgetPositionTest,UpdateWorkflowTest,ThermalTopologyTest,AutomaticLanguageTest}.java
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.ParserTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.RetryBackoffTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.SnapshotFreshnessTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.HwmonTopologyTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.SensorAvailabilityTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.ChineseStringsTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.LocaleStringsTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.UpdateIndicatorTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.HeatAlarmTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.HistoryScheduleTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.ExtendedStringsTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.HistoryRetentionTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.HistoryPlotTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.MonitoringCadenceTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.WidgetPositionTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.UpdateWorkflowTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.ThermalTopologyTest
java -cp build/tests pro.cybernetic.projectortemperaturemonitor.AutomaticLanguageTest
python3 test/test_history_retention.py
"$TOOLS/aapt2" compile --dir res -o build/resources.zip
MANIFEST=AndroidManifest.xml
APK=PTM-0.4.3-alpha.apk
"$TOOLS/aapt2" link -I "$JAR" --java build/generated --manifest "$MANIFEST" -o build/unsigned.apk build/resources.zip
javac --release 8 -cp "$JAR" -d build/classes $(find src build/generated -name '*.java')
jar cf build/classes.jar -C build/classes .
"$TOOLS/d8" --min-api 23 --lib "$JAR" --output build/dex build/classes.jar
python3 - <<'PY'
from zipfile import ZipFile, ZIP_DEFLATED
with ZipFile('build/unsigned.apk','a',ZIP_DEFLATED) as z:
 z.write('build/dex/classes.dex','classes.dex')
PY
"$TOOLS/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
if [[ "${1:-}" == "--unsigned" ]]; then
 echo "Unsigned aligned APK: build/aligned.apk"; exit 0
fi
if [[ ! -f .local/alpha.jks || ! -f .local/pass ]]; then
 echo "Existing authorized signing credentials required; use --unsigned for development" >&2; exit 1
fi
"$TOOLS/apksigner" sign --ks .local/alpha.jks --ks-key-alias ptm-alpha --ks-pass file:.local/pass --min-sdk-version 23 --out "build/$APK" build/aligned.apk
"$TOOLS/apksigner" verify --min-sdk-version 23 --verbose --print-certs "build/$APK"
"$TOOLS/aapt" dump badging "build/$APK"
(cd build && sha256sum "$APK" > "$APK.sha256" && cat "$APK.sha256")
