package pro.cybernetic.projectortemperaturemonitor;
import java.util.Locale;
public final class ChineseStringsTest {
 private static int n;
 private static void check(boolean ok){if(!ok)throw new AssertionError("case "+(n+1));n++;}
 public static void main(String[] args){
  check(ChineseStrings.translate("Language").equals("\u8bed\u8a00"));
  check(ChineseStrings.translate("Start monitoring").equals("\u542f\u52a8\u76d1\u6d4b"));
  check(ChineseStrings.translate("unrecognized key").equals("unrecognized key"));
  check(ChineseStrings.contains("Optional diagnostics"));
  check(ChineseStrings.contains("Allow root for fixed read-only sensor paths"));
  String raw="CPU 53.0 \u00b0C  T1 43.1 \u00b0C\nFAN 1  100 \u00b7 PWM 39.2%";
  String[] rows=PanelText.lines(raw,"zh");
  check(rows[0].equals("\u5904\u7406\u5668 53.0 \u00b0C  T1 43.1 \u00b0C"));
  check(rows[1].equals("\u98ce\u6247 1  100 \u00b7 PWM 39.2%"));
  check(rows[2].isEmpty());
  check(PanelText.display(raw,"en").equals(raw));
  check(PanelText.display(raw,"ru").contains("53,0"));
  check(PanelText.display("Monitoring stopped. Open PTM.","zh").equals(ChineseStrings.translate("Monitoring stopped. Open PTM.")));
  check(String.format(Locale.SIMPLIFIED_CHINESE,ChineseStrings.translate("Min %.1f / Avg %.1f / Max %.1f \u00b0C (%d)"),40.0,41.0,42.0,3).contains("42.0"));
  System.out.println(n+" Chinese localization assertions passed");
 }
}
