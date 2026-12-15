package pro.cybernetic.projectortemperaturemonitor;
import java.util.*;
final class LanguageCatalog {
 private static final String[] CODES={"system","ru","en","zh-CN","es","ar","pt","uk","be","kk","tt","de","fr","ja"};
 private static final String[] NAMES={"System","\u0420\u0443\u0441\u0441\u043a\u0438\u0439","English","\u7b80\u4f53\u4e2d\u6587","Espa\u00f1ol","\u0627\u0644\u0639\u0631\u0628\u064a\u0629","Portugu\u00eas","\u0423\u043a\u0440\u0430\u0457\u043d\u0441\u044c\u043a\u0430","\u0411\u0435\u043b\u0430\u0440\u0443\u0441\u043a\u0430\u044f","\u049a\u0430\u0437\u0430\u049b\u0448\u0430","\u0422\u0430\u0442\u0430\u0440\u0447\u0430","Deutsch","Fran\u00e7ais","\u65e5\u672c\u8a9e"};
 static String[] codes(){return CODES.clone();}
 static String[] names(String system){String[] labels=NAMES.clone();labels[0]=system;return labels;}
 static boolean supports(String code){return !"system".equals(code)&&Arrays.asList(CODES).contains(code);}
 static String effective(String code){return "zh".equals(code)||supports(code)?code:"en";}
 // One system language; regional variants share a translation except Chinese script.
 static String missing(Locale system){
  if(system==null)return "";
  String lang=system.getLanguage().toLowerCase(Locale.ROOT);
  if("zh".equals(lang)){
   String script=system.getScript(),country=system.getCountry();
   if("Hant".equals(script)||(!"Hans".equals(script)&&Arrays.asList("TW","HK","MO").contains(country)))return "zh-Hant";
   return "";
  }
  if(supports(lang))return "";
  return lang.matches("[a-z]{2,3}")&&!lang.equals("und")?lang:"";
 }
 static Locale automatic(Locale system){
  if(system==null||!missing(system).isEmpty())return Locale.ENGLISH;
  String lang=system.getLanguage();
  if("zh".equals(lang))return Locale.SIMPLIFIED_CHINESE;
  return supports(lang)?system:Locale.ENGLISH;
 }
 static Locale explicit(String code){
  if("zh-CN".equals(code))return Locale.SIMPLIFIED_CHINESE;
  if("pt".equals(code))return new Locale("pt","PT");
  return supports(code)?new Locale(code):null;
 }
}
