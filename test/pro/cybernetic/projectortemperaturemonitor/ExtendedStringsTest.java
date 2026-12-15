package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
public final class ExtendedStringsTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
 public static void main(String[] args){
  check(ExtendedStrings.count()==ChineseStrings.keys().size());
  check(LanguageCatalog.codes().length==14);
  check(LanguageCatalog.names("System").length==14);
  check(LanguageCatalog.explicit("system")==null);
  check(LanguageCatalog.effective("xx").equals("en"));
  check(LanguageCatalog.explicit("zh-CN").equals(Locale.SIMPLIFIED_CHINESE));
  check(LanguageCatalog.explicit("pt").getCountry().equals("PT"));
  for(String lang:new String[]{"uk","be","kk","tt","de","fr","ja"}){
   check(LanguageCatalog.supports(lang));check(LanguageCatalog.explicit(lang).getLanguage().equals(lang));
   check(LanguageCatalog.effective(lang).equals(lang));
   for(String k:ChineseStrings.keys()){
    check(ExtendedStrings.contains(k));check(!LocaleStrings.translate(lang,k).trim().isEmpty());
   }
   String raw="CPU 53.0 \u00b0C  T1 43.1 \u00b0C\nFAN 1  100 \u00b7 PWM 39.2%";
   String[] rows=PanelText.lines(raw,lang);
   check(rows[0].contains("53.0")&&rows[0].contains("43.1")&&rows[1].contains("39.2%"));
   check(rows[1].startsWith(LocaleStrings.translate(lang,"FAN ")));
   check(PanelText.display("Monitoring stopped. Open PTM.",lang).equals(LocaleStrings.translate(lang,"Monitoring stopped. Open PTM.")));
   check(!String.format(new Locale(lang),LocaleStrings.translate(lang,"Min %.1f / Avg %.1f / Max %.1f \u00b0C (%d)"),40.,41.,42.,3).isEmpty());
  }
  check(LocaleStrings.translate("uk","Language").equals("\u041c\u043e\u0432\u0430"));
  check(LocaleStrings.translate("be","No").equals("\u041d\u0435"));
  check(LocaleStrings.translate("kk","Language").equals("\u0422\u0456\u043b"));
  check(LocaleStrings.translate("tt","Language").equals("\u0422\u0435\u043b"));
  System.out.println(n+" extended language assertions passed");
 }
}
