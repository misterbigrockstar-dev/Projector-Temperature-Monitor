package pro.cybernetic.projectortemperaturemonitor;
import java.util.Locale;
public final class LocaleStringsTest {
 private static int n;
 private static void check(boolean ok){if(!ok)throw new AssertionError("case "+(n+1));n++;}
 public static void main(String[] args){
  check(LocaleStrings.count()==ChineseStrings.keys().size());
  for(String key:ChineseStrings.keys()){
   check(LocaleStrings.contains(key));
   for(String lang:new String[]{"es","ar","pt"})check(!LocaleStrings.translate(lang,key).trim().isEmpty());
  }
  check(LocaleStrings.translate("es","Language").equals("Idioma"));
  check(LocaleStrings.translate("ar","Language").equals("\u0627\u0644\u0644\u063a\u0629"));
  check(LocaleStrings.translate("pt","No").equals("N\u00e3o"));
  check(LocaleStrings.translate("zh","Language").equals(ChineseStrings.translate("Language")));
  check(LocaleStrings.translate("en","Language").equals("Language"));
  check(LocaleStrings.translate("ar","unknown key").equals("unknown key"));
  String raw="CPU 53.0 \u00b0C  T1 43.1 \u00b0C\nFAN 1  100 \u00b7 PWM 39.2%";
  for(String lang:new String[]{"es","ar","pt"}){
   String[] rows=PanelText.lines(raw,lang);
   check(rows[0].contains("53.0")&&rows[0].contains("43.1")&&rows[1].contains("39.2%"));
   check(rows[1].startsWith(LocaleStrings.translate(lang,"FAN ")));
   check(rows[2].isEmpty());
   check(PanelText.display("Monitoring stopped. Open PTM.",lang).equals(LocaleStrings.translate(lang,"Monitoring stopped. Open PTM.")));
   check(!String.format(new Locale(lang),LocaleStrings.translate(lang,"Min %.1f / Avg %.1f / Max %.1f \u00b0C (%d)"),40.,41.,42.,3).isEmpty());
  }
  System.out.println(n+" multilingual localization assertions passed");
 }
}
